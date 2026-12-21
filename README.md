# Suno Studio

Android AI music creation app (Persian + English).

## Current foundation
- Native Android app using Kotlin and Jetpack Compose.
- Dark violet/pink music-creation interface.
- Prompt, style, language, vocal mode and track title controls.
- GitHub Actions builds a debug APK artifact.

## Important: generation engine
The current app is a UI and Android project foundation. It does **not** generate audio yet. Real text-to-song and singing require connecting a licensed cloud music-generation provider through a secure backend. Provider credentials must stay on the server and must never be embedded in the APK. No provider/API key has been configured yet.

## Build
Run `gradle assembleDebug` with JDK 17 and Android SDK 35.
