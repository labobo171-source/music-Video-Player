# Suno Studio

Android AI music creation app (Persian + English).

## Free music engine

- Uses the official public **ACE-Step 1.5** Hugging Face ZeroGPU Space inside an Android WebView screen.
- No paid API key or subscription is embedded in the app.
- Hugging Face currently documents a **5-minute daily GPU quota for free signed-in accounts** and 2 minutes for unauthenticated use on ZeroGPU. Queue availability and actual generation time are controlled by Hugging Face and can change.
- The model runs remotely; it does not run on the phone. Sign in to Hugging Face inside the engine screen if you want the free-account quota.
- Generated audio can be downloaded from the embedded engine and then imported into the Suno Studio library.

## Important limitations

- The engine UI is embedded in Suno Studio, but the official Space controls inference, login, and quota. The app does not bypass Hugging Face limits.
- The current native prompt/style fields are not yet passed directly into the Space's internal generation form. Generation is performed in the embedded ACE-Step screen.
- The free public Space can be busy, paused, changed, or have its quota policy updated by its operator.
- The app does not contain a private server or any secret API token.

## Build

Run `gradle assembleDebug` with JDK 17 and Android SDK 35.
