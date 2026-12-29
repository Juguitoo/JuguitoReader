# TAR-31 — Compatibilidad básica EPUB3 y navegación del spine

- estado: pendiente
- version: v1.4.0
- tipo: feat

## Problema

El lector necesita resolver el spine EPUB3 y sus destinos de forma consistente. Algunos EPUB agrupan varios capítulos dentro de un mismo XHTML y apuntan a secciones mediante fragmentos; tratarlos como páginas independientes por nombre de archivo puede romper el orden y los saltos de capítulo.

## Decisión

Revisar el flujo de manifest, spine y TOC para que los destinos con ruta y fragmento se resuelvan contra el recurso correcto. La navegación siguiente/anterior debe respetar el orden del spine y las secciones de un mismo XHTML deben poder abrirse y alcanzarse desde sus destinos del índice.

## Durante el desarrollo

Primero reproducir el fallo con un EPUB de prueba y explicar el flujo actual antes de editar. Añadir o adaptar pruebas para: rutas relativas, fragmentos, recursos repetidos en el spine y capítulos agrupados en un XHTML. Mantener el comportamiento de EPUB2 y evitar comparar recursos usando solo el nombre final del archivo.

## Resolución

Pendiente.
