const fs = require("node:fs");
const path = require("node:path");
const { randomUUID } = require("node:crypto");
const admin = require("firebase-admin");
const jwt = require("jsonwebtoken");
const { onCall, HttpsError } = require("firebase-functions/v2/https");

if (!admin.apps.length) {
  admin.initializeApp();
}

const db = admin.firestore();
const DEFAULT_WALLET_LANGUAGE = "es-PE";
const DEFAULT_WALLET_SERVICE_ACCOUNT_PATH = path.join(__dirname, "service-account-wallet.json");
const DEFAULT_WALLET_ISSUER_ID = "3388000000023098484";

function requireAuth(request) {
  if (!request.auth?.uid) {
    throw new HttpsError("unauthenticated", "Debes iniciar sesion");
  }
  return request.auth.uid;
}

async function getUserRole(uid) {
  const snapshot = await db.collection("users").doc(uid).get();
  return (snapshot.get("role") || "user").toString().trim().toLowerCase();
}

function localize(value) {
  return {
    defaultValue: {
      language: DEFAULT_WALLET_LANGUAGE,
      value: String(value || "").trim(),
    },
  };
}

function sanitizeWalletSuffix(value) {
  return String(value || "")
    .trim()
    .replace(/[^A-Za-z0-9._-]/g, "_");
}

function parseWalletSchedule(value) {
  const raw = String(value || "").trim();
  if (!raw) {
    return null;
  }

  const directDate = new Date(raw);
  if (!Number.isNaN(directDate.getTime())) {
    const dateLabel = directDate.toLocaleDateString("es-PE", {
      day: "2-digit",
      month: "short",
      year: "numeric",
      timeZone: "UTC",
    });
    const timeLabel = directDate.toLocaleTimeString("en-US", {
      hour: "numeric",
      minute: "2-digit",
      hour12: true,
      timeZone: "UTC",
    });
    return {
      iso: directDate.toISOString(),
      dateLabel,
      timeLabel,
    };
  }

  const localMatch = raw.match(
    /^(\d{1,2})[\/-](\d{1,2})[\/-](\d{4})(?:[ T](\d{1,2}):(\d{2})(?::(\d{2}))?(?:\s*(AM|PM))?)?$/i
  );
  if (!localMatch) {
    return null;
  }

  const [, dayText, monthText, yearText, hourText = "12", minuteText = "0", secondText = "0", amPmRaw = ""] = localMatch;
  const day = Number(dayText);
  const month = Number(monthText);
  const year = Number(yearText);
  let hour = Number(hourText);
  const minute = Number(minuteText);
  const second = Number(secondText);
  const amPm = String(amPmRaw || "").toUpperCase();

  if (amPm === "AM") {
    if (hour === 12) hour = 0;
  } else if (amPm === "PM") {
    if (hour < 12) hour += 12;
  }

  const normalizedDate = new Date(Date.UTC(year, month - 1, day, hour, minute, second));
  if (
    Number.isNaN(normalizedDate.getTime()) ||
    normalizedDate.getUTCFullYear() !== year ||
    normalizedDate.getUTCMonth() !== month - 1 ||
    normalizedDate.getUTCDate() !== day
  ) {
    return null;
  }

  const displayHour24 = normalizedDate.getUTCHours();
  const displayHour12 = ((displayHour24 + 11) % 12) + 1;
  const displayAmPm = displayHour24 >= 12 ? "PM" : "AM";
  return {
    iso: normalizedDate.toISOString(),
    dateLabel: String(day).padStart(2, "0") + "/" + String(month).padStart(2, "0") + "/" + year,
    timeLabel: String(displayHour12).padStart(2, "0") + ":" + String(minute).padStart(2, "0") + " " + displayAmPm,
  };
}

function normalizeWalletDateTime(value) {
  return parseWalletSchedule(value)?.iso || "";
}

