# nextcloud-kt

Kotlin Multiplatform client for Nextcloud APIs.

Targets: Android, JVM, iOS (arm64, x64, simulator arm64).

Covered so far:
- Login Flow v2 (browser login that returns an app password)
- Notes app API (list, delta sync, create, update, delete, trashed notes)
- Trash bin (list, download, restore, delete, empty) over WebDAV
- Current user profile and avatar

API docs: https://dshatz.github.io/nextcloud-kt/

## Install

```kotlin
commonMain.dependencies {
    implementation("com.dshatz.nextcloud:nextcloud-kt:<version>")
}
```

## Usage

```kotlin
// 1. Log in
val loginFlow = LoginFlow(userAgent = "My App")
val challenge = loginFlow.start(ServerUrl.parse("cloud.example.com"))
openBrowser(challenge.loginUrl)
val credentials = challenge.awaitCredentials()
loginFlow.close()

// 2. Call APIs
NextcloudClient.create(credentials, userAgent = "My App").use { client ->
    val me = client.user.current()
    val notes = client.notes.list()
    client.notes.create(NoteDraft(title = "Hello", content = "From Kotlin"))

    val trashed = client.notes.trashed()
    client.trash.restore(trashed.first().item)
}
```

`userAgent` is what the user sees in Nextcloud's list of connected devices.

## Development

```
./gradlew :nextcloud-kt:jvmTest :nextcloud-kt:testAndroidHostTest   # unit tests
./gradlew :nextcloud-kt:integrationTest                              # needs Docker; starts a Nextcloud container
./gradlew :nextcloud-kt:dokkaGenerate                                # docs in nextcloud-kt/build/dokka/html
```

## Releasing

Publishing a GitHub release tagged `vX.Y.Z` (or `X.Y.Z`) publishes version `X.Y.Z` to Maven Central and
deploys the docs to GitHub Pages.

Repository secrets: `MAVEN_USERNAME`, `MAVEN_PASSWORD` (Central Portal user token), `GPG_PRIVATE_KEY`
(ASCII-armored, no passphrase).

## License

Apache License 2.0
