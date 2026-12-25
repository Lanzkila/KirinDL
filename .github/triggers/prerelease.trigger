Trigger KirinDL Pre-release v3.2.7 verification build (retry after CLI plugin search-root correction).
Release notes baseline: release-notes/v3.2.7.md
Requested: 2026-12-25 (Asia/Kuala_Lumpur).
Purpose: Test Home update alert visibility, release details, in-app APK download,
and the KirinDL circular wave progress indicator before any Stable promotion.
Publish as GitHub Pre-release only; never mark this build as Latest.
Bundled plugin package import path: app/src/main/assets/kirin.
yt-dlp CLI plugin search root: app/src/main/assets (parent of kirin).
Run the release workflow regression tests, Bilibili interrupted-transfer recovery tests,
APK package/version validation, signing verification, and SHA-256 generation.
