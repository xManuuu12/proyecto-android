# EcoQuiz — Contexto Maestro del Proyecto

> **Última actualización:** 2026-12-04  
> **Repositorio:** `https://github.com/xManuuu12/proyecto-android` (público, `main` protegida con Ruleset)  
> **Ruta local:** `C:\Users\Manue\proyecto-android`  
> **Seguridad:** Este documento **no contiene credenciales ni secretos**. Las credenciales reales viven únicamente en `ecoquiz-api/.env` (ignorado por `.gitignore`) y en las *Environment Variables* de Render.

---

## 1. Visión del producto y rúbrica

**EcoQuiz** es una aplicación Android educativa de trivia sobre **reciclaje y hábitos sostenibles**, orientada a evolucionar hacia una experiencia gamificada **estilo Duolingo** (categorías, dato educativo *"¿Sabías que...?"*, temporizador con racha, insignias ecológicas, perfil con historial offline y botón para compartir).

### Cobertura de criterios de la rúbrica

| Criterio | Solución técnica | Estado actual |
| :--- | :--- | :--- |
| **Kotlin + Compose + Screaming Architecture** | `core/` + `features/{auth, game, ranking}` | Base funcional probada en Samsung `SM-S938B` |
| **API Cloud + Swagger** | Node.js + Express + `swagger-jsdoc` en Render (`https://ecoquiz-api.onrender.com`) | Desplegada y verificada (PR #13 abierto para actualizar `API_BASE_URL` y redirect `/`) |
| **BD Cloud (NoSQL +3 extra)** | MongoDB Atlas (cluster gratuito `EcoQuizCluster`, BD `ecoquiz`) | Conectada y poblada con 30 preguntas (Issue #3 cerrado) |
| **3rd Party Auth** | Google Sign-In (`Credential Manager`) + validación backend `/api/auth/google` | Pendiente OAuth Console + SHA-1 (Issue #6) |
| **Git (15 pts)** | Issues, ramas `<iniciales>-<cambio>`, PRs con formato oficial, `main` protegida | Ruleset activo + workflows de CI + 4 PRs mergeados |
| **Extra Room (Offline)** | `AppDatabase`, `QuestionDao`, fallback en `GameRepository` | Implementado; faltan unit tests y prueba formal offline (Issue #8) |
| **Extra CI/CD + Idiomas** | `.github/workflows/android.yml` + `pr-title.yml` + `strings.xml` ES/EN | CI verde y dinámico por versión Gradle; falta auditoría ES/EN (Issue #9) |
| **Extra Colas** | CloudAMQP (RabbitMQ) evento `game.finished` | Publicación base lista; falta `RABBITMQ_URL` y consumidor (Issue #5) |
| **Extra Vibecoding** | `AI_LOG.md` | Sesión 1 documentada; faltan sesiones 2–4 y evidencias (Issue #9) |

---

## 2. Arquitectura actual del código

```text
proyecto-android/
├── .agents/plugins/github-maintainer/   # Plugin compartido del equipo en Antigravity
│   ├── plugin.json
│   ├── agents/github-reviewer.md
│   └── skills/{code-review, create-pr, review-pr, triage-issues}/SKILL.md
├── .github/
│   ├── ISSUE_TEMPLATE/{feature.md, bug.md, config.yml}
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── workflows/
│       ├── android.yml                  # Lee versión de Gradle desde gradle-wrapper.properties
│       └── pr-title.yml                 # Valida prefijo "EcoQuiz Development Push: "
├── AGENTS.md                            # Reglas del repositorio para todo el equipo
├── AI_LOG.md                            # Registro de Vibecoding
├── app/
│   ├── build.gradle.kts                 # AGP 8.7.3 (main), API_BASE_URL, GOOGLE_WEB_CLIENT_ID
│   └── src/main/java/com/equipo/ecoquiz/
│       ├── core/{database, di, network, theme}
│       ├── features/auth/               # LoginScreen (Google + Invitado), AuthRepository, AuthService
│       ├── features/game/               # GameScreen, ResultScreen, GameViewModel, GameRepository, Question, QuestionDao
│       └── features/ranking/            # RankingScreen, RankingViewModel, RankingRepository, RankingService, Score
└── ecoquiz-api/
    ├── models/{Question.js, Score.js}
    ├── test/seed.test.js                # npm test (node --test) valida 30 preguntas sin duplicados
    ├── seed.js                          # npm run seed (30 preguntas)
    ├── server.js                        # Express + Mongoose + Swagger + Google Auth + RabbitMQ opcional
    └── .env.example                     # Plantilla sin secretos
```

---

## 3. Infraestructura y URLs activas

- **Backend en producción (Render):** `https://ecoquiz-api.onrender.com`
  - Health + estado BD: `https://ecoquiz-api.onrender.com/health` → `{"status":"ok","service":"ecoquiz-api","database":"connected"}`
  - Swagger UI: `https://ecoquiz-api.onrender.com/api-docs`
  - Preguntas (30): `https://ecoquiz-api.onrender.com/api/questions`
  - Ranking Top 10: `https://ecoquiz-api.onrender.com/api/scores`
  - *Nota de demo:* Render Free entra en reposo tras 15 min; abrir `/health` 2 minutos antes del demo.
- **MongoDB Atlas:** Cluster `EcoQuizCluster` (M0 Free), BD `ecoquiz`, colecciones `questions` (30 docs) y `scores` (probada guardando `POST /api/scores`). Network Access tiene `0.0.0.0/0` activo para Render.
- **Dispositivo físico de pruebas:** Samsung `SM-S938B` conectado por depuración inalámbrica (`adb` + Android Studio).

---

## 4. Equipo, convenciones y herramientas locales

### Equipo
- **`@xManuuu12`** (Manuel Rivera — admin)
- **`@LuisTovar13`** (colaborador `write` activo)
- **`@DSVALDETANO`** (invitación `write` enviada; pendiente aceptar en `https://github.com/xManuuu12/proyecto-android/invitations`)

### Convenciones obligatorias del repositorio
- **Ramas:** `<2-letras-de-tu-nombre>-<cambio>` (ej. `mr-backend-render-swagger`, `mr-fix-game-options`). Nunca hacer push directo a `main`.
- **Título de Pull Requests:** `EcoQuiz Development Push: <lo que se va a introducir>` (validado por `.github/workflows/pr-title.yml`).
- **Vinculación:** incluir `Closes #<num>` en la descripción del PR.
- **Idiomas:** todo texto de UI en `app/src/main/res/values/strings.xml` (ES) y `values-en/strings.xml` (EN).

### Entorno local de Manuel (`C:\Users\Manue`)
- **GitHub CLI (`gh` v2.106.1):** instalado y autenticado como `xManuuu12`.
- **Node.js `v24.20.0` / npm `11.19.0`** y **Go `1.27.4`**.
- **Antigravity (`agy`):**
  - Regla global activa: `C:\Users\Manue\.gemini\config\rules\confirm-before-acting.md` (explicar siempre qué se va a hacer y esperar confirmación antes de ejecutar cambios).
  - Plugin global instalado: `github-maintainer` (y compartido en el repo en `.agents/plugins/github-maintainer/`).
  - `gentle-ai 5.1.0` instalado en `C:\Users\Manue\go\bin\gentle-ai.exe`.
  - *Pendiente si se desea usar Engram MCP:* instalar `engram` (`v3.7.2`) en `C:\Users\Manue\go\bin\engram.exe` y registrarlo con `agy mcp add`.

---

## 5. Estado actual de Pull Requests e Issues

### Pull Requests

| PR | Rama | Estado | Resumen |
| :--- | :--- | :--- | :--- |
| #1 | `Hoy` | CLOSED | Upgrade accidental de AGP/Gradle 8.13 (reemplazado por fix de CI en #2) |
| #2 | `chore/ci-gradle-and-github-templates` | MERGED | CI lee versión de Gradle dinámicamente + plantillas Issue/PR |
| #10 | `mr-backend-atlas` | MERGED | Modelos Mongoose, `/health` con estado BD, seed de 30 preguntas y `npm test` (cerró #3) |
| #11 | `mr-pr-title-template` | MERGED | Plantilla y workflow `PR Title Check` (`EcoQuiz Development Push: `) |
| #12 | `mr-team-agents-plugin` | MERGED | Plugin compartido `.agents/plugins/github-maintainer/` + `AGENTS.md` |
| **#13** | `mr-backend-render-swagger` | **OPEN** | `API_BASE_URL` apuntando a Render + redirect `/` → `/api-docs` (`Closes #4`) |
| **#15** | `mr-fix-game-options` | **OPEN** | Fix recorte de respuestas largas (`heightIn`, `contentPadding`, `verticalScroll`) (`Closes #14`) |

### Issues abiertos

#### Base de rúbrica y bugfix
- **#4** *(asignado a `@xManuuu12`, cubierto por PR #13)*: `[Backend] Desplegar API en Render, verificar Swagger y actualizar API_BASE_URL`
- **#5**: `[Extra] Configurar CloudAMQP (RabbitMQ) y consumidor game.finished`
- **#6**: `[Auth] Configurar Google Sign-In (Google Cloud Console + Credential Manager)`
- **#7**: `[Ranking] Integrar Top 10 real, manejo de estados y tests de RankingViewModel`
- **#8**: `[Game] Tests unitarios de GameViewModel y verificación offline con Room`
- **#9**: `[i18n & Docs] Verificar traducciones ES/EN y actualizar AI_LOG.md para el demo`
- **#14** *(asignado a `@xManuuu12`, cubierto por PR #15)*: `[Bug] Respuestas largas se cortan en GameScreen`

#### Evolución EcoQuiz 2.0 (estilo Duolingo)
- **#16** *(desbloquea #17–#19)*: `[Backend + Room] Agregar categorías y dato educativo (explanation) a las 30 preguntas`
- **#17**: `[UI] Pantalla Home estilo Duolingo con filtro de categorías y Bottom Navigation`
- **#18**: `[Game] Temporizador de 15s, racha, bonus de velocidad, háptica y tarjeta educativa`
- **#19**: `[Result & Profile] Insignias ecológicas, impacto CO2, historial en Room y botón Compartir`

---

## 6. Próximos pasos recomendados al retomar

1. **Aprobar y mergear PR #13 (`Closes #4`) y PR #15 (`Closes #14`)** en GitHub, y luego sincronizar `main` local (`git checkout main && git pull --prune origin main`).
2. **Confirmar que `@DSVALDETANO` acepte la invitación** y repartir los issues abiertos (#5–#9 y #16–#19).
3. **Siguiente desarrollo de mayor impacto:** iniciar **Issue #16** (`mr-categories-explanations`) para agregar `category` y `explanation` en Atlas/Render/Room (con `AppDatabase` v2 + `fallbackToDestructiveMigration()`), desbloqueando #17, #18 y #19.
4. **Si se instala Engram después:** leer este archivo `PROJECT_CONTEXT.md` en una nueva sesión de `agy` y guardarlo en memoria persistente con `mem_save` bajo el proyecto `proyecto-android`.
