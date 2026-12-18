# TAR-75 — Registro de sesiones de lecturas para libros físicos y digitales

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

Aunque exista el cronómetro del físico (TAR-74), no hay forma de anotar una lectura después de haberla hecho. Tampoco se puede corregir el día que el lector ya guardó, ni apuntar un día leído fuera de la app.

## Decisión

Desde la ficha del libro se edita el día de lectura, en físico y en digital. Esa pantalla tiene que ganar la edición de sesiones. El progreso por páginas del físico va en la misma ficha y es TAR-78: esta tarea no escribe esas columnas. Sigue siendo una fila de `daily_reading` por libro y fecha. No hay una segunda sesión el mismo día.

Ese día se puede completar de dos maneras. Si el lector ya escribió la fila, se corrige o se completa el tiempo. Si el día no existe, se crea: una lectura fuera de la app, o un físico que no pasó por el cronómetro.

Guardar puede sumar un tramo al tiempo del día o dejar el total corregido. No borra el porcentaje ni la velocidad que el lector hubiera guardado.

El cronómetro en vivo es TAR-74. Esta tarea no cambia el estado del libro ni abre varias sesiones en la misma fecha.

## Durante el desarrollo

- El historial compartido se abre desde la ficha y el lector. El cronómetro del lector sigue en pausa al volver del segundo plano con el historial o la lista de marcadores e imágenes abiertos.
- El formulario crea registros con fecha y duración en horas/minutos. Si ya existe el día, una transacción suma el tiempo y conserva velocidad y porcentaje.
- El alta acepta hoy y días anteriores. Tanto el calendario como el caso de uso rechazan fechas futuras.
- La edición cambia únicamente el tiempo total de ese día. Guardar usa los valores escritos aunque el teclado siga abierto. Si se conservan las horas y los minutos mostrados, también se conservan los milisegundos originales. Para corregir la fecha se borra el registro y se crea otro.
- `timeSpentMillis` pasó a `Long` para registrar duraciones mayores de 35 minutos. Room mantiene la columna SQLite `INTEGER`; no hizo falta migración.
- Room 16 separa los milisegundos medidos por el lector del total diario. Sumar o corregir tiempo manual mantiene la ponderación de la velocidad. El lector usa 250 palabras por minuto hasta reunir cinco minutos con velocidad medida.
- Verificado en Android 17 con pruebas instrumentadas de guardado sin confirmar el teclado, rechazo de minutos fuera de rango y conservación de segundos al guardar sin cambios.

## Resolución

Desde el menú de la ficha y desde el lector se abre el mismo historial de lectura. Se pueden añadir días de lectura, sumar tiempo a un día ya registrado, corregir el total diario y borrar registros. Las métricas digitales existentes se conservan al añadir o editar tiempo.
