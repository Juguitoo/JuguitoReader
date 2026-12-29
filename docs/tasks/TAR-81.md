# TAR-81 — Reorganizar BookDetailViewModel por flujos

- estado: hecho
- version: v1.4.0
- tipo: refactor

## Problema

`BookDetailViewModel` coordina edición del catálogo, diario, progreso, sesiones y operaciones de archivos. Sus flujos de guardado y estado local/persistido son difíciles de revisar juntos.

## Decisión

Agrupar primero los handlers por responsabilidad y hacer explícitos los flujos e invariantes. Evaluar colaboradores pequeños solo si aparece un límite claro; no trasladar estado compartido por reducir el tamaño de la clase.

## Durante el desarrollo

Preservar debounce, serialización de escrituras, rollback de archivos temporales y sincronización entre borrador y catálogo persistido.

- `onEvent` deriva ahora a handlers privados de catálogo/borrador, diario, progreso y sesiones. Las operaciones de guardado y side effects permanecen en el mismo ViewModel.

## Resolución

`onEvent` deriva a handlers privados de catálogo y borrador, diario, progreso y sesiones. Se conservaron los flujos de guardado, debounce y rollback en el ViewModel. La compilación de `:app` pasó.
