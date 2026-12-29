# TAR-82 — Reorganizar ReaderViewModel por responsabilidades

- estado: hecho
- version: v1.4.0
- tipo: refactor

## Problema

`ReaderViewModel` coordina preferencias, capítulos y WebView, progreso, sesión de lectura, marcadores y guardado al salir. Los handlers y auxiliares abarcan varios flujos acoplados.

## Decisión

Reordenar handlers y auxiliares por responsabilidad antes de considerar nuevas clases. Extraer un colaborador solo cuando se pueda separar sin duplicar ni dispersar el estado del lector.

## Durante el desarrollo

Preservar navegación, callbacks del WebView, debounce, progreso, gestión de sesión, persistencia al abandonar el lector y comportamiento ante reinicio del proceso de renderizado.

- Los handlers y auxiliares están ordenados por renderer/capítulos, salida, sesión, guardado, marcadores y estado. Se mantienen los cuerpos y puntos de llamada existentes.

## Resolución

Los handlers y auxiliares quedaron agrupados por renderer/capítulos, salida, sesión, guardado, marcadores y estado. Se conservaron cuerpos y puntos de llamada. La compilación de `:app` pasó.
