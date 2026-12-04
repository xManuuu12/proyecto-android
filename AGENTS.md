# Guía de Agentes y Flujo del Equipo — EcoQuiz

Estas reglas aplican automáticamente a todo el equipo al trabajar en `proyecto-android` con Antigravity (`agy` o Antigravity IDE).

## Flujo Git y GitHub obligatorio

1. **Nunca hacer push directo a `main`.** Todo cambio entra por **Pull Request** desde una rama nueva creada desde `main` actualizada.
2. **Nombre de ramas:** `<2-letras-de-tu-nombre>-<cambio>` (ejemplo: `mr-backend-atlas`, `lt-login-google`, `dv-game-tests-room`).
3. **Título obligatorio de Pull Requests:**
   `EcoQuiz Development Push: <lo que se va a introducir>`
   *(Validado automáticamente por `.github/workflows/pr-title.yml`.)*
4. **Vincular el issue:** incluir `Closes #<num>` en la descripción del PR.
5. **Revisión y CI:** antes de hacer merge deben pasar `Android CI` (`build`) y `PR Title Check` (`validate-title`), más la aprobación de otro integrante.

## Reglas del proyecto

- **Seguridad:** nunca subir `.env`, contraseñas, `MONGO_URI`, `RABBITMQ_URL`, keystores (`.jks`/`.keystore`) ni tokens reales.
- **Android (Screaming Architecture):** respetar la estructura por feature (`core/`, `features/auth/`, `features/game/`, `features/ranking/`).
- **Idiomas (ES/EN):** cualquier texto nuevo de UI debe agregarse tanto en `app/src/main/res/values/strings.xml` como en `app/src/main/res/values-en/strings.xml`.
- **Vibecoding:** documentar sesiones y prompts relevantes en `AI_LOG.md` sin exponer credenciales.

## Herramientas compartidas en `.agents/plugins/github-maintainer/`

Con solo hacer `git pull`, cada integrante dispone automáticamente del agente **`github-reviewer`** y de los skills:
- `/code-review` — audita cambios locales antes de commit/PR.
- `/create-pr` — crea el PR cumpliendo el formato `EcoQuiz Development Push: ...` y `Closes #`.
- `/review-pr` — revisa PRs de compañeros y diagnostica fallos de CI.
- `/triage-issues` — crea, clasifica y prioriza issues del repo.

### Configuración única por integrante (para usar GitHub desde el agente)
```powershell
winget install --id GitHub.cli -e
gh auth login
```
