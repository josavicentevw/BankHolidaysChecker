# Roadmap & Potential Improvements

This document captures future enhancements and improvements for the Google Calendar Holidays library beyond the initial 0.1.0 release. Items are grouped by theme and can be prioritised based on user feedback and internal planning.

## 1. Developer Experience & Tooling
- **Fix Detekt Findings**: Refactor `GoogleCalendarConfigFactory.fromProperties` to reduce cyclomatic complexity, split long tests, and address style warnings to keep `detekt` passing by default.
- **Code Coverage**: Integrate a coverage tool (e.g. Kover/Jacoco) and add thresholds to CI.
- **Documentation Refinement**: Generate KDoc/HTML API docs and link them in `docs/README.md`.
- **Automated CI**: Ship GitHub Actions (or equivalent) workflows for build, lint, detekt, and tests.
- **Release Automation**: Add a release workflow handling `publish`, tagging, and changelog updates.

## 2. Feature Enhancements
- **Additional Calendar Support**: Provide utilities/helpers to list known public holiday calendars per region.
- **Custom Holiday Metadata**: Allow integrators to enrich or transform event data via hooks.
- **Extended Locale Support**: Provide optional translations or fallback logic to non-English metadata.
- **Advanced Query API**: Add APIs to fetch a range of holidays or upcoming holidays by calendar.

## 3. Reliability & Performance
- **Cache Enhancements**: Support alternative storage backends (e.g. Redis) and metrics for hit/miss.
- **Retry/Resilience Tuning**: Introduce configurable jitter/backoff policies per call; expose metrics/logging hooks.
- **Rate Limiting**: Add optional throttling to avoid hitting Google Calendar quotas in high-traffic scenarios.

## 4. Security & Compliance
- **Credential Management**: Offer guidance/integration with secret managers (GCP Secret Manager, AWS Secrets Manager).
- **Detailed Logging**: Provide structured logging integration (SLF4J binding, log masking).
- **License Compliance**: Automate license reports/spdx checks to ensure dependencies comply with distribution policies.

## 5. Ecosystem & Adoption
- **Samples**: Expand `examples/` with Spring Boot and Ktor server demos.
- **Framework Integrations**: Publish starter modules (e.g., Spring autoconfiguration) to reduce boilerplate.
- **Community Guide**: Document contribution guidelines, issue templates, and code of conduct.
- **Release Notes Portal**: Host release notes/changelog on GitHub Pages or project site.

This roadmap is a living document. Update it as features ship or priorities change.
