# Arquitectura — JuguitoReader

## Visión general

JuguitoReader sigue **Clean Architecture pragmática** con **MVVM** en la capa de presentación. Es una app **local-first**: todos los datos viven en Room y DataStore; no hay backend en el roadmap cercano.

Gradle: `:app` es el producto. `:epub-engine` es librería Android del visor nativo (TAR-30 / v3.0); **no** está en las `dependencies` de `:app`. El lector publicado sigue siendo WebView.

```
┌─────────────────────────────────────────────────────────┐
│  UI Layer                                               │
│  Compose Screens · ViewModels · UiState/Event/Effect    │
└──────────────────────────┬──────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────┐
│  Domain Layer                                           │
│  Models · Repository interfaces · Use Cases · Enums     │
└──────────────────────────┬──────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────┐
│  Data Layer                                             │
│  RepositoryImpl · DAOs · Entities · Mappers             │
└──────────────────────────┬──────────────────────────────┘
                           │
                    Room / DataStore / FileSystem
```

## Capas

### UI (`ui/`)

Organizada por feature:

| Paquete | Responsabilidad |
|---------|-----------------|
| `ui/home` | Lectura destacada, carrusel de lecturas activas, favoritos, pendientes e importación rápida. `HomeSummaryViewModel` observa la racha y el tiempo de hoy mediante `ObserveReadingTodayUseCase` de forma independiente de la carga de libros. |
| `ui/library` | Biblioteca con filtros y carpetas |
| `ui/tbr` | Lista «Quiero leer» con edición, búsqueda y sorteo independiente con filtros de género y saga |
| `ui/registry` | Edición masiva de metadatos |
| `ui/reader` | Lector EPUB (WebView) |
| `ui/physicalsession` | Cronómetro y diálogo de progreso para libros físicos |
| `ui/readingactivity` | Hoja compartida del historial de lectura para ficha y lector |
| `ui/book` | Detalle (página de lectura + ficha) y alta de libros |
| `ui/folder` | Crear/editar carpetas |
| `ui/genre` | Diálogo de géneros |
| `ui/management` | Gestión de carpetas y géneros |
| `ui/settings` | Ajustes de app y lector |
| `ui/settings/backup` | Export/import local (ZIP); segundo ViewModel en Settings |
| `ui/about` | Acerca de (estática; sin ViewModel) |
| `ui/changelog` | Novedades de versiones |
| `ui/navigation` | NavHost, barra de navegación, rutas |
| `ui/common` | Componentes, `UiText`, interfaces compartidas |

#### Patrón por pantalla

Cada feature expone:

```kotlin
// Estado sellado
sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Success(...) : HomeUiState
    data class Error(val message: UiText) : HomeUiState
}

// Acciones del usuario
sealed interface HomeEvent { ... }

// Efectos de un solo uso (snackbar, navegación)
// Channel<UiEffect> en el ViewModel
```

El composable recibe `uiState` y `onEvent`; observa `effect` con `ObserveAsEvents`.

### Domain (`domain/`)

- **`model/`** — Entidades de negocio: `Book`, `Folder`, `Genre`, `ReadingProgress`, `DailyReading`, `EpubContent`.
- **`repository/`** — Interfaces que define el dominio; sin dependencias Android.
- **`usecase/`** — Un caso de uso por operación de negocio (~29). Validan y orquestan repositorios.
- **`enums/`** — `BookStatus`, `Language`, etc.
- **`exception/`** — `JuguitoException` con `@StringRes`.

Los use cases devuelven `Result<Unit>` o `Result<T>`. La UI traduce errores con `asUiText()`.

### Data (`data/`)

- **`local/entity/`** — Entidades Room.
- **`local/dao/`** — Acceso a datos.
- **`mapper/`** — `Entity ↔ Domain`.
- **`repository/`** — Implementaciones de interfaces de dominio.

### DI (`di/`)

Hilt con dos módulos principales:

- `DatabaseModule` — Room, DAOs `@Singleton`.
- `RepositoryModule` — `@Binds` de interfaces a implementaciones.

ViewModels: `@HiltViewModel`. Use cases: `@Inject constructor` (sin módulo dedicado).

## Flujos principales

### Importar EPUB

```
HomeScreen → ImportBookFromUriUseCase
  → GetBookFromEpubUseCase (EpubParser: metadata)
  → AddBookUseCase (validación, carpetas/géneros, cross-refs)
  → BookRepository → BookDAO
```

El EPUB se copia a almacenamiento interno vía `FileUtils`.

### Leer libro

```
ReaderScreen → ReaderViewModel
  → GetBookByIdUseCase
  → ParseEpubUseCase (contenido + nav)
  → GetReadingProgressByIdUseCase
  → EpubWebView (HTML local + JS bridge)
  → UpdateReadingProgressUseCase / AddDailyReadingUseCase
  → AddManualDailyReadingUseCase / UpdateDailyReadingUseCase (historial)
```

