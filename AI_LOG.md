# AI_LOG.md — Registro de Vibecoding (EcoQuiz)

Este archivo documenta las sesiones reales de trabajo, prompts clave, decisiones arquitectónicas y validaciones ejecutadas con asistencia de IA durante el desarrollo de **EcoQuiz** para el criterio extra de *Vibecoding*. *(Ninguna credencial, token o URI privada se expone en este registro).*

---

## Sesión 1 — Arquitectura base y scaffolding inicial
- **Herramienta:** Antigravity (AI Coding Assistant)
- **Objetivo:** Generar la estructura completa del proyecto Android con **Screaming Architecture** (`core/`, `features/auth`, `features/game`, `features/ranking`), caché offline con Room, Google Sign-In (Credential Manager), traducciones ES/EN, CI/CD con GitHub Actions y backend Node.js + Express + MongoDB + Swagger.
- **Prompt utilizado:**
  > Plan "EcoQuiz", un juego de trivia educativa sobre reciclaje y hábitos sostenibles con ranking, Kotlin + Compose + Screaming Architecture, Retrofit, Room offline, Google Sign-In, traducciones es/en, CI/CD y backend Node.js + MongoDB Atlas + Swagger en Render.
- **Resultados verificados:**
  - Estructura modular por features en `app/src/main/java/com/equipo/ecoquiz/`.
  - Soporte offline automático en `GameRepository` con Room (`AppDatabase`, `QuestionDao`) y preguntas de respaldo.
  - Internacionalización base en `res/values/strings.xml` (ES) y `res/values-en/strings.xml` (EN).
  - Workflow de CI en `.github/workflows/android.yml` y validación de título en `.github/workflows/pr-title.yml`.

---

## Sesión 2 — Infraestructura cloud (MongoDB Atlas + Render + Swagger) y Google Sign-In (Issue #6 / PR #20)
- **Herramienta:** Antigravity
- **Objetivo:** Conectar la API en producción (`https://ecoquiz-api.onrender.com`), configurar `API_BASE_URL` y Swagger en `/api-docs`, e implementar autenticación real con **Google Sign-In (Credential Manager + OAuth 2.0 / OpenID Connect)** validada en el backend.
- **Decisiones clave:**
  - Validación de Google ID Token en `POST /api/auth/google` con `google-auth-library` y redacción automática de tokens JWT en logs de error.
  - Respaldo resiliente ante cold-start (`IOException` / `503`) en Render sin ocultar rechazos reales `401`.
  - Pruebas unitarias en `AuthViewModelTest.kt` (12 tests) y `ecoquiz-api/test/auth.test.js` (6 tests).

---

## Sesión 3 — Categorías, explicaciones educativas y rediseño visual Elya (Issues #16 y #17 / PRs #21 y #22)
- **Herramienta:** Antigravity + skill `ui-ux-pro-max`
- **Objetivo:** Incorporar categorías (`reciclaje`, `energia`, `habitos`), campo educativo `explanation`, pantalla de inicio con selector de categorías, navegación inferior (Inicio / Ranking / Perfil) y sistema de diseño coherente estilo *Elya* (paleta aqua-teal, tarjetas elevadas y soporte modo claro/oscuro).
- **Resultados verificados:**
  - Migración de `Question` en MongoDB, backend (`GET /api/questions?category=...`) y Room (`AppDatabase` v2).
  - Rediseño integral de las 6 pantallas de la app y sistema de rangos ecológicos (`EcoRank`: *Semilla*, *Brote*, *Guardián Verde*, *Eco Héroe*).

---

## Sesión 4 — Colas asíncronas con CloudAMQP / RabbitMQ (Issue #5 / PR #24)
- **Herramienta:** Antigravity
- **Objetivo:** Implementar el punto extra de **Colas de Mensajes** conectando una instancia gratuita (*Little Lemur*) de **CloudAMQP** en Render y añadiendo un consumidor resiliente sobre la cola durable `game.finished`.
- **Decisiones clave:**
  - Encapsulación en `createRabbitMQManager()` con `ack()` para mensajes válidos, `nack(msg, false, false)` dentro de `try/catch` para JSON mal formado, manejo de eventos `error`/`close` y redacción de credenciales `amqps://` en logs.
  - `POST /api/scores` 100% no bloqueante y métricas en vivo en `GET /health` (`status`, `publishedCount`, `processedCount`, `failedCount`).
  - 11 pruebas unitarias nuevas en `ecoquiz-api/test/rabbitmq.test.js`.

---

## Sesión 5 — Ranking Top 10 real y tests de GameViewModel / Room (Issues #7 y #8 / PRs #26 y #27)
- **Herramienta:** Antigravity
- **Objetivo:** Blindar el flujo de Ranking y validar toda la lógica del juego y modo offline con Room mediante pruebas automatizadas.
- **Decisiones clave:**
  - Eliminación del texto de error hardcodeado en español en `RankingViewModel` usando `@StringRes errorResId` (ES/EN), ordenamiento garantizado Top 10 y `LaunchedEffect(Unit) { viewModel.refresh(force = false) }` para corregir datos desactualizados por `restoreState = true`.
  - Creación de `RankingViewModelTest.kt` y `GameViewModelTest.kt` con `StandardTestDispatcher` y fakes en memoria.

