# kisc

kisc is the Discord Rich Presence library of Davils for Kotlin on the JVM. It shows what a user does in an application
on their Discord profile — details, state, timestamps, images, a party, buttons — and delivers invitations to join or
spectate and requests to join, over the local IPC of the Discord client: a named pipe on Windows, a Unix domain socket
on Linux and macOS, Flatpak and Snap included. A presence finds Discord, greets it, keeps the latest activity in
step, reconnects with backoff when Discord quits or restarts and keeps to the update limit Discord asks for. It
reports through meters, spans and health in [kollect](https://github.com/davils-com/kollect), events on
[konfetti](https://github.com/davils-com/konfetti) topics and records of a [kheck](https://github.com/davils-com/kheck)
logger, connects through [Konnect](https://github.com/davils-com/konnect), is built on
[Kore](https://github.com/davils-com/kore) and is published under the [Apache License 2.0](LICENSE).

| Module | Artifact | What it holds |
|---|---|---|
| `kisc-core` | `com.davils:kisc-core` | The presence, activities, interactions, discovery, reconnects, meters, spans, health and events |
| `kisc-testing` | `com.davils:kisc-testing` | Test support: `FakeDiscord`, a Discord client in memory, and `RecordingPresence` |
| `kisc-bom` | `com.davils:kisc-bom` | One version for every module |

kisc requires Kotlin 2.4 or newer and JDK 25. kisc is not affiliated with or endorsed by Discord.

## Installation

kisc is published to the Davils repository, not to Maven Central:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        exclusiveContent {
            forRepository { maven("https://repo.davils.com/releases") }
            filter { includeGroupAndSubgroups("com.davils") }
        }
        mavenCentral()
    }
}
```

```kotlin
// build.gradle.kts
dependencies {
    implementation(platform("com.davils:kisc-bom:1.0.0"))
    implementation("com.davils:kisc-core")
    testImplementation("com.davils:kisc-testing")
}
```

On Windows, the named pipes of Konnect need their native library at runtime; Linux and macOS need nothing more:

```kotlin
dependencies {
    runtimeOnly("com.davils:konnect-ipc-core-windows-x86_64:1.2.1")
}
```

## Usage

Create an application in the [Discord Developer Portal](https://discord.com/developers/applications), upload the
images of its Rich Presence assets and take its application id:

```kotlin
val presence = discordPresence(scope, Dispatchers.IO) {
    application = ApplicationId("123456789012345678")
}
presence.start()

val editing = activity {
    details = "Editing Main.kt"
    state = "Workspace kisc"
    timestamps { start = Clock.System.now() }
    largeImage("logo") { text = "kisc" }
    button(label = "Repository", url = "https://github.com/davils-com/kisc")
}

when (val result = presence.show(editing)) {
    UpdateResult.Applied -> Unit
    UpdateResult.Deferred -> Unit
    UpdateResult.Superseded -> Unit
    UpdateResult.Closed -> Unit
    is UpdateResult.Rejected -> println("Discord refused the activity: ${result.error}")
}

presence.close()
```

`show` waits until Discord took the activity. While Discord is not running it answers `Deferred` and sends the
activity as soon as Discord is back; an update that a newer one replaced before it was sent answers `Superseded`.
`presence.state` tells where the connection stands, `presence.activity` what the application wants to show.

### Interactions

```kotlin
val presence = discordPresence(scope, Dispatchers.IO) {
    application = ApplicationId("123456789012345678")
    interactions = setOf(InteractionKind.Join, InteractionKind.JoinRequest)
}

presence.interactions.collect { interaction ->
    when (interaction) {
        is Interaction.Join -> joinGame(interaction.secret)
        is Interaction.Spectate -> spectateGame(interaction.secret)
        is Interaction.JoinRequest -> interaction.accept()
    }
}
```

An activity offers to join or spectate with its secrets: `secrets { join = "…" }`. Discord hands the secret of the
other user's activity to whoever accepts the invitation.

### Reconnects, discovery and limits

```kotlin
discordPresence(scope, Dispatchers.IO) {
    application = ApplicationId("123456789012345678")
    reconnect {
        backoff = exponential(initial = 1.seconds, maximum = 1.minutes).jittered(Jitter.Equal)
        maxAttempts = 10
        retryOn = { failure -> !failure.isPermanent }
    }
    discovery {
        indices = 0..3
        isSnapEnabled = false
    }
    updateLimit = 5
    updatePeriod = 20.seconds
}
```

A failure that trying again cannot cure, such as an application id Discord does not know, stops the presence by
default; `presence.state` then holds `ConnectionState.Stopped` with the failure.

### Observability

```kotlin
discordPresence(scope, Dispatchers.IO) {
    application = ApplicationId("123456789012345678")
    name = "editor"
    meters = registry
    events = bus
    tracer = tracer
    logger = logger
}
```

| Meter | Kind | Labels |
|---|---|---|
| `kisc.presence.connections` | counter | `presence`, `outcome` (`established`, `failed`) |
| `kisc.presence.updates` | counter | `presence`, `outcome` (`applied`, `superseded`, `deferred`, `rejected`, `closed`) |
| `kisc.presence.update.duration` | timer | `presence` |
| `kisc.presence.interactions` | counter | `presence`, `kind` |
| `kisc.presence.phase` | gauge | `presence`, `phase` — 1 for the current phase |
| `kisc.presence.rejected_streak` | gauge | `presence` |
| `kisc.presence.rejected_events` | counter | `presence` |

The rate limiter of kontinuity registers its own meters as `kisc.presence.<name>`. Events are `PresenceEvent`s on the
topic `kisc.presence`; spans are `kisc.connect`, `kisc.activity.update` and `kisc.interaction.reply`. A presence is a
kollect `HealthIndicator`: down while it is stopped or closed, degraded after `rejectionThreshold` rejected updates in
a row.

### Testing

`FakeDiscord` is a Discord client in memory that speaks the protocol on its own; set it as the transport of a
presence and steer it from the test:

```kotlin
@Test
fun showsTheActivity() = runTest {
    val discord = FakeDiscord(backgroundScope)
    val presence = discordPresence(backgroundScope, StandardTestDispatcher(testScheduler)) {
        application = ApplicationId("123456789012345678")
        transport = discord
        discovery {
            isStandardEnabled = false
            endpoint(discord.endpoint)
        }
    }
    presence.start()
    presence.state.first { state -> state is ConnectionState.Connected }

    presence.show(editing) shouldBe UpdateResult.Applied
    discord.activity.value shouldBe editing
}
```

`RecordingPresence` stands in for a presence in tests of code that uses one.

## Security

kisc treats everything that comes from Discord and the environment as untrusted; see [SECURITY.md](SECURITY.md) for
the scope and how to report a vulnerability.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and the binding rules in [AGENTS.md](AGENTS.md).
