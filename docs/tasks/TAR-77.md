# TAR-77 — Aviso de racha a mitad del día

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

La racha se ve en Estadísticas y, al subir, TAR-70 la celebra. No hay un aviso a tiempo si el día va a cerrarse sin sesión y la racha se va a romper.

## Decisión

Notificación local a las 12:00 del dispositivo. Solo se publica si la racha sigue activa al entregar la alarma y hoy todavía no existe ninguna fila en `daily_reading`, aunque sea de cero minutos.

Se activa en Ajustes → Automatizaciones y viene apagado. Comparte el permiso de notificaciones de TAR-76. Si ya está concedido, no se vuelve a pedir. El canal del aviso es independiente del cronómetro. Tanto la activación como la última fecha de envío son locales al dispositivo y quedan fuera de la copia de seguridad.

## Durante el desarrollo

Android puede retrasar la alarma, que se programa con una ventana de 15 minutos. Se descartan las entregas a partir de las 13:00 y las alarmas que ya no corresponden al mediodía local tras un cambio de fecha o zona horaria. Si falta permiso, se desactiva el ajuste o deja de haber racha, se cancelan el aviso y la alarma.

## Resolución

Aviso opcional a las 12:00 locales, una vez al día. Antes de enviarlo se comprueban la racha activa, la ausencia de registros de hoy, el ajuste, el permiso y el canal. Al registrar tiempo se retira el aviso y se programa el siguiente para mañana.
