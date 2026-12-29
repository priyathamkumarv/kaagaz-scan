# Kaagaz Scan

**Private scans, offline.** An independent, open-source Android document scanner and PDF toolkit. No account, ads, analytics, network permission or paid API. Built for Android 7.0+ (API 24).

## Features
- In-app rear camera capture with framing guide, autofocus and supported flash; import images with Android's file picker.
- Multi-page scan drafts, draggable four-corner perspective crop, suggested auto crop, rotate, color / grey / adaptive black-and-white cleanup, and page reorder.
- PDF creation, import, page viewer, merge and image-based compression. Original PDFs stay intact. Compression may remove selectable text/forms and saves a new copy only if smaller.
- Offline Tesseract English, Telugu or both OCR. Extract all pages, copy text, export TXT, and search saved title/OCR text. OCR text is saved locally as metadata; it is not embedded as a hidden searchable PDF text layer.
- App-private PDF library, rename, delete, export and Android share sheet. Export before uninstalling; app-private files are deleted when the app is uninstalled.

## Technology stack
- **Programming language:** Java 8 (Android application source).
- **User interface:** Native Android UI and Android SDK APIs; no WebView-based framework.
- **Build system:** Gradle with the Android Gradle Plugin (JDK 17+ for building).
- **Offline OCR:** Tesseract4Android, with English and Telugu language models.
- **PDF processing:** PDFBox-Android.
- **Minimum Android version:** Android 7.0 (API 24).

## Build
Install Android Studio (JDK 17+), Android SDK 35 and Gradle 8.9+. Clone this repository and run:

```bash
bash tools/fetch-models.sh
gradle :app:assembleDebug
```

Or open the project in Android Studio and sync/build. The Android SDK and open-source dependencies download at build time. The resulting APK includes both OCR models and runs offline. The app does not request INTERNET or storage permissions; camera permission is optional for photo import. No signing secrets are included. For release signing use your own private keystore.

## Privacy / limitations
Documents, draft pages and OCR output stay in app-private device storage. Android's system file picker and share sheet only expose selected documents when the user chooses them. No cloud sync or remote backend. Password-protected or malformed PDFs may not open. OCR accuracy depends on scan quality. Camera implementation uses Android's native rear-camera API. The app name is used for this independent project; no affiliation with any other scanning service is implied.

## License
MIT for the original app source. Third-party dependencies retain their respective licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

### Standalone Linux build
For environments without Gradle, install SDK Platform 35 and Build Tools 35.0.0, set ANDROID_SDK_ROOT and execute `bash tools/build-standalone.sh`. It fetches the pinned dependency versions, checks the OCR model hashes, compiles, packages and signs a local debug build. Use your own private signing key for a release; the original release key is never part of this repository.

### Testing
Use `bash tools/verify-apk.sh path/to/app.apk` for static package verification. For the host-side OCR smoke test, install Tesseract, Python Pillow with text shaping, and DejaVu Sans/Noto Sans Telugu fonts, then run `bash tools/test-ocr.sh`. Test actual camera capture, import, crop, save, PDF tools and OCR on an Android device or emulator before distributing a production release.
