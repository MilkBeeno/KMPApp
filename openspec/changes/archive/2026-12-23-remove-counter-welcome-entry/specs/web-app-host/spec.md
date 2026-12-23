## MODIFIED Requirements

### Requirement: Browser shared UI host
The application SHALL provide a Kotlin/Wasm browser host that renders the shared App composable.

#### Scenario: Open the Web application
- **WHEN** a user loads the application in a browser supporting WasmGC
- **THEN** Welcome renders for a signed-out user and Account Info renders for an existing session
- **AND** the Welcome design-system entry, gallery theme controls and in-page return action remain usable without the retired counter demo
