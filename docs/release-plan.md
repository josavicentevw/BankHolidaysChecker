# Release Plan

This document summarises the concrete actions required to ship a stable release of the Google Calendar Holidays library. Review this plan together with the tracked status in `docs/release-checklist.md`.

## 1. Versioning & Changelog
1. Update `version` in `build.gradle.kts` from `0.1.0-SNAPSHOT` to the target release tag (e.g. `0.1.0`).
2. Add a dated entry in `CHANGELOG.md` describing the release highlights and any breaking changes.
3. Create a VCS tag matching the release version once publishing succeeds.

## 2. Build & Quality Gates
1. Run a clean build: `./gradlew clean build`.
   - Current status: fails at `detekt` with style/complexity findings. Address the following:
     * Reduce complexity of `GoogleCalendarConfigFactory.fromProperties` or suppress with justification.
     * Shorten `GoogleCalendarApiTest.listEvents attaches...` (split into helper or new test).
     * Fix Detekt style complaints (import order, wrapping, indentation, unused imports, swallowed exception).
2. Re-run `./gradlew ktlintCheck detekt` after fixes; both must pass before tagging.
3. (Optional) Configure code coverage (e.g. Kover or Jacoco) and ensure thresholds are met.

## 3. Publishing Configuration
1. Confirm the `publishing` block in `build.gradle.kts` contains final metadata (already present).
2. Decide whether signing is required. If publishing to Maven Central, configure the `signing` plugin and GPG credentials in `gradle.properties`.
3. Store Nexus (or chosen repository) credentials securely (CI secrets or local `~/.gradle/gradle.properties`).

## 4. Documentation & Samples
1. Double-check `README.md` and `docs/README.md` for accuracy after any API changes.
2. Ensure example commands remain correct; run `./gradlew :examples:jvm:run --args="<API_KEY> <DATE> <CALENDAR_ID>"` to validate logging and output formatting.
3. If generating API docs (KDoc), add the artefacts or links to the documentation section.

## 5. Continuous Integration
1. Configure an automated workflow (e.g., GitHub Actions) that runs `./gradlew clean build`, `ktlintCheck`, and `detekt` on pull requests.
2. Add a release workflow (manual or automated) that triggers `./gradlew publish` with the appropriate credentials.
3. Define a tagging and release-notes process (e.g., GitHub Releases using `CHANGELOG.md`).

## 6. Final Verification & Publish
1. Dry-run publication locally:
   ```bash
   ./gradlew publishToMavenLocal
   ```
   Inspect the generated artefacts under `~/.m2/repository/com/example/holiday/google-calendar-holidays/`.
2. Verify the POM includes dependencies, license, and developer info.
3. Test consumer integration by depending on the local publication from a sample project (examples module can be extended for this purpose).
4. Once satisfied, run the official publish command for the target repository:
   ```bash
   ./gradlew publish
   ```
5. Tag the release (e.g., `git tag v0.1.0 && git push origin v0.1.0`) and publish release notes referencing `CHANGELOG.md`.

## 7. Post-Release
1. Bump `version` back to the next `-SNAPSHOT` development version.
2. Archive build logs and CI runs for traceability.
3. Communicate the release (internal channels or public announcement).

This plan should be revisited for every release candidate to ensure no step is skipped.
