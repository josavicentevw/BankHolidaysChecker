# Release Checklist

Use this checklist to prepare the Google Calendar Holidays library for publication on Maven Central (or an alternative artifact repository).

## 1. Repository Preparation
- [x] Ensure `README.md` is up to date with usage, configuration, and troubleshooting information. (See root `README.md`.)
- [x] Confirm `LICENSE` is included and references the correct year/copyright holder.
- [ ] Update project version in `build.gradle.kts` (currently `0.1.0-SNAPSHOT`; bump to release version before publishing).
- [x] Update or create `CHANGELOG.md` summarising notable changes (see `CHANGELOG.md`).

## 2. Build & Quality Gates
- [ ] Run `./gradlew clean build` to ensure the project compiles and tests pass.
  - Last run (`2025-10-21`): `detekt` failed due to style and complexity warnings (see terminal output in release-prep). Address findings before release.
- [ ] Run static analysis (`./gradlew ktlintCheck detekt`) and resolve any failures.
- [ ] Verify code coverage (if applicable) and address low coverage areas (no tooling configured yet).

## 3. Publishing Configuration
- [x] Configure `publishing` block with group ID, artifact ID, and version. (`build.gradle.kts` contains `com.example.holiday:google-calendar-holidays`).
- [x] Add metadata to the generated POM (name, description, URL, SCM, developers, license).
- [ ] Enable `signing` for artifacts if required by the target repository (pending).
- [ ] Configure repository credentials via environment variables or Gradle properties (`gradle.properties` / CI secrets) (pending).

## 4. Documentation & Samples
- [x] Provide usage documentation in `docs/README.md` (configuration, API examples, troubleshooting).
- [x] Ensure consumer integration steps (Gradle/Maven snippets) are documented (`README.md`).
- [x] Supply runnable examples in the `examples/` directory and confirm they build (`./gradlew :examples:jvm:build`).
- [ ] Link to API reference or KDoc if generated (none generated yet).

## 5. Continuous Integration
- [ ] Set up CI workflows (GitHub Actions or similar) for build, test, and lint.
- [ ] Add a release workflow or manual steps to publish artifacts (with appropriate approvals).
- [ ] Confirm version tagging and release notes process (document in repo/CI).

## 6. Final Verification
- [ ] Perform a dry run of `./gradlew publishToMavenLocal` and verify jar/sources/javadoc artifacts.
- [ ] Check artifact contents (classes, metadata) and ensure no secrets are bundled.
- [ ] Validate consumer integration by importing the artifact in a sample Kotlin/Java project (examples module covers happy path).
- [ ] Tag the release in VCS and draft release notes.

Once all items are complete, proceed with the official publish command (e.g., `./gradlew publish`) and validate the artifact availability in the chosen repository.
