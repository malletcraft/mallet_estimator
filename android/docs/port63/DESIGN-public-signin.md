# DESIGN-public-signin — the public copy's Google sign-in, its waiting pages and the STAGE identity

S2 APK, port 63. Written 19 Dec 2026 (IST) with the build it describes. **Built, phone side only; not yet on Play,
not yet on a phone, and `:app` not yet compiled** (no Android SDK where it was written: CI compiles it). The S5 QUOTE
side has been on stage since 19:02 IST, 19 Dec 2026 (`mcft-interior-estimate` `5a3b014`); its contract is
`mcft-interior-estimate` `docs/public-signin.md`, and this file only says what the phone does with it. That side
answers **503** until Amit has made the stage Google sign-in client and set `GOOGLE_CLIENT_ID` in Cloudflare (see
"Google setup" below); until then the phone says so in one calm line and keeps working.

**This is the STAGE slice only** (Amit's answer, 19 Dec 2026: "Stage slice only", and "I want at least 10 % usage
remaining after this work"): the stage identity, Google sign-in, the sign-in and waiting pages, and the gate for
sending. The public (prod) copy is defined in the build and published by nobody; what is owed is listed at the end.

**Since then**, each in its own dated place: the send to S5 QUOTE (§24, 21 Dec 2026); the `apk` job's Play bundle
became the prod identity (21 Dec 2026, noted in §3); Google Play's in-app update in both public copies and the stage
copy's own place on Play (§25, 22 Dec 2026).

Every choice below is a numbered heading, so source comments and tests can say §N, "choice N" or #N. All are Claude's
and his to turn round.

- `APP/` = `android/app/src/main/kotlin/com/malletcrafts/interiorestimate/`, `PANO/` =
  `android/pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/`, `TEST/` the same under `src/test`,
  `GOOGLE/` = `android/app/src/google/kotlin/com/malletcrafts/interiorestimate/`, `NOGOOGLE/` the same under
  `src/nogoogle`.
- Pictures Amit approved as drawn ("Pictures approved", 19 Dec 2026): `docs/s2-proposals/2026-12-19-public-release/`
  (P1–P7 and its `NOTES.md`), in `mcft-workspace`. Every word on them is a placeholder, not a decision (its NOTES §3).
- Switch: `BuildConfig.PUBLIC_SIGNIN`, true only for a build made with `-PappEnv`. With it off, nothing in this note
  is on the screen and the app is the one before this slice.

## 0. Amit's words

15 Dec 2026, on a voice call (copied word for word; speech recognition may have misheard): "anyone having Play Store
account will download, will install his app using his Google ID, will sign into the app using his own Google ID, but
when the images needs to be synced to the court application of MCFT, the MCFT factory staff or office staff will
authorize them"; until then such a user "should be able to export share directly from the app with the export
functionality".

19 Dec 2026: "make this apk to general availability to play store with mandatory login with google sign in if they
wish to push data to our s5 quote. only first 20 user are allowed to push data once allowed"; his answers "Staff
approve each", "Organisation account", "Separate app id, internal only", "Pictures only now". Then, on this slice:
the seven pictures approved, "Stage slice only".

So: Google sign-in exists only to ASK for sync. The app, the export and Share work without it. Nothing leaves the phone
until staff approve the person, and the first 20 places are counted by S5, never by the phone.

## 1. The identity is chosen by a Gradle property, `-PappEnv`, not by product flavors

The pictures' note said "two flavors of one build". One source tree and one build file stay; only the mechanism is
different. A product flavor renames every variant and output path (`apk/debug/app-debug.apk`,
`apk/release/app-release.apk`, `bundle/release/app-release.aab`), and the publish steps of `android-app.yml` read
those paths by name. With a property, a build that does not pass `-PappEnv` has today's application id, label,
address, authority and libraries, so the Play build cannot change by accident. `-PappEnv` is `stage` or `prod`; any
other value stops the build at once ("appEnv must be stage or prod").

## 2. What each identity is

| | default (no `-PappEnv`) | `stage` | `prod` |
|---|---|---|---|
| application id | `com.malletcrafts.interiorestimate` | `com.malletcrafts.interiorestimate.stage` | `com.malletcrafts.interiorestimate` |
| launcher label | MCFT Interior Estimate | Mallet Estimator (Stage) | Mallet Estimator |
| `BuildConfig.WEB_URL` | `https://stage.estimate.woodugift.com` | the same | `https://estimate.woodugift.com` |
| `PUBLIC_SIGNIN` | false | true | true |
| Google libraries | none | yes | yes |
| built by CI | the `apk` job (its APKs: `android-latest`, the sideload) | the `stage` job (an APK artifact, and a bundle for its own Play listing — §25) | the `apk` job (the Play bundle, since 21 Dec 2026) |

The default build keeps talking to stage, as it did. Production keeps today's application id on purpose: it is the
listing that becomes the public app, and Amit's "Separate app id, internal only" is the stage copy. The production
address is spelled ONCE in `build.gradle.kts`, behind `appEnv == "prod"`, so a stage copy cannot reach production
("Stage always talks to stage, prod to prod"); a test pins that it appears once and where.

## 3. CI builds the stage copy in a job of its own

`.github/workflows/android-app.yml` gains a second job, `stage`, after `apk`. The `apk` job — tests, debug and release
assemble, the `android-latest` release, the Google Play internal upload (`packageName:
com.malletcrafts.interiorestimate`), the Drive channel — is not touched and builds WITHOUT `-PappEnv`, so a push gives
Play exactly what it gave before, and a stage app cannot land on the production-id listing (nothing that uploads
builds it, and Play would refuse the package name anyway). (Since 21 Dec 2026 the bundle that job sends to Play is
the prod identity, `-PappEnv=prod`; its APKs are still built without `-PappEnv`.)

The `stage` job has `permissions: contents: read`, runs `gradle -PwithApp -PappEnv=stage :app:assembleDebug`, and
uploads the APK as the workflow artifact `mcft-estimator-stage-apk` (30 days). It has no release and no Drive step.
It is a job of its own because `apk` publishes what
matches `mcft-interior-estimate-*.apk` in the repo root (to the rolling `android-latest` release, on `main`), and a
second APK built inside that job could be swept into it. The stage APK is signed with `signingConfigs.debug`, the
committed sideload keystore (its SHA-1 is in "Google setup"). As first built it did not run `:pano:test`: `apk` does,
on the same push.

As first built (19 Dec 2026) the job published nothing: no Play step, no keystore, and one secret,
`GOOGLE_WEB_CLIENT_ID` (§5). Since 22 Dec 2026 it also builds a signed bundle of the stage copy and has ONE Play step,
to the stage copy's own listing and behind a switch — and so it runs `:pano:test` itself, before the key is
unpacked, because the two jobs do not wait for each other — §25.

## 4. The FileProvider authority follows the application id

Android refuses two apps that declare the same provider authority on one phone, and the stage copy has to sit beside
today's app. The authority was a literal in the manifest and in `MainActivity.kt` and `PlanExport.kt`; the manifest
now says `${applicationId}.fileprovider` and Kotlin reads `AppIdentity.FILE_AUTHORITY`
(`BuildConfig.APPLICATION_ID + ".fileprovider"`). For the default and prod builds that is the same string as before,
so Share and the export keep working. `AlbumPageTest`'s pin that read the literal now reads
`AppIdentity.FILE_AUTHORITY`, and a test fails if any other file spells the authority again.

## 5. The Google web client id comes from a property or the environment and is never committed

`GOOGLE_WEB_CLIENT_ID` is read from the Gradle property or the environment variable of that name, only for a public
copy, and must match `[A-Za-z0-9._-]*`; it lands in `BuildConfig.GOOGLE_WEB_CLIENT_ID`. Empty is allowed and is the
default: the welcome page then greys "Continue with Google" and says Google sign-in is not set up in this build yet,
and that the app still works — so the stage APK can be built and tried before Amit's setup. A web client id is not a
secret, but it is not committed either: CI takes it from a GitHub secret of that name, and a test walks `app/src`,
`build.gradle.kts` and the workflow for anything shaped like one.

## 6. The two calls carry the Google token as a Bearer header, through the request helper that is already there

S5's two routes want `Authorization: Bearer <Google ID token>`. `AsIsUpload.authorized` already turns an `auth` string
into the header for the staff calls; it gains ONE branch — an `auth` that starts with `Bearer ` becomes the header as
given — and nothing else about it changes. `PublicApi.signin` and `PublicApi.me` (`APP/PublicSigninClient.kt`) are
the only callers, to `BuildConfig.WEB_URL` plus `/api/public/signin` and `/api/public/me`, on `Dispatchers.IO`. They
never throw (no network is `Verdict.Offline`) and log only an exception's message, never the token.

## 7. The rules live in `:pano`, the screens in `:app`, the proof in `:pano`'s tests

`PANO/PublicSignin.kt` is what S5's answer MEANS: `Status`, `Verdict` (and `verdict(...)`, which reads a status or an
error only when S5 gave one), `next`, `phase`, `canSend`, `masked`, `banner`, `rows`, `message`, `stamp`. It is plain
Kotlin and the only part that can run where this was written. `APP/PublicSigninClient.kt` (the two calls and
`PublicSigninState`), `APP/PublicSigninUi.kt` (pages, banner, drawer rows), the two `GoogleIdentity.kt` and
`AppIdentity.kt` need the Android SDK. `TEST/PublicSigninTest.kt` is 18 tests: 11 on the logic and 7 that pin the
source (identity, libraries, CI, the one switch in `MainActivity`, the client, the Google file, manifest and backup).