function getWalletConfig() {
  const issuerId = String(process.env.GOOGLE_WALLET_ISSUER_ID || DEFAULT_WALLET_ISSUER_ID).trim();
  if (!issuerId) {
    throw new HttpsError(
      "failed-precondition",
      "Falta GOOGLE_WALLET_ISSUER_ID en la configuracion de Functions"
    );
  }

  const base64Json = String(process.env.GOOGLE_WALLET_SERVICE_ACCOUNT_JSON_B64 || "").trim();
  if (base64Json) {
    const parsed = JSON.parse(Buffer.from(base64Json, "base64").toString("utf8"));
    return { issuerId, credentials: parsed };
  }

  if (fs.existsSync(DEFAULT_WALLET_SERVICE_ACCOUNT_PATH)) {
    const parsed = JSON.parse(fs.readFileSync(DEFAULT_WALLET_SERVICE_ACCOUNT_PATH, "utf8"));
    return { issuerId, credentials: parsed };
  }

  throw new HttpsError(
    "failed-precondition",
    "Falta la credencial de Google Wallet. Configura GOOGLE_WALLET_SERVICE_ACCOUNT_JSON_B64 o functions/service-account-wallet.json"
  );
}

function buildWalletClassId(issuerId, specialtyId) {
  return `${issuerId}.${sanitizeWalletSuffix(specialtyId)}`;
}

function buildWalletObjectId(issuerId, medicalPassId) {
  return `${issuerId}.${sanitizeWalletSuffix(medicalPassId)}`;
}

function buildWalletJwt({ credentials, payload }) {
  if (!credentials?.client_email || !credentials?.private_key) {
    throw new HttpsError(
      "failed-precondition",
      "La credencial de Google Wallet no tiene client_email/private_key validos"
    );
  }

  return jwt.sign(
    {
      iss: credentials.client_email,
      aud: "google",
      origins: [],
      typ: "savetowallet",
      iat: Math.floor(Date.now() / 1000),
      payload,
    },
    credentials.private_key,
    {
      algorithm: "RS256",
      expiresIn: "1h",
    }
  );
}

async function getWalletClient(credentials) {
  const { google } = require("googleapis");
  const auth = new google.auth.GoogleAuth({
    credentials,
    scopes: ["https://www.googleapis.com/auth/wallet_object.issuer"],
  });
  const authClient = await auth.getClient();
  return google.walletobjects({
    version: "v1",
    auth: authClient,
  });
}

function buildEventTicketClass({
  classId,
  issuerName,
  specialtyName,
  availableFrom,
  doctorName,
  clinicAddress,
}) {
  const normalizedStartAt = normalizeWalletDateTime(availableFrom);
  const classPayload = {
    id: classId,
    eventId: classId,
    issuerName,
    eventName: localize(specialtyName || "Consulta"),
    reviewStatus: "UNDER_REVIEW",
  };

  if (normalizedStartAt) {
    classPayload.dateTime = { start: normalizedStartAt };
  } else if (String(availableFrom || "").trim()) {
    console.warn("buildEventTicketClass:invalid-startAt-omitted", {
      classId,
      originalStartAt: String(availableFrom).trim(),
    });
  }
  if (doctorName || clinicAddress) {
    classPayload.venue = {
      name: localize(doctorName || clinicAddress || "Doctor por definir"),
      address: localize(clinicAddress || doctorName || "Direccion por definir"),
    };
  }

  return classPayload;
}

function buildEventTicketObject({
  objectId,
  classId,
  medicalPassCode,
  medicalPassId,
  specialtyName,
  slotName,
  patientLabel,
  createdAt,
  availableFrom,
  doctorName,
  clinicAddress,
}) {
  const schedule = parseWalletSchedule(availableFrom);
  const dateLabel = schedule?.dateLabel || "Por confirmar";
  const timeLabel = schedule?.timeLabel || "Por confirmar";
  return {
    id: objectId,
    classId,
    state: "ACTIVE",
    ticketNumber: String(medicalPassId || "").trim(),
    ticketHolderName: `${dateLabel} - ${timeLabel}`,
    ticketType: localize(String(specialtyName || slotName || "Consulta").trim()),
    barcode: {
      type: "QR_CODE",
      value: String(medicalPassCode || "").trim(),
      alternateText: String(medicalPassCode || "").trim(),
    },
    hexBackgroundColor: "#0F172A",
    reservationInfo: {
      confirmationCode: String(medicalPassId || "").trim(),
    },
    textModulesData: [
      {
        header: "Paciente",
        body: String(patientLabel || "Paciente").trim(),
      },
      {
        header: "Doctor",
        body: String(doctorName || "Por definir").trim(),
      },
      {
        header: "Consultorio",
        body: String(clinicAddress || "Por definir").trim(),
      },
      {
        header: "Emitido",
        body: String(createdAt || "").trim(),
      },
    ],
  };
}

