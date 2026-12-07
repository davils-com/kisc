# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 1.0.0 - 2026-12-07

The first version of kisc: the Discord Rich Presence library of Davils as an open source library under the Apache
License 2.0, for Kotlin on the JVM, built with Kreate 5.6.3 and Gradle 9.9.3 on Kore 3.1.0, Konnect 1.2.1, kollect
1.3.0, konfetti 1.2.1, kontinuity 1.4.0, Knot 2.1.0 and kheck 2.0.0 and published to `https://repo.davils.com`. The code
comes from the Discord module of an internal Davils project and builds on the Davils libraries that replace its common
modules: Konnect for the local connections, kontinuity for the backoff and the rate limiter, kollect for meters, spans
and health, konfetti for events, Knot for the host and the environment and kheck for logging.

### Added

- **`kisc-core`**: `discordPresence` and `DiscordPresence` with `show`, `clear`, `close`, the connection state and the
  wanted activity as `StateFlow`s and interactions as a `Flow`; `Activity` with its builder, validated against the
  limits of Discord; join, spectate and join request interactions with replies; discovery of the endpoints of
  Discord on Windows, Linux and macOS, Flatpak and Snap included; reconnects with a kontinuity `Backoff`, a limit of
  attempts and a retry predicate; the update limit of Discord through a sliding kontinuity rate limiter; meters, spans
  and health in kollect, events on the konfetti topic `kisc.presence` and records of a kheck logger.
- **Security**: frames bounded before they are read, unknown opcodes and oversized frames end the connection, text
  from Discord and the environment escaped through `SafeText`, secrets never shown.
- **`kisc-testing`**: `FakeDiscord`, a Discord client in memory that speaks the protocol on its own, and
  `RecordingPresence`.
- **`kisc-bom`**: one version for every module.
