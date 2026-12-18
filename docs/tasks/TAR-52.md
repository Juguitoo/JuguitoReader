# TAR-52 — Tipografías en lector

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

El tamaño del texto del EPUB ya se cambia en Ajustes y en la barra del lector. La familia tipográfica no: el libro se lee siempre con la misma.

## Decisión

Un ajuste global del lector para elegir la familia del texto de todos los EPUB. La opción predeterminada conserva la regla anterior Georgia/serif. «Original del EPUB» respeta la familia definida por el libro. También se puede elegir Lora, Literata, Merriweather, Roboto u OpenDyslexic.

El tamaño, el tema y el brillo se quedan como están. La tipografía de la interfaz no cambia con este ajuste.

## Durante el desarrollo

Las fuentes se incluyen localmente con sus licencias en `assets/fonts`. Lora, Literata y Roboto usan archivos variables. Merriweather usa las cuatro variantes estáticas de google/fonts en `e9263a54d43d89ddcf351c5ae8ab2179f1aebc89`. OpenDyslexic usa los OTF de antijingoist/opendyslexic. Literata y OpenDyslexic tienen más interlineado. OpenDyslexic alinea al inicio para evitar grandes huecos entre palabras.

## Resolución

Ajustes y el control de tamaño del lector abren el mismo selector con muestras en el tema de lectura. El cambio actualiza el capítulo abierto sin recargarlo y trata de mantener la línea visible. La preferencia se guarda en DataStore y en el backup. Una copia anterior sin esta clave vuelve al estilo predeterminado.
