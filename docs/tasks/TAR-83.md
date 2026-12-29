# TAR-83 — Revisar responsabilidades internas del parser EPUB

- estado: hecho
- version: v1.4.0
- tipo: refactor

## Problema

`EpubParser` agrupa lectura de metadatos y OPF, contenido, navegación NCX, extracción ZIP y resolución de rutas. Sus límites internos pueden dificultar cambios aislados y revisión de seguridad.

## Decisión

Inspeccionar dependencias y cohesión de cada operación antes de mover código. Separar responsabilidades solo si el límite reduce acoplamiento y permite mantener un flujo de parseo fácil de seguir.

## Durante el desarrollo

Conservar los límites de extracción, validación y resolución de rutas, así como los contratos usados por `ParseEpubUseCase` y el lector.

- La lectura de metadatos y extracción de portada se movieron a `EpubMetadataExtractor`; `EpubParser.extractMetadata` conserva el contrato y delega en ese componente.
- La extracción ZIP y las reglas de seguridad permanecen juntas en `EpubParser`, donde se consumen directamente. OPF y NCX siguen dentro del mismo recorrido del parser para mantener visibles sus validaciones y la relación entre spine y navegación.

## Resolución

La lectura de metadatos y portada se aisló en `EpubMetadataExtractor`; las validaciones de rutas, navegación y extracción ZIP permanecen con el flujo del parser para mantener juntas sus invariantes de seguridad. `EpubParser.extractMetadata` conserva el contrato. La compilación de `:app` pasó.