async function ensureEventTicketClass({
  walletClient,
  classPayload,
}) {
  try {
    await walletClient.eventticketclass.get({
      resourceId: classPayload.id,
    });
  } catch (error) {
    if (error?.code !== 404) {
      throw error;
    }
    await walletClient.eventticketclass.insert({
      requestBody: classPayload,
    });
  }
}

async function ensureEventTicketObject({
  walletClient,
  objectPayload,
}) {
  try {
    await walletClient.eventticketobject.get({
      resourceId: objectPayload.id,
    });
  } catch (error) {
    if (error?.code !== 404) {
      throw error;
    }
    await walletClient.eventticketobject.insert({
      requestBody: objectPayload,
    });
  }
}

const createAppointmentHandler = onCall(async (request) => {
  const authUid = requireAuth(request);
  const role = await getUserRole(authUid);
  const payload = request.data || {};

  const userId = String(payload.userId || authUid).trim();
  const patientLabel = String(payload.patientLabel || payload.customerLabel || "").trim();
  const specialtyId = String(payload.specialtyId || payload.eventId || "").trim();
  const specialtyName = String(payload.specialtyName || payload.eventTitle || "").trim();
  const slotId = String(payload.slotId || payload.ticketTypeId || "").trim();
  const quantity = Number(payload.quantity || 0);

  if (authUid !== userId && role !== "admin" && role !== "administrador") {
    throw new HttpsError("permission-denied", "No puedes registrar citas para otro usuario");
  }
  if (!specialtyId || !slotId || !specialtyName || !patientLabel || !Number.isInteger(quantity) || quantity <= 0) {
    throw new HttpsError("invalid-argument", "Datos incompletos para crear la cita");
  }

  const specialtyRef = db.collection("specialties").doc(specialtyId);
  const slotRef = specialtyRef.collection("slots").doc(slotId);
  const appointmentsRef = db.collection("appointments");
  const medicalPassesRef = db.collection("medicalPasses");
  const createdAt = new Date().toISOString();
  const walletConfig = (() => {
    try {
      return getWalletConfig();
    } catch (_) {
      return null;
    }
  })();

  const result = await db.runTransaction(async (tx) => {
    const specialtySnapshot = await tx.get(specialtyRef);
    const slotSnapshot = await tx.get(slotRef);

    if (!specialtySnapshot.exists) {
      throw new HttpsError("not-found", "Especialidad no encontrada");
    }
    if (!slotSnapshot.exists) {
      throw new HttpsError("not-found", "Horario no encontrado");
    }

    const slotName = String(slotSnapshot.get("name") || "").trim();
    const price = Number(slotSnapshot.get("price") || 0);
    const currency = String(slotSnapshot.get("currency") || "PEN").trim().toUpperCase();
    const capacity = Number(slotSnapshot.get("capacity") || 0);
    const reserved = Number(slotSnapshot.get("reserved") || 0);
    const existingWalletClassId = String(specialtySnapshot.get("walletClassId") || "").trim();
    const walletClassId = existingWalletClassId || (
      walletConfig ? buildWalletClassId(walletConfig.issuerId, specialtyRef.id) : ""
    );

    if (!slotName) {
      throw new HttpsError("failed-precondition", "Horario invalido");
    }
    if (reserved + quantity > capacity) {
      throw new HttpsError("failed-precondition", "No hay cupos disponibles");
    }

    const appointmentRef = appointmentsRef.doc();
    tx.set(appointmentRef, {
      userId,
      patientLabel,
      specialtyId,
      specialtyName,
      slotId,
      slotName,
      status: "CONFIRMED",
      total: price * quantity,
      currency,
      createdAt,
      quantity,
    });

    const medicalPassIds = [];
    for (let index = 0; index < quantity; index += 1) {
      const medicalPassRef = medicalPassesRef.doc();
      const walletObjectId = walletConfig ? buildWalletObjectId(walletConfig.issuerId, medicalPassRef.id) : "";
      medicalPassIds.push(medicalPassRef.id);
      tx.set(medicalPassRef, {
        slotId,
        specialtyId,
        userId,
        code: randomUUID(),
        status: "ISSUED",
        checkedInAt: "",
        walletObjectId,
        walletClassId,
        appointmentId: appointmentRef.id,
        slotName,
        specialtyName,
        createdAt,
      });
    }

    if (!existingWalletClassId && walletClassId) {
      tx.update(specialtyRef, { walletClassId });
    }
    tx.update(slotRef, { reserved: reserved + quantity });

    return {
      appointmentId: appointmentRef.id,
      medicalPassIds,
    };
  });

  return {
    ok: true,
    ...result,
  };
});

