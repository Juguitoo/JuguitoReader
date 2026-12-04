# TAR-76 — Notificación del cronómetro en segundo plano

- estado: pendiente
- version: v1.3.1
- tipo: feat

## Problema

TAR-74 incluye el tiempo transcurrido en segundo plano o con el móvil bloqueado mientras la sesión abierta se conserva en memoria. Si Android cierra el proceso, la sesión en curso se pierde.

## Decisión

Al dejar la app con el cronómetro en marcha, una notificación local muestra la sentada y el tiempo sigue contando. Al volver, es la misma sesión. Al parar, los minutos entran en la fila del día como en TAR-74.

El permiso es el de notificaciones (`POST_NOTIFICATIONS`), el diálogo normal del sistema. Se pide al ofrecer la notificación de la sesión. Si se rechaza, el cronómetro mantiene el comportamiento de TAR-74 mientras la sesión siga en memoria.

Conservar la sesión tras perder el proceso requiere guardar y restaurar el estado del cronómetro. Si la notificación usa un servicio en primer plano, habrá que declararlo en Play.

## Durante el desarrollo

## Resolución
