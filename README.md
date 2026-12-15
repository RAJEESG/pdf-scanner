# PDF Scanner (Android)

Android document scanner app built with **Kotlin**, **Jetpack Compose**, and **Google ML Kit Document Scanner** (`play-services-mlkit-document-scanner`).

## Features
- **Auto Document Detection & Alignment**: Automatically detects document edges, crops, and corrects perspective (similar to Microsoft Lens / Copilot).
- **Multi-Page Scanning**: Scan up to 50 pages in a single session or import from gallery.
- **Image Enhancement**: Built-in filters (Clean, Grayscale, Color, etc.) without losing PDF quality.
- **Save to Downloads**: Saves the generated PDF directly to `Downloads/PDFScanner/`.
- **Share to WhatsApp**: One-tap sharing to WhatsApp (or WhatsApp Business), with a fallback to the Android Share Sheet.

## How to Build & Run
1. Open `C:\Users\LAPTOP\.gemini\antigravity\scratch\pdf-scanner-android` in **Android Studio** (Jellyfish or newer).
2. Let Gradle sync the dependencies.
3. Connect an Android phone (with Google Play Services) and click **Run**.
