# Security Policy

## Supported Versions

Security fixes are released for the latest minor version of the current major release.

| Version | Supported |
|---------|-----------|
| 1.0.x   | Yes       |

## Reporting a Vulnerability

**Do not open a public issue for a security problem.**

Report it privately through GitHub's
[private vulnerability reporting](https://github.com/davils-com/kisc/security/advisories/new),
or by email to development@davils.com.

Please include:

- the affected kisc version, module, operating system and JDK,
- a description of the impact — what an attacker gains,
- the steps to reproduce it, ideally as a minimal Kotlin snippet or test,
- any mitigation you are already aware of.

We acknowledge a report within three working days and agree on a disclosure date with you.

## Scope

kisc is a library: it runs with the privileges of the application that uses it. It talks to the Discord client of
the same user over a local connection and treats everything that arrives there as untrusted: frames, JSON, user
names, error messages, secrets of interactions, and the environment variables the endpoints are read from.

The following are **in scope**:

- a frame or a message that makes kisc use unbounded memory or CPU, hang, or crash with an unexpected exception,
- untrusted text from Discord or the environment that reaches a message, a log record, an event or a `toString`
  unescaped, so it can forge log lines or control a terminal,
- a join, spectate or match secret that appears in a `toString`, a log record or an event,
- a connection to an endpoint whose process runs as another user than the trust of the presence allows,
- an activity that passes validation although it breaks a documented limit.

The following are **not** vulnerabilities in kisc:

- a vulnerability in the JDK, the Kotlin standard library, `kotlinx.coroutines`, `kotlinx.serialization`, the
  Discord client or a Davils library kisc builds on — report those to the respective project,
- a malicious process of the same user that listens at a Discord endpoint; the operating system grants it the same
  rights as the application,
- what Discord shows to other users; kisc only sends what the application gives it,
- `kisc-testing` on a production class path; it is a fake by design.

## Known Limitations

- The Discord IPC protocol is not versioned beyond version 1 and Discord may change it without notice. kisc ignores
  fields it does not know and refuses messages it cannot read.
- A presence sends at most five updates per 20 seconds by default, as Discord asks; a faster limit may get the
  application rate limited by Discord.

## Verifying a Release

Releases are published to `https://repo.davils.com/releases` and signed with the release key of Davils; its
fingerprint is published in this section with the first release, so a consumer can pin it as a `trusted-key` in its
own `gradle/verification-metadata.xml`. A release also carries a signed build provenance attestation made by the
GitHub Actions run that built it:

```bash
gh attestation verify kisc-core-1.0.0.jar --repo davils-com/kisc --signer-repo davils-com/kotlin-workflow
```

Snapshots in `https://repo.davils.com/snapshots` are neither signed nor attested and are not meant for production.
