# KirinDL Release Notes

Release notes are grouped by the **major.minor** version so the root folder stays compact.

## Folder layout

```text
release-notes/
├── README.md
├── _TEMPLATE.md
├── v3.1/
│   ├── v3.1.0.md
│   ├── v3.1.1.md
│   └── ...
└── v3.2/
    ├── v3.2.0.md
    ├── v3.2.0.1.md
    └── ...
```

Each release keeps its own file. The first two version components choose the folder:

- `3.1.9` → `release-notes/v3.1/v3.1.9.md`
- `3.1.9.1` → `release-notes/v3.1/v3.1.9.1.md`
- `3.2.7` → `release-notes/v3.2/v3.2.7.md`
- `3.2.0.12` → `release-notes/v3.2/v3.2.0.12.md`
- `3.3.0` → `release-notes/v3.3/v3.3.0.md`

The **KirinDL Release** workflow reads the version from `buildSrc/src/main/kotlin/Version.kt`, then selects the matching file automatically. For a build-number release, it can use the corresponding three-component note as its base and update the heading.

The **Sync KirinDL Release Notes** workflow watches files inside these version folders. Editing a published version's note updates that GitHub Release description without rebuilding or replacing APK assets.

If release publishing is enabled and the required note is missing, empty, or has the wrong version heading, publishing stops.