const validateCheckInHandler = onCall(async (request) => {
  const uid = requireAuth(request);
  const role = await getUserRole(uid);
  if (role !== "staff" && role !== "admin" && role !== "administrador" && role !== "doctor") {
    throw new HttpsError("permission-denied", "Solo staff, doctor o admin puede validar citas");
  }

  const code = String(request.data?.code || "").trim();
  if (!code) {
    throw new HttpsError("invalid-argument", "Ingresa un codigo");
  }

  const result = await db.runTransaction(async (tx) => {
    const query = db.collection("medicalPasses").where("code", "==", code).limit(1);
    const querySnapshot = await tx.get(query);
    const medicalPassDocument = querySnapshot.docs[0];

    if (!medicalPassDocument) {
      return { valid: false, message: "Pase medico no encontrado" };
    }

    const status = String(medicalPassDocument.get("status") || "ISSUED").toUpperCase();
    if (status === "CHECKED_IN" || status === "USED") {
      return { valid: false, message: "La cita ya fue validada" };
    }
    if (status === "CANCELLED" || status === "REFUNDED") {
      return { valid: false, message: "La cita fue cancelada" };
    }

    const checkedInAt = new Date().toISOString();
    tx.update(medicalPassDocument.ref, {
      status: "CHECKED_IN",
      checkedInAt,
    });

    return {
      valid: true,
      specialtyName: String(medicalPassDocument.get("specialtyName") || "Consulta"),
      slotName: String(medicalPassDocument.get("slotName") || "Horario"),
      checkedInAt,
    };
  });

  return result;
});

