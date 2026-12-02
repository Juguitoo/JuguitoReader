# Guía para agentes IA — JuguitoReader

Contexto y reglas compartidas para Codex y otros agentes compatibles.

## Proyecto

- App Android local-first para leer EPUBs y gestionar lecturas digitales y físicas.
- Pre-release, pruebas cerradas y desarrollo activo.
- Hugo prefiere orientación y revisión; cuando pide una tarea concreta, el agente puede llevarla a cabo dentro del alcance indicado.
- Comunicación en español; código e identificadores en inglés.

## Comunicación

- Dirígete a Hugo por su nombre cuando encaje de forma natural.
- Sé cercano y claro. Explica qué ocurre, por qué importa y qué implica; aclara términos técnicos cuando haga falta.

## Forma de trabajar

- Avanza con las solicitudes explícitas. Pregunta solo si una decisión pendiente puede cambiar de forma importante el alcance o el resultado.
- Antes de editar, revisa el estado del repositorio y conserva los cambios locales ajenos a la tarea.
- Haz cambios quirúrgicos siguiendo los patrones existentes. Propón dependencias nuevas antes de añadirlas.
- Antes de crear commits o PRs, presenta el mensaje y el resumen propuestos y espera aprobación.
- No añadas trailers de coautoría (por ejemplo, `Co-authored-by`) que identifiquen al agente en los commits.
- Actualiza la documentación viva cuando una implementación cambie los hechos que describe; consulta docs/MAINTENANCE.md.

## Arquitectura

```text
UI (Compose + ViewModel) → UseCase → Repository (interface) → RepositoryImpl → DAO / DataStore
```

- Kotlin 2.4, Jetpack Compose, Material 3, Hilt, Room 2.8, DataStore, Coroutines y Flow.
- Clean Architecture + MVVM. La base Room está en el esquema v14.
- No hay backend en el roadmap cercano.
- Módulos: `:app` y `:epub-engine` (TAR-30; aún no enlazado a `:app`).
- `isPhysical = true` es una feature permanente; también se gestionan lecturas físicas completadas o en curso.

## Documentos que consultar antes de tocar ciertas áreas

| Área | Leer primero |
| --- | --- |
| Room, DAOs y relaciones | docs/DATABASE.md, docs/KNOWN_ISSUES.md e histórico DATA en docs/archive/v1.2.0.md |
| Nueva pantalla o ViewModel | docs/ARCHITECTURE.md |
| Git y releases | docs/GIT_WORKFLOW.md |
| Prioridades y tareas | docs/ROADMAP.md, docs/BACKLOG.md y la ficha correspondiente en docs/tasks/ |
| Mantenimiento de documentación | docs/MAINTENANCE.md |

## Convenciones

- Sigue los patrones del archivo y paquete que edites.
- Los use cases devuelven `Result<T>`; los errores de dominio usan `JuguitoException`.
- Los ViewModels exponen `StateFlow<UiState>`, reciben eventos con `onEvent` y publican efectos desde `Channel<UiEffect>`.
- Usa MockK y Turbine para tests de Flows; nombra los casos según el comportamiento esperado.
- Consulta los `AGENTS.md` más cercanos para reglas específicas de Android, Room y tests.

## Commits

Usa Conventional Commits (`feat`, `fix`, `refactor`, `enhance`, `test`, `docs`, `chore`). Incluye el ID del backlog cuando exista.

## Integridad de datos

No reintroduzcas los anti-patrones de docs/KNOWN_ISSUES.md y docs/DATABASE.md:

1. No uses `@Insert(REPLACE)` para actualizar entidades: SQLite hace DELETE + INSERT y las FK CASCADE pueden borrar relaciones.
2. Al editar relaciones muchos-a-muchos, sustituye las cross-refs en una transacción; `INSERT IGNORE` por sí solo no retira relaciones.
3. En updates, resuelve carpetas y géneros por ID.
4. Si el ID ya no existe, omite la relación; no recrees entidades borradas por nombre.

## Graphify

El repositorio usa Graphify para explorar dependencias entre símbolos y mantener un grafo local en `graphify-out/`.

- Antes de explorar código con búsquedas textuales o lecturas amplias, consulta `graphify query "<pregunta>"`. Usa `graphify path "<A>" "<B>"` para relaciones y `graphify explain "<concepto>"` para conceptos.
- Si existe `graphify-out/wiki/index.md`, úsalo como mapa inicial. Consulta `GRAPH_REPORT.md` solo cuando las consultas no basten.
- Después de modificar archivos de código, ejecuta `graphify update .`.
- Si el comando o el grafo no están disponibles en el entorno, continúa con las búsquedas habituales y comunica la limitación si afecta al resultado.

## Skills

Las skills locales viven en `.agents/skills/`. Cada skill tiene un `SKILL.md` y puede incluir referencias y recursos. Cárgalas cuando la tarea coincida con su ámbito y consulta sus referencias de forma progresiva.
