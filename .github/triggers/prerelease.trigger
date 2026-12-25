Trigger KirinDL Pre-release rebuild for phone testing.
Release notes baseline: release-notes/v3.2.7.md
Requested: 2026-12-25 (Asia/Kuala_Lumpur).
Retry: Rebuild the missing Pre-release after the release entry was removed.
Purpose: Restore the new KirinDL test release for Home update alert visibility,
release details, in-app APK download, and the KirinDL circular wave progress indicator.
Publish as GitHub Pre-release only; never mark this build as Latest.
Run the release workflow regression tests, Bilibili interrupted-transfer recovery tests,
APK package/version validation, signing verification, and SHA-256 generation.
