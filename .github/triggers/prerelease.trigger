Trigger KirinDL Pre-release build v3.3.0.
Release notes: release-notes/v3.3/v3.3.0.md
Requested: 2027-01-01 (Asia/Kuala_Lumpur).

Purpose:
- Build the current main branch after the Settings indicator disablement was merged.
- Include the Download Center completed-entry swipe actions and bulk cleanup.
- Include App Icons and Settings Backup & Restore.
- Keep Settings new-item indicators and Mark all read disabled as documented.

Release channel: GitHub Pre-release only.
Do not publish as Stable or mark this release as Latest.

Run the configured release regression tests, Bilibili interrupted-transfer recovery tests,
APK package/version validation, signing verification, and SHA-256 generation.
Upload all five signed APK variants and SHA256SUMS.txt to the GitHub Pre-release.
