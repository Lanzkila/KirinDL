# KirinDL Repository Audit

Repository: `Lanzkila/KirinDL`

Audit workflow: `.github/workflows/kirindl-update-audit.yml`

## Purpose

This manual-only workflow checks repository integrity and Android regressions without creating Inbox notifications for every ordinary commit.

## Single-repository release flow

- `Lanzkila/KirinDL` is the only release repository. Stable and Pre-release releases both live here.
- Run `.github/workflows/android.yml` manually and choose **Pre-release** (the default) to publish a signed testing APK to this repository.
- Stable and Pre-release builds use the same `com.kirin.downloader` package ID and the same release signing configuration, so the test APK updates the installed app instead of installing a second app.
- In **About**, Stable Release Notes reads releases with GitHub's Pre-release flag off. Pre-release Notes reads releases with that flag on.
- The Stable app updater continues to offer Stable releases only.
- After phone testing succeeds, edit that same GitHub Release and clear **Set as a pre-release**. Do not rebuild or upload the APK again; the same release moves into Stable notes and becomes eligible for Stable updates.
- The existing `.github/triggers/release.trigger` path remains the Stable workflow trigger.

## Run the audit

Open GitHub Actions → **KirinDL Update Audit** → **Run workflow**.

The audit checks:
- Core Android project files and source syntax.
- Website pages, local links, permalink routes, and sitemap entries.
- The single-repository Stable/Pre-release filters and release workflow configuration.
- GitHub Actions YAML syntax.
- Kotlin formatting, Android lint, unit tests, and a Generic Debug compilation.

## Safety and limitations

- The audit does not sign, build, or publish Release APKs.
- It does not create or update GitHub Releases.
- Do not edit a release trigger to start the audit; use the audit workflow's manual dispatch.
- A passed audit covers the listed checks; it does not prove the absence of every runtime issue or replace phone testing.

## Useful links

- [Release workflow](../workflows/android.yml)
- [Repository](https://github.com/Lanzkila/KirinDL)
- [Audit workflow runs](https://github.com/Lanzkila/KirinDL/actions/workflows/kirindl-update-audit.yml)
