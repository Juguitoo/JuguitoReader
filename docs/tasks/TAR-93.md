# TAR-93 — Explorar e importar EPUBs gratuitos de Project Gutenberg

- estado: pendiente
- version: v1.5.0
- tipo: feat

## Problema

Quien quiere probar JuguitoReader puede no tener EPUBs a mano. Project Gutenberg ofrece libros en EPUB y un catálogo OPDS pensado para aplicaciones de lectura.

## Decisión

Evaluar una entrada opcional desde la app para buscar libros de Project Gutenberg e importar el EPUB elegido a la biblioteca. Comparar esa experiencia con una alternativa sencilla que lleve al usuario a la página oficial del libro para elegir formato y descargarlo allí.

## Durante el desarrollo

Si se integra el catálogo OPDS, seguir sus condiciones: identificar la app con un user-agent que incluya contacto, limitar las consultas y paginar solo cuando el usuario avance. Mostrar que la disponibilidad de derechos puede depender del país y conservar la atribución/licencia incluida en cada libro. Si no se integra la descarga, enlazar a la página oficial estable del libro, no a una URL directa de archivo.

## Resolución

Pendiente.
