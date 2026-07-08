# Changelog

All notable changes to this SDK are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: [SemVer](https://semver.org/).

## [Unreleased]

## [0.1.0] - TBD
### Added
- Initial release: single verify, bulk verify (async job), job status + results, usage, ping.
- Typed models (both EmailZeno + Emailable-compatible fields) and typed exception hierarchy under `com.emailzeno.errors`.
- GET-only auto-retry with backoff; HTTPS-enforced base URL.
- `EmailZenoClient.Builder`, `waitForJob`, `verifyBulk` CSV convenience overload, `autoresponders()` namespace.
