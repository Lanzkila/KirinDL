Trigger KirinDL Stable v3.2.7 visual-verification release (retry after CLI plugin path correction).
Release notes: release-notes/v3.2.7.md
Requested: 2026-12-25 (Asia/Kuala_Lumpur).
Purpose: Temporarily publish the current Home Stable update alert, shared release details dialog,
and KirinDL circular wave progress indicator for visual verification on an existing Stable install.
This is a temporary verification release and may be deleted after review if the UI is rejected.
The bundled plugin package import path is app/src/main/assets/kirin.
The yt-dlp CLI plugin search root is app/src/main/assets (parent of kirin).
Run all regression tests, Bilibili interrupted-transfer recovery tests,
APK package/version validation, signing verification, and SHA-256 generation before publishing.
