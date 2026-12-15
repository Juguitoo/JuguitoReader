# TAR-71 — Opciones de configuración del footer del reader

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

Mientras se lee, con los controles ocultos, el pie solo muestra la posición del capítulo y el tiempo que queda de capítulo. No se puede cambiar ni añadir la hora, la batería o el porcentaje del libro.

## Decisión

El pie y los accesos del lector se personalizan desde «Más opciones». El índice pasa a la barra superior junto a sesiones y marcadores. El panel inferior flotante separa el progreso del libro y la navegación entre capítulos de las acciones.

## Durante el desarrollo

El pie reserva su espacio al abrir los controles para evitar saltos en la lectura. Si los datos no caben, se distribuyen en varias líneas. La duración usa el reloj de la sesión digital y respeta sus pausas.

## Resolución

- El pie muestra por defecto la posición del capítulo y el tiempo restante. Permite añadir porcentaje del libro, hora, batería y duración de la sesión, reordenar los datos con vista previa u ocultarlos todos.
- Se pueden ordenar seis accesos entre tamaño, brillo, tema, tipografía, pie y regla. Los iconos pasan de 24 a 18 dp y mantienen un área táctil de 48 dp. Las acciones que no caben quedan en «Más opciones» sin cambiar el orden guardado.
- La regla de lectura se activa desde «Más opciones» o su acceso rápido. Al ocultarse los controles aparece una banda del alto de una línea del cuerpo del EPUB. Arrastrarla la mueve y desplazar el texto por fuera la mantiene fija. Se conserva su posición relativa al cambiar de capítulo o de pantalla.
- Cada editor permite guardar o recuperar sus valores iniciales. Ambos ajustes son globales y se incluyen en la copia de seguridad.
