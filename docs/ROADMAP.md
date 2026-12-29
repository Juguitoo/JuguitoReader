# Roadmap — JuguitoReader

**Visión:** Libros digitales y físicos. Una app local. Importa EPUBs, léelos en la app y registra también lo que lees en papel — fechas, nota, comentario, estado y estadísticas de sesión — sin backend.

md-flow lee cada `## vX.Y.Z — Título`, con raya `—`. No vale `## vX.Y.x` ni `###`. `estado` es `prevista`, `en curso` o `publicada`, y coloca el punto. El párrafo de debajo es el resumen al pulsar. La visión es solo la línea `**Visión:**`.

## v1.0.0 — Base de la app

- estado: publicada

Primera release: Clean Architecture, Room, Home, biblioteca, registro, lector EPUB, carpetas y géneros. El hotfix v1.0.2 corrigió el scroll.

## v1.1.0 — UX, undo y gestor

- estado: publicada

Ajustes, diálogos, deshacer, importar desde la biblioteca y gestor de carpetas y géneros.

## v1.2.0 — Estabilización

- estado: publicada

Auditoría y features de la línea 1.2, orientadas a pruebas cerradas en Play. READER-008 y READER-009 quedaron diferidos a la 1.4.0.

## v1.2.1 — Store polish y backup manual

- estado: publicada

About en la app (TAR-57), changelog (TAR-58), la ficha como página de lectura (UX-020) y backup manual (TAR-59). Licencia privativa / source-available. Sin Auto Backup de Google.

## v1.2.2 — Sesiones y barra del lector

- estado: publicada

Tope de palabras por gesto (TAR-60), borrar un día de lectura (TAR-61) e índice en la barra inferior con el progreso a todo el ancho (UX-027). Código en `versionName` 1.2.2 / `versionCode` 7, listo para pruebas cerradas. Keystore, R8 y CI de tests ya están hechos.

## v1.2.3 — Pulido de uso

- estado: publicada

Guías de primer uso (TAR-64) e informe de problemas por correo (TAR-65). Pendiente, sin cambio de schema: no perder el comentario del registro (UX-026), colapsar Gestión en el menú (TAR-56) y filtro por autor (TAR-50). `versionName` sigue en 1.2.2. Lanzamiento a Producción.

## v1.3.0 — Biblioteca y estadísticas

- estado: publicada

Estadísticas (TAR-19 y TAR-20: el tiempo sale de `daily_reading` y un físico terminado cuenta por estado y fecha de fin), carpetas como archivadores (TAR-47), filtros y ordenación (TAR-49), portadas (TAR-62) y favoritos (TAR-54). El Home pasa a libro en curso arriba y favoritos como vitrina (TAR-66). Entran la barra inferior (TAR-69), el enlace de donación (TAR-68) y el pase de Classic Dark y Neon (TAR-63). Código en `versionName` 1.3.0 / `versionCode` 11.

## v1.3.1 — Lector, sesiones y TBR

- estado: publicada

Marcadores en el EPUB (TAR-51), familia tipográfica global del lector (TAR-52) y un pie de lectura y accesos rápidos configurables (TAR-71). La sesión sigue siendo una fila de `daily_reading` por libro y día: cronómetro para el físico (TAR-74) y registro manual en físico y digital (TAR-75). Si ese guardado sube la racha o iguala el récord, un diálogo animado (TAR-70). El cronómetro puede seguir fuera de la app con una notificación (TAR-76), y a mitad del día un aviso local recuerda la racha si hoy aún no hay sesión (TAR-77). Un físico puede llevar, si se quiere, progreso manual por páginas o capítulos en la ficha (TAR-78). La TBR (TAR-67) es aparte de Pendiente y se quita a mano; de ahí se puede sacar un libro al azar (TAR-72). También se rehacen los menús (TAR-73) y se quita el hueco bajo la barra (UX-028). La fase incluye un rediseño progresivo de las interfaces, con controles legibles en distintos tamaños de pantalla y escalas de texto.

## v1.4.0 — EPUB3 y navegación

- estado: en curso

Compatibilidad EPUB3 básica y avanzada (TAR-31/32), resolución correcta del spine y navegación entre capítulos cuando varios capítulos comparten un XHTML, además de los fixes diferidos READER-008 y READER-009. La implementación se hará con Hugo participando en el código y revisando cada paso.

## v1.5.0 — Biblioteca y registro

- estado: prevista

Acceso más directo para añadir libros, búsqueda opcional de metadatos en Open Library, exploración de EPUBs gratuitos de Project Gutenberg, mejoras del Registro y del historial de lectura, y una revisión integral de la ficha de Google Play.

## v2.0.0 — Cloud

- estado: prevista

TAR-29: Supabase o Dropbox, local-first. El scaffold de sync de la 1.x se eliminó (ARCH-001). Se reimplementa cuando el producto local esté maduro.

## v3.0.0 — Motor nativo

- estado: prevista

TAR-30: visor EPUB propio, de EPUB a Compose. El módulo `:epub-engine` existe y no está enlazado a `:app`. Entra en el lector de producción cuando haya paridad con el WebView.
