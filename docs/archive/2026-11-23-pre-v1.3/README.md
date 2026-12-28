# Pre-v1.3 Documentation Snapshot — 2026-11-23

This directory preserves the authoritative source material used to produce VoiceNavigator UI/UX Design Specification v1.3. It exists so the documentation state can be audited and restored without reconstructing content manually.

## Snapshot identity

| Item | Value |
|---|---|
| Target project | `D:\Trong\2. My project\android-ui-ux` |
| Git branch at snapshot | `feature/survey-map-scaling-integration` |
| Git commit at snapshot | `a1ee8bfe1f0bc7a4e0d4a93d4b124f98a0e2be35` |
| HEAD subject | `Merge branch 'feature/android-ui-ux' into main` |
| Snapshot date | 2026-11-23 |
| New specification | `docs/ui-ux-design-specification-v1.3.md` |
| Existing specification files overwritten | **None** |
| Existing source/test/Python/data files modified by this task | **None** |
| Commit or push performed | **No** |

The working tree already contained pre-existing modified and untracked files before this documentation task. Those files were left unchanged. The v1.3 document and this archive are new untracked documentation additions.

## Original version locations

At the pre-edit documentation state, the repository did **not** contain consolidated v1.1 or v1.2 specification files. Those versions existed as prior specification/session outputs and were reconstructed for preservation here.

| Version | Original location before v1.3 | Preservation copy |
|---|---|---|
| **v1.1 specification** | Prior session output; not a repository file | `ui-ux-design-specification-v1.1.md` |
| **v1.2 revision package** | Prior session output; not a repository file | `ui-ux-design-specification-v1.2-revision-package.md` |
| **Product Decision Brief** | Conversation deliverable; not a repository file | `product-decision-brief-2026-11-23.md` |
| **Historical TalkBack review** | `docs/talkback-phase-2-independent-review.md` | `talkback-phase-2-independent-review.snapshot.md` |
| **New v1.3 specification** | New file: `docs/ui-ux-design-specification-v1.3.md` | `ui-ux-design-specification-v1.3.snapshot.md` |

The historical TalkBack review was copied for snapshot preservation and was not modified.

## SHA-256 manifest

| File | SHA-256 |
|---|---|
| `ui-ux-design-specification-v1.1.md` | `16949D2B10BCB1FC6EE2F66B89AF7A84EAF56669E31477302664D8679A6A4B8F` |
| `ui-ux-design-specification-v1.2-revision-package.md` | `43385F4F30AAF6BF6DF5E9B42A876BB0019AADEA52FEDF7E957CCB21AD41BEE4` |
| `product-decision-brief-2026-11-23.md` | `7B7F17E0ECBD5D5A547BE281ED87DDCD9B33686B55E0407CF287C7EF785C9606` |
| `talkback-phase-2-independent-review.snapshot.md` | `25C74888E5F5AFC6459A7E9B61940B39CAD68F348DD0D2B459B1EEA6F9E234FD` |
| `ui-ux-design-specification-v1.3.snapshot.md` | `44A33865D78E31DC342AD1F97D3FABF150FC70C0388997DEDF0838771FA02E14` |

The live v1.3 document has the same SHA-256 as the snapshot:

`44A33865D78E31DC342AD1F97D3FABF150FC70C0388997DEDF0838771FA02E14`

## Rollback procedure

### A. Return documentation to the exact pre-v1.3 state

No existing documentation file was overwritten, so rollback does not require restoring a modified file.

1. Delete the new file `docs/ui-ux-design-specification-v1.3.md`.
2. If an exact pre-edit directory listing is required, delete this snapshot directory `docs/archive/2026-11-23-pre-v1.3/` after confirming the v1.3 file is no longer needed.
3. Do not run `git reset`, `git clean`, `git checkout`, or other destructive Git commands against the pre-existing dirty working tree.
4. Verify that the pre-existing modified/untracked files remain untouched. The snapshot does not authorize changes to them.

### B. Restore a previous specification version

1. Copy the required archive file to the desired documentation location.
   - v1.1: `ui-ux-design-specification-v1.1.md`
   - v1.2: `ui-ux-design-specification-v1.2-revision-package.md`
   - Product Decision Brief: `product-decision-brief-2026-11-23.md`
2. Compare the restored file against the SHA-256 manifest above.
3. If the restored file is v1.3, use `ui-ux-design-specification-v1.3.snapshot.md`; its hash must match the live v1.3 hash above.

### C. Restore the historical review

`docs/talkback-phase-2-independent-review.md` was not modified. If a local copy is damaged, restore it from `talkback-phase-2-independent-review.snapshot.md` and verify the SHA-256 hash.

## Protection statement

A Git diff alone is not considered sufficient protection. This snapshot directory contains independent copies and hashes for every specification/decision artifact relevant to v1.3. The historical review document remains in its original location and is also preserved here.

Do not delete or rewrite these backup files merely to make them agree with a later specification. They are historical records.