const getMedicalPassSaveUrlHandler = onCall(async (request) => {
  const uid = requireAuth(request);
  const medicalPassId = String(request.data?.medicalPassId || request.data?.ticketId || "").trim();
  console.log("getMedicalPassSaveUrl:start", {
    uid,
    medicalPassId,
  });
  if (!medicalPassId) {
    throw new HttpsError("invalid-argument", "medicalPassId es obligatorio");
  }

  const medicalPassSnapshot = await db.collection("medicalPasses").doc(medicalPassId).get();
  if (!medicalPassSnapshot.exists) {
    console.warn("getMedicalPassSaveUrl:medical-pass-not-found", {
      uid,
      medicalPassId,
    });
    throw new HttpsError("not-found", "Pase medico no encontrado");
  }

  const medicalPassUserId = String(medicalPassSnapshot.get("userId") || "");
  const role = await getUserRole(uid);
  console.log("getMedicalPassSaveUrl:medical-pass-loaded", {
    uid,
    medicalPassId,
    medicalPassUserId,
    role,
    specialtyId: String(medicalPassSnapshot.get("specialtyId") || "").trim(),
    appointmentId: String(medicalPassSnapshot.get("appointmentId") || "").trim(),
    walletObjectId: String(medicalPassSnapshot.get("walletObjectId") || "").trim(),
    walletClassId: String(medicalPassSnapshot.get("walletClassId") || "").trim(),
  });
  if (medicalPassUserId !== uid && role !== "admin" && role !== "administrador") {
    throw new HttpsError("permission-denied", "No puedes acceder a este pase medico");
  }

  const { issuerId, credentials } = getWalletConfig();
  const specialtyId = String(medicalPassSnapshot.get("specialtyId") || "").trim();
  const specialtyName = String(medicalPassSnapshot.get("specialtyName") || "Consulta").trim();
  const slotName = String(medicalPassSnapshot.get("slotName") || "Horario").trim();
  const medicalPassCode = String(medicalPassSnapshot.get("code") || "").trim();
  const createdAt = String(medicalPassSnapshot.get("createdAt") || "").trim();
  const appointmentId = String(medicalPassSnapshot.get("appointmentId") || "").trim();

  if (!specialtyId || !medicalPassCode) {
    console.warn("getMedicalPassSaveUrl:missing-medical-pass-data", {
      medicalPassId,
      specialtyId,
      hasMedicalPassCode: Boolean(medicalPassCode),
    });
    throw new HttpsError("failed-precondition", "El pase medico no tiene datos suficientes para Google Wallet");
  }

  const specialtySnapshot = await db.collection("specialties").doc(specialtyId).get();
  if (!specialtySnapshot.exists) {
    console.warn("getMedicalPassSaveUrl:specialty-not-found", {
      medicalPassId,
      specialtyId,
    });
    throw new HttpsError("not-found", "Especialidad no encontrada para Google Wallet");
  }

  let patientLabel = "";
  if (appointmentId) {
    const appointmentSnapshot = await db.collection("appointments").doc(appointmentId).get();
    patientLabel = String(appointmentSnapshot.get("patientLabel") || "").trim();
  }
  if (!patientLabel) {
    const userSnapshot = await db.collection("users").doc(medicalPassUserId).get();
    patientLabel = String(userSnapshot.get("email") || "").trim();
  }
  if (!patientLabel) {
    patientLabel = "Paciente";
  }

  const walletClassId = String(medicalPassSnapshot.get("walletClassId") || specialtySnapshot.get("walletClassId") || "")
    .trim() || buildWalletClassId(issuerId, specialtyId);
  const walletObjectId = String(medicalPassSnapshot.get("walletObjectId") || "").trim()
    || buildWalletObjectId(issuerId, medicalPassSnapshot.id);
  console.log("getMedicalPassSaveUrl:wallet-identifiers", {
    medicalPassId,
    specialtyId,
    issuerId,
    walletClassId,
    walletObjectId,
  });

  const walletClient = await getWalletClient(credentials);
  const availableFrom = String(specialtySnapshot.get("availableFrom") || "").trim();
  const doctorName = String(specialtySnapshot.get("doctorName") || "").trim();
  const clinicAddress = String(specialtySnapshot.get("clinicAddress") || "").trim();
  const classPayload = buildEventTicketClass({
    classId: walletClassId,
    issuerName: "SkyHealth",
    specialtyName,
    availableFrom,
    doctorName,
    clinicAddress,
  });
  const objectPayload = buildEventTicketObject({
    objectId: walletObjectId,
    classId: walletClassId,
    medicalPassCode,
    medicalPassId,
    specialtyName,
    slotName,
    patientLabel,
    createdAt,
    availableFrom,
    doctorName,
    clinicAddress,
  });
  console.log("getMedicalPassSaveUrl:wallet-payload-ready", {
    medicalPassId,
    classId: classPayload.id,
    objectId: objectPayload.id,
    specialtyName,
    slotName,
    patientLabel,
  });

  try {
    console.log("getMedicalPassSaveUrl:ensure-class", {
      medicalPassId,
      classId: classPayload.id,
    });
    await ensureEventTicketClass({
      walletClient,
      classPayload,
    });
    console.log("getMedicalPassSaveUrl:ensure-object", {
      medicalPassId,
      objectId: objectPayload.id,
    });
    await ensureEventTicketObject({
      walletClient,
      objectPayload,
    });
  } catch (error) {
    console.error("Google Wallet insert failed", {
      code: error?.code,
      message: error?.message,
      errors: error?.errors,
      response: error?.response?.data,
    });
    throw new HttpsError(
      "internal",
      "No se pudo crear el pase en Google Wallet"
    );
  }

  await Promise.all([
    db.collection("specialties").doc(specialtyId).set({ walletClassId }, { merge: true }),
    db.collection("medicalPasses").doc(medicalPassId).set({ walletObjectId, walletClassId }, { merge: true }),
  ]);

  const token = buildWalletJwt({
    credentials,
    payload: {
      eventTicketObjects: [
        {
          id: walletObjectId,
          classId: walletClassId,
        },
      ],
    },
  });
  console.log("getMedicalPassSaveUrl:success", {
    medicalPassId,
    walletClassId,
    walletObjectId,
  });

  return {
    saveUrl: `https://pay.google.com/gp/v/save/${token}`,
  };
});

exports.createAppointment = createAppointmentHandler;
exports.validateCheckIn = validateCheckInHandler;
exports.getMedicalPassSaveUrl = getMedicalPassSaveUrlHandler;

exports.createOrderAndTickets = createAppointmentHandler;
exports.scanTicket = validateCheckInHandler;
exports.getWalletSaveUrl = getMedicalPassSaveUrlHandler;


