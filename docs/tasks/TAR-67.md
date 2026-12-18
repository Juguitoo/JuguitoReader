# TAR-67 — Lista TBR

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

Pendiente es un libro que ya está en la biblioteca y aún no se ha empezado. No hay un sitio para anotar un libro que se quiere leer y todavía no se tiene, ni en EPUB ni en papel.

## Decisión

«Quiero leer» admite títulos sin fichero. Solo se exige el título. Autor, saga y género son opcionales y de texto libre. La lista se mantiene aparte de los libros pendientes de la biblioteca.

Quitar un ítem lo hace el usuario, cuando ya lo haya añadido a la biblioteca o cuando ya no lo quiera. La app no lo saca ni lo fusiona al registrar el libro.

No es la estantería de pendientes del Home (TAR-66) ni un filtro sobre los libros ya guardados. Elegir uno al azar es TAR-72 y no define los campos de esta lista.

## Durante el desarrollo

Room v17 añade `tbr_entries` sin claves externas. Se admiten títulos repetidos y cada edición o borrado opera por ID. El género escrito aquí no cambia el catálogo.

Room v18 añade una portada opcional. Al guardar se copia la imagen elegida a un archivo privado `cover_tbr_<UUID>`. La copia de seguridad incluye esas imágenes y la base almacena solo el nombre del archivo. Al cambiar o quitar la portada se elimina la copia anterior tras guardar. La imagen original permanece en la galería.

## Resolución

La pestaña central TBR abre «Quiero leer», ordenada desde la incorporación más reciente. La barra muestra solo el nombre de la pestaña activa si los cinco textos no caben. La lista muestra un contador y tarjetas con portada o una cubierta de color con título e iniciales del autor. Permite añadir, editar, buscar por los cuatro campos sin distinguir mayúsculas ni tildes y quitar con confirmación. El formulario conserva lo escrito si falla el guardado.
