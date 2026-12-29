# TAR-80 — Ordenar navegación y composición raíz

- estado: hecho
- version: v1.4.0
- tipo: refactor

## Problema

`JuguitoApp.kt` reúne el cableado de rutas, la composición de navegación, overlays y la barra inferior. La concentración dificulta revisar cambios de navegación y de estructura de pantalla.

## Decisión

Mapear primero los estados y efectos que deben permanecer en la raíz. Reorganizar o extraer únicamente las partes que tengan una frontera estable, conservando rutas, back stack y comportamiento de overlays.

## Durante el desarrollo

Documentar las relaciones entre ruta, pantalla, barra y estado antes de mover código. Mantener los contratos de navegación existentes.

- La barra inferior, la barra lateral, la visibilidad por ruta y el helper de navegación top-level viven ahora en `JuguitoNavigationBar.kt`.
- `JuguitoApp.kt` mantiene el estado raíz, los overlays y el `NavHost`.

## Resolución

La barra inferior/lateral, la visibilidad por ruta y la navegación top-level se movieron a `JuguitoNavigationBar.kt`. `JuguitoApp.kt` conserva el estado raíz, el `NavHost` y sus overlays. La compilación de `:app` pasó.
