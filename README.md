# Life Reimagined

A personal Android app that keeps your whole life in one calm place, and helps you spend less time on screens.

## Install

Open the [latest release](https://github.com/l1tjais/Life/releases/latest) on your phone and tap the `.apk` file. After that, the app updates itself.

## How it's built

- Kotlin and Jetpack Compose, Android 8 and newer.
- Every push to `main` builds a new version and publishes it as a GitHub release (`.github/workflows/publish.yml`). The release text comes from `release-notes.md`.
- The app checks the latest release on start, downloads it in the background and offers a one-tap update.
- The signing key is kept out of the repo. GitHub Actions reads it from the `LIFE_SIGNING_KEY` secret (the key file in base64), so every build is signed the same way and updates install over the old version.
