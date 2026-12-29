# TAR-88 — Buscar libros en Open Library al añadirlos

- estado: pendiente
- version: v1.5.0
- tipo: feat

## Problema

El alta manual requiere introducir los metadatos del libro a mano incluso cuando el usuario conoce su título o ISBN.

## Decisión

Ofrecer una búsqueda opcional de libros en Open Library desde el alta. El usuario elige un resultado, puede revisar y editar los datos antes de guardarlos, y puede adjuntar un EPUB más tarde o continuar sin archivo.

## Durante el desarrollo

Mantener el alta manual disponible sin conexión o cuando el servicio no responda. Consultar solo por petición del usuario, limitar y cachear las consultas según las pautas del servicio, y guardar localmente solo los datos que el usuario acepte.

## Resolución

Pendiente.
