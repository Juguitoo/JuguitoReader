# Base de datos — JuguitoReader

## Motor y configuración

- **Room** 2.8.4, base de datos `juguito_db`, **versión 18**.
- Schemas exportados en `app/schemas/com.juguito.juguitoreader.data.local.JuguitoReaderDatabase/`.
- Config KSP: `room.schemaLocation = $projectDir/schemas`.
- Se exigen migraciones explícitas. Si falta una, la apertura falla y se conserva la biblioteca.

### Política de migraciones (DATA-006)

Producción y pruebas cerradas mantienen desactivada la recreación destructiva de la base de datos.

- Toda subida de `version` en `@Database` exige `MIGRATION_N_N+1` registrada, schema exportado en `app/schemas/`, y test de migración si el cambio toca datos.
- No hay puente 1→6. Instalaciones o backups con schema < 6 no son soportados.
- **Backup manual (TAR-59):** el ZIP lleva `dbVersion` en `manifest.json`. Restore con `dbVersion` menor que la app: Room aplica las migraciones al cold start. Restore con `dbVersion` mayor: rechazo. Restore igual: abre tal cual.
- Al bump de schema, el export sigue escribiendo el `dbVersion` actual (versión Room). Sin `MIGRATION` nueva, los backups de la versión anterior dejarán de abrir.

## Diagrama de tablas

```
books (1) ──────< book_folders >────── (N) folders
  │                                       
  ├──────< book_genres >────── (N) genres
  │
  ├────── (1) reading_progress  [FK CASCADE a books]
  │
  ├──────< daily_reading        [FK CASCADE a books]
  │
  └──────< bookmark             [FK CASCADE a books]

tbr_entries                     [independiente]
```



## Tablas


| Tabla              | Descripción                                                                      |
| ------------------ | -------------------------------------------------------------------------------- |
| `books`            | Metadatos del libro: título, autor, estado, fechas, rating, paths, `is_physical` |
| `folders`          | Carpetas de organización (`name` UNIQUE)                                         |
| `genres`           | Etiquetas/géneros (`name` UNIQUE)                                                |
| `tbr_entries`      | Quiero leer. ID autogenerado, título obligatorio, autor, saga, género y `cover_name` opcional. Sin relaciones con libros o géneros. |
| `book_folders`     | Junction M:N libro ↔ carpeta (FK CASCADE ambos lados)                            |
| `book_genres`      | Junction M:N libro ↔ género (FK CASCADE ambos lados)                             |
| `reading_progress` | Unidad y valores del progreso, scroll y última lectura |
| `daily_reading`    | Un total por libro y fecha: duración en milisegundos, % alcanzado y WPM             |
| `bookmark`         | Marcas del EPUB: posición, subrayado y nota. Ancla de texto o `image_src`       |




`daily_reading` guarda una fila por libro y fecha. La duración es `Long` en Kotlin (`INTEGER` en SQLite). El cronómetro físico y el registro manual acumulan tiempo sin borrar el porcentaje ni la velocidad. Si se registra progreso físico al finalizar el cronómetro, la actualización de `reading_progress` se confirma en la misma transacción.

La racha se calcula sobre las fechas distintas con tiempo positivo en cualquier libro. El alta de una sesión comprueba dentro de su transacción si la fecha ya contaba. La celebración de TAR-70 se publica al confirmar el guardado y no requiere campos nuevos.

El tiempo total (`time_spent_millis`) cuenta para las estadísticas y las rachas. Solo el tiempo con velocidad positiva medida por el lector (`measured_millis`) pondera la velocidad media y la estimación de tiempo restante. El lector acumula ambos en una transacción. Corregir el total manualmente conserva la muestra medida, incluso si el total corregido es menor. Al migrar desde v15, las filas con velocidad positiva usan su duración previa como muestra porque se desconoce qué parte se añadió a mano. Las demás parten de cero.

## Type converters

`RoomConverters.kt` persiste enums como `String`:

- `BookStatus`
- `BookmarkKind`
- `BookmarkColor`



## Migraciones definidas

Solo existen migraciones **6 → 18**:


