# TAR-79 — Reducir responsabilidades mezcladas en pantallas principales

- estado: hecho
- version: v1.4.0
- tipo: refactor

## Problema

Algunas pantallas concentran el contenido principal y varios grupos de controles o componentes relacionados en un solo archivo. Eso puede hacer más costoso localizar y cambiar una parte concreta.

## Decisión

Revisar primero `RegistryScreen.kt` y `ManagementScreen.kt` por la variedad de secciones que contienen. Evaluar también `AddBookScreen.kt`, `SettingsScreen.kt`, `LibraryScreen.kt` y `HomeScreen.kt`. Extraer o mover componentes solo cuando exista una responsabilidad cohesiva y el cambio simplifique el mantenimiento; el número de líneas por sí solo no es motivo suficiente.

## Durante el desarrollo

Antes de mover composables, mapear sus estados, callbacks y usos desde otras pantallas. Mantener el comportamiento visual y de accesibilidad.

- `RegistryScreen.kt` delega la tabla y sus filas a `RegistryTable.kt`; selector de estado y valoración viven en `RegistryInputs.kt`.
- `ManagementScreen.kt` conserva la pantalla y el estado; los elementos de carpetas y géneros viven en archivos separados.
- El selector y la vista previa de portada de alta viven en `BookCoverPicker.kt`, que mantiene dentro el flujo de galería/cámara.
- Settings ya está organizado por secciones y se mantiene sin cambios. Home ya tiene varias secciones en componentes propios.
- Library se mantiene como composición coordinadora porque sus estados, efectos, filtros y acciones dependen del mismo flujo; sus filas, tarjetas, selector de carpetas y filtro ya son componentes separados.

## Resolución

La tabla y controles del Registro, las listas del gestor y el selector de portada de alta se separaron en componentes con responsabilidades propias. La Biblioteca, Inicio y Ajustes se conservaron al confirmar que sus componentes ya estaban separados o que la composición coordina estado y efectos estrechamente relacionados. La compilación de `:app` pasó.
