# KirinDL Repository Audit

Repository: `Lanzkila/KirinDL`

Audit workflow: `.github/workflows/kirindl-update-audit.yml`

## Purpose

This manual-only workflow checks repository integrity and Android regressions without creating Inbox notifications for every ordinary commit.

## Single-repository release flow

- `Lanzkila/KirinDL` is the only release repository. Stable and Pre-release releases both live here.
- To let the assistant start a build, update `.github/triggers/release.trigger`; this push automatically runs `.github/workflows/android.yml` and publishes a signed **Pre-release** testing APK. The workflow can also be run manually by a repository user. Pre-release is fixed as the only build channel.
- The testing APK and its eventual Stable promotion keep the same `com.kirin.downloader` package ID and release signing identity, so the APK updates the installed app instead of installing a second app.
- In **About**, Stable Release Notes reads releases with GitHub's Pre-release flag off. Pre-release Notes reads releases with that flag on.
- The Stable app updater continues to offer Stable releases only.
- After phone testing succeeds, promote that same GitHub Release in the release editor by clearing **Set as a pre-release**. Do not rebuild, re-sign, or upload another APK; the same release assets move into Stable notes and become eligible for Stable updates.
- The release workflow listens to one dedicated trigger file, `.github/triggers/release.trigger`, plus manual dispatch. This trigger exists to start the workflow when the assistant cannot press GitHub's **Run workflow** button. It only starts Pre-release builds; no separate Stable build trigger exists.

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
- Do not edit the release trigger to start the audit; use the audit workflow's manual dispatch.
- A passed audit covers the listed checks; it does not prove the absence of every runtime issue or replace phone testing.

## Useful links

- [Release workflow](../workflows/android.yml)
- [Repository](https://github.com/Lanzkila/KirinDL)
- [Audit workflow runs](https://github.com/Lanzkila/KirinDL/actions/workflows/kirindl-update-audit.yml)
