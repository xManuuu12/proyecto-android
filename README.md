# EcoQuiz — App Android + Backend API

Juego educativo de trivia sobre **reciclaje y hábitos sostenibles** con ranking global, autenticación con Google y soporte offline con Room.

## Arquitectura del proyecto

### App Android (`app/src/main/java/com/equipo/ecoquiz/`)
Screaming Architecture organizada por features:
- `core/` — `network/ApiClient.kt`, `database/AppDatabase.kt`, `di/AppContainer.kt`, `theme/Theme.kt`
- `features/auth/` — Login con Google (Credential Manager) + modo invitado
- `features/game/` — Trivia de 10 preguntas, feedback inmediato, caché offline con Room y preguntas de respaldo
- `features/ranking/` — Top 10 global desde la API REST

### Backend (`ecoquiz-api/`)
- Node.js + Express + Mongoose (MongoDB Atlas)
- Documentación OpenAPI / Swagger en `/api-docs`
- Validación de Google ID Token en `POST /api/auth/google`
- Publicación opcional de eventos `game.finished` en CloudAMQP (RabbitMQ)
- Script `npm run seed` con 30 preguntas listas

## Configuración rápida

### 1. Backend
```bash
cd ecoquiz-api
npm install
cp .env.example .env
# Edita .env con tu MONGO_URI y GOOGLE_WEB_CLIENT_ID
npm run seed
npm start
```
Abre Swagger en `http://localhost:3000/api-docs`.

### 2. App Android
1. Abre la carpeta raíz (`proyecto-android`) en **Android Studio**.
2. En `app/build.gradle.kts`, reemplaza:
   - `API_BASE_URL` con la URL de tu servicio en Render (ej. `https://tu-app.onrender.com/api/`)
   - `GOOGLE_WEB_CLIENT_ID` con tu Web Client ID de Google Cloud Console.
3. Ejecuta la app en un emulador o dispositivo físico.

## Extras incluidos
- **Room** (caché offline de preguntas)
- **Traducciones**: `res/values/strings.xml` (español) y `res/values-en/strings.xml` (inglés)
- **CI/CD**: `.github/workflows/android.yml`
- **Vibecoding**: `AI_LOG.md`
- **Colas (opcional)**: soporte para `RABBITMQ_URL` (CloudAMQP) en `ecoquiz-api/server.js`
