## Relevant Files

- `build.gradle.kts` - Gradle Kotlin DSL build script defining the library module, dependencies, and publication settings.
- `settings.gradle.kts` - Gradle project configuration and plugin management.
- `gradle/libs.versions.toml` - Centralized dependency versions for Kotlin, coroutines, HTTP client, and tooling.
- `src/main/kotlin/com/example/holiday/config/GoogleCalendarConfig.kt` - Configuration models for credentials, caching, timezone, and error handling policies.
- `src/main/kotlin/com/example/holiday/config/GoogleCalendarConfigFactory.kt` - DSL builders and property-map factory for creating configuration instances.
- `src/main/kotlin/com/example/holiday/credentials/CredentialLoader.kt` - Helpers to load Google credentials from environment variables or secure files.
- `src/main/kotlin/com/example/holiday/http/GoogleCalendarApi.kt` - HTTP client wrapper handling authenticated requests to Google Calendar REST v3.
- `src/main/kotlin/com/example/holiday/http/GoogleCalendarEventModels.kt` - Internal representations of Google events plus mapping into domain models.
- `src/main/kotlin/com/example/holiday/service/HolidayService.kt` - Public synchronous and `suspend` APIs that evaluate whether a date is a holiday.
- `src/main/kotlin/com/example/holiday/service/HolidayModels.kt` - Domain models describing holiday queries, results, and metadata.
- `src/main/kotlin/com/example/holiday/cache/HolidayCache.kt` - Cache abstraction and concrete in-memory/file implementations with TTL control.
- `src/main/kotlin/com/example/holiday/cache/HolidayCacheFactory.kt` - Factory to instantiate cache implementations based on configuration.
- `src/main/kotlin/com/example/holiday/cache/InMemoryHolidayCache.kt` - In-memory LRU cache implementation for holiday results.
- `src/main/kotlin/com/example/holiday/cache/FileHolidayCache.kt` - File-backed cache persisting holiday results across runs.
- `src/main/kotlin/com/example/holiday/cache/NoopHolidayCache.kt` - Disabled cache implementation used when caching is off.
- `src/test/kotlin/com/example/holiday/config/GoogleCalendarConfigFactoryTest.kt` - Tests covering the configuration DSL and property-map conversions.
- `src/test/kotlin/com/example/holiday/http/GoogleCalendarApiTest.kt` - Tests verifying request composition, pagination, and parsing in the API client.
- `src/test/kotlin/com/example/holiday/service/HolidayModelMapperTest.kt` - Unit tests covering domain mapping from Google events to holiday results.
- `src/test/kotlin/com/example/holiday/service/HolidayServiceTest.kt` - Unit and integration-style tests for the holiday lookup flow.
- `src/test/kotlin/com/example/holiday/cache/HolidayCacheTest.kt` - Tests covering cache behaviour, TTL, eviction, and persistence.
- `src/test/kotlin/com/example/holiday/cache/HolidayCacheTest.kt` - Tests validating caching strategies and bypass behavior.
- `docs/README.md` - English documentation summarizing setup, configuration, and usage guidance.
- `docs/examples/spain-germany.md` - Examples demonstrating calendar IDs for Spain and Germany and sample queries.
- `examples/jvm/build.gradle.kts` - Sample consumer project showcasing integration with the library.
- `examples/jvm/src/main/kotlin/com/example/holiday/examples/HolidayExample.kt` - Runnable example code for documentation snippets.
- `README.md` - High-level project notes and pointer to detailed documentation.
- `gradlew` - Unix-friendly Gradle wrapper script to run builds without a local Gradle install.
- `gradlew.bat` - Windows Gradle wrapper launcher.
- `gradle/wrapper/gradle-wrapper.properties` - Wrapper distribution metadata pointing at Gradle 8.7.
- `gradle/wrapper/gradle-wrapper.jar` - Gradle wrapper bootstrap classes for executing the distribution.
- `LICENSE` - MIT license required for open-source distribution.
- `docs/release-checklist.md` - Publication checklist covering build, signing, and release steps.

### Notes

- Run `./gradlew test` to execute the unit and integration tests for the library module.

## Tasks

