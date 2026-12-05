# Third-Party Material

No published artifact of kisc contains third-party code.

The opcodes, commands, events, close codes and field names of the Discord IPC protocol follow the public
documentation of Discord's RPC and Rich Presence. They are facts about a protocol, not copied material. Discord is a
trademark of Discord Inc.; kisc is not affiliated with or endorsed by Discord.

The build and the tests depend on libraries under their own licenses; `gradle/verification-metadata.xml` records
each of them, and the Trivy license scan of `./gradlew check` checks them.
