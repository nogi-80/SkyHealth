# Firebase Cloud Functions

Este proyecto no usa un servidor aparte. El backend serverless vive en Firebase Cloud Functions.

## Functions incluidas
- `createAppointment`
- `validateCheckIn`
- `getMedicalPassSaveUrl`

Compatibilidad temporal:
- `createOrderAndTickets`
- `scanTicket`
- `getWalletSaveUrl`

## Requisitos
- Firebase CLI instalado
- Node.js 20
- Haber iniciado sesion con `firebase login`
- `GOOGLE_WALLET_ISSUER_ID`
- credencial JSON de una service account con acceso a Google Wallet

## Instalacion
```bash
cd functions
npm install
```

## Configuracion de Google Wallet

### Opcion local para pruebas
1. Guarda el JSON de la service account como:
   - `functions/service-account-wallet.json`
2. Define esta variable de entorno antes de desplegar o probar:
   - `GOOGLE_WALLET_ISSUER_ID=3388000000023098484`

### Opcion recomendada para despliegue
- `GOOGLE_WALLET_ISSUER_ID`: tu issuer id de Google Wallet
- `GOOGLE_WALLET_SERVICE_ACCOUNT_JSON_B64`: contenido del JSON codificado en Base64

La function `getMedicalPassSaveUrl` ya genera un enlace firmado de Google Wallet si estas dos configuraciones existen.

## Despliegue
```bash
firebase deploy --only functions
```

## Flujo actual
- La app Android intenta llamar primero a Cloud Functions.
- Si la function no existe o falla, algunos flujos hacen fallback local a Firestore.
- Cuando estas functions ya esten desplegadas, la logica critica deja de depender del cliente.

## Dominio actual
- `createAppointment`: reserva una cita y emite `medicalPasses`
- `validateCheckIn`: valida el QR/codigo de la cita y marca `CHECKED_IN`
- `getMedicalPassSaveUrl`: genera el enlace para guardar el pase medico en Google Wallet

## Limites actuales
- Google Wallet depende de que la credencial y el issuer id esten configurados correctamente.
- Si no configuras las credenciales, la app seguira funcionando pero sin `saveUrl` real.
- Falta reemplazar validacion manual por QR con CameraX + ML Kit en Android.