## 8. "Sign in with Google" lives in ONE file that exists twice

`GoogleIdentity.kt` is the only file that imports `androidx.credentials` or `googleid`. It exists as
`GOOGLE/GoogleIdentity.kt` (real) and `NOGOOGLE/GoogleIdentity.kt` (a stub with the same two functions, which answers
`Unavailable` and does nothing). `build.gradle.kts` adds exactly one of the two as a main source directory: the real
one for a public copy, the stub otherwise. So today's Play build carries no Google library and no new code path; only
`-PappEnv` pulls in `androidx.credentials:credentials:1.3.0`, `credentials-play-services-auth:1.3.0` and
`googleid:1.1.1`, each declared once. The versions are Claude's choice and uncompiled: CI is the first compile.

## 9. Credential Manager: silent first, the chooser only after a tap, a token asked for every time and never kept

Credential Manager is Google's current API (the older Google Sign-In client is deprecated). `idToken(context,
serverClientId, silent)` has two modes: `silent` uses `GetGoogleIdOption` limited to accounts already authorised for
the app (`setFilterByAuthorizedAccounts(true)`, auto-select) and shows no screen; otherwise
`GetSignInWithGoogleOption` shows Google's own chooser, which only a tap may cause. `PublicSigninState.token` asks
silently first for "Send to MCFT" and "Check again" and falls back to the chooser only when that gives nothing;
"Continue with Google" goes straight to the chooser. A Google ID token lasts about an hour, so one is asked for on each
call, held in a local variable, passed to that one call, and never written to preferences, a file or the log. The
answer is the sealed `GoogleResult` (`Token`, `Cancelled`, `Unavailable`), kept OUT of the two Google files so the
screens compile the same against either: `Cancelled` shows nothing (the person backed out), `Unavailable` shows one
line and logs only the exception's class name. No token is ever requested without a tap.

## 10. "Continue with Google" learns who the person is and asks S5 nothing

Three buttons, three meanings. **Continue with Google** (welcome page, drawer) runs the chooser and keeps the e-mail;
no S5 call. **Send to MCFT** (the banner) is `POST /api/public/signin`: S5 records the request as pending, once,
however many times it is tapped. **Check again** (waiting page) is `GET /api/public/me`, which writes nothing. So
signing in alone never puts a person on S5's list: Amit's "if they wish to push data" is a second, deliberate tap. The
same Google account keeps its last status and date; a different one starts afresh.

## 11. Which page S5's answer opens

| What the phone knows | What it shows |
|---|---|
| not signed in | the welcome page (P1) once, then never by itself; a drawer row opens it again |
| signed in, S5 not asked (or says `new`) | the app, with the amber banner "Saved on this phone only" and "Send to MCFT" (P2) |
| `pending` | the waiting page (P3) when the answer arrives; after that the amber banner "Waiting for approval", which opens it |
| `approved` | no page; the green banner "Sync is open for you" (§16) |
| `declined`, `removed`, or a 409 | the calm closed page (P5) when the answer arrives; after that a grey banner "Sync is not open for you", which opens it |
| 503, 401, no network, any other answer | the page the person is on stays; ONE line says what happened; nothing is changed |

A page is opened only when S5 gave a status (`apply` maps `Answered` and `Full` and nothing else), so a bad connection
or a 503 never moves anyone to "declined". A 401 says "sign in again"; a 503 says Mallet Crafts has not switched
sign-in on yet — which is exactly what the phone says until Amit's setup is done.

## 12. "Full" has no signal from S5 today

P5 draws "declined" and "all 20 places taken" as one calm page (its NOTES §3 item 5), and the phone does that for
`declined` and `removed`. S5 has no separate "full" answer: `signin` records a request and answers `pending` for the
21st person too, and the cap is checked only when staff approve. So the phone never counts places and has no "full"
screen of its own. A 409 is read as "full" in case S5 ever adds one; signin and me never send it today, so that is
forward-compatibility, not behaviour.

## 13. The gate for sending to S5 is one pure function, and this slice adds no call that sends

`PublicSignin.canSend(phase)` is true for APPROVED and nothing else; it is the one place that decides, and it is
tested. **No call in the app sends survey data under a Google sign-in yet** — S5 has no route for it (its contract:
"what an approved user may send is not built"), so this slice builds the gate and its proof, not a sender. What the
staff builds send to ERP and S5 with their own logins is untouched.

## 14. A public copy never opens the staff ERP sign-in on its own, and shows no ERP banners

Today a fresh install opens Settings (the ERP e-mail and password) when neither ERP nor S5 is signed in, and the tree
screens carry banners about ERP sign-in, S5 refusals and unloaded master lists. On a public copy none of that is for
the person, so `showSettings` starts false when `BuildConfig.PUBLIC_SIGNIN`, and the banner chain shows the sign-in
banner (§15) in place of the ERP ones. Staff reach the ERP sign-in from the drawer's Server row. **Not run on a
phone:** the room list falls back to a built-in list when no master list exists and rooms can be made, renamed and
deleted locally, so the app should be whole for someone who never signed in to ERP — but that is read, not tried, and
is the first item of the phone test below.

## 15. The banner is a thin strip on the project and room lists, not inside Mark, 360 or survey prep

P2 draws a "slim banner"; its placement is a placeholder (NOTES §3 item 4). It is the first thing in the tree
screens' content column and is tappable: pending opens the waiting page, closed opens the closed page, the "Send to
MCFT" pill asks. It is not drawn over the measuring screens, where room is scarce; a person sees it again on going
back to the rooms.

## 16. An approved person sees "Sync is open for you", not "Syncing…"

P4 draws "Syncing" with "Last sent", a storage meter and the limits. Nothing sends yet (§13), so a banner that says it
is syncing would be false. The approved banner says only that sync is open; "Last sent", the meter and the limits are
owed with the sender.

## 17. The waiting page adds "Check again" and "Sign out" to P3

P3 draws the waiting card and the export line. The phone has no background refresh (§9), so the page needs a way to
ask S5 again: **Check again** ("Checking…" while it runs; on `approved` the page closes and the green banner shows).
**Export or share from this phone** goes back to the app, **Sign out** forgets the Google account. The rows are
Signed in as (masked, §20), Requested, and Status Pending. S5 sends no request date, so the PHONE stamps "Requested"
when it first sees pending; a person who asked from another phone sees the time this phone first looked, and the row
is left out while no time is known.

## 18. The STAGE copy says so: a ribbon on the full pages, "(Stage)" under the icon, an amber tile

P6 draws the two apps side by side. The stage copy is "Mallet Estimator (Stage)" — the manifest label, so it is also
its launcher name, the way to tell two icons apart on a phone — with an amber 40° "STAGE" ribbon in the corner of the
welcome, waiting and closed pages and an amber ring round the "M" tile (green on the public copy). Not on the tree or
measuring screens. Not built: P6's three cards, and a ribbon on the launcher icon itself.

## 19. Two drawer rows, in "Storage & app": "Sign in with Google" and "Sign out of Google"

The welcome page is shown once; the drawer is where a person who chose "Use without signing in" signs in later and
where a signed-in person signs out (the row shows the masked e-mail). Both rows are added to the last drawer group, and
are empty on a staff build. The ERP login's own "Sign out" row is untouched.

## 20. What the phone keeps: four small things, masked on screen, left out of every backup

The preferences file `public_signin` holds `welcomed` (the welcome page has been seen), `email`, `status` (the last
word S5 gave) and `requested_at` (when this phone first saw pending). No token, no name, no photo. On screen the e-mail
is masked — two letters, three dots, then from the `@` on — and the masked form is a placeholder (NOTES §3 item 4). The
file is excluded from cloud backup and from device transfer (`backup_rules.xml`, and both blocks of
`data_extraction_rules.xml`), so a restored phone signs in again instead of showing a status S5 may have changed.

## 21. English first: 33 keys, the Marathi value is the English

Amit's rule (16 Nov 2026): no Marathi for new text until he has verified the survey → quote journey. The 33
`signin.*` keys are in `android/i18n/` with the English as their Marathi value, each listed in `mr-pending.tsv`; the
generated `Tx*` files, `index.tsv` and `strings-*.json` carry them. The wording is placeholder wording. Existing
Marathi is not touched.

## 22. "Use without signing in" is a way in that keeps everything except sync

It sets `welcomed`, closes the page and opens the app as a person who never signed in: no banner while signed out
(§11), the drawer row stays. Back on the very first welcome page is not taken over — Android closes the app as it
would anywhere else; on a later opening (from the drawer or a banner) Back returns to the app.

## 23. The pages are dark, in the pictures' own colours, whatever the app's theme

The `PS_*` constants are read off `screens.html`: background `#111311`, text `#ECEEE8`, secondary `#B6BBAF` and
`#9AA096`, green `#7DFF8A`, amber `#E0B040`, banner backgrounds `#2A2410` and `#12301A`, card `#1B1D18`. The Google
button is a plain text button — no Google "G" art; Google's official button and its rules are owed.