---

## Sesión 6 — Modo Ranking Global infinito (3 vidas), animaciones de nivel, comodines y pulido de pruebas en dispositivo real (Issue #28 / PR #29)
- **Herramienta:** Antigravity
- **Prompt / hallazgos en celular físico:**
  > El ranking guarda varias veces a la misma cuenta; hagamos un modo global infinito con 3 vidas de todos los temas, arreglemos el doble borde de Cerrar sesión, agreguemos animación e incentivos al subir de nivel, comodines desbloqueables, resaltado en el Ranking y racha diaria.
- **Resultados verificados:**
  - Fix visual en `ProfileScreen.kt` (eliminado `ElyaCard` anidado en *Cerrar sesión*).
  - Separación entre **Modo Clásico** (10 preguntas por categoría para XP) y **Desafío Ranking Global** (`GameMode.RANKED_ENDLESS`: preguntas infinitas de todos los temas, 3 vidas ❤️❤️❤️, rebaraje sin repetición inmediata y High Score único por cuenta con `$max` en MongoDB).
  - Overlay animado de **¡Subiste de rango!** (*spring*, partículas en `Canvas`, háptica), avatares ecológicos desbloqueables, comodines `50/50` (*Brote*) y `Saltar` (*Guardián Verde*), banner *"Tu posición"* + etiqueta *"Tú"* en Ranking y **Racha diaria 🔥** en `DailyStreakTracker.kt`.

---

## Sesión 7 — Feedback de sonido con `SoundPool` y persistencia local + nube del progreso (Issue #23 / PR #30)
- **Herramienta:** Antigravity
- **Hallazgo real en dispositivo:** Al cerrar la app y volver a iniciar sesión se reiniciaba la XP/rango (vivían en RAM) y el Ranking mostraba el rango del récord individual en vez del rango acumulado real.
- **Resultados verificados:**
  - 3 clips `.wav` sintetizados libres de derechos (< 22 KB: `sfx_correct`, `sfx_wrong`, `sfx_level_up`) reproducidos con `SoundPool` (`AndroidSoundEffectPlayer`), botón de silenciar persistido y liberación en `DisposableEffect`.
  - Persistencia por cuenta en `PlayerProgressStore` (`SharedPreferences`) + sincronización en MongoDB Atlas (`PATCH /api/scores/xp`, `GET /api/scores/profile/:userId`) con `hasRankedScore` para no contaminar el Top 10, e insignia real en `RankingScreen` vía `Score.effectiveXp`.

---

## Sesión 8 — Importador de preguntas, banco equilibrado de 90 preguntas y rotación anti-repetición (Issue #25 / PR #31)
- **Herramienta:** Antigravity + verificador independiente de seguridad
- **Hallazgo de calidad:** Las 30 preguntas originales tenían sesgo de longitud (la respuesta correcta era notablemente más larga que los distractores).
- **Resultados verificados:**
  - Endpoint `POST /api/questions/import` (acepta JSON y texto delimitado `rawText`, validación estricta, deduplicación normalizada, protección fail-closed con `ADMIN_IMPORT_TOKEN` + `crypto.timingSafeEqual`).
  - Banco ampliado a **90 preguntas de ecología** (`ecoquiz-api/data/questions.json`: 30 `reciclaje`, 30 `energia`, 30 `habitos`) ya pobladas en MongoDB Atlas, con test automático anti-sesgo de longitud y distribución equilibrada de `correctIndex` (23/23/22/22) en `seed.test.js`.
  - Rotación sin repetición en Android (`SeenQuestionsStore` + `QuestionRotationSelector`) con reinicio automático al completar el ciclo.

---

## Sesión 9 — Historial en Room v3, impacto CO₂, compartir, temporizador de 15s y auditoría final ES/EN (Issues #19, #18 y #9 / PRs #32, #33 y #34)
- **Herramienta:** Antigravity
- **Resultados verificados:**
  - Room v3 (`game_history` en `AppDatabase`, `GameHistoryDao`, `ProfileRepository`) mostrando en `ProfileScreen` mejor puntaje, mejor racha, CO₂ ahorrado y últimas partidas incluso sin internet.
  - `ResultScreen` con insignia dinámica por precisión, racha máxima, impacto simbólico CO₂ (`aciertos × 1.5 kg`) y botón nativo **Compartir resultado** (`Intent.ACTION_SEND` envuelto en `runCatching`).
  - Temporizador de **15 segundos** por pregunta con alerta visual en los últimos 5s, fórmula de puntaje con bonus de velocidad + racha, vibración háptica y tarjeta educativa **"¿Sabías que...?"** con botón **Continuar**.
  - Auditoría completa de idiomas (**107/107** claves ES/EN sincronizadas, `0` placeholders desajustados, `0` textos hardcodeados) blindada en CI con `StringsI18nParityTest.kt`.
  - **Cobertura total verificada:** **38/38** tests en backend (`npm test`) y **61/61** tests unitarios en Android (`assembleDebug testDebugUnitTest`).

