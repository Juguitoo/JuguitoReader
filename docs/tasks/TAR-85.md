# TAR-85 — Separar la generación de scripts del WebView EPUB

- estado: hecho
- version: v1.4.0
- tipo: refactor

## Problema

`EpubWebView.kt` mezcla ciclo de vida e integración de Android `WebView` con la generación de CSS y scripts JavaScript del lector. Eso dificulta revisar cada lado sin recorrer el otro.

## Decisión

Mover únicamente la generación de scripts a un archivo del mismo paquete. Mantener el wiring, los callbacks y el ciclo de vida del WebView en su componente, sin cambiar el contenido ni el orden de evaluación de los scripts.

## Durante el desarrollo

Conservar los contratos usados por `ReadingRuler`, la fuente y el lector; comprobar las pruebas instrumentadas del reader y la suite completa.

## Resolución

La generación de viewport, estilo, tema, restauración de scroll y comportamiento del lector vive en `EpubReaderScripts.kt`. `EpubWebView.kt` conserva configuración, estado, callbacks y ciclo de vida Android. Se mantuvieron el orden de evaluación de los scripts y las constantes compartidas con la regla de lectura. Pasaron las unitarias y las 91 pruebas instrumentadas.