## 24. The public copy sends an approved person's rooms to S5 QUOTE (the send slice, 21 Dec 2026)

Amit, 21 Dec 2026: "Build send + view on stage first"; "i dont want any end user to go to erp from app". The contract
is `mcft-interior-estimate` `docs/public-send.md` — three write-only routes, `PUT /api/public/rooms/<room>/c/<capture>`,
`PUT …/img/<surface>` and `PATCH …/readings`; this section only says what the phone does with it. It supersedes §13's
"no call that sends" and §14's "Staff reach the ERP sign-in from the drawer's Server row", and it qualifies §9
(choice 3 below). **Phone side only: `:app` is compiled by CI alone, nothing here has run on a phone or against S5,
and S5 production does not have these routes yet.** Every numbered choice is Claude's and his to turn round.

1. **One uploader, one seam chosen by the build.** The staff upload job (`AsIsUploadWorker` in `APP/AsIsUpload.kt`),
   its queue and its back-off carry the public copy's rooms too. `BuildConfig.PUBLIC_SIGNIN` picks the address
   (`PublicSend.path`: the staff address without its project), the credential and the checks; there is no second
   uploader, and the staff build runs the code it ran before.
2. **Nothing is sent before staff approve.** `PublicSignin.canSend` is asked at the head of every job and before a
   waiting job is queued again. Not approved: the room stays on the phone and its line says why, in plain words
   (`UploadNote.PUBLIC_SIGN_IN`, `_ASK`, `_PENDING`, `_DECLINED`, `_REMOVED`, `_FULL`). A 403 from S5 names the
   account's status; the phone stores it, so the banner follows without a tap.
