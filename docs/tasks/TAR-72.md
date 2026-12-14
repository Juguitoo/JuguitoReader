# TAR-72 — Sistema de randomización de siguiente lectura en TBR

- estado: hecho
- version: v1.3.1
- tipo: feat

## Problema

La lista TBR (TAR-67) acumula lo que se quiere leer. Elegir el siguiente a mano, cuando la lista crece, es justo lo que un sorteo evita.

## Decisión

El dado abre el sorteo y permite elegir entre todos los libros de la TBR o acotar por género y saga. Cada entrada participante tiene la misma probabilidad. No lo quita de la TBR ni lo pasa a la biblioteca.

Los filtros del sorteo se combinan entre sí y son independientes de la búsqueda de la lista. Se admiten fragmentos de texto sin distinguir mayúsculas ni tildes. Sin criterios participa toda la lista. Puede repetirse el último resultado.

## Durante el desarrollo

La ruleta usa `TbrCover` para mostrar portadas elegidas y cubiertas generadas. El caso de uso elige antes de animar. Saltar la animación conserva el resultado.

## Resolución

La hoja del dado muestra el recuento y permite sortear directamente. Si no hay coincidencias se desactiva «Sortear». Con una sola se muestra el resultado directamente. Se puede repetir con los mismos criterios o cambiarlos desde el resultado. Cerrar el sorteo descarta sus filtros y conserva la búsqueda de la lista.