- [x] 1.0 Establish Kotlin library project structure and tooling
  - [x] 1.1 Initialize Gradle with Kotlin JVM library plugin, set JVM target, and configure publishing coordinates/placeholders.
  - [x] 1.2 Define dependency catalog (Kotlin stdlib, coroutines, HTTP client, JSON serialization, test libraries) via `libs.versions.toml`.
  - [x] 1.3 Integrate static analysis and formatting tools (ktlint/detekt) and wire them into the Gradle lifecycle.
  - [x] 1.4 Scaffold base package structure under `com.example.holiday` with placeholder classes and baseline README notes.
  - [x] 1.5 Add Gradle wrapper scripts and verify dependency resolution works offline when possible.

- [ ] 2.0 Implement configuration and credential handling
  - [x] 2.1 Model configuration data classes covering credentials, default timezone, cache options, and retry policies.
  - [x] 2.2 Implement credential loaders that read API keys or service account files from environment variables and file paths with validation.
  - [x] 2.3 Provide builders/factories to instantiate configuration from user-provided maps or DSL, including schema validation tests.
  - [x] 2.4 Document expected credential formats and configuration usage within markdown docs.

- [ ] 3.0 Build Google Calendar holiday lookup service
  - [x] 3.1 Define domain models (holiday query/request, holiday result) and map Google API responses to internal models.
  - [x] 3.2 Implement `GoogleCalendarApi` client leveraging coroutines, supporting API key and service account authentication flows.
  - [x] 3.3 Add synchronous and `suspend` entry points in `HolidayService`, calling the client and normalizing results to English output.
  - [x] 3.4 Cover the service with tests using MockWebServer (or similar) to assert request parameters, pagination, and parsing fidelity.

- [ ] 4.0 Add caching, retry, and error resilience features
  - [x] 4.1 Design cache abstraction plus in-memory and file-backed implementations honoring TTL and max size settings.
  - [x] 4.2 Integrate cache checks/bypass flags into `HolidayService`, ensuring cache keys include calendar ID, date, and timezone.
  - [x] 4.3 Implement retry/backoff logic for transient failures, categorize error types, and surface meaningful exceptions/messages.
  - [x] 4.4 Write tests verifying cache hits/misses, bypass operations, retry behavior, and error classification.
  - [x] 4.5 Prepare publication assets (LICENSE, README polish) and review packaging readiness.

- [ ] 5.0 Deliver documentation, examples, and release packaging
  - [x] 5.1 Draft English-language documentation covering setup, configuration, API usage, and troubleshooting in `docs/README.md`.
  - [x] 5.2 Produce runnable examples (Spain and Germany calendars) under `examples/jvm` and ensure they build via Gradle.
- [x] 5.3 Add credential and caching configuration guides, including sample environment/file snippets.
- [x] 5.4 Configure Gradle publishing tasks (Maven publication, versioning scheme) and document the release checklist.
- [x] 5.5 Document consumer integration steps (Gradle/Maven dependency, Java interop notes, minimum JVM version, licensing) for Kotlin/Java applications.

- [ ] 6.0 Resolver hallazgos de Detekt en la canalización CI
  - [x] 6.1 Reducir complejidad de `GoogleCalendarConfigFactory.fromProperties` (`src/main/kotlin/com/example/holiday/config/GoogleCalendarConfigFactory.kt:133`) para cumplir el umbral de cyclomatic complexity.
  - [x] 6.2 Ajustar manejo de excepciones en `FileHolidayCache.loadFromDisk` (`src/main/kotlin/com/example/holiday/cache/FileHolidayCache.kt:81`) para preservar la excepción original y evitar swallow.
  - [x] 6.3 Refactorizar `GoogleCalendarApiTest` (`src/test/kotlin/com/example/holiday/http/GoogleCalendarApiTest.kt:60`) dividiendo el método extenso en escenarios o helpers más pequeños.
  - [x] 6.4 Simplificar los métodos con retornos múltiples en `FileHolidayCache` (`src/main/kotlin/com/example/holiday/cache/FileHolidayCache.kt:77` y `129`) manteniendo legibilidad y límites del detector.
  - [ ] 6.5 Sustituir el `IllegalStateException` de `GoogleCalendarApi` (`src/main/kotlin/com/example/holiday/http/GoogleCalendarApi.kt:200`) por `check`/`error` según lineamientos de estilo.
  - [ ] 6.6 Corregir infracciones de estilo y legibilidad restantes (longitud de línea, `MagicNumber`, `NoSemicolons`) en los archivos reportados por Detekt para asegurar un análisis limpio.
