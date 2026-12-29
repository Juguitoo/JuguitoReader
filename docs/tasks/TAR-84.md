# TAR-84 — Revisar límites de backup y utilidades de archivo

- estado: hecho
- version: v1.4.0
- tipo: refactor

## Problema

`BackupRepositoryImpl` coordina exportación, importación, ZIP, validación, restauración de base de datos, rutas y ajustes. `FileUtils` también mezcla operaciones de archivos de distintos niveles. Cambiar estas zonas requiere preservar integridad y restauración.

## Decisión

Mapear primero el flujo y las invariantes del backup. Evaluar límites entre coordinación, serialización y operaciones de archivos; revisar la cohesión de `FileUtils` teniendo en cuenta las utilidades EPUB ya existentes.

## Durante el desarrollo

Preservar el formato de backup, validación de versiones, reemplazo de base de datos y ficheros, rollback ante errores y reglas de borrado/undo.

- `BackupRepositoryImpl` delega exportación e importación en `BackupExportHandler` y `BackupImportHandler`; la compilación confirmó las referencias integradas.
- `FileUtils` se mantiene como punto de operaciones de archivos locales y validación de rutas. La copia acotada se trasladó allí; `EpubParser.copyBounded` conserva su contrato como delegación para los usos existentes.
- No se modificaron el formato del backup, el esquema Room ni las reglas de persistencia.

## Resolución

`BackupRepositoryImpl` delega importación y exportación en sus handlers. La copia acotada reside ahora en `FileUtils`; `EpubParser.copyBounded` mantiene su contrato como delegación. Se conservaron el formato y flujo del backup; no hubo cambios de Room. La compilación de `:app` pasó.
