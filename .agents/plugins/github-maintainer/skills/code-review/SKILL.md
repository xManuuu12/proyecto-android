---
name: code-review
description: >-
  Automatiza una revision de codigo local sobre cambios pendientes (working
  tree, staged o commits de la rama actual contra main) antes de hacer commit o
  abrir un Pull Request. Usar cuando el usuario pida revisar su codigo o
  validar cambios locales antes de subir un PR.
---

# Revisión de Código Local

## 1. Recolectar el diff exacto

1. Ejecuta `git status --short` y `git branch --show-current`.
2. Revisa cambios staged (`git diff --cached`), sin stage (`git diff`), o contra `main` (`git diff main...HEAD`).
3. Lee el contexto completo de los archivos modificados relevantes.

## 2. Checklist de auditoría

- **Bugs y regresiones:** Flujos rotos, errores de nulos, corrutinas/red sin manejo de error.
- **Seguridad:** Confirma que `.env`, contraseñas, `MONGO_URI` o tokens no estén incluidos.
- **i18n (Android):** Textos de UI presentes en `res/values/strings.xml` y `res/values-en/strings.xml`.
- **CI y Gradle:** Evita cambios accidentales en `build.gradle.kts` o `gradle-wrapper.properties` que no correspondan al issue.
- **Tests:** Si aplica y es rápido, ejecuta `npm test` (en `ecoquiz-api/`) o los unit tests de Android.

## 3. Entregable

1. **Veredicto rápido:** Listo para commit/PR o requiere ajustes.
2. **Hallazgos agrupados** (`Bloqueante`, `Importante`, `Sugerencia`) con `archivo:línea` y parche sugerido.
3. **Checks recomendados** antes de hacer `git push`.
