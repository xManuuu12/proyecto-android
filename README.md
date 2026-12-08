# EcoQuiz — App Android + Backend API

Juego educativo de trivia sobre **reciclaje, energía y hábitos sostenibles** con **Modo Clásico por categorías**, **Desafío Ranking Global infinito (3 vidas)**, autenticación con Google, caché e historial offline con Room, efectos de sonido y arquitectura orientada a eventos con CloudAMQP (RabbitMQ).

## Arquitectura del proyecto

### App Android (`app/src/main/java/com/equipo/ecoquiz/`)
Organizada con **Screaming Architecture** por feature:
- `core/` — `network/ApiClient.kt`, `database/AppDatabase.kt` (Room v3), `di/AppContainer.kt`, `audio/SoundEffectPlayer.kt` (`SoundPool`), `theme/` (sistema visual *Elya* claro/oscuro)
- `features/auth/` — Login con **Google Sign-In** (Credential Manager + OAuth 2.0) y modo invitado
- `features/home/` — Pantalla principal con progreso circular de `EcoRank`, racha diaria (`DailyStreakTracker`), persistencia de progreso por cuenta (`PlayerProgressStore`), selector de categorías y avatares desbloqueables en `ProfileScreen`
- `features/game/` — **Modo Clásico** (10 preguntas por categoría) y **Desafío Ranking Global** (infinito, 3 vidas, comodines desbloqueables `50/50` y `Saltar`), temporizador de 15s con bonus de velocidad/racha, vibración háptica, tarjeta educativa **"¿Sabías que...?"**, rotación sin repetición (`SeenQuestionsStore`) y caché offline con Room
- `features/profile/` — Historial de partidas persistido en Room (`GameHistoryEntry`, `GameHistoryDao`, `ProfileRepository`), insignias dinámicas por precisión, impacto simbólico de CO₂ y botón nativo **Compartir**
- `features/ranking/` — Top 10 global (1 récord por cuenta), resaltado de posición personal (*"Tú"*), insignia de rango real y manejo localizado de errores de red

### Backend (`ecoquiz-api/`)
- Node.js + Express + Mongoose (**MongoDB Atlas**) desplegado en **Render**
- Documentación **OpenAPI / Swagger** en `/api-docs` y monitoreo en `/health`
- Banco de **90 preguntas ecológicas balanceadas** (`ecoquiz-api/data/questions.json`: 30 `reciclaje`, 30 `energia`, 30 `habitos`) sin sesgo de longitud + script `npm run seed`
- Importador de lotes `POST /api/questions/import` (JSON o `rawText` delimitado por `|`, deduplicado y protegido con `ADMIN_IMPORT_TOKEN`)
- Validación de Google ID Token en `POST /api/auth/google`
- Ranking global por cuenta (`$max` High Score en `POST /api/scores`, sincronización de progreso en `PATCH /api/scores/xp` y `GET /api/scores/profile/:userId`)
- **CloudAMQP (RabbitMQ):** publicación persistente y consumidor resiliente de la cola durable `game.finished`

## Configuración rápida

### 1. Backend
```bash
cd ecoquiz-api
npm install
cp .env.example .env
# Configura MONGO_URI, GOOGLE_WEB_CLIENT_ID y opcionalmente RABBITMQ_URL / ADMIN_IMPORT_TOKEN
npm run seed
npm test
npm start
```
Abre Swagger en `http://localhost:3000/api-docs` y el estado en `http://localhost:3000/health`.

### 2. App Android
1. Abre la carpeta raíz (`proyecto-android`) en **Android Studio** (JDK 17+).
2. En `app/build.gradle.kts`, verifica `API_BASE_URL` y `GOOGLE_WEB_CLIENT_ID`.
3. Ejecuta las pruebas unitarias (`gradle assembleDebug testDebugUnitTest`) o instala en emulador/dispositivo físico.

## Extras de rúbrica incluidos
- **Room (offline):** caché de preguntas + historial local de partidas (`game_history`, `AppDatabase` v3)
- **Traducciones (ES/EN):** `res/values/strings.xml` y `res/values-en/strings.xml` (107 claves verificadas automáticamente por `StringsI18nParityTest`)
- **CI/CD:** `.github/workflows/android.yml` (`assembleDebug testDebugUnitTest`) y `.github/workflows/pr-title.yml`
- **Colas (CloudAMQP / RabbitMQ):** productor no bloqueante + consumidor `game.finished` con `ack`/`nack` y métricas en `/health`
- **Vibecoding:** registro completo de sesiones y guía de demo en [`AI_LOG.md`](AI_LOG.md)
- **Cobertura automatizada:** **38 tests** en backend (`npm test`) y **61 tests** unitarios en Android (`testDebugUnitTest`)

## Rúbrica Oficial del Proyecto Integrador (115 pts)

| Rubro / Extra | Puntaje | Evidencia en el repositorio |
| :--- | :---: | :--- |
| Requisitos base del proyecto | 100 pts | App Android en `app/` y backend API en `ecoquiz-api/` |
| Base de Datos NoSQL | +3 pts | Persistencia y configuración de datos en `ecoquiz-api/` |
| Colas de Mensajes | +3 pts | Integración con CloudAMQP / RabbitMQ y pruebas en `ecoquiz-api/test/rabbitmq.test.js` |
| Vibecoding IA | +3 pts | Flujo asistido con agentes y documentación en `AGENTS.md` y `AI_LOG.md` |
| Room Persistencia | +3 pts | Base de datos local con Room (`AppDatabase.kt`) y caché offline |
| CI/CD & Traducciones | +3 pts | Workflows en `.github/` y pruebas de internacionalización (`i18n`) |

## Equipo

- `@xManuuu12`
- `@LuisTovar13`
- `@DSVALDETANO`

## Compilar e instalar el APK (Debug)

1. Abre el proyecto en **Android Studio** y espera a que sincronice Gradle.
2. Ve al menú superior **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
3. Instala el `.apk` generado en tu dispositivo o emulador (no subas archivos `.apk` al repositorio).
