# TAR-76 — Notificación del cronómetro en segundo plano

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

TAR-74 incluye el tiempo transcurrido en segundo plano o con el móvil bloqueado mientras la sesión abierta se conserva en memoria. Si Android cierra el proceso, la sesión en curso se pierde.

## Decisión

Al dejar la app con el cronómetro en marcha, una notificación local muestra la sentada y el tiempo sigue contando. Al volver, es la misma sesión. Al parar, los minutos entran en la fila del día como en TAR-74.

En Android 13 y posteriores se solicita el permiso de notificaciones (`POST_NOTIFICATIONS`) al terminar o saltar la bienvenida si todavía falta. La petición automática se hace una sola vez. Las instalaciones que ya habían completado la bienvenida conservan su configuración. Si se rechaza, el cronómetro mantiene el comportamiento de TAR-74 mientras la sesión siga en memoria.

Android actualiza el cronómetro de la notificación a partir de la hora de inicio ajustada por las pausas. La app solo publica el aviso al pasar a segundo plano. No requiere servicio en primer plano.

## Durante el desarrollo

La pantalla ofrece «Mostrar el cronómetro en notificaciones» cuando falta permiso. En Android 13 y posteriores abre la solicitud del sistema. Si se rechaza y se vuelve a pulsar durante la sesión, se abren los ajustes de notificaciones de la app.

Con notificaciones habilitadas, al pasar a segundo plano se guardan el ID del libro, el tiempo acumulado, el inicio del tramo activo y el contador de arranques del dispositivo. Un cronómetro pausado se recupera en pausa sin publicar un aviso. Si el proceso termina con una hoja de confirmación abierta, se recupera el tiempo en pausa, sin guardar automáticamente los campos pendientes. Los datos temporales se descartan tras reiniciar el dispositivo.

## Resolución

La notificación silenciosa muestra el título y el tiempo en marcha. Al pulsarla o volver a la app, el aviso desaparece y se recupera la sesión. Guardar o descartar retira el estado temporal. Verificado en Android 17 con permiso denegado y concedido, bloqueo de pantalla, cierre del proceso en segundo plano y reapertura de una sesión pausada.
