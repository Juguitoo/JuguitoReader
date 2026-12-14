# TAR-78 — Progreso opcional de un libro físico

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

Un libro físico podía guardar título, autor, estado, fechas y nota, pero no su avance opcional por páginas o capítulos. El progreso EPUB, en cambio, ya se registraba automáticamente desde el lector.

El progreso físico debe poder iniciarse sin obligar a añadir datos. Si falta el valor total, no se puede calcular un porcentaje.

## Decisión

El progreso físico opcional vive en `reading_progress`, la misma fila 1:1 del libro. No se crea otra tabla ni se modifica `books`. La fila guarda una unidad (`DIGITAL`, `CHAPTERS` o `PAGES`), el valor actual y el total. Un libro físico elige páginas o capítulos; no registra ambas unidades a la vez.

La migración 14→15 conserva las filas EPUB, traduce el total y capítulo actual a los nuevos valores y mantiene el scroll y la fecha. Un físico sin progreso no necesita una fila. Si no hay valores suficientes o el total es cero, no se muestra porcentaje.

El lector sigue creando y actualizando progreso `DIGITAL` automáticamente. Su porcentaje combina el capítulo actual con el scroll dentro del capítulo. En un físico, la pantalla de detalle ofrece una sección opcional: se puede iniciar con capítulos y valores 0/0, elegir páginas o capítulos, editar el actual y el total directamente, y ajustar el actual con botones. Los cambios se guardan automáticamente; cambiar la unidad pide confirmación y reinicia ambos valores. El actual no puede ser negativo ni superar el total, y se ajusta si se reduce el total por debajo de él.

`BookHero` muestra la barra y el porcentaje. Para progreso físico también enseña actual/total; en EPUB solo se muestra la barra y el porcentaje.

La tarea no modifica sesiones ni cronómetro: siguen perteneciendo a TAR-74 y TAR-75 y se guardan en `daily_reading`.

## Durante el desarrollo

- `ReadingProgress` y Room usan el mismo modelo unificado; Room pasa a la versión 15.
- Se conserva la actualización digital existente y se prueban los valores, porcentaje y migración.
- El progreso físico incompleto conserva el redondeo, pero se limita a 99 % hasta alcanzar el total; solo el progreso completo llega a 100 % y puede activar el auto cierre.
- La edición de detalle guarda en serie, valida límites, actualiza `lastReadAt` y refleja los cambios automáticos de estado en la UI.
- Verificación final: pasan 464 pruebas unitarias y 55 instrumentadas.

## Resolución

El progreso físico opcional queda disponible en la ficha del libro con una única unidad editable y autoguardado. La barra del EPUB conserva su comportamiento automático. Los datos antiguos se migran sin perder el progreso ni el scroll.
