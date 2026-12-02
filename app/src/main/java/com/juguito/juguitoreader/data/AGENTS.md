# Room y capa de datos — JuguitoReader

Aplica a DAOs, entidades, mappers y repositorios bajo `data/`.

- No uses `@Insert(onConflict = OnConflictStrategy.REPLACE)` para actualizar entidades: SQLite hace DELETE + INSERT y las FK CASCADE pueden destruir relaciones. Usa `@Update` cuando corresponda.
- Al editar relaciones muchos-a-muchos, elimina las cross-refs actuales e inserta la lista nueva dentro de una transacción.
- En updates, resuelve carpetas y géneros por ID. Si el ID ya no existe, omite la relación; no la recrees por nombre. Resuelve por nombre solo al crear/importar cuando el ID es cero.
- `reading_progress` incorporó FK CASCADE en el esquema v12; los bookmarks, en el esquema v14. La versión actual de la base Room es v14.
- Toda migración incrementa `@Database`, añade `MIGRATION_X_Y` en `JuguitoReaderDatabase`, la registra en `DatabaseModule` y exporta el JSON de esquema.
- No añadas fallback destructivo. Mantén las reglas de borrado y undo descritas en docs/DATABASE.md.

Consulta docs/DATABASE.md y docs/KNOWN_ISSUES.md antes de cambiar el esquema o las relaciones.
