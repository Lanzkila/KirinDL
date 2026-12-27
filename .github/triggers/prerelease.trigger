Trigger KirinDL Pre-release build v3.2.8.
Release notes: release-notes/v3.2/v3.2.8.md
Requested: 2026-12-27 (Asia/Kuala_Lumpur).

Purpose:
- Build the merged KirinDL main branch containing Karaoke Tools, Lyrics Synchronizer, Subtitle Tools, and the v3.2.8 version metadata.
- Produce signed APK variants for phone testing using the existing KirinDL release signing identity.

Release channel: GitHub Pre-release only.
Never mark this release as Latest and do not publish a Stable release.

Run the configured release regression tests, Bilibili interrupted-transfer recovery tests,
APK package/version validation, signing verification, and SHA-256 generation.
Upload the signed APK variants and SHA256SUMS.txt directly to the GitHub Pre-release.