3. **The Google token is held in memory only, and a job never opens anything** (`APP/PublicToken.kt`). A WorkManager
   job has no Activity, and Credential Manager needs one to show Google's sheet (read, not run), so a job never asks
   Google through the application context. The token of the last sign-in or "Check again" is held in memory — never in
   preferences, a file or the log. While the app is on screen the job may ask Google SILENTLY through the Activity;
   otherwise the send waits and continues when the app is next opened. This qualifies §9: the CHOOSER still opens only
   after a tap, but a silent ask is now also made, with the app on screen, for an approved account with rooms waiting.
4. **A 401 gets ONE fresh token; then "Sign in again to send".** `PublicSend.freshOnce` wraps the record, each picture
   and the readings. A second 401, or a silent ask that gives nothing, sets one flag: the room's line and a pill on
   the green banner say "Sign in again to send", and nothing asks Google again until that tap (or until Android has
   ended the app and it starts anew, which allows one more silent ask). A silent ask that has not answered in 60 s
   counts as nothing given.
5. **One request at a time for a person.** The whole job runs under one lock (`AsIsUpload.PUBLIC_GATE`) in the public
   copy, so two rooms are never sent side by side; inside a job the requests already follow one another.
6. **The order is the job's own: the record, each picture, the readings — and the record goes first on EVERY run**,
   so marks added since the last send reach S5 before their figures do.
7. **Survey and Wish list only** (`PublicSend.prep`, `PublicSend.figures`): Vendor review marks, lines and chains, the
   vendor's answers, the keys S5 would take off anyway and the figures of vendor marks are left out before sending.
   **A vendor mark's figures are left out in BOTH places they stand** (the review of this slice, finding B2): the
   readings PATCH, and the prep file's own `actual` map, which rides whole inside the record and which S5 neither
   checks nor strips. A reading's key is `<mark code>.<measure>` (a chain's `FK1.1 … FK1.t`); the mark is the text
   before the first dot, as S5 reads it.
   **An Office only note stays on the phone** (finding B3; decided by the session lead on 21 Dec 2026, not by Amit —
   his to turn round): S5 takes the marker `vis: office` off a public record and keeps the words, so they would
   reach S5 as an ordinary note. For an item whose `vis` is `office` the phone therefore takes off its `note` (the
   one key of a mark, line or chain that carries words) together with the marker; the mark itself and its figures
   still go. A Note mark that is Office only is left out WHOLE — a Note is nothing but its words and its pin. Only
   the value `office` counts, as on S5. S5's side and its contract are unchanged.
   The public copy's job reads no Freeze and moves no stage. **This slice does not hide the Vendor review layer or
   Freeze on the public copy's screens** — what is drawn there stays on the phone; hiding them is owed.
8. **Checked on the phone before anything is sent:** the room's name (1 to 140 UTF-16 units, no lone surrogate —
   refused with its own line, never cut), the record (2,097,152 bytes), a picture (8,388,608 bytes), and readings in
   parts of at most 500 keys, one PATCH after the other. Left to S5's own refusal: the six reserved room names and the
   record's size as S5 stores it.