El reader combina los ajustes de DataStore (tema, zoom, brillo, familia tipográfica y disposición del lector) con el estado del libro en un `combine`. `ReaderLayout` guarda el orden del pie y de los accesos rápidos, la activación de la regla y su posición relativa. `ReadingRuler` se dibuja sobre el WebView y usa el tamaño y el interlineado base del EPUB con el zoom aplicado. El campo `readerLayout` del backup admite listas vacías y, si falta, se aplican los valores iniciales. `ReaderFontSheet` se comparte con Ajustes. `EpubWebView` sirve únicamente las fuentes registradas en `ReaderFont` bajo `/reader-fonts/` y sustituye la hoja de estilo tipográfica sin recargar el capítulo.

### Libro físico (sin EPUB)

```
AddBookScreen → AddBookUseCase(isPhysical = true, localFilePath = null)
```

Aparece en Registro y Biblioteca. Inicio incluye los físicos en curso y ofrece el cronómetro en el libro físico destacado. La ficha de cualquier libro físico también abre el cronómetro. `AddPhysicalReadingSessionUseCase` acumula el tiempo diario y guarda el progreso opcional en una transacción de Room. El historial de lectura compartido entre ficha y lector permite añadir tiempo en una fecha, corregir el total del día o borrar la fila. La suma manual conserva las métricas digitales existentes y la edición cambia solo el tiempo.

Al guardar una sesión, `DailyReadingRepositoryImpl` comprueba en la transacción si la fecha aporta el primer tiempo positivo entre todos los libros. Tras confirmarse, publica `ReadingDayAdded` con las fechas de lectura. `ObserveStreakGrowthUseCase` compara la racha antes y después con las funciones de Estadísticas. `StreakViewModel` conserva la celebración pendiente en memoria al cambiar de pantalla y `JuguitoApp` muestra el diálogo.

La UI de Add/Detail oculta el selector de EPUB si `isPhysical`. Al guardar un físico se fuerza `localFilePath = null` y se borra el fichero previo (si lo había). Biblioteca abre la ficha de los digitales que todavía no tienen un EPUB (UX-003).

Con las notificaciones habilitadas, `ReadingTimerNotifications` guarda una copia temporal del cronómetro al salir de la app y publica un aviso con el cronómetro del sistema si está en marcha. El tiempo se calcula con `elapsedRealtime`. En un arranque en frío, `MainActivity` pasa a `JuguitoApp` el libro pendiente para reabrir la sesión. La copia temporal vive en preferencias privadas, fuera del backup, y solo es válida durante el mismo arranque del dispositivo. El historial se escribe al confirmar el guardado.

En Android 13 y posteriores, `JuguitoApp` solicita el permiso de notificaciones al terminar o saltar la bienvenida. Si las notificaciones siguen desactivadas, la pantalla de lectura física ofrece activarlas manualmente.

El aviso de racha de TAR-77 comparte ese permiso y usa el canal independiente `reading_streak`. La preferencia `streak_reminder` de DataStore empieza desactivada y queda fuera del backup. `StreakReminders` observa la preferencia y, al activarse, las sesiones de Room. Recalcula la alarma al arrancar, al volver a primer plano y al recibir cambios de fecha, hora, zona, reinicio o actualización. Si hoy se ha leído, el siguiente aviso posible es mañana a las 12:00 locales.

`AlarmManager.setWindow` apunta al mediodía con una ventana de 15 minutos, sin permisos de alarma exacta. Solo la alarma puede publicar. `StreakReminderReceiver` delega una nueva lectura de Room y DataStore, comprueba la racha con `currentStreak` y exige que no exista ninguna fila de hoy. Se descartan alarmas de otro mediodía o entregadas desde las 13:00. El último día notificado se conserva en preferencias privadas para evitar duplicados. El aviso caduca a medianoche y se retira al registrar una lectura o desactivar el ajuste.

### Backup local (TAR-59)

```
Export
  SettingsScreen → CreateDocument (application/zip)
  → BackupViewModel → ExportBackupUseCase
  → snapshot Room + EPUB/covers + settings.json → ZIP SAF
  → snackbar OK

Import (sustituye; no merge)
  SettingsScreen → JuguitoDialog destructivo → OpenDocument
  → BackupViewModel → ImportBackupUseCase
  → validar manifest/dbVersion, relocate paths, swap DB/files
  → UiEffect.RestartApp → ProcessAppRestarter (kill proceso)
  → cold start (Hilt/Room/migraciones)
```

El archivo es un ZIP (`JuguitoReader-backup-YYYYMMDD.zip`) con `manifest.json`, `settings.json`, `database/juguito_db` y `files/{basename}`. Auto Backup de Google sigue apagado (`allowBackup=false`). El import **reinicia el proceso**; no se reabre Room en la misma sesión.

