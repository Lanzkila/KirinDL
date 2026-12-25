Trigger KirinDL Pre-release build for phone testing.
Release notes baseline: release-notes/v3.2.7.md
Requested: 2026-12-25 (Asia/Kuala_Lumpur).
Retry: Re-run after restoring the original dual-channel assistant trigger workflow.
Purpose: Verify Home update alert visibility, release details, in-app APK download,
and the KirinDL circular wave progress indicator before Stable promotion.
Publish as GitHub Pre-release only; never mark this build as Latest.
Run the release workflow regression tests, Bilibili interrupted-transfer recovery tests,
APK package/version validation, signing verification, and SHA-256 generation.
