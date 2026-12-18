# Código Android — JuguitoReader

Aplica a `app/src/main/java/com/juguito/juguitoreader/`.

- `ui/` contiene Compose y ViewModels; no accedas a DAOs directamente.
- `domain/` contiene modelos, interfaces de repositorio y use cases; evita imports Android salvo excepciones existentes.
- `data/` contiene Room, mappers e implementaciones de repositorio.
- Los ViewModels orquestan; la validación de negocio pertenece a use cases, uno por operación y con retorno `Result<T>`.
- Sigue el patrón existente de `UiState`, eventos en `onEvent` y efectos con `Channel`. Errores al usuario mediante `UiText`.
- Las pantallas nuevas siguen la estructura existente y registran sus rutas en `ui/navigation/JuguitoApp.kt`.
- No hardcodees textos de UI; usa resources y `UiText`.
- `:epub-engine` no importa paquetes de `com.juguito.juguitoreader` ni se añade a `:app` hasta sustituir `EpubWebView`. `EpubParser` permanece en `:app` hasta v1.4.
- El ViewModel de backup export/import vive en `ui/settings/backup`. `UiEffect.RestartApp` lo consume la Screen con `ProcessAppRestarter`.
