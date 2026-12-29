# Odisha Books Library

Original native Android application (`com.ajit.odishabookslibrary`) built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, OkHttp, Moshi, and Android's native `PdfRenderer`.

Designed for **self-uploaded educational PDFs** with full offline caching, optional SHA-256 verification, pinch-to-zoom PDF reading, bookmarking, and zero third-party textbook hardcoding.

---

## 1. Configure Your App

Open `app/src/main/java/com/ajit/odishabookslibrary/core/AppConfig.kt` and replace:

- `YOUR_GITHUB_USERNAME` → your GitHub username hosting `odisha-books-library-data`
- `YOUR_WHATSAPP_NUMBER` → your full international WhatsApp number (digits only, e.g. `919876543210`)

Users can also paste a different HTTPS `catalog.json` URL at runtime from **Library → Set Catalog URL** or **Info → Catalog Source → Edit URL**.

---

## 2. Create the Data Repository (`odisha-books-library-data`)

Create a public GitHub repository named:

```text
https://github.com/YOUR_GITHUB_USERNAME/odisha-books-library-data
```

Organize your files using this exact structure (starter templates are included under `starter-data-repo/`):

```text
odisha-books-library-data/
  catalog.json
  announcements.json          # optional
  pdfs/
    <category-slug>/
      <class-slug>/
        <subject-slug>/
          <chapter-or-book>.pdf
```

### Master Catalog URL

```text
https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/odisha-books-library-data/main/catalog.json
```

### Optional SHA-256 Checksum

To enable integrity verification when downloading a PDF, compute its lowercase SHA-256 hex digest and place it in the item's `"sha256"` field (leave `""` to skip checksum matching while still verifying non-empty size and `%PDF-` header):

```bash
sha256sum pdfs/syllabus/class-9/english/chapter-01.pdf
```

On macOS:

```bash
shasum -a 256 pdfs/syllabus/class-9/english/chapter-01.pdf
```

---

## 3. Offline Architecture & Privacy

- `catalog.json` (and optional sibling `announcements.json`) are validated strictly and cached locally in Room + DataStore so browsing works in Airplane Mode.
- Downloaded PDFs are saved strictly inside app-private storage (`context.filesDir/books/<id>.pdf`).
- Partial or corrupt downloads are deleted automatically and display a **Retry** control.
- Already downloaded files open directly via Android `PdfRenderer` without making any network check.
- Ad slots remain disabled by default (`AppConfig.ENABLE_AD_SLOTS = false`).

---

## 4. Free CI/CD Builds (GitHub Actions)

`.github/workflows/android-build.yml` automatically builds a **debug APK** on every push, pull request, or tag and uploads it as a downloadable workflow artifact.

### Optional Signed Release AAB

To also generate a signed **release AAB** on version tags (`v*`) or manual dispatch, add these GitHub Repository Secrets:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded upload keystore (`.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Upload key alias (default `upload`) |
| `KEY_PASSWORD` | Upload key password |

```bash
base64 -w 0 my-upload-key.jks
```
