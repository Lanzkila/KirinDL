# KirinDL Stable Repository Audit

Repository: `Lanzkila/KirinDL`

Audit workflow: `.github/workflows/kirindl-update-audit.yml`

## Purpose

This workflow performs repository-integrity checks and Android regression validation for the Stable repository. It is deliberately **manual-only** so ordinary commits, automated traffic updates, and release-note updates do not create repeated Inbox notifications.

## Run the audit

Open GitHub Actions → **KirinDL Update Audit** → **Run workflow**.

The workflow also checks:
- Core Android project files and source syntax.
- Website pages, local links, permalink routes, and sitemap entries.
- Stable release trigger presence and workflow YAML syntax.
- Kotlin formatting, Android lint, unit tests, and a Generic Debug compilation.

## Stable / Dev separation

- `Lanzkila/KirinDL` owns Stable releases and `.github/triggers/release.trigger`.
- `Lanzkila/KirinDL-Dev` owns Dev Pre-releases and `.github/triggers/prerelease.trigger`.
- The Stable repository must not contain the Dev trigger or the legacy `kirin-build-test.yml` Pre-release workflow.
- The Stable release workflow must never build or publish Dev APKs.
- In-app update and release-note UI may still link to the Dev repository. That shared app functionality is required so a Stable installation can opt into Dev updates.

## Safety

- The audit workflow does not sign, build, or publish Release APKs.
- It does not create or update GitHub Releases.
- Do not edit a trigger file to start this audit; use the workflow's manual dispatch instead.
- A passed audit is evidence for the checks listed above, not a guarantee that every runtime issue is absent.

## Useful links

- [Stable release workflow](../workflows/android.yml)
- [Dev repository](https://github.com/Lanzkila/KirinDL-Dev)
- [Stable repository](https://github.com/Lanzkila/KirinDL)
- [Audit workflow runs](https://github.com/Lanzkila/KirinDL/actions/workflows/kirindl-update-audit.yml)
