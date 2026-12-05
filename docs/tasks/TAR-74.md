# TAR-74 — Modo lectura para libros en físico

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

Un libro físico tiene estado, fechas y nota, y no hay forma de contar el tiempo mientras se lee. Las estadísticas leen `daily_reading`, así que sin esa fila el tiempo del físico se queda en cero.

## Decisión

«Iniciar cronómetro» aparece en la ficha de los libros físicos y en el libro físico destacado en Inicio. En Inicio, tocar la portada abre la ficha. Si el progreso tiene valor actual y total, el destacado muestra la barra, el porcentaje y la página o el capítulo actual. La pantalla de sesión muestra la portada, el título, el autor y el progreso disponible.

El cronómetro empieza al abrir la pantalla. Se puede pausar, reanudar, finalizar o descartar desde la hoja de salida. Si sigue en marcha al cambiar de app o bloquear el móvil, al volver incluye el tiempo transcurrido mientras la sesión siga abierta. Las pausas manuales y el tiempo con las hojas de salida o guardado abiertas quedan fuera del registro. Cerrar una hoja devuelve el cronómetro a su estado anterior. El icono de sol o luna aplica una preferencia clara u oscura exclusiva de esta pantalla. Antes del primer cambio, se usa el tema de la app.

La hoja de finalización tiene un solo botón de guardado. Dice «Guardar tiempo» si se conserva el progreso anterior y «Guardar tiempo y progreso» si hay un cambio válido. La opción «Salir sin guardar» descarta la sesión. Si el libro ya tiene páginas o capítulos configurados, se muestra el valor anterior y el total. Si falta configurar el progreso, el formulario opcional permite elegir la unidad e introducir el valor actual y el total.

El tiempo se acumula en la fila de `daily_reading` del libro y la fecha local de finalización. Si la fila existe, conserva el porcentaje y la velocidad. El tiempo de los físicos suma en las estadísticas de lectura y queda fuera del cálculo de palabras por minuto. El progreso del libro se guarda en `reading_progress` sin cambiar el estado del libro. Si se guardan tiempo y progreso juntos, se confirman en una sola transacción.

TAR-75 recoge el registro manual sobre la misma fila diaria. TAR-76 cubre la notificación y la continuidad de la sesión cuando Android cierra el proceso.

## Durante el desarrollo

- Se conserva el esquema Room v15. El tiempo se guarda en milisegundos.
- Se añadieron pruebas unitarias del cronómetro y el caso de uso, además de pruebas instrumentadas del guardado en Room y la interfaz.
- Las 472 pruebas unitarias pasaron en JUnit. Se comprobó la actualización del tiempo en SQLite y se compilaron las pruebas instrumentadas. Queda pendiente su ejecución en un dispositivo o emulador.
- Tras añadir el progreso a Inicio, rediseñar los diálogos y activar el cronómetro en segundo plano, pasaron 473 pruebas unitarias. Las pruebas instrumentadas actualizadas compilaron.

## Resolución

Sesión de lectura física con cronómetro desde la ficha y desde Inicio. Al finalizar se acumula el tiempo diario y se puede guardar el progreso por páginas o capítulos. La pantalla recuerda su tema claro u oscuro de forma independiente.
