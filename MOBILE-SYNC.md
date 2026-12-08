# MyDouyin Mobile upstream sync

- `main` is the scheduler entry point; `mobile` is the actual mobile source and release branch.
- Every four hours, the Sync Upstream Mobile workflow checks the latest stable upstream Release tag (not unreleased main commits). It merges into `mobile` without force-pushing or importing upstream workflow changes, then explicitly dispatches Android Mobile Build for the merged commit.
- Merge conflicts block synchronization without overwriting phone adaptations. Existing signed releases remain available. Manually resolve the listed conflicts on `mobile` before retrying.
- Unchanged or previously attempted commits are skipped. Use Run workflow with `rebuild` enabled to retry a failed build. An existing `MOBILE_SIGNING_BUNDLE` remains the sole signing secret.
- App updates come only from dustweb/MyDouyin signed ARM64 mobile Releases. Version codes advance with the build workflow's run number.
