# AGENTS.md

Binding rules for every agent and every person working in this repository. kisc is the Discord Rich Presence library
of Davils: activities with buttons, images, parties and secrets, join and spectate interactions, reconnects with
backoff, the update limit of Discord, meters, spans and health in kollect and events on konfetti topics, over the
local Discord IPC on the JVM, built on [Kore](https://github.com/davils-com/kore) and
[Konnect](https://github.com/davils-com/konnect). It is published under the Apache License 2.0 and is built to the
standard it is used for, with security first.

## Repository

| Module | Artifact | Purpose |
|---|---|---|
| `kisc-core` | `com.davils:kisc-core` | The presence, activities and their builders, interactions, discovery, reconnects, the protocol, meters, spans, health and events |
| `kisc-testing` | `com.davils:kisc-testing` | Test support: a fake Discord client that speaks the protocol in memory and a recording presence; never on a production class path |
| `kisc-bom` | `com.davils:kisc-bom` | The bill of materials |
| `build-logic` | - | One convention plugin per Kreate concern; they hold nothing but `plugins { }` and `kreate { }` |

The root package of a module is `com.davils.kisc.<module without kisc->`, such as `com.davils.kisc.core`, and its Java
module, named as `Automatic-Module-Name`, has the same name. The code is ported from the Discord module of an internal
Davils project. Konnect provides the local connections, kontinuity the backoff and the rate limiter, kollect meters,
spans and health, konfetti events, Knot the host and the environment and kheck logging. The protocol, the session and
the runtime live in the `internal` packages of `kisc-core`; nothing outside the module reaches them.

## Targets

Every module is a JVM library. Discord listens on a local IPC endpoint that only a desktop JVM reaches: a named pipe
on Windows, a Unix domain socket on Linux and macOS. `konnect-ipc-core` needs its native library on Windows; an
application adds `com.davils:konnect-ipc-core-windows-x86_64` or `-aarch64` at runtime.

## Verify

```bash
./gradlew check
```

Nothing is done until it is green: compilation with warnings as errors, Detekt with the Kreate rule set and
`allRules` over main and test sources, the unit tests, the integration test over a real Unix domain socket, Kover at
97 % of lines, branches and instructions, the API and semver check, the license header and changelog checks, every
Trivy scan, the standards audit and the assurance gate. `check` needs the network. The build runs on JDK 25.

## Code rules

The rules of Kore apply unchanged; the most important ones:

- **License header first**, byte for byte as in the existing files.
- **No comments.** Names, types and tests carry the intent.
- **KDoc on public API only**, with `@param`, `@return`, `@throws` and `@since`, stating behaviour on invalid input,
  limits, thread safety and security considerations.
- **No `else`**, at most two chained calls, at most two returns per function, one top-level type per file, no package
  for a single file.
- **No `!!`, no `lateinit`, explicit API, no public `data class`**; public values are immutable and write `equals`,
  `hashCode` and `toString` by hand.
- **No `Regex`.** Addresses of activities are checked by a hand-written scanner.
- **No library prefix.** `DiscordPresence`, `Activity`, `ApplicationId`; never `KiscActivity`.
- **Nothing global**: no singletons with state, no threads or timers of kisc's own. A presence runs in the scope and
  on the dispatcher it is given.
- **Shared building blocks first**: foreign code, such as the retry predicate of a reconnect policy, runs through
  `isolated` or `attempted` of Kore; random bits come from an `Entropy`, `SecureEntropy` by default.

## Presence rules

- **Discord is untrusted.** Every frame is bounded by `maxFrameSize` before a byte of it is read; a frame that is too
  large or has an unknown opcode ends the connection; a message that cannot be read is skipped; unknown fields are
  ignored.
- **No input in messages.** User names, error messages, reasons and endpoints are shown through `SafeText`; secrets
  are never shown, only `SafeText.REDACTED`; a log record names the type of a failure, never its message.
- **Limits before work.** `Limits` bounds activities, frames, endpoints, names and buffers. A new limit goes there.
- **A presence never throws out of its loop.** A failure ends a connection and is told through the state, events and
  meters; the reconnect policy decides what comes next.
- **Discord's own limits are kept.** At most `updateLimit` updates per `updatePeriod`, five per 20 seconds by default;
  an update that waits is superseded by a newer one.

## Tests

- Kotest `FunSpec` only, Kotest assertions only, no mocking library; fakes come from `kisc-testing`, `konnect-testing`
  or a `fixture`.
- Tests live in `src/unitTest/kotlin` in the package of the code they test; the test over a real socket lives in
  `src/integrationTest/kotlin`. A `fixture` folder holds at least two files.
- Virtual time through `runTest` and the time source of the test scheduler; `advanceUntilIdle` does not run the
  background scope, so a test lets background work run with a short `delay`.
- Property tests with adversarial generators for the framing and the codec; injection tests with the hostile
  fragments of `kore-testing` for everything that shows input.

## Build

- Every module applies exactly one plugin, `kisc.jvm-library`, `kisc.serialization-library` or `kisc.bom`, and declares
  nothing but its description and its dependencies.
- `kisc-core` applies the serialization compiler plugin for the data transfer objects of the protocol, which are
  `internal` and never part of the API.
- Dependencies are declared in `gradle/libs.versions.toml`. JetBrains libraries and the Davils libraries Kore, Konnect,
  kollect, konfetti, kontinuity, Knot and kheck may be added when needed; every other dependency needs the approval
  of a maintainer.
- After a dependency changes, refresh the locks and the verification metadata and review what changed:

  ```bash
  ./gradlew kreateResolveAndLockAll :build-logic:dependencies --write-locks --no-configuration-cache
  ```

  ```bash
  ./gradlew --write-verification-metadata pgp,sha256 --export-keys --no-configuration-cache check
  ```

- An `ignore` rule of the assurance gate has a reason, the exact module and an expiry no more than six months ahead.

## Davils internals

kisc opts into these `@DavilsInternal` declarations: `SafeText.text`, `SafeText.quoted`, `SafeText.REDACTED`,
`immutableList` and `immutableSet` of Kore and `delayBefore` of kontinuity. A new use is added here and to the table
of the `AGENTS.md` of the library that declares it.

## Public API

The `api/*.api` dumps are the contract. A deliberate change is recorded with `./gradlew kreateApiDump` and gets a
`CHANGELOG.md` entry. A breaking change needs a major version and a commit marked as breaking.

## Releases

The version lives in `gradle.properties`. Every build without a release tag is a `-SNAPSHOT`; a release is a tag
without a `v` on a commit of `main`, published to `https://repo.davils.com`, never to Maven Central.

## Git

Work on `develop`, release from `main`. Conventional Commits in English with the module as scope. Small commits, one
concern each. Commit only when asked. No `Co-Authored-By` trailer and no other attribution to tools or AI assistants.