| Migración | Cambio                                                 |
| --------- | ------------------------------------------------------ |
| 6→7       | Rebuild `reading_progress` + columna `scroll_position` |
| 7→8       | Columna `total_chapters` en `reading_progress`         |
| 8→9       | Tabla `daily_reading`                                  |
| 9→10      | Columna `reading_speed` en `daily_reading`             |
| 10→11     | FK CASCADE en `reading_progress`; limpia huérfanos     |
| 11→12     | Elimina columna `sync_status` (scaffold cloud)         |
| 12→13     | Añadida columna `is_favourite` en `books`       |
| 13→14     | Tabla `bookmark` (marcas del lector, FK CASCADE) |
| 14→15     | Generaliza reading_progress para unidad y valores del progreso |
| 15→16     | Añade `measured_millis` a `daily_reading` para ponderar la velocidad |
| 16→17     | Crea `tbr_entries` vacía y conserva las tablas de la biblioteca |
| 17→18     | Añade `cover_name` nullable. Las entradas previas usan la cubierta generada. |



Definidas en `JuguitoReaderDatabase.kt`, registradas en `DatabaseModule.kt`.

## Reglas de integridad (obligatorias)

Resumen abajo. Anti-patrones vivos: [KNOWN_ISSUES.md](KNOWN_ISSUES.md). Detalle histórico: [archive/v1.2.0.md](archive/v1.2.0.md) (DATA-001..004).

### 1. Nunca `@Insert(REPLACE)` para updates

SQLite `INSERT OR REPLACE` = **DELETE + INSERT**. Con FK `ON DELETE CASCADE` en junction tables, **borra las relaciones**.

```kotlin
// ❌ Incorrecto para actualizar
@Insert(onConflict = OnConflictStrategy.REPLACE)
suspend fun insertFolder(folder: FolderEntity): Long

// ✅ Correcto
@Insert
suspend fun insertFolder(folder: FolderEntity): Long

@Update
suspend fun updateFolder(folder: FolderEntity)
```

Aplica a: `BookDAO`, `FolderDAO`, `GenreDAO`, `ReadingProgressDAO`.

### 2. Sincronizar cross-refs en transacción

Al actualizar relaciones M:N de un libro:

```kotlin
@Transaction
    suspend fun syncBookCrossRefs(bookId: Int, folderIds: List<Int>, genreIds: List<Int>) {
        deleteBookFolderCrossRefs(bookId)
        deleteBookGenreCrossRefs(bookId)

        if (folderIds.isNotEmpty()) insertBookFolderCrossRefs(folderIds.map { BookFolderCrossRef(bookId = bookId, folderId = it) })
        if (genreIds.isNotEmpty()) insertBookGenreCrossRefs(genreIds.map { BookGenreCrossRef(bookId = bookId, genreId = it) })
    }
```

**NO** usar solo `INSERT IGNORE`, esto solo añade relaciones; **nunca elimina** relaciones quitadas en UI. 

Patrón correcto implementado en `BookDAO.syncBookCrossRefs` y en operaciones transaccionales de `BookRepositoryImpl`: `insertBookWithCrossRefs`, `updateBookWithCrossRefs` (AddBook / UpdateBook / RestoreDeletedBook); `updateBookWithNewEpub` reutiliza `updateBookWithCrossRefs`.

### 3. Resolver relaciones por ID

En updates, usar `folder.id` / `genre.id` cuando `id != 0`. Si ese id ya no existe, **omitir la relación** — no hacer `insert` por nombre (resucitaría carpetas/géneros borrados). Resolver por `name` solo cuando `id == 0` (género nuevo en el formulario, import EPUB).

### 4. `reading_progress` y borrado de libro

`reading_progress` tiene FK CASCADE a `books` (schema v12). Al borrar un libro, el progreso se elimina en cascada. El undo desde Home restaura progreso vía `DeletedBookSnapshot` (DATA-007).

## Queries importantes

- `BookDAO.getAllBooks()` — `@Transaction` + `BookWithDetails` con `@Relation` y `@Junction`.
- `FolderDAO.getFoldersWithBookCount()` — subquery COUNT en junction.



## Cómo añadir una migración

1. Incrementar `version` en `@Database`.
2. Crear `MIGRATION_X_Y` en `JuguitoReaderDatabase.companion object`.
3. Registrar en `DatabaseModule.addMigrations(...)`.
4. Compilar — Room valida contra schema exportado.
5. Commit del nuevo JSON en `app/schemas/...`.



## Tests de DAO

Instrumentados en `app/src/androidTest/.../dao/`:

- `BookDAOTest`, `FolderDAOTest`, `GenreDAOTest`, `ReadingProgressDAOTest`
- `ReadingProgressMigrationTest` (10→11), `SyncStatusRemovalMigrationTest` (11→12)

