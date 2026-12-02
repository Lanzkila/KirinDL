KirinDL Stable Test trigger
Publish requested: true
Target version: Next patch after the latest Stable release (resolved automatically).
Purpose: Build and verify a signed Stable APK for testing before promotion.
Validation: Run the offline Bilibili recovery/FFmpeg tests and selected Android
download regression unit tests before assembling and verifying the APK.
Channel: Publish the APK and SHA256 checksum directly to a GitHub Pre-release.
Do not upload APKs to GitHub Actions Artifacts.
After testing, trigger release.trigger to promote this same version to Stable
without rebuilding or replacing the tested APK.
