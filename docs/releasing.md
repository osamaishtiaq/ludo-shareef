# Sharing the game

## Web

Every push to `main` runs the rules tests and publishes the web game to
<https://osamaishtiaq.github.io/ludo-shareef/> (`.github/workflows/web.yml`). It takes a few minutes.
The repository's **Settings → Pages → Source** must be **GitHub Actions**.

## Android

```bash
./scripts/release.sh
```

It asks for the key's password and leaves a signed app in `dist/`, ready to send.

- **The key** is made on the first run, in `~/.ludo-shareef/`, outside the project. Back up the file and its password.
  Android only installs an update signed with the same key, so losing either means nobody can update the app.
- **For each update**, raise `versionCode` by one and set `versionName` in `android/build.gradle.kts` first.
- **A copy installed from Android Studio** is signed with a different key. Remove it before installing the signed one.
