# Chess Timer

Two-player chess clock for Android 7 and later. The release package is `com.prateekalakh.chesstimer`. The old preview has a different ID and separate settings.

## Local release

Use JDK 17, Android SDK Platform 37.0 and Build Tools 36.0.0. Set JAVA_HOME and ANDROID_HOME to the corresponding directories. From this checkout run

```sh
./gradlew testDebugUnitTest lintRelease assembleRelease
./sign-release.sh
```

The signed file is `app/build/outputs/apk/release/ChessTimer-release.apk`. The signing script reads a PKCS12 file named `chess-timer.p12` with alias `chess-timer` and a password file named `password` from CHESS_SIGNING_DIR (default `../.signing`). Keep both private and outside Git. Back up the key and password securely. Increase versionCode for each update and sign with the same key.

Version 1.1.0 certificate SHA-256 fingerprint

```
dc2178a96d25062749080a2893f832db885abe0b2fdbfd3f271e15981fecfc58
```
