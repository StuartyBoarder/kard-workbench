# Publishing the libraries

The `:core:core`, `:core:pcsc` and `:core:android` modules are published to
Maven Central when a release tag is created:

| Artifact | Coordinates |
| --- | --- |
| Core | `io.github.stuartyboarder.kardworkbench:kard-workbench-core` |
| PC/SC reader | `io.github.stuartyboarder.kardworkbench:kard-workbench-pcsc` |
| Android NFC reader | `io.github.stuartyboarder.kardworkbench:kard-workbench-android` |

All three share the version in `gradle.properties`, which release-please keeps
in sync with the `vX.Y.Z` tag. Do not publish a version that is not tagged.

## Release workflow

The `Release` workflow publishes the libraries after tag verification and
independently of the app packaging workflows. It requires these repository secrets:

- `MAVEN_CENTRAL_USERNAME` — Central Portal user token name
- `MAVEN_CENTRAL_PASSWORD` — Central Portal user token password
- `MAVEN_CENTRAL_SIGNING_KEY` — ASCII-armored GPG private key, with the header,
  footer and line breaks removed
- `MAVEN_CENTRAL_SIGNING_KEY_ID` — GPG key id
- `MAVEN_CENTRAL_SIGNING_KEY_PASSWORD` — GPG key passphrase

Use a [Central Portal token](https://central.sonatype.org/publish/generate-portal-token/),
not the account password. The key must be published to a public keyserver as
required by Maven Central.

## Local verification

You do not need credentials to check the generated publications:

```sh
./gradlew publishToMavenLocal
find ~/.m2/repository/io/github/stuartyboarder/kardworkbench -name '*.pom' -print
```

Check that each POM has the expected artifact id, version, MIT licence, SCM URL
and developer, and that the platform adapters depend on `kard-workbench-core`.

## Publishing manually

Manual publishing is only for recovering a failed release. Provide the same
values as Gradle properties or environment variables prefixed with
`ORG_GRADLE_PROJECT_`, and enable signing explicitly:

```sh
ORG_GRADLE_PROJECT_mavenCentralUsername='token-username' \
ORG_GRADLE_PROJECT_mavenCentralPassword='token-password' \
ORG_GRADLE_PROJECT_signAllPublications=true \
ORG_GRADLE_PROJECT_signingInMemoryKey='...' \
ORG_GRADLE_PROJECT_signingInMemoryKeyId='...' \
ORG_GRADLE_PROJECT_signingInMemoryKeyPassword='...' \
./gradlew publishAndReleaseToMavenCentral
```

`publishToMavenCentral` uploads without triggering the final release, which
must then be completed in the
[Central Portal](https://central.sonatype.com/publishing/deployments).
`publishAndReleaseToMavenCentral` publishes automatically. Maven Central can
take 10–30 minutes to make a new version available.