`SettingsViewModel` no orquesta backup: `BackupViewModel` convive en la misma pantalla.

### Borrado con undo

```
HomeViewModel / LibraryViewModel → DeleteBookUseCase (BD inmediato)
  → pendingUndoBookId (StateFlow) → Snackbar en LaunchedEffect
  → nuevo delete: confirmPending del anterior (ficheros) + sustituye pending
  → confirm: borra archivos (cover, EPUB, cache/reader); undo: RestoreDeletedBookUseCase
```

Inicio y Biblioteca tienen cada uno su `ActionUndoManager`. La ficha sigue borrando con diálogo, sin esta ventana.

El undo de delete es estado (ventana viva), no `UiEffect` one-shot. Ver `common/ActionUndoManager.kt`.

## Navegación

Centralizada en `ui/navigation/JuguitoApp.kt`:

- Navigation Compose con rutas string.
- Barra inferior en Inicio, Biblioteca y Registro. El gestor, Ajustes y About se abren desde esas pantallas y no muestran la barra. El índice del lector sigue en su propio drawer.
- Argumentos vía `SavedStateHandle` en ViewModels (`bookId`, `folderId`).

| Ruta | Pantalla |
|------|----------|
| `home` | HomeScreen |
| `library` | LibraryScreen |
| `tbr` | TbrScreen en la pestaña central TBR de la barra inferior |
| `registry` | RegistryScreen |
| `management` | ManagementScreen |
| `add_book` | AddBookScreen |
| `book_detail/{bookId}` | BookDetailScreen |
| `reader/{bookId}` | ReaderScreen |
| `physical_session/{bookId}` | PhysicalReadingSessionScreen |
| `add_folder` / `edit_folder/{folderId}` | FolderScreen |
| `settings` | SettingsScreen |
| `about` | AboutScreen |
| `changelog` | ChangelogScreen (desde About; diálogo Novedades overlay en `JuguitoApp`) |

## Decisiones de diseño

### WebView como lector EPUB

**Pros:** renderiza HTML/CSS de EPUBs sin dependencia externa pesada; control total del JS bridge (scroll, capítulos, WPM).

**Contras:** rendimiento y batería vs. renderer nativo; accesibilidad limitada. Contenido EPUB se sirve con `WebViewAssetLoader` (origen HTTPS sintético, sin `file://` ni `allowFileAccess`). El JS del capítulo comparte origen con `JavascriptInterface` (`AndroidBridge`); el ViewModel acota palabras acreditadas (SEC-004). Aislar stats del WebView queda para TAR-19 / motor nativo (TAR-30). `onRenderProcessGone` recrea el WebView (READER-012). Las marcas se anclan a la frase del capítulo, con el href del spine y un poco de contexto: este visor las pinta y el motor nativo usará el mismo dato.

**Alternativas descartadas por ahora:** Readium, FolioReader.

### Módulo `:epub-engine` (TAR-30)

Librería (`com.android.library`, namespace `com.juguito.epubengine`). Scaffold vacío a propósito: se puede desarrollar el renderer sin tocar el APK.

- `:app` no depende de este módulo hasta que el motor sustituya `EpubWebView` con paridad de lo ya publicado (posición, tema, stats, etc.).
- El módulo no importa `com.juguito.juguitoreader.*`.
- `EpubParser` / `ParseEpubUseCase` siguen en `:app` (v1.4 EPUB3 los va a cambiar). El motor consumirá ese contrato más adelante; no se duplica el parser aquí.
- Compose se añade al módulo cuando haya UI que pintar, no en el scaffold.
- CI: `./gradlew test` ya incluye `:epub-engine:test`.

No es el inicio de una modularización `:core` / `:feature-*`.

### Filtros en cliente (`BookCriteria`)

`List<Book>.applyCriteria()` filtra en memoria y `applyOrderBy()` ordena. Aceptable para biblioteca personal (< miles de libros). Si crece, mover filtros a queries SQL.

### Domain enums en entities Room

`BookStatus` se usa directamente en entities. Pragmático en monolito; complicaría modularización Gradle futura.

### Modelos domain como `class` + `copy()` manual

`Book`, `Folder`, `Genre` no son `data class`. Histórico del proyecto; candidato a refactor cuando se toque integridad de datos.

## Testing

| Capa | Cobertura |
|------|-----------|
| Use cases | Alta (~29 tests) |
| Repositories | 7/7 impls |
| ViewModels | 12/13 |
| DAOs | Instrumentados |
| Compose screens | Tests con estado fake (sin Hilt E2E) |

Stack: MockK, Turbine, Truth, Coroutines Test.

## Extensiones futuras (sin implementar)

- Backend / sync cloud — pospuesto hasta app sólida en local.
- Type-safe navigation.
- Modularización Gradle (`:core`, `:feature-*`). `:epub-engine` es solo el visor nativo, no ese split.
