# KirinDL Repository Audit

Repository: `Lanzkila/KirinDL`

Audit workflow: `.github/workflows/kirindl-update-audit.yml`

## Purpose

This manual-only workflow checks repository integrity and Android regressions without creating Inbox notifications for every ordinary commit.

## Single-repository release flow

- `Lanzkila/KirinDL` is the only release repository. Stable and Pre-release releases both live here.
- To start a release build without pressing **Run workflow**, update exactly one channel trigger: `.github/triggers/prerelease.trigger` for Pre-release or `.github/triggers/stable.trigger` for Stable. The release workflow detects the changed file and selects the matching channel. Manual dispatch remains available as a fallback and defaults to Pre-release.
- The separate `.github/triggers/replace-apk-universal.trigger` starts **Replace APK Universal**. Set `action: replace`, select the existing `release_tag`, and update `requested_at` for each request. It rebuilds and replaces only that release's Universal APK, refreshes `SHA256SUMS.txt`, and preserves the existing release channel, notes and ABI-specific APK assets. The trigger is restricted to `main`; the current request is tied to the v3.2.8 app-icon update reaching `main`.
- The testing APK and its eventual Stable promotion keep the same `com.kirin.downloader` package ID and release signing identity, so the APK updates the installed app instead of installing a second app.
- In **About**, Stable Release Notes reads releases with GitHub's Pre-release flag off. Pre-release Notes reads releases with that flag on.
- The Stable app updater continues to offer Stable releases only.
- Preferred flow: build using `prerelease.trigger`, test the signed APK on the phone, then promote that same GitHub Release by clearing **Set as a pre-release**. Do not rebuild or upload the APK again for promotion. The separate `stable.trigger` remains available for an intentional direct Stable verification/build when explicitly required.
- All three files under `.github/triggers/` are intentional assistant controls. Never delete them as cleanup. Update only the trigger for the requested operation; the Universal replacement trigger is independent of Stable/Pre-release channel selection.

## Run the audit

Open GitHub Actions → **KirinDL Update Audit** → **Run workflow**.

The audit checks:
- Core Android project files and source syntax.
- Website pages, local links, permalink routes, and sitemap entries.
- The single-repository Stable/Pre-release filters, release workflow and Universal APK replacement workflow.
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

- [Universal APK replacement workflow](../workflows/replace-apk-universal.yml)
