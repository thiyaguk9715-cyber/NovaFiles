# NovaFiles

**NovaFiles** is a clean, private, local-first Android file manager built with **Kotlin**, **Jetpack Compose**, and **Material 3 Expressive** — tuned for **Nothing Phone (3a)** (6.77" 120Hz AMOLED, Android 15/16).

- **No ads. No trackers. No subscriptions. No paid APIs.**
- **Zero `INTERNET` permission** — every scan, checksum, preview, archive, and restore runs 100% locally on your device.
- **Original code, branding, adaptive & monochrome icons, and layouts.**

## Features

- **Home**: Expressive storage dashboard ring, category tiles (Images, Videos, Audio, PDFs, Docs, Archives, APKs, Downloads), quick actions, favorites strip, and recent files.
- **Browse**: Real folder browsing across internal storage & mounted volumes, clickable breadcrumbs, live recursive search, sort (Name / Date / Size / Type, Asc / Desc), Grid / List toggle, hidden files toggle, multi-select floating toolbar, Copy / Move with conflict resolution (Keep both / Skip / Replace), Rename, Create folder, Share via `FileProvider`, and File Details with on-demand SHA-256 checksum.
- **Recycle Bin**: Safe soft-delete with JSON manifest preserving original paths, Restore / Restore all (with automatic collision renaming), and permanent delete / Empty bin with confirmation dialogs.
- **Tools**:
  - **Storage Analyzer**: Visual category breakdown bar + largest folders ranking.
  - **Large File Finder**: Configurable size threshold (10 MB – 500 MB) with bulk move to Recycle Bin.
  - **Duplicate File Finder**: 3-stage detection (exact byte size → partial 128 KB SHA-256 → full SHA-256) with smart *Keep newest* / *Keep oldest* selection.
  - **ZIP Archives**: Create ZIP archives, preview contents with sizes and compression ratios, search entries, extract all or single entry with **Zip Slip path traversal protection**.
- **Built-in Viewers & Media Playback**:
  - **Image Viewer**: Swipeable pager, pinch-to-zoom, double-tap zoom, share, details, and confirm delete.
  - **PDF Viewer**: Native `PdfRenderer` vertical page viewer with page counter and share.
  - **Video & Audio Player**: AndroidX Media3 (ExoPlayer) with play/pause, seek bar, ±10s skip, repeat-one toggle, and 0.5×–2.0× speed controls.
- **Themes & Settings**: System, Light, Dark, and **AMOLED True Black** modes, Android 12+ Material You dynamic color toggle, haptic feedback toggle, default view & threshold settings, thumbnail cache cleaner.

## Permissions

Only the minimum storage permissions required for a full-featured local file manager:
- `MANAGE_EXTERNAL_STORAGE` (Android 11+ / API 30+)
- `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` (legacy fallback for Android 8–10)

**No `INTERNET` permission.** Verified automatically on every CI build via `aapt2 dump permissions`.

## Building & Downloading the APK

1. Open the repository's **Actions** tab on GitHub.
2. Select the latest successful **Build & Verify NovaFiles APK** run.
3. Under **Artifacts**, download **NovaFiles-debug-apk**.
4. Extract `app-debug.apk` and install it on your Android device (allow "Install unknown apps" for your browser/file manager if prompted).

Local build:
```bash
./gradlew testDebugUnitTest assembleDebug
```

## Testing

All file-operation tests run safely inside isolated JUnit `TemporaryFolder` directories (`app/src/test/java/app/novafiles/`), covering:
- Formatting, filename validation, and extension classification
- Recycle Bin JSON manifest encoding/decoding (including quotes & Unicode)
- Listing, sorting, hidden files, search, folder creation, rename, copy/move conflict policies, self-move prevention, and SHA-256 details
- Recycle Bin trash, conflict-safe restore, permanent delete, and empty bin
- ZIP creation, preview, extraction, single-entry extraction, and Zip Slip attack blocking
- Storage category aggregation, large file filtering, and exact SHA-256 duplicate detection
