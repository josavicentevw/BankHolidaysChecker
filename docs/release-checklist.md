# Release Checklist

Use this checklist to prepare the Google Calendar Holidays library for publication on Maven Central (or an alternative artifact repository).

## 1. Repository Preparation
- [ ] Ensure `README.md` is up to date with usage, requirements, and support information.
- [ ] Confirm `LICENSE` is included and references the correct year and copyright holder.
- [ ] Update project version in `build.gradle.kts` (follow semantic versioning).
- [ ] Update or create `CHANGELOG.md` summarising notable changes (optional but recommended).

## 2. Build & Quality Gates
- [ ] Run `./gradlew clean build` to ensure the project compiles and tests pass.
- [ ] Run static analysis (`./gradlew ktlintCheck detekt`) and resolve any failures.
- [ ] Verify code coverage (if applicable) and address low coverage areas.

## 3. Publishing Configuration
- [ ] Configure `publishing` block with group ID, artifact ID, and version.
- [ ] Add metadata to the generated POM (name, description, URL, SCM, developers, license).
- [ ] Enable `signing` for artifacts if required by the target repository.
- [ ] Configure repository credentials via environment variables or Gradle properties (`gradle.properties` / CI secrets).

## 4. Documentation & Samples
- [ ] Provide usage documentation in `docs/README.md` (configuration, API examples, troubleshooting).
- [ ] Ensure consumer integration steps (Gradle/Maven snippets) are documented.
- [ ] Supply runnable examples in the `examples/` directory and confirm they build.
- [ ] Link to API reference or KDoc if generated.

## 5. Continuous Integration
- [ ] Set up CI workflows (GitHub Actions or similar) for build, test, and lint.
- [ ] Add a release workflow or manual steps to publish artifacts (with appropriate approvals).
- [ ] Confirm version tagging and release notes process.

## 6. Final Verification
- [ ] Perform a dry run of `./gradlew publishToMavenLocal` and verify jar/sources/javadoc artifacts.
- [ ] Check artifact contents (classes, metadata) and ensure no secrets are bundled.
- [ ] Validate consumer integration by importing the artifact in a sample Kotlin/Java project.
- [ ] Tag the release in VCS and draft release notes.

Once all items are complete, proceed with the official publish command (e.g., `./gradlew publish`) and validate the artifact availability in the chosen repository.