---

## Guía oficial de ensayo y presentación (5 min diapositivas + 15 min demo en vivo)

### Checklist previo a la presentación (antes de iniciar)
- [ ] **Código de vestimenta formal:** Confirmar que los 3 integrantes (`@xManuuu12`, `@LuisTovar13` y `@DSVALDETANO`) porten vestimenta formal conforme a la rúbrica oficial.
- [ ] **Despertar Render (`/health`):** Abrir `https://ecoquiz-api.onrender.com/health` entre 2 y 5 minutos antes para evitar cold-start y confirmar `"database": "connected"` y `"rabbitmq": { "status": "connected" }`.
- [ ] **Abrir Swagger (`/api-docs`) y CloudAMQP:** Tener listas en el navegador las pestañas de `https://ecoquiz-api.onrender.com/api-docs` y el panel de **CloudAMQP → Queues → `game.finished`** (sin mostrar variables de entorno, tokens ni URIs privadas en pantalla).
- [ ] **Dispositivo físico y respaldo:** Confirmar el APK instalado en celular físico, audio/volumen probados, conexión estable para el flujo online y disponibilidad de **Modo Avión** para la prueba offline.

### Bloque 1 – Diapositivas (máx. 5 minutos)

1. **Problemática, propósito de EcoQuiz y modos de juego (~1.5 min) — `@LuisTovar13`**
   - Contexto ambiental y objetivo educativo sobre reciclaje, energía y hábitos sostenibles.
   - Diferenciación entre **Modo Clásico** (10 preguntas por categoría para ganar XP) y **Desafío Ranking Global** (infinito, 3 vidas, récord único por cuenta).
2. **Arquitectura Android y experiencia de usuario (~2 min) — `@xManuuu12`**
   - **Screaming Architecture** (`core/`, `features/auth`, `features/home`, `features/game`, `features/profile`, `features/ranking`), Jetpack Compose con sistema visual *Elya*, Google Sign-In y persistencia local con **Room v3**.
3. **Infraestructura cloud, extras de rúbrica y calidad (~1.5 min) — `@DSVALDETANO`**
   - Backend Node.js + Express en Render, **MongoDB Atlas** (90 preguntas balanceadas), colas asíncronas con **CloudAMQP / RabbitMQ**, **CI/CD** (38 tests backend + 61 tests Android), traducciones ES/EN y flujo de **Vibecoding** (`AGENTS.md` + `AI_LOG.md`).

### Bloque 2 – Demo en Vivo (máx. 15 minutos)

1. **Backend en vivo, Swagger y pruebas automatizadas (3 min) — `@DSVALDETANO`**
   - Mostrar `/health` activo (`database` y `rabbitmq` conectados) y recorrer **Swagger (`/api-docs`)**: `/api/questions`, `/api/questions/import`, `/api/scores`, `/api/auth/google` y `/health`.
   - Explicar la cobertura de pruebas en backend (`ecoquiz-api/test/`) y la alineación con los 115 puntos de la rúbrica oficial.
2. **Flujo principal de la app en dispositivo físico (5 min) — `@xManuuu12`**
   - Iniciar sesión con **Google Sign-In** (Credential Manager) y mostrar **Inicio** (`EcoRank`, racha diaria, tarjeta **Desafío Ranking Global** y categorías).
   - Jugar en **Desafío Ranking Global (3 vidas)**: mostrar temporizador de 15s, sonidos + botón de silencio, comodines (`50/50` / `Saltar`), tarjeta educativa **"¿Sabías que...?"**, pantalla de resultado con insignia + CO₂ + **Compartir** y animación de subida de nivel.
   - Abrir **Ranking** (Top 10, 1 fila por cuenta, posición resaltada *"Tú"* e insignia real) y **Perfil** (avatares desbloqueables, estadísticas e historial).
3. **Colas de mensajes en vivo, Modo Offline (Room) e idiomas ES/EN (4 min) — `@LuisTovar13`**
   - **CloudAMQP / RabbitMQ en tiempo real:** evidenciar la publicación y consumo del evento `game.finished` en los logs de Render y en la gráfica de **CloudAMQP**.
   - **Modo Offline (Room v3):** activar **Modo Avión**, jugar una partida completa con el banner offline visible, comprobar que el historial en **Perfil** sigue disponible y que **Ranking** muestra un mensaje limpio de red.
   - **Idiomas ES/EN:** cambiar el idioma del dispositivo a Inglés y recorrer Inicio, Juego, Resultado, Ranking y Perfil confirmando paridad completa (107/107 claves).
4. **CI/CD, Vibecoding, cierre y preguntas del jurado (3 min) — `@xManuuu12`, `@LuisTovar13` y `@DSVALDETANO`**
   - Mostrar GitHub Actions en verde (`Android CI` y `PR Title Check`) y este `AI_LOG.md`.
   - Responder preguntas del jurado con participación activa de los 3 integrantes.
