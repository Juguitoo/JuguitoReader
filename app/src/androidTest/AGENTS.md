# Tests instrumentados — JuguitoReader

Aplica a `app/src/androidTest/`.

- Usa tests instrumentados de DAO para comprobar integridad de Room; los mocks unitarios no bastan para bugs de FK o transacciones.
- Los tests de DAO viven en `app/src/androidTest/.../dao/`.
- Para bugs de integridad, añade una regresión que falle antes del arreglo y pase después.
- Los tests de Compose usan estado fake; no hay flujo Hilt E2E por ahora.
- Al cerrar un issue, actualiza docs/KNOWN_ISSUES.md, docs/BACKLOG.md y el archive de la versión según docs/MAINTENANCE.md.
