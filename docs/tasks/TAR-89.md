# TAR-89 — Mostrar el progreso alcanzado en sesiones físicas

- estado: pendiente
- version: v1.5.0
- tipo: enhance

## Problema

El historial de libros físicos no muestra el progreso alcanzado al final de cada sesión. El flujo de sesión recibe el progreso actual, pero no lo conserva como porcentaje alcanzado en el registro diario.

## Decisión

Registrar y mostrar el progreso final de una sesión física cuando haya progreso configurado. No mostrar un porcentaje cuando el libro no tenga progreso aplicable.

## Durante el desarrollo

Revisar la semántica de sesiones múltiples en el mismo día y conservar la compatibilidad con los registros digitales y los datos existentes. Evitar una migración de Room si la columna actual cubre el dato.

## Resolución

Pendiente.
