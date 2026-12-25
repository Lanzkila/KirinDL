# KirinDL Repository Audit

Repository: `Lanzkila/KirinDL`

Audit workflow: `.github/workflows/kirindl-update-audit.yml`

## Purpose

This manual-only workflow checks repository integrity and Android regressions without creating Inbox notifications for every ordinary commit.

## Single-repository release flow

- `Lanzkila/KirinDL` is the only release repository. Stable and Pre-release releases both live here.
- To start a build without pressing **Run workflow**, update exactly one trigger file: `.github/triggers/prerelease.trigger` for Pre-release or `.github/triggers/stable.trigger` for Stable. The workflow detects which file changed and selects the matching channel. Manual dispatch remains available as a fallback and defaults to Pre-release.
- The testing APK and its eventual Stable promotion keep the same `com.kirin.downloader` package ID and release signing identity, so the APK updates the installed app instead of installing a second app.
- In **About**, Stable Release Notes reads releases with GitHub's Pre-release flag off. Pre-release Notes reads releases with that flag on.
- The Stable app updater continues to offer Stable releases only.
- Preferred flow: build using `prerelease.trigger`, test the signed APK on the phone, then promote that same GitHub Release by clearing **Set as a pre-release**. Do not rebuild or upload the APK again for promotion. The separate `stable.trigger` remains available for an intentional direct Stable verification/build when explicitly required.
- Both trigger files are intentional assistant controls. They let an assistant with limited GitHub UI access start the correct channel by committing one small file. Never delete either trigger as cleanup; update only the requested channel's trigger.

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