9. **What an answer does.** 200: the room's line reads as sent and the Queue badge clears (choice 11). 409 (a vendor
   holds the room, or it is frozen) and 400: final, S5's sentence is shown, the 400 is also logged. 413 with S5's
   figures: "storage full: N MB of M MB used", final until the room is saved again. 403: the waiting or declined
   line; the room is sent again once the phone has learnt of the approval ("Check again"). 408, 429, 5xx and no
   network: the uploader's own back-off.
   **A record refused with 409 ends the whole job** — the contract allows that capture's pictures and readings to go
   on, the phone does not send them.
   **Refused readings alone never block the room — the staff rule, unchanged:** when the record and the pictures
   are on S5 and S5 refuses the readings PATCH (a 400 or a 409; not the 401, 403 and storage 413 above, which end
   the job in the phone's own words, and not a 404, which runs the job again from the record), the job ends as
   DONE with the note "readings not sent: …" and S5's sentence, and the capture is then marked SYNCED (choice 11).
10. **For 401, 403 and the storage 413 the phone shows its own keyed sentences**, not S5's `error` text, so they can
    be translated; every other refusal shows S5's sentence as the staff build does.
11. **SYNCED and the Queue badge.** A public copy holds no staff sign-in (choice 14), so its sync job runs one short
    leg (`SyncWorker.publicLeg`): it queues a saved survey prep that was never sent, marks a capture SYNCED once its
    room's job has ended as done — also when it ended with the "readings not sent" note of choice 9 — and queues
    waiting rooms again when the account can send. A capture with no saved survey prep has
    nothing to send and stays "Queued" — the badge counts it, as it does for someone who never signs in.
12. **A single photo goes under its own room name**, as the staff build sends it; `project_title` rides in every
    record as the phone holds it, also when it is blank. The record is the staff build's body, so it still carries
    the phone's `project`, `customer` and `client_name` keys — S5 ignores or overwrites all three for a Google account.
13. **Nothing is read back.** The routes are write-only, so the public copy pulls no readings, no layers and no list
    from S5; a second phone on the same Google account sees none of the first one's rooms. Survey prep's readings
    pull is skipped outright in a public copy (`APP/SurveyPrepScreen.kt`): it asks for no sign-in and makes no
    request, and the readings on the phone are merged as on a phone that is signed out.
14. **No way to the ERP sign-in in the public copy, and a staff sign-in left on the phone is FORGOTTEN** (Amit's
    words above; the second half is the review's finding B1). The drawer's Server row and the staff "Sign out" row
    (which ends on the ERP sign-in page) are not built into its drawer; the staff build keeps both.
    **Why it is forgotten:** the Play copy is installed over the earlier staff builds under the SAME application id,
    so an email, a password and a session typed for STAGE — and a legacy ERP key pair — survive the update on a
    phone whose server is now PRODUCTION. Left there, every sync would post them to production's `/api/auth/login`,
    survey prep would send them with a readings pull the public side of S5 does not have, the public leg (choice 11)
    would never run while the uploader took the Google path, and the drawer has no row to drop them.
    **What is done:** `S5Session.forgetStaff` runs first in every sync (`SyncWorker.doWork`) and first in
    `MainActivity.onCreate`, both behind `BuildConfig.PUBLIC_SIGNIN`, before anything reads a sign-in. It clears the
    staff session's own file whole — email, password, session, who and its refusal flag; the sign-out epoch is
    bumped, so a staff request still in the air writes no session back — and the key pair with its refusal flag
    (`FrappeClient.forgetKey`). **Nothing else goes:** the server address, every room, photo, capture and queued
    job, the prep files, the Google sign-in, and the projects, client names and album pictures the staff login had
    read all stay on the phone. **Nothing is sent.** It writes only while there is something to forget.
    The staff "Sign out" pair (`S5Session.signOut` with `FrappeClient.forget`) was NOT reused: it also drops those
    projects, client names and album pictures, and it posts the session to `/api/auth/logout` — which would carry a
    stage session to production. **What follows:** such a phone is a public copy like any other — rooms saved
    under the staff sign-in and never sent are queued by the public leg and go to S5 by the Google account once
    staff approve it; and a staff member who goes back to the staff APK types the sign-in again.
    The staff build does not run any of this.
15. **The sync job runs once on every start of the public copy** (`MainActivity.onStart`), which is what lets a send
    that waited in the background continue.
16. **Twelve new texts** (`app.note.public_*`, `signin.banner.sign_again`), English as their Marathi value, in
    `mr-pending.tsv`. With the pill shown, the green banner's title still reads "Sync is open for you".
17. **Survey prep on Android 15 and later** (not part of sending): the API-30 read of the window between the system
    bars moved into the file-level `private object BetweenBars` in `APP/SurveyPrepScreen.kt`, called only inside the
    `SDK_INT >= 35` branch; its pin test moved with it.

Known and not closed: a silent ask made by a job and a tap on "Check again" at the same moment are not put in line;
with several Google accounts authorised for the app the silent ask can show Google's own account sheet; a token for
another e-mail than the phone's account is not used; a job waiting behind another counts against WorkManager's
ten-minute run limit and is then run again by WorkManager.

## 25. Play updates both public copies inside the app, and the stage copy gets its own place on Play (22 Dec 2026)

Amit, 22 Dec 2026, on the stage APK a tester gets as a zip: "cumbersome to update from zip install when i update
something in stage. how it can be done withing app itself so that user need not to download and install apk. i want it
for the playstore internal path as well." His answer for the stage copy: "Stage copy on Play internal". So Google Play
carries the update of both public copies and the app says so; the staff build keeps its own updater (`:selfupdate`),
untouched.

**What was built.** A public copy (`-PappEnv=stage|prod`) asks Play, each time it comes on screen, whether a newer
build is there. When one is, the drawer's update line and one slim line on the Clients list say "Update available";
one tap starts Play's FLEXIBLE flow — Play's own sheet asks again and downloads while the app stays in use. The line
then reads "Downloading update…", and once the download is in, "Update downloaded" with "Restart to update"
(`completeUpdate`). In CI the `stage` job now also builds a signed bundle of the stage copy and sends it to the stage
copy's OWN Play listing — on `main`, and only once the repository variable `PLAY_STAGE_ENABLED` is `true`.

The choices, each his to turn round:

1. **The library and its code come only with a public copy.** `com.google.android.play:app-update` stands in the one
   `if (publicCopy)` block of `app/build.gradle.kts`. `PlayUpdate.kt` exists twice, like `GoogleIdentity.kt` (§8): the
   real one in `src/google/kotlin`, the only file that imports `com.google.android.play`, and a stub in
   `src/nogoogle/kotlin` that never has anything to say. The staff build has neither the library nor a call that does
   anything. No manifest changed: no public copy asks for `REQUEST_INSTALL_PACKAGES` — that right is `:selfupdate`'s
   alone, and `:selfupdate` comes only with `-PwithSelfUpdate`, which neither Play build has.
2. **Asked on every foreground, quietly** (`MainActivity.onStart`, inside the public-copy block). Play answers only for
   a copy that Play itself installed: on a copy put on the phone from a file, or on a phone without Play, the question
   fails — one log line with the failure's type, and nothing on the screen.
3. **The FLEXIBLE flow only, started by a tap.** Nothing downloads by itself and nothing blocks the app. The tap asks
   Play for a fresh answer first, because one answer starts a flow only once. That answer is taken as the one on
   coming on screen is: if the offer is gone, or a download turns out to be running or done, both lines say that and
   no flow is started. The call is the oldest `startUpdateFlowForResult(info, FLEXIBLE, activity, requestCode)`,
   which needs no launcher registered in the Activity. What it returns — whether Play's flow did start — decides
   whether the prompt's Update line is put away (choice 5); what the person then answers on Play's sheet is not
   read — Play's install listener tells the state.
4. **The drawer line is the one that was there**, in its place and with its icon. In a public copy it carries the
   state's own words and no small word (the drawer cuts a label whose small word is long): "Update available" →
   "Downloading update…" → "Restart to update". One tap acts; while downloading it does nothing. No version number is
   shown: Play gives a version code only.
5. **The prompt is one slim line under the sign-in banner, ON THE CLIENTS LIST ONLY** — the top of the tree, never over
   a client, a project's rooms, the camera or the Mark screen. Amit, 21 Sep 2026: "update app is not a client / project
   thing. dont show these kind of banner at places where its not relevant." Each state's line is said at most once per
   app start: "Not now" puts it away (kept in memory only), and so does "Update" — but only once Play's flow has
   really started, so a tap that started nothing leaves the line, to be tapped again. "Restart to update" puts nothing
   away: it restarts the app. The drawer line stays for later; the downloading line has no button and goes by itself.
   If he wants nothing outside the drawer, the line is one call in `MainActivity` (`PlayUpdateBanner()`).
6. **CI builds the stage bundle on EVERY run and sends it only behind the switch.** After the debug APK and its
   artifact (both unchanged), the `stage` job runs the `:pano` tests itself (`gradle :pano:test`, with the optional
   client-name list, as the `apk` job does): the two jobs do not wait for each other, so without that step a commit
   whose tests fail could still be signed and sent. Only then it unpacks the upload key the prod bundle is signed with,
   runs `gradle -PwithApp -PappEnv=stage :app:bundleRelease` — no `-PwithCamera`, no `-PwithSelfUpdate` — and keeps the
   bundle as the artifact `mcft-estimator-stage-aab` (30 days). On every run, so that the build is proven before it is
   needed and the FIRST bundle, which only a person can give to Play (below), is at hand. The upload
   (`r0adkll/upload-google-play`, `packageName: com.malletcrafts.interiorestimate.stage`, track `internal`, the same
   service-account secret) runs on `main` only, and only after the switch step said yes: variable not `true` → a
   `::notice::` and a green run; variable `true` with the service account or the upload key missing → a red error,
   never a wrongly-signed upload. The version code is the `100 + run number` of every build of that run.
7. **Four new texts**, English as their Marathi value, in `mr-pending.tsv`: `app.update_now` ("Update"),
   `app.update_downloading`, `app.update_downloaded`, `app.update_restart`. "Update available" and "Not now" are keys
   that were there, with their Marathi.
8. **Play's library was not fetched where this was written** (and there is no Android SDK there): its calls are written
   from Google's published API, and CI is their first compile.
9. **The Queue page's header no longer begins "Wi-Fi only".** It did whenever the drawer's "Upload on Wi-Fi only" was
   on, but that switch holds only the hourly background pass to Wi-Fi (`SyncWorker.schedule`, the one
   `NetworkType.UNMETERED` in the app): an upload and a Sync go on any connection, mobile data included. The header
   now says how much is waiting and no more. The behaviour is unchanged; `app.wi_fi_only` stays in the tables, unread.
   The switch's own words are left as they are: whether it should hold every upload is Amit's open question
   (`docs/port61c/DESIGN-port61c.md`, Q5).

**What Amit owes for the stage copy on Play: five steps, handed to him ONE at a time.** Google renames its console
pages from time to time.

1. **Create the app.** Play Console → Create app, for the stage copy (a name such as "Mallet Estimator (Stage)"; app,
   free). The package name is taken from the first bundle: `com.malletcrafts.interiorestimate.stage`.
2. **The first release, by hand.** From a green run of this workflow on `main`, download the artifact
   `mcft-estimator-stage-aab` (its step "Unpack the release signing key" must not have said "no release key"). In
   Testing → Internal testing, create a release with that `.aab`, accept Play App Signing, add the testers to the
   track's list and keep the opt-in link. The API can update an app but cannot create one or its first release, and
   while Play still counts the app as a draft an upload from CI fails with "Only releases with status draft may be
   created on draft app" — the same first-run state today's listing went through.
3. **Give CI's service account the new app.** Play Console → Users and permissions → the service account that already
   sends the prod bundle → App permissions → add the stage app, with the right to release to testing tracks.
4. **The Android OAuth client for Play's signing key.** Play signs what a tester installs with its OWN app-signing key,
   not with the upload key and not with the sideload key, so Google sign-in on the Play-installed stage copy needs an
   Android client for that certificate: Play Console → the stage app → App signing (under App integrity) → the SHA-1
   of the **app signing key certificate**; then, in the Google Cloud project that holds the stage Web client, Create
   client → Android with package `com.malletcrafts.interiorestimate.stage` and that SHA-1 ("Google setup", step 4).
   Code cannot do this, nothing changes in the repository and no secret is added; the Web client id stays the same.
   Without it the Google chooser fails on the Play-installed copy ("Google sign-in is not available on this phone right
   now."), while survey, export and share work.
5. **Only then, switch the upload on.** GitHub → `mallet_estimator` → Settings → Secrets and variables → Actions → the
   **Variables** tab → New repository variable `PLAY_STAGE_ENABLED` = `true`. The next push to `main` sends its stage
   bundle to internal testing. A failed run is re-run by a new push, not by "Re-run": a re-run keeps the run number,
   and Play refuses a version code it has seen.

**What a tester does, once.** The copy installed from the zip is signed with the sideload key, and Android puts no copy
signed with another key over it: the tester removes it and installs from the internal-testing link. **Rooms on the
removed copy that were not sent to S5 QUOTE go with it** — send or export them first. From then on Play carries every
update, and the app says so in the two places above. Play's update prompt works only for a copy Play installed; a copy
put on from a file stays silent (choice 2).

**What only Play and a phone can show:** an update offered, downloaded and installed on a Play-installed copy; the
restart; the silence on a copy put on from a file; the first signed stage bundle in CI and its first upload; Google
sign-in on the Play-signed copy after step 4; how soon Play offers a new internal-testing build to a phone (the
Play Store app keeps its own cache); and whether a second quick tap on "Update", made before Play has answered the
first, brings Play's sheet up twice — nothing in the app holds that second tap back.

## Google setup (what Amit does; Claude cannot)

Amit asked "how to do that?" (19 Dec 2026). Five steps, in this order; hand them to him ONE at a time. Google renames
its console pages from time to time, so the menu names below may differ a little from what he sees.

1. **A Google Cloud project under MCFT's organisation account** (his answer "Organisation account"):
   console.cloud.google.com → new project, e.g. "Mallet Estimator". Sign-in itself costs nothing.
2. **The consent screen** (Google Auth Platform → Branding and Audience; older consoles: APIs & Services → OAuth consent
   screen): app name, a support e-mail, audience **External**, status **Testing**, and each tester's Google address
   added as a test user (up to 100) — while it is "Testing", only those people can sign in. "Internal" would refuse
   anyone outside MCFT's own Google Workspace. Only `openid`, `email` and `profile` are used, which Google does not
   review. For the PUBLIC prod app the audience is later set to "In production", which needs a privacy-policy address
   (owed).
3. **The Web client** (Clients → Create client → **Web application**, e.g. "Mallet Estimator stage web"): copy its
   **Client ID** (it ends `.apps.googleusercontent.com`). This is the id S5 checks the token against and the one the
   phone asks Google for as the "server client id". Its secret is not used anywhere, and no redirect address is needed.
4. **The Android client**, in the SAME project (Create client → **Android**): package name
   `com.malletcrafts.interiorestimate.stage` and the SHA-1 of the key that signs the stage APK. The `stage` job signs
   with the committed sideload keystore, whose SHA-1 is `65:1B:D7:A5:90:52:8D:95:CD:9B:00:94:C8:2E:EC:99:07:C5:8F:EB`
   (read on 19 Dec 2026 with `keytool -list -v -keystore android/debug.keystore -alias androiddebugkey -storepass
   android`; read it again if that keystore is ever replaced). Without an Android client in the same project Google
   refuses the sign-in on the phone, and the app says "Google sign-in is not available on this phone right now." Once
   the stage copy is on a Play internal-testing track, Play App Signing signs it with Play's own key: its SHA-1 (Play
   Console → the app → App signing) is then added as a second Android client. The Android client's own id is never
   pasted anywhere; it only has to exist.
5. **Paste the Web client id in two places** (it is not a secret):
   a. Cloudflare → Workers & Pages → the project `estimate-stage` (production's is `estimate`) → Settings → Variables
      and Secrets (older dashboards: Environment variables) → add `GOOGLE_CLIENT_ID` = the Web client id. S5's deploy
      sends the stage site to that project as branch `stage` (`deploy.yml`); Pages counts a deployment as Production
      only when its branch is the project's production branch, so set the variable for **Production and Preview** to be
      safe. A Pages variable applies to NEW deployments only: Retry the latest deployment, or push to `stage`, after
      saving. This repo's generated `wrangler.toml` declares only `APP_ENV` and `ERP_URL`; if the dashboard still
      refuses a plain variable, add it as a Secret (the dashboard's Secret type, or
      `wrangler pages secret put GOOGLE_CLIENT_ID --project-name estimate-stage`).
   b. GitHub → `mallet_estimator` → Settings → Secrets and variables → Actions → New repository secret
      `GOOGLE_WEB_CLIENT_ID` = the same id. The `stage` job reads it, so the next push to `batch-next` or `main` builds
      an APK that has it.

   To check S5: `curl -s -o /dev/null -w "%{http_code}" -H "Authorization: Bearer x"
   https://stage.estimate.woodugift.com/api/public/me` answers **401** once the id is set, and 503 until then.

What the phone shows before each step: without b the Google button is greyed with "not set up in this build yet"; with
b but without a, signing in works and "Send to MCFT" answers "Mallet Crafts has not switched sign-in on yet"; without
step 4 the Google chooser itself fails. Production gets its own Web and Android clients and its own
`GOOGLE_CLIENT_ID` later, after Amit says S5 production may be deployed; a stage token is refused by production.

## Not built in this slice (owed)

- The public (prod) copy: not built, not published. Today's Play listing keeps the default identity and keeps talking
  to stage. When Amit says S5 production may be deployed (a manual run that asks him), the listing moves to
  `-PappEnv=prod` through a closed test, then production.
- The Google Cloud, Cloudflare and GitHub-secret setup above. The stage copy's own Play listing
  (`com.malletcrafts.interiorestimate.stage`) is still made by hand in Play Console — the five steps of §25; the
  bundle and its upload in CI are BUILT (§25, 22 Dec 2026) and wait behind `PLAY_STAGE_ENABLED`. Until then the
  stage APK is a workflow artifact for sideloading.
- P4's content: one site and one project, the storage meter (500 MB is a placeholder), Survey and Wish-list layers only,
  "Last sent"; and the project manager's and Amit's own accounts seeing every option. S5 has none of these either.
- What an approved person may send: BUILT in the send slice (§24) — S5 stage has the routes, S5 production does not
  yet. Still owed with it: hiding the Vendor review layer and Freeze on the public copy's own screens (§24 item 7),
  and reading anything back from S5 (the routes are write-only, §24 item 13).
- Learning of a change without a tap: pending is checked only on "Check again", a removal while approved only on the
  next ask. A silent refresh when the app opens is the obvious next step.
- A real "full" signal from S5 (§12); P6's cards and the launcher-icon ribbon; Google's official button art; the
  banner inside Mark, 360 and survey prep (§15). The staff-only Server and ERP sign-out rows are hidden from a public
  copy's drawer since the send slice, and a staff sign-in left by an earlier staff build is forgotten there
  (§24 item 14).
- The 360-camera kit stays out of both identities (no `-PwithCamera`) until a licence that allows it has been read.
- Marathi (§21).
- What a public listing needs from Play: a privacy-policy page, the Data safety form, a content rating, and possibly an
  account-deletion route (NOTES §3 item 7). Claude drafts them later.

## Tests and texts

Ran where this was written: `gradle -p android :pano:test --offline` — the whole `:pano` suite, including
`PublicSigninTest` (18) and the i18n guards — and `:pano:i18nGen`. **Not run:** `:app` (no Android SDK; CI is the first
compile of the Compose code, the Google files and `build.gradle.kts`'s `appEnv` code, which `-PappEnv` and
`-PwithApp` alone evaluate), the new workflow job on Actions, a real Google sign-in, and any round trip to S5.

The send slice (§24): ran `gradle -p android :pano:cleanTest :pano:test --offline` — the whole `:pano` suite with
`PublicSendTest` (the address, the checks, the layer filter, the parts of 500, what an answer does, the one fresh
token, and pins on the `:app` sources that carry the seam) and the i18n guards. **Not run:** `:app` (CI is its only
compile), a silent Google ask from a job or from the open app, and any request to S5's public routes.

After the review of the send slice (§24 items 7, 9, 13 and 14): the same command, with `PublicSendTest` also holding
a vendor mark's figures out of the file's own `actual`, an Office only note and an Office only Note mark on the
phone, and — as a pin on the `:app` sources — the staff sign-in forgotten first in a sync and first on the screen,
with the readings pull skipped. **Not run:** `:app` again; a Play update over a phone that holds a staff sign-in.

The Play update slice (§25): ran `gradle -p android :pano:cleanTest :pano:test --offline` — 145 suites, 2189 tests,
none failed, none skipped — with `PlayUpdatePromptTest` (4: the states, their words, the drawer's label, each line
once per app start) and `PublicSigninTest` (21), which now pins the stage job's new rule (a release bundle with no
camera flag and no self-update, no `gh release`, the Play step for the stage id only and behind `PLAY_STAGE_ENABLED`),
Play's library and its imports in the public copy alone, the staff build's inert stub, `REQUEST_INSTALL_PACKAGES` in
`:selfupdate` alone, where the check and the two lines stand, and the Queue header; and `:pano:i18nGen`. The workflow
file was parsed as YAML, no more. The client-name list (`I18N_DENY_NAMES`) is not on the machine this was written on:
CI checks the names. **Not run:** `:app` (no Android SDK, and Play's library was not fetched — CI is the first compile
of the Play calls, of the Compose line and of both `PlayUpdate.kt`), the first `-PappEnv=stage :app:bundleRelease`,
the workflow on Actions, any upload to Play, and an update on a phone.

After the review of the Play update slice (§25 choices 3, 5 and 6): the same command — 145 suites, 2189 tests, none
failed, none skipped; no test was added, existing ones hold more. `PlayUpdatePromptTest` also holds that a finished
download outranks an offer. `PublicSigninTest` also pins, on the `:app` sources, that the tap's fresh answer from Play
is taken as the one on coming on screen is, and that the prompt's Update line is put away only when Play said its flow
did start; and, on the workflow, that the stage job runs `:pano:test` itself — on every run, with the client-name
list, and before any key is unpacked, any bundle built or anything sent. **Not run:** `:app` again (CI is still the
first compile of the Play calls), and the stage job's new step on Actions.

To try on a phone once Amit's setup is done and CI has built the stage APK:
1. Install it beside today's app; the label says "(Stage)" and the welcome page has the STAGE ribbon.
2. "Use without signing in": the app opens with no ERP sign-in page; make a room and a mark; export and Share work.
3. Drawer → "Sign in with Google" → chooser → the amber banner; "Send to MCFT" → the waiting page.
4. Staff approve or decline on S5's page; "Check again" → the green banner, or the closed page.
5. Aeroplane mode: the offline line shows, and nothing already done is lost.
6. Both apps open; Share works in each (§4).
