# DJ Mixer

Android DJ mixing app prototype using Kotlin, Jetpack Compose and two independent Media3 ExoPlayer decks.

## Current implementation
- Select multiple local audio files through Android's Storage Access Framework.
- Load and control two independent decks.
- Real simultaneous playback on both decks.
- Crossfader and master level control.
- AI Auto Mix workflow: automatically starts the first track, prepares the next deck, and performs a timed volume crossfade near the end of the current track; then queues the next item and repeats.
- GitHub Actions builds a debug APK and publishes it as an artifact.

## Build
Run `gradle assembleDebug` with JDK 17 and Gradle 8.9, or run the **Build DJ Mixer APK** workflow in GitHub Actions.

## Important
The current Auto Mix engine performs real dual-player playback and crossfades. It does not yet claim machine-learning track understanding, beat-grid/BPM detection, harmonic key matching, or phrase-aware transitions. Those DSP analysis features are the next development stage.
