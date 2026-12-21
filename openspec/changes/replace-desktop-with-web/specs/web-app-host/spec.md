## ADDED Requirements

### Requirement: Browser shared UI host
The application SHALL provide a Kotlin/Wasm browser host that renders the shared App composable.

#### Scenario: Open the Web application
- **WHEN** a user loads the application in a browser supporting WasmGC
- **THEN** the shared home page renders and identifies the platform as Web
- **AND** the counter, design-system entry, theme controls and in-page return action remain usable

### Requirement: Web development and distribution
The project SHALL provide a Gradle browser development task and a production static distribution task.

#### Scenario: Build a production distribution
- **WHEN** a developer runs `:webApp:wasmJsBrowserDistribution`
- **THEN** a static distribution containing the HTML entry, JavaScript, Wasm and required resources is produced

#### Scenario: Run the development server
- **WHEN** a developer runs `:webApp:wasmJsBrowserDevelopmentRun`
- **THEN** the application is served locally for browser development

### Requirement: Replace desktop while preserving mobile targets
The project SHALL target Android, iOS and Web applications and SHALL remove the desktop application module and shared JVM application target.

#### Scenario: Build the supported applications
- **WHEN** Gradle configures the project
- **THEN** webApp and androidApp are included, desktopApp is absent, and shared supports Android, iOS ARM64 device/simulator and wasmJs
- **AND** the existing iOS Shared framework and mobile entry points remain available

### Requirement: Build verification and documentation
CI SHALL build the Android APK and Web distribution, retain design-rule checks and manual iOS builds, and documentation SHALL describe Web commands and output paths.

#### Scenario: Run continuous integration
- **WHEN** a push or pull request triggers CI
- **THEN** design-rule tests/checks and shared Android tests run and Android/Web build artifacts are uploaded instead of a desktop bundle
