# Tests unitarios — JuguitoReader

Aplica a `app/src/test/`.

- Stack: JUnit 4, MockK, Turbine, Truth y `kotlinx-coroutines-test`.
- Tests de use cases: simula repositorios, no uses Room real. Cubre camino correcto, validaciones y errores del repositorio.
- Tests de ViewModels: simula use cases y usa Turbine para `uiState` y `effect`. Usa `StandardTestDispatcher` y `advanceUntilIdle` cuando corresponda.
- Nombra los tests describiendo el comportamiento esperado, por ejemplo: `invoke with blank title returns failure`.
