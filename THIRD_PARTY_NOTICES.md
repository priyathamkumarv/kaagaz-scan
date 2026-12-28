# Third-party components

Kaagaz Scan application source: MIT. The following independently licensed components are used in the app distribution:

| Component | Version / source | License |
|---|---|---|
| [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android) | 4.9.0 | Apache-2.0 |
| [Tesseract](https://github.com/tesseract-ocr/tesseract) | Native engine bundled by Tesseract4Android | Apache-2.0 |
| [tessdata_fast](https://github.com/tesseract-ocr/tessdata_fast) | eng, tel language data; checksums in tools/fetch-models.sh | Apache-2.0 |
| [PDFBox-Android](https://github.com/TomRoush/PdfBox-Android) | 2.0.27.0 | Apache-2.0 and included notices |
| [Bouncy Castle](https://github.com/bcgit/bc-java) | bcprov/bcpkix/bcutil 1.72, PDFBox dependency | MIT-style |
| [AndroidX Annotation](https://developer.android.com/jetpack/androidx/releases/annotation) | 1.3.0 | Apache-2.0 |

The native engine also includes Leptonica (BSD-2-Clause), libjpeg-turbo (IJG/BSD/zlib notices), and libpng (PNG license), licensed by their respective authors. Copies of the license texts and notices are included in app/src/main/assets/licenses. Third-party code, model weights, and assets retain their own licenses. No third-party source is claimed as Kaagaz Scan code.
