# JARVIS Android Port — Starter

This is the first Android-native adaptation layer for the existing Python JARVIS repository. It is a starter project, not a finished conversion of the desktop app.

## What this starter does
- Voice input using Android's speech-recognition service (tap-to-talk for the first milestone).
- Spoken replies using Android TextToSpeech.
- Online AI intent extraction through the Gemini REST API.
- Safe Android actions: launch an installed app, open a web search/URL, open the phone dialer, and open an SMS compose screen.
- Calls and texts are handed to Android's dialer/messaging app for the user to review and confirm; the app does not silently place calls or send messages.

## What is not ported yet
The existing Python project is a Windows/Linux desktop assistant, not an Android app. The README itself recommends Windows 10/11 and requires Python 3.10+, Docker, and Ollama. `requirements.txt` includes Windows-only packages (`pywin32`, `wmi`, `comtypes`, `pycaw`, `winotify`) and desktop automation (`pyautogui`, PyQt6 is used by the UI, Playwright/Selenium). The main runtime `Velar.py` imports Windows active-window monitoring, laptop controls, PyQt voice popup, and Ollama model prewarming.

The existing Gemini API key is only listed as an optional future/extension variable in `.env.example`; a repository-wide scan found no Python implementation that actually calls Gemini. The starter therefore adds a separate Android Gemini client rather than pretending the old AI brain already supports online Gemini.

## Build
1. Install Android Studio on a computer and open this `AndroidPort` folder as a project.
2. Let Gradle sync and install Android SDK Platform 35 if prompted.
3. In `AndroidPort/local.properties`, add your Gemini key on its own line:

   `GEMINI_API_KEY=YOUR_KEY_HERE`

   Keep this file private and never upload it to GitHub. Restrict the API key to your Android app in Google AI Studio / Google Cloud where supported. A key embedded in an APK can be extracted; a small private proxy is safer for a public release.
4. Build and install the debug APK on your phone.
5. Grant microphone permission. Tap **Speak to JARVIS** and try: “Open YouTube”, “Search Google for Free Fire sensitivity”, or “Call 9876543210”. Calls open the dialer; SMS opens the compose screen.

## Current limitations
- Tap-to-talk only. Always-listening wake-word/background microphone mode is a later milestone because Android background microphone execution is restricted and needs a foreground-service design.
- App launching works only for installed apps that expose a launch activity.
- Contact-name lookup, direct SMS sending, WhatsApp message automation, general screen tapping, and browser page interaction are not implemented yet.
- General screen interaction should be added with a narrowly scoped Android AccessibilityService only for user-requested assistive actions. Android documents this API for accessibility tools; it can inspect UI nodes and perform supported actions/gestures. See https://developer.android.com/guide/topics/ui/accessibility/service
- This starter is separate from the old Python runtime. Do not run `Velar.py` on Android and expect it to work.

## Planned port order
1. Android voice shell + online AI (this starter).
2. Native Android action adapter (apps, dialer, SMS composer, browser).
3. Explicitly enabled accessibility service for supported on-screen navigation.
4. Port memory and tool routing, replacing Ollama-specific calls with an online model provider.
5. Replace or redesign browser automation, WhatsApp integration, laptop controls, and Windows-only modules one by one.
