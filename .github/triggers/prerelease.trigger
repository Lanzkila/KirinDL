Trigger KirinDL Pre-release build v3.2.7.1.
Release notes: release-notes/v3.2/v3.2.7.1.md
Requested: 2026-12-25 (Asia/Kuala_Lumpur).

Purpose:
- Rebuild the current KirinDL follow-up version after the Download Center layout and
  social-media preview updates have been committed.
- Include the prepared shared app-update dialog and Home Stable-update behavior.

Release channel: GitHub Pre-release only.
Never mark this release as Latest and do not publish a Stable release.

Run the release regression tests, Bilibili interrupted-transfer recovery tests,
APK package/version validation, signing verification, and SHA-256 generation.
Upload the signed APK variants directly to the GitHub Release.
