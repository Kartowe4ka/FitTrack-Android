# Homework 7 — Revision conflict and server snapshot fix

This is the follow-up to the teacher's review of `hw-07-v2`. The old repository
stopped after a revision conflict and merged every GET response by appending
server objects to local objects. Thus stale or remotely deleted clean records
remained visible indefinitely.

## Correct synchronization

1. Local upsert or delete is durably stored **before** the HTTP request.
   Deletes remain in a persistent tombstone until the server confirms DELETE.
2. A GET is authoritative for **clean** local objects: an outdated clean object
   disappears and an edited server object replaces its earlier local version.
3. Pending local upserts/tombstones are retained through GET and app restart;
   a remote copy cannot overwrite an unsent local change or restore a deleted card.
4. All HTTP mutation requests share a revision protected by a Mutex.
5. On `400 unsynchronizedData` (or `409`), GET obtains the new revision and
   the pending operation is actually retried. There is at most one retry per
   synchronization pass, so a recurring conflict is surfaced to the UI instead
   of looping forever.
6. A local version counter stops an older response from acknowledging a newer
   edit to the same workout.
7. Cached state is persisted in one atomically replaced JSON snapshot containing
   workouts, pending flags, tombstones, and local versions. A legacy
   `workouts.json` is imported once, as pending upserts. Room is added only in
   homework 8, not in this version.

## Reproduction without an API token

`WorkoutRepositorySyncTest.kt` uses a fake implementation of `CourseBackend`:

- creates a revision conflict and asserts exactly two POST attempts and two GETs;
- deletes/updates a CLEAN workout remotely and checks the local list follows GET;
- simulates an HTTP outage, saves a local edit and tombstone, restarts the cache,
  then verifies that the edit uploads and the tombstone isn't resurrected;
- tests repeated conflicts stop after one retry without losing pending data;
- confirms new offline workouts survive an empty server snapshot and upload.

Run from the checked-out `hw-07-v3` project:

```powershell
$env:GRADLE_USER_HOME = "C:\Android\GradleHome"
$env:ANDROID_HOME = "C:\Android\Sdk"
.\gradlew.bat --no-daemon --max-workers=1 testDebugUnitTest assembleDebug
```

**Limit:** live requests to the teacher's API still require a Bearer token and
have not been verified by the fake-backend tests.
