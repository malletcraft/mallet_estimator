# DESIGN-public-signin — the public copy's Google sign-in, its waiting pages and the STAGE identity

S2 APK, port 63. §§1 to 23 were written on 19 Dec 2026 (IST) with the build they describe, which was the STAGE slice
alone (Amit's answer, 19 Dec 2026: "Stage slice only", and "I want at least 10 % usage remaining after this work"): the
stage identity, Google sign-in, the sign-in and waiting pages, and the gate for sending. The S5 QUOTE side has been on
stage since 19:02 IST that day (`mcft-interior-estimate` `5a3b014`); its contract is `mcft-interior-estimate`
`docs/public-signin.md`, and this file only says what the phone does with it. An S5 without its Google setup answers
**503** (see "Google setup" below); the phone then says so in one calm line and keeps working. Stage has its setup
(Amit's trial of 22 Dec 2026 ran on it); S5 production still runs the code from before these routes.

**Since then**, each in its own dated place: the send to S5 QUOTE (§24, 21 Dec 2026); the `apk` job's Play bundle
became the prod identity (21 Dec 2026, noted in §3); Google Play's in-app update in both public copies and the stage
copy's own place on Play (§25, 22 Dec 2026), where it has been since 23 Dec 2026; and signing in once, sending by
itself and rooms coming back after a reinstall (§26, 25 Dec 2026); and deleting a capture at MCFT from the phone, with each
project listing its own client's rooms alone (§27, 25 Dec 2026); and the camera maker's software, which waits for the
person's yes (§28, 28 Dec 2026). Where a later section changed an older one, that one says so and is corrected.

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

## 6. The sign-in's calls carry a Bearer header, through the request helper that is already there

S5's routes want `Authorization: Bearer <Google ID token>`, or since 24 Dec 2026 S5's own session in its place (§26). `AsIsUpload.authorized` already turns an `auth` string
into the header for the staff calls; it gains ONE branch — an `auth` that starts with `Bearer ` becomes the header as
given — and nothing else about it changes. `PublicApi.signin`, `PublicApi.me` and, since §26, `PublicApi.signout`
(`APP/PublicSigninClient.kt`) call `BuildConfig.WEB_URL` plus `/api/public/signin`, `/api/public/me` and
`/api/public/signout`, on `Dispatchers.IO`. They never throw (no network is `Verdict.Offline`) and log only an
exception's message, never the token or the session.

## 7. The rules live in `:pano`, the screens in `:app`, the proof in `:pano`'s tests

`PANO/PublicSignin.kt` is what S5's answer MEANS: `Status`, `Verdict` (and `verdict(...)`, which reads a status or an
error only when S5 gave one), `next`, `phase`, `canSend`, `masked`, `banner`, `rows`, `message`, `stamp`. It is plain
Kotlin and the part that runs in `:pano`'s tests. `APP/PublicSigninClient.kt` (the calls and
`PublicSigninState`), `APP/PublicSigninUi.kt` (pages, banner, drawer rows), the two `GoogleIdentity.kt` and
`AppIdentity.kt` need the Android SDK. `TEST/PublicSigninTest.kt` holds the logic and pins the source (identity,
libraries, CI, the one switch in `MainActivity`, the client, the Google file, manifest and backup).

## 8. "Sign in with Google" lives in ONE file that exists twice

`GoogleIdentity.kt` is the only file that imports `androidx.credentials` or `googleid`. It exists as
`GOOGLE/GoogleIdentity.kt` (real) and `NOGOOGLE/GoogleIdentity.kt` (a stub with the same two functions, which answers
that it is unavailable, and does nothing). `build.gradle.kts` adds exactly one of the two as a main source directory: the real
one for a public copy, the stub otherwise. So today's Play build carries no Google library and no new code path; only
`-PappEnv` pulls in `androidx.credentials:credentials:1.3.0`, `credentials-play-services-auth:1.3.0` and
`googleid:1.1.1`, each declared once. The versions are Claude's choice.

## 9. Credential Manager: silent first, the chooser only after a tap, and Google's token never kept

Credential Manager is Google's current API (the older Google Sign-In client is deprecated). `idToken(context,
serverClientId, silent)` has two modes: `silent` uses `GetGoogleIdOption` limited to accounts already authorised for
the app (`setFilterByAuthorizedAccounts(true)`, auto-select) and shows no screen; otherwise
`GetSignInWithGoogleOption` shows Google's own chooser, which only a tap may cause. `PublicSigninState.token` asks
silently first for "Send to MCFT" and "Check again" and falls back to the chooser only when that gives nothing;
"Continue with Google" goes straight to the chooser. A Google ID token lasts about an hour; it is held in memory only
(§24 choice 3) and never written to preferences, a file or the log. Until §26 one was needed again and again; since then
one begins S5's own session, and Google is not asked again while that lasts. The answer is the sealed `GoogleResult`,
kept OUT of the two Google files so the screens compile the same against either: `Token`, or `None` with the reason no
account came back, each said in one line (§26 choice 5; until then a sheet that closed showed nothing). Only the
exception's class name is logged. The chooser never opens without a tap; a silent ask can come without one (§24 choice 3).

## 10. "Continue with Google" learns who the person is and puts them on no list

Three buttons, three meanings. **Continue with Google** (welcome page, drawer) runs the chooser, keeps the e-mail, and
since §26 asks S5 what it holds of the account (`GET /api/public/me`, which writes nothing): one S5 knows already is
signed in by that one tap (§26 choice 3), one it does not know is told to nobody. **Send to MCFT** (the banner) is
`POST /api/public/signin`: S5 records the request as pending, once, however many times it is tapped. **Check again**
(waiting page) reads the status. So signing in alone never puts a person on S5's list: Amit's "if they wish to push
data" is a second, deliberate tap. The same Google account keeps its last status and date; a different one starts afresh.

## 11. Which page S5's answer opens

| What the phone knows | What it shows |
|---|---|
| not signed in | the welcome page (P1) once, then never by itself; a drawer row opens it again |
| signed in, S5 not asked (or says `new`) | the app, with the amber banner "Saved on this phone only" and "Send to MCFT" (P2) |
| `pending` | the waiting page (P3) when the answer arrives; after that the amber banner "Waiting for approval", which opens it |
| `approved` | no page; the green banner "Sync is open for you" (§16) |
| `declined`, `removed`, or a 409 | the calm closed page (P5) when the answer arrives; after that a grey banner "Sync is not open for you", which opens it |
| 503, 401, no network, any other answer | the page the person is on stays; ONE line says what happened; nothing is changed |

A page is opened only when S5 gave a status (`heard` maps `Answered` and `Full` and nothing else), so a bad connection
or a 503 never moves anyone to "declined". A 401 says "sign in again"; a 503 says Mallet Crafts has not switched
sign-in on yet — which is what the phone says where Amit's setup is not done. Since §26 an approval that is noticed by
itself also closes the waiting page.

## 12. "Full" has no signal from S5 today

P5 draws "declined" and "all 20 places taken" as one calm page (its NOTES §3 item 5), and the phone does that for
`declined` and `removed`. S5 has no separate "full" answer: `signin` records a request and answers `pending` for the
21st person too, and the cap is checked only when staff approve. So the phone never counts places and has no "full"
screen of its own. A 409 is read as "full" in case S5 ever adds one; signin and me never send it today, so that is
forward-compatibility, not behaviour.

## 13. The gate for sending to S5 is one pure function

`PublicSignin.canSend(phase)` is true for APPROVED and nothing else; it is the one place that decides, and it is
tested. The slice of 19 Dec 2026 built the gate and its proof, not a sender; the sender came two days later (§24). What
the staff builds send to ERP and S5 with their own logins is untouched.

## 14. A public copy never opens the staff ERP sign-in on its own, and shows no ERP banners

Today a fresh install opens Settings (the ERP e-mail and password) when neither ERP nor S5 is signed in, and the tree
screens carry banners about ERP sign-in, S5 refusals and unloaded master lists. On a public copy none of that is for
the person, so `showSettings` starts false when `BuildConfig.PUBLIC_SIGNIN`, and the banner chain shows the sign-in
banner (§15) in place of the ERP ones. Since §24 (choice 14) a public copy's drawer has no Server row either. **Not run on a
phone when it was written:** the room list falls back to a built-in list when no master list exists and rooms can be made, renamed and
deleted locally, so the app should be whole for someone who never signed in to ERP — but that is read, not tried, and
is the first item of the phone test below.

## 15. The banner is a thin strip on the project and room lists, not inside Mark, 360 or survey prep

P2 draws a "slim banner"; its placement is a placeholder (NOTES §3 item 4). It is the first thing in the tree
screens' content column and is tappable: pending opens the waiting page, closed opens the closed page, the "Send to
MCFT" pill asks. It is not drawn over the measuring screens, where room is scarce; a person sees it again on going
back to the rooms.

## 16. An approved person sees "Sync is open for you", not "Syncing…"

P4 draws "Syncing" with "Last sent", a storage meter and the limits. The approved banner says only that sync is open,
and since §26 (choices 12 and 17) also that the account's space is full, with its MB, or that rooms are on their way
back. What each room has sent stands on the room's own line (§26 choice 9). A meter that is always there is still owed.

## 17. The waiting page adds "Check again" and "Sign out" to P3

P3 draws the waiting card and the export line. The phone asks S5 by itself when the app opens and when the network is
back (§26 choice 4; until then it never did), and the page keeps a way to ask at once: **Check again** ("Checking…" while it runs; on `approved` the page closes and the green banner shows).
**Export or share from this phone** goes back to the app, **Sign out** forgets the Google account. The rows are
Signed in as (masked, §20), Requested, and Status Pending. S5 sends no request date, so the PHONE stamps "Requested"
when it first sees pending; a person who asked from another phone sees the time this phone first looked, and the row
is left out while no time is known.

## 18. The STAGE copy says so: a ribbon on the full pages, "(Stage)" under the icon, an amber tile

P6 draws the two apps side by side. The stage copy is "Mallet Estimator (Stage)" — the manifest label, so it is also
its launcher name, the way to tell two icons apart on a phone — with an amber 40° "STAGE" ribbon in the corner of the
welcome, waiting and closed pages and an amber ring round the "M" tile (green on the public copy). Not on the tree or
measuring screens. Not built: P6's three cards, and a ribbon on the launcher icon itself.

## 19. The drawer rows, in "Storage & app": "Sign in with Google", "Bring back my rooms" and "Sign out of Google"

The welcome page is shown once; the drawer is where a person who chose "Use without signing in" signs in later and
where a signed-in person signs out (the row shows the masked e-mail). "Bring back my rooms" stands before the sign-out
row for an approved account since §26. They are added to the last drawer group, and there is none on a staff build. The ERP login's own "Sign out" row is untouched.

## 20. What the phone keeps, masked on screen and left out of every backup

The preferences file `public_signin` holds `welcomed` (the welcome page has been seen), `email`, `status` (the last
word S5 gave) and `requested_at` (when this phone first saw pending). Since §26 it also holds S5's own `session`, whether
Google's sheet was open when the screen went (`asking`), a mark of which account it is (`who`: a digest of Google's own
id of it, §26 choice 23), and what the rooms on their way back need: `rooms_back`, `rooms_asked`, `rooms_due`, the ids of
the captures that are offered (`rooms_offer`) and of those deleted on this phone (`rooms_deleted`); and since §28 what the
person answered about the camera software (`camera_sdk`). Google's token, a name and a photo are not in it. On screen the e-mail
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
is `mcft-interior-estimate` `docs/public-send.md` — three routes that take, `PUT /api/public/rooms/<room>/c/<capture>`,
`PUT …/img/<surface>` and `PATCH …/readings`, and since 24 Dec 2026 three that give an account its own rooms back (§26);
this section only says what the phone does with the first three. It qualifies §9 (choice 3 below). Amit's trial on stage
on 22 Dec 2026 went through end to end: sign-in, approval, send, and the room on staff's page. S5 production does not
have these routes yet. Every numbered choice is Claude's and his to turn round.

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
   after a tap, but a silent ask is now also made, with the app on screen, for an account S5 knows. **Since §26 S5's own
   session goes out in the token's place and is kept, so a send needs neither Google nor the app on screen**; the token
   is asked for again only when S5 ends that session, or gives none.
4. **A 401 gets ONE fresh token; then "Sign in again to send".** `PublicSend.freshOnce` wraps the record, each picture
   and the readings (since §26 also the look at S5 before them). A second 401, or a silent ask that gives nothing, sets one
   flag: the room's line and a pill on the green banner say "Sign in again to send", and nothing asks Google again until
   that tap (or until Android has ended the app and it starts anew, which allows one more silent ask). A silent ask that
   has not answered in 60 s counts as nothing given.
5. **One request at a time for a person.** The whole job runs under one lock (`AsIsUpload.PUBLIC_GATE`) in the public
   copy, so two rooms are never sent side by side; inside a job the requests already follow one another.
6. **The order is the job's own: the record, each picture, the readings — and the record goes first after every Save**,
   so marks added since the last send reach S5 before their figures do. A job that the sync queued to complete a send
   sends the record only where S5's says something else (§26 choice 8).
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
9. **What an answer does** (corrected with §26). 200: the room's line reads as sent and the Queue badge clears (choice
   11). A 409 of a frozen room and a 400: final, S5's sentence is shown, the 400 is also logged. A 409 about MCFT's own
   work ends the RECORD alone: the pictures S5 does not have and the figures of its own marks go on (§26 choice 11).
   413 with S5's figures: "storage full: N MB of M MB used", tried again as §26 choice 12 says. 403: the waiting or
   declined line; the room is sent again once the phone has learnt of the approval, which it does by itself. 408, 429,
   5xx and no network: the uploader's own back-off, and at once when the network is back.
   **A refusal of the readings ends the job as refused**, as one of the record or a picture does. Until §26 it followed
   the staff rule, which ends such a job as done with a note; the staff build still does.
10. **For 401, 403 and the storage 413 the phone shows its own keyed sentences**, not S5's `error` text, so they can
    be translated; every other refusal shows S5's sentence as the staff build does.
11. **SYNCED and the Queue badge.** A public copy holds no staff sign-in (choice 14), so its sync job runs one short
    leg (`SyncWorker.publicLeg`): it marks a capture SYNCED once its room's job has ended as done, queues what is to go
    (§26 choice 7), and asks for the account's own rooms once (§26 choice 16). A capture with no saved survey prep has
    nothing to send and stays "Queued" — the badge counts it, as it does for someone who never signs in.
12. **A single photo goes under its own room name**, as the staff build sends it; `project_title` rides in every
    record as the phone holds it. The record is the staff build's body, so it still carries the phone's `project` and
    `customer` keys, which S5 overwrites for a Google account; `client_name` and `site` are the phone's own words, and
    since 23 Dec 2026 S5 keeps them as they are (§26 choice 13).
13. **An open room pulls nothing.** Survey prep's readings pull is skipped outright in a public copy
    (`APP/SurveyPrepScreen.kt`): it makes no request, and the readings on the phone are merged as on a phone that is
    signed out. S5 has no such call for a Google account; what it gives back is a whole room, for a phone that does not
    have it (§26 choice 15).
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
15. **The sync job runs once on every start of the public copy** (`MainActivity.onStart`), and since §26 whenever the
    network comes back with the app on screen.
16. **Twelve new texts** (`app.note.public_*`, `signin.banner.sign_again`), English as their Marathi value, in
    `mr-pending.tsv`. With the pill shown, the green banner's title still reads "Sync is open for you".
17. **Survey prep on Android 15 and later** (not part of sending): the API-30 read of the window between the system
    bars moved into the file-level `private object BetweenBars` in `APP/SurveyPrepScreen.kt`, called only inside the
    `SDK_INT >= 35` branch; its pin test moved with it.

Known and not closed: a silent ask made by a job and a tap on "Check again" at the same moment are not put in line (two
jobs are, since §26); with several Google accounts authorised for the app the silent ask can show Google's own account sheet; a token for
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
   (`docs/port61c/DESIGN-port61c.md`, Q5) for the staff build. A public copy has no such switch since §26 (choice 20).

**What Amit did for the stage copy on Play: five steps, handed to him ONE at a time** (done on 23 Dec 2026; kept here
for the next copy). Google renames its console pages from time to time.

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
4. **The Android OAuth client for the key the bundle is signed with.** Play signs what a tester installs with the SAME
   key as the upload key: this app has no separate app-signing key (corrected 24 Dec 2026; this step used to say that
   Play has one of its own). That key is not the sideload key, so the Play-installed copy needs an Android client for the
   upload key's certificate beside the one for the sideload key: in the Google Cloud project that holds the stage Web
   client, Create client → Android with package `com.malletcrafts.interiorestimate.stage` and the SHA-1 of that
   certificate, which Play Console shows under the stage app → App signing ("Google setup", step 4). Code cannot do this,
   nothing changes in the repository and no secret is added; the Web client id stays the same. **The Play-installed
   stage copy signs in with Google (Amit, 24 Dec 2026).** Without such a client the Google chooser fails on a
   Play-installed copy ("Google sign-in is not available on this phone right now."), while survey, export and share work.
5. **Only then, switch the upload on.** GitHub → `mallet_estimator` → Settings → Secrets and variables → Actions → the
   **Variables** tab → New repository variable `PLAY_STAGE_ENABLED` = `true`. The next push to `main` sends its stage
   bundle to internal testing. A failed run is re-run by a new push, not by "Re-run": a re-run keeps the run number,
   and Play refuses a version code it has seen.

**What a tester does, once.** The copy installed from the zip is signed with the sideload key, and Android puts no copy
signed with another key over it: the tester removes it and installs from the internal-testing link. **Rooms on the
removed copy that were not sent to S5 QUOTE go with it** — send or export them first. Those that were sent come back
once the person has signed in on a build that has §26; an older one starts empty. From then on Play carries every
update, and the app says so in the two places above. Play's update prompt works only for a copy Play installed; a copy
put on from a file stays silent (choice 2).

**What only Play and a phone can show:** an update offered, downloaded and installed on a Play-installed copy; the
restart; the silence on a copy put on from a file; how soon Play offers a new internal-testing build to a phone (the
Play Store app keeps its own cache); and whether a second quick tap on "Update", made before Play has answered the
first, brings Play's sheet up twice — nothing in the app holds that second tap back.

## 26. Sign in once, send by itself, and rooms come back after a reinstall (25 Dec 2026)

Amit, 22 Dec 2026: "all 6 faces were lined up still all fotos were not sync. fone apk demands lot of logins. it should
not happen."; "fone should sync automatically once its on internet and user is approved to send to mcft"; his answer
"Notice approval itself, send on Save". 23 Dec: "Hide both" (Sync now and Upload on Wi-Fi only); "there will always be a
client as this is how apk is designed". 24 Dec: "when i reinstalled the apk app (stage) i can not see the data which is
available on s5 on apk"; his go-ahead "Yes, stage then phone". The contract is `mcft-interior-estimate`
`docs/public-signin.md` ("The phone's session") and `docs/public-send.md` (section 4 and "Notes for the phone").

**Reviewed twice the same day, and corrected**: after the first review choices 7 to 10, 13, 14, 16, 18, 19, 21 and 22 say
what holds since, and 23 and 24 are new; the second one changed 10, 13, 16, 18, 19, 22 and 23 again.

**Public copies only** (`-PappEnv=stage|prod`): the staff build behaves as it did. **Phone side only: compiled as the
staff, stage and prod copies, not run on a phone, and no request was made to any server.** S5 stage has all of it; S5
production does not have these routes yet. Every numbered choice is Claude's and Amit's to turn round.

Where it is: the rules are `PANO/PublicSignin.kt`, `PublicSend.kt` (from "what S5 holds of a capture"),
`PublicRestore.kt`, `FaceFile.kt` and `UploadNote.roomLine`; the phone's half is `APP/PublicSession.kt` (the session),
`PublicToken.kt` (what a call carries), `PublicRooms.kt` (what S5 holds of each room, and what the sync queues),
`RoomsBack.kt` (rooms coming back), `PublicRoomsUi.kt` (the lines and the questions), and small seams in the one upload
job (`AsIsUpload.kt`, `ReadingsSync.kt`).

**Signing in**

1. **One Google sign-in, then S5's own session.** `POST /api/public/signin` answers a `session` since 24 Dec 2026; the
   phone keeps it and sends it on every call in place of Google's token, 90 days from its last use and a year at most. It
   lies in the app's private preferences, in `public_signin`, which no backup and no device transfer carries, exactly as
   the staff build keeps its password (`S5Session`): private to the app, **not encrypted by the app itself**. It goes out
   in the `Authorization` header alone, and into no log, screen, export or address. An S5 that answers no session gets
   Google's token as before.
2. **Only a 401 ends the session.** It is dropped, Google is asked once, silently through the open app, S5 begins a new
   session, and the refused call is repeated ONCE. The person is asked only when that gives nothing: the pill "Sign in
   again to send". A 403, no network, a 5xx, a 408 and a 429 leave it. After staff's Remove the sign-in itself says
   `removed`; the phone shows it and stops. "Sign out of Google" empties the phone first and then tells S5, whatever S5
   answers.
3. **"Continue with Google" signs in for good an account S5 already knows** (the app was installed again): one tap, no
   "Send to MCFT". An account S5 does not know is put on no list by it (§10); it still asks by its own tap.
4. **An approval is noticed by itself**: `GET /me` when the app opens, when the network comes back with the app open,
   once an hour, and before a room is told to wait. No tap and no Google. A waiting account is asked about at most every
   15 seconds, an approved one every ten minutes. The waiting page closes and what waited goes out. A phone whose Android
   refuses to say when the network is back opens all the same, and does without that one.
5. **A Google sign-in that ends without an account says so in one line**, never nothing. What can be told apart: the
   phone has no Google account to offer; Google refused or is not there; the sheet closed. **What cannot: a sheet that
   closed gives one and the same answer for the person's own Back, a tap beside it, a sheet the phone put away, and
   Google giving up on the account**, so all of them get "Google sign-in closed before it finished. Tap to try again." A
   person's own Back is therefore not silent. If the screen itself was started anew while the sheet was open, its answer
   is lost with the old screen, and the same line is shown on the new one.

**Sending**

6. **A Save goes by itself**, also with the app in the background and after the phone was restarted, because the session
   needs neither Google nor a screen. Nothing else about ✓ Save changed.
7. **What the sync queues without a Save** (`PublicRooms.queue`, `PublicSend.due`), the oldest capture first, and only of
   the account that is signed in (choice 23): a survey prep never sent; a send that ended for want of an approval or a
   sign-in; one that waits out a failure while there is internet; one that says it waits while no job of it is left, so
   that no room can wait for good; one S5 had no space for (choice 12); and a room that is done but lacks a picture of a
   face that has its four lines, or was renamed here, or was sent by an earlier build, of which nothing is known. It runs
   when the app opens, when the network is back, after each send and once an hour. A sign-in S5 does not answer is a
   failed call like any other: the room is tried again.
8. **S5 is asked before a record goes, and what it has is noted** (`PublicSend.plan`; `asisupload/<id>.s5.json` beside the
   upload's state): the record's version and, for each picture, what it was cut by. A picture that is there is not sent
   again unless its lines moved and were saved. A job without a Save sends the record only where S5's names another
   client, site or project, another size, or a picture otherwise. So a send that was cut short completes itself, and an
   update from an earlier build sends nothing twice. A site or a project's title that S5 has and this phone has not goes
   back with the record: no Save takes a name off a room.
9. **The room's line** stands under its tile, in the Queue and behind ⋮ in survey prep: "On web ✓ 14:05 · 2 of 6 photos ·
   Right wall, Floor: the four lines are not set yet". The reasons are: the lines are not set, they do not enclose a
   face, the picture is over S5's 8 MB (it no longer holds the others back, and is not made again until its lines move),
   or this phone has no picture of that face. A send that ended early, or waits out a failure, where S5 has a part of the
   room reads "Not all of it is with MCFT: …" and never "Not on web". Where the account cannot send, a room says why it
   cannot now, not why it could not then: declined is not told as still waiting. It is red only where the person can do
   something about it. Someone who uses the app without signing in sees no such line (§22).
10. **A record at S5 that is not this phone's own is never replaced without a yes** (`PublicSend.record`). This phone
    knows its own by the version S5 gave it. That version is kept while the next record is on its way, and beside it a
    mark of what that record says: so an answer that never came asks nothing, whether the record arrived or not.

    **Before this phone's first look at a room, the build that sent S5's record says whose it is**
    (`PublicSend.earlier`): a record carries its build's version, "0.3.<run>", and no build up to run 417 could put a
    room on another phone. So a record of such a build is this phone's own last word of a room it holds, and what waits
    here goes by itself: a Save the earlier build could not send, a name changed since, a picture that never went. A
    record of a later build was sent by another phone. That does not depend on either clock. (417 is the last run of
    `android-app.yml` before this build, on `43916e4`, 23 Dec 2026, read from the repository's own runs on 25 Dec 2026;
    were the old code built once more before this ships, rooms sent by that build would only be asked about.) The
    moment is asked for one thing alone: rooms that Android itself copied to this phone, out of a backup or as a new
    phone was set up from the old one. What S5 took from an earlier build after the last moment that this phone's own
    upload had to do with the room was not sent from here. Ten minutes are allowed for a phone's clock that is behind;
    one further behind asks once more than it need, and one that is ahead weakens this check and not the first.

    **Where S5's record is not known to be this phone's the two are compared whole**: the room's sizes, each surface's,
    every mark with its place, its corners and its note, and the names. Not the four lines, which are pixels of a
    picture; not the figures, which S5 keeps one by one; and not a client S5 may have written itself (choice 13). When
    they say the same, S5's is this phone's own. When they do not, nothing goes by itself; a Save asks, and so does a
    room that is called something else here than there, for only the person knows which is the later name. Otherwise
    nothing is said: the difference may be this phone's own marks, not saved yet. Where a version is known and another
    stands there, whatever waits here asks. The question comes as the room is opened, the safe answer first — "Leave
    MCFT's copy as it is" or "Replace it with this phone's copy" — and a yes is for that one version. To take S5's copy
    instead, the person deletes the capture here and brings it back.
11. **Where MCFT has worked on a room its record stays MCFT's**: the pictures S5 does not have and the figures of the marks
    both have go on, no figure of a mark drawn since does, and the room says so on its line and as it opens. Changing its
    marks means photographing the room again. That S5 holds a room this way is known from the last look at it, which is
    made when a room is sent or comes back, not each time it is opened.
12. **A full store is said in megabytes** on the room's line and in the banner, which turns amber. The rooms wait and are
    tried again as soon as S5 has taken any room since, else by ONE room after six hours, and by every Save.
13. **The client, the site and the project go in every record that has them.** A rename or a move on the phone reaches
    S5: the room's record is sent once more, also of a room that was sent long ago, and also where the name was changed
    before S5 was first asked. What S5 calls a room is noted from S5's own record, as it was read or taken, and never
    from the phone: a name that did not go is still seen to be another one.

    **S5's title and site belong to the project's row on the phone, and every record takes them from there**, a new
    room's too. One step puts a room into the project S5 has it in, by client, title and site (`Catalogue.place`): as
    it comes back, as it is listed again, as its client is named. So nothing it is called at S5 changes by coming back,
    nor later, until the person renames or moves that project. **Two sites under one title are two projects**,
    whoever's they are, for no client has a title twice on a phone: the second is filed as "2BHK (Flat 17)"
    (`PublicRestore.apart`), a title S5 is never told; one without a site stands apart too. For the same reason a
    public copy refuses to give a project a title that another project of the same client, or of the "(no client)"
    folder, has already.

    The sender's name is never put in the client's place. A room can only be without a client when it came back from S5
    so: a record stored before 22:26 IST on 23 Dec 2026 whose client is the account's own Google name or e-mail is
    taken as "not given", for S5 could write it there itself. Such rooms are filed under "(no client)", their line says
    it, and the list of clients says it with a pill, "Name the client", which asks project by project whose it is. The
    question lists the rooms with a tick each, and the name is for the ticked ones alone: two clients' flats of one
    title at one site cannot be told apart by anything S5 has, so the person unticks the other's and is asked about
    them next. Once named, a project takes S5's title again where the client has no other of that title. The "(no
    client)" folder itself is no client and cannot be renamed as one.

    **No room is given another client by itself.** One that stayed behind when its client was renamed on an earlier
    build keeps the old name, here and at S5 (see "Not covered").
14. **The newest capture of a room stays the current one on staff's page.** A record sent makes its capture the room's
    current one, so when an older capture's record goes by itself, every newer one's goes once more after it, one sent by
    an earlier build included. (Until §27 the newest one's alone, and not after an older capture that nobody had saved.
    What holds where that older one's send is cut short, or its answer never comes: §27, choice 14.)

**Rooms coming back**

15. **What comes back is what S5 holds**: the marks, the figures, and one picture for each surface, already squared. **The
    360 itself was never sent and is gone.** Such a room has its six tabs, and no 3 · 360 step; its four lines lie at each
    picture's corners, set and locked. The size is the record's: where it is not the laser's (the face was squared
    through a reference on the phone that sent it) a hidden, locked reference that is the whole picture holds it. A
    surface S5 has no picture of is black, keeps its marks and has no lines. A single photo comes back under its room's
    own name as a photo. A room without a site stands under "(no site)", one without a project under "(no project)"; the
    first can be moved, the second renamed. The room's one file on the phone is its pictures one after another, the first
    of them what any picture viewer shows (`FaceFile`).
16. **They come by themselves after the person's own sign-in, and to a phone that holds no rooms**, the newest first.
    **After an update over a phone that holds rooms already they are only offered**: no build before this one noted
    what was deleted, so nobody can tell a deleted room from a missing one. The list of clients then says "MCFT has 2
    rooms of yours that you cannot open on this phone.", with "Bring back" and "Not now", and counts only what still
    cannot be opened, which is what no project on the list shows (§27, choice 11). "Bring back my rooms" in the
    drawer asks at any time, for every room, those deleted here until that tap with them; one deleted after it stays
    away, and the request stands until it is answered, whatever ends a run in between. **What was deleted on this
    phone does not come back by itself.** The list of deleted rooms is this phone's own and does not go to a new
    one.
17. **The banner says how it goes**: "Your rooms are coming back from MCFT: 2 of 5", and for the drawer's row also how it
    ended. Each room is on the list as soon as it is whole; the app stays usable meanwhile.
18. **Nothing on the phone is overwritten, not even partly.** A capture whose id the phone has is not asked for,
    whatever S5 has of it. A room is read into the cache first; its files are then written where nothing looks at them,
    and its row, without which the app does not know of it, goes in last, in one step, when its project's row is on
    disk already. A run that is stopped goes on where it was: the rooms that are here stay, and pictures already
    fetched are not fetched again. A row that has neither its picture nor its marks any more — what an earlier build's
    "Remove local copy" left — is not "on the phone": it is given both, the picture last, so that one cut off half way
    is filled anew. It keeps the names it has here where S5's record is an earlier build's, and S5 is told of a name
    that was changed since; where another phone sent the record since, it takes S5's. And a person who asks for their
    rooms also has those listed again that are here and in no project the tree lists: an earlier build left a sent room
    behind when its project was renamed. Each stands under the client it has here, in the project S5 has it in, at that
    project's site.
19. **Every figure is S5's own**, not the record's older copy. A figure that is only in that copy was never taken or
    was taken out since, and S5 cannot say which: it is kept, counted on the room's line, and asked about when the room
    is opened ("Keep them on this phone only" or "Send them to MCFT"). A figure S5 answers nothing about is kept the
    same way, without a question. Changing such a figure sends it, also one MCFT took out: measured again it goes as a
    new one. One of a mark that S5's record does not have was not taken out there, but synced under another account: it
    goes with its mark. Figures that were kept back while MCFT held the room go with the next Save once MCFT's copy is
    gone.

**The rest**

20. **Sync now and Upload on Wi-Fi only are not in a public copy's drawer** ("Hide both"). A Wi-Fi choice made under an
    earlier build no longer holds the hourly pass back. The Queue stays.
21. **"Remove local copy" is not offered in a public copy**: its words promise that a copy stays with the office, and S5
    has no 360 to keep. A capture that waits to be sent again counts in the Queue again. The question before a delete says
    what stays with MCFT, under whichever account. (That no delete reaches S5 held until §27.)
22. **45 new texts**, English as their Marathi value, in `mr-pending.tsv`.

**Whose a room is** (after the review: an update, or a rename, sent one person's rooms into the next person's account)

23. **A room is one Google account's: the one that was signed in when it was last saved or sent** (`PublicSend.mine`;
    the account is known by a digest of Google's own id of it, `PublicSignin.account`, so a new e-mail changes nothing.
    One that signed in under an earlier build is known by a digest of its e-mail until Google has named it to this one,
    and by both from then on, `PublicSignin.marks`). **A credential and its account are one thing**: Google's token
    names its account, and S5's session is kept with the one it was begun for. When Google names another account than
    the one held, the phone is that one's from that moment, with no status, before S5 is asked anything and whether S5
    answers or not. A job goes by the account of the credential it holds, never by who the phone says is signed in, and
    sends no other account's room. The sync, its jobs, the newest capture of a room and the full-storage line look at
    that account's rooms alone. Under another account the room says "Saved with another Google account. It is not sent
    with this one.", and opening it asks, the safe answer first — "Do not send it with this account" or "Send it with
    this account". Not even a Save sends it: the Save asks again. With the yes it goes whole, and is the new account's
    from then on; what the first one sent stays with the first. When the first account signs in again, its rooms go on
    by themselves. A room saved while nobody is signed in is the first account's that signs in while it waits, also one
    that an earlier build had sent under another account, which it did not note. A sign-in that changes in the middle
    of a send ends that send. "Sign out" stands, whatever was still on its way: a late answer is not kept, Google is
    not asked, and no session is begun.
24. **A room S5 was given and has no more is never sent again by itself**: MCFT deleted it there, or an earlier build,
    which noted no account, sent it under another one. Nothing of it goes, its line reads "Not on web: MCFT does not have
    this room under this Google account. Open the room and save it to send it", it is not asked for again until another
    account signs in, and a Save sends it whole.

**Not covered, or not certain**

- **A room that is on the phone is not brought up to date from S5.** What MCFT corrected is seen after a conflict on that
  figure, or by deleting the capture here and bringing it back.
- A room that came back cannot be squared anew from its 360. Its lines can be unlocked and moved inside a picture, which
  then sends a smaller cut of that picture.
- Marks that were changed but not saved with ✓ go along when a record goes by itself, as they always did in a job that
  ran later.
- Two captures of one room that were both saved without internet are sent the older first, but Android decides which job
  starts first; the last one sent is the current one on staff's page.
- A room an earlier build saved and never sent carries no account. It is taken for the one that is signed in when this
  build first sees it waiting, as every earlier build took it.
- **A client that was renamed on an earlier build after its rooms were sent**: those rooms keep the old client, here
  and at S5, and the site S5 has. Which project is theirs now cannot be told: the old one may have been deleted, or
  moved too, and "Main site" is every client's. They are listed under the old client (§27, choice 12, which also says
  how the person puts them under the new one).
- A Google account whose e-mail was changed before the update, with a room that still waited then: the phone knew the
  account by the old e-mail alone, so it asks once whether the room goes with "the account that is signed in now".
- A room that another phone, set up by Android from this one and still on an earlier build, sent within ten minutes of
  this phone's own last upload is taken for this phone's (choice 10).
- A room that goes to a second account and later back to the first takes S5's figures there, where the two differ.
- A picture S5 gives that the phone cannot read is left out, and the next Save then says that the room has none.
- Hiding the Vendor review layer and Freeze on a public copy's screens is still owed (§24 item 7).

**What only a phone can show**: Google's silent ask and what it looks like; a send with the app closed, and whether the
phone maker's battery saving lets it run; the network coming back; a session over a day and over weeks; how the lines
read under the tiles at 360 dp; the memory six squared pictures take on the Mi A3; a long run of many rooms, which
Android stops after ten minutes and starts again; and every page of the questions, the offer's line and the list of
rooms under "Which client is … for?".

**A short test for Amit, on the stage copy, once this build is on his phone from Play:**

1. Open the app. It should ask Google nothing, or once, and the banner should be green. Every room that was with MCFT
   before the update should still say "On web ✓" — but one that MCFT deleted, or that was sent under another Google
   account, says that MCFT does not have it under this account. If a line says "MCFT has … rooms of yours that you cannot
   open on this phone", those are rooms that were deleted here or left behind by a rename: "Bring back" brings them, "Not
   now" puts the line away.
2. Take a room, set the four lines on two walls, tap ✓ Save and close the app. After a minute staff's page
   (`https://stage.estimate.woodugift.com/projects`) should show it, and under its tile the phone should say
   "2 of 6 photos" with the walls that are missing.
3. Set the lines of the other faces and tap ✓ Save. The line should come to "6 of 6 photos" by itself.
4. Rename the client. The room on staff's page should show the new name without another Save.
5. Delete that one capture on the phone, then tap "Bring back my rooms" in the drawer. It should come back with its
   marks and figures, on flat pictures, without the 3 · 360 step.
6. Only with a second Google account that MCFT has approved: sign out, sign in with it, and open the app again. The first
   account's rooms should say "Saved with another Google account", and staff's page should show none of them under the
   second one. Sign in with the first again: they should say "On web ✓".
7. Only when every room's line says "On web ✓": remove the stage app, install it again from Play and tap "Continue with
   Google". All the rooms should come back by themselves. **Anything that was not sent is lost with the app, and so is
   every 360.**

## 27. A capture can be deleted at MCFT from the phone, and a project lists its own client's rooms alone (25 Dec 2026)

Amit, 25 Dec 2026, testing 0.3.420: "i should be able to delete any capture as a staff from fone as well", and, asked
whose: "Everyone: their own only"; "i could see two same clients on fone … where as only one client was created" — the
second was "(no client)", and one room stood in both. The contract is `mcft-interior-estimate` `docs/public-send.md`,
section 5 and "Deleting" in its notes for the phone (S5 stage has it since `780f7fa`; S5 production does not yet).

**Public copies only**: the staff build behaves as it did. **Compiled as the staff, stage and prod copies and run on a Mac
against S5's own code, not on a phone, and no request was made to any server.** Every numbered choice is Claude's and
Amit's to turn round. Where it is: `PublicSend.undeleted`, `UploadNote.dropLine` and `TreeKeep.lists` in `PANO/`;
`PublicRooms.kt` (from "a capture deleted at MCFT too"), the first lines of the upload job (`AsIsUpload.kt`),
`CaptureFiles.kt`, the delete question in `CaptureScreens.kt`, `isIn` in `Catalogue.kt` and `RoomsBack.split`.

**Reviewed the same day, and corrected**: seven findings, none of which the review called blocking. Choices 2, 5 and 12
say what holds since, and 13 to 16 are new; "Not covered" names what the review saw and this build leaves. Where the
corrections are: `PublicSend.arrived` in `PANO/`; `keepAll`, `shut`, `recorded` and the look in `PublicRooms.kt`;
`loadSurvey` in `MainActivity.kt`; `S5Session.staffHeld`; and `joins` in `RoomPackIo.kt`. Compiled again as the three
copies, with the `:pano` suite; **the corrections were not run on the Mac's benches, nor on a phone.**

**Deleting at MCFT**

1. **The question has three answers where MCFT can be asked**: "Cancel", "Delete from this phone" — which does what the one
   delete did until now — and, apart from both, last and in red, "Delete here and at MCFT". Above them it says that MCFT's
   copy goes with its pictures, marks and figures, that this cannot be undone, and that nobody can bring it back. It is
   offered only for a capture of the account that is signed in now and approved, whose record at S5 this phone knows (it
   was sent from here, or came back). Not while another phone's record stands at S5 and the person has not said yet which
   of the two stays (§26, choice 10). Every other capture, and the staff build, keeps the question it had.
2. **MCFT first, the phone after it.** The wish is noted before anything else. Then the capture's one job is started anew
   and asks S5 for the delete in the place of the send: a send that still waited is gone with that, and one that runs ends
   with the request it is in, whose answer is waited for. Only S5's 200 takes the capture from the phone: its row first, in
   one step with a last look at what the person wants, then its pictures and marks, the note last. Until then the capture
   is here, whole; its line says "Being deleted here and at MCFT. It goes as soon as MCFT can be reached", with why S5
   cannot be asked if it cannot; the Queue counts it; and it does not open for marking, so that it cannot go under
   somebody's hands. That is asked as its row is tapped, and again when its 360 has been read, which takes a while and
   leaves the capture's own screen in use: one deleted in that time stays shut, and so does one MCFT has answered for by
   then, which is on the phone no more.
3. **No answer means asked again, by itself**: no internet, an error of S5's, a sign-in that is over, an app that was
   ended. The other way — refuse, and say "try again" — was not taken: where S5 had deleted it and only the answer was
   lost, the phone would show a capture as kept that MCFT no longer has, and it would be left to the person to notice.
   S5 answers a repeated delete the same as the first, so asking again ends right from every point.
4. **A refusal leaves everything as it was, there and here**, and is said first on the capture's line: "Not deleted: MCFT has
   worked on this capture, so only MCFT can delete it", or that MCFT has frozen the room. It is not asked again by itself;
   the next Save or delete takes the sentence away.
5. **"Keep this capture" stands in the delete's place while MCFT has not answered**, and takes it back. So does a Save, of
   a room pack put into the room for one. Had S5 deleted it by then, the phone's copy stays all the same and says that MCFT
   does not have it; a Save sends it whole. A sign-out takes every such delete back at once (choice 13).
6. **The answer to the last record may never have come**, and that record may land after the delete. S5's list is read then,
   and the delete asked for again if the capture is in it.
7. **It does not come back**: not by "Bring back my rooms", for S5 has it no more, nor by a sync, a rename or a job that was
   queued. **Another phone of the same account keeps its copy and sends nothing of it by itself** (§26, choice 24): the next
   time something of it would go, that phone asks S5 first, finds nothing there, and says so on its line. A Save there
   sends it, whole. Then MCFT has it again, and this phone has it back only when its person asks for their rooms.
8. **Was it the newest capture of its room, the next newest is MCFT's current one**: S5 takes the one it was sent last, which
   is why every newer capture goes once more after an older one (§26, choice 14).
9. **The space is free at once**, so the oldest room that waits for some is tried right away.
10. **A project, a site or a client that is deleted on the phone is as before**: the list's row goes, its captures stay on
    the phone unlisted, nothing is asked of MCFT, and "Bring back my rooms" lists them again. There is no delete of many
    captures at MCFT.

**Whose rooms a project lists**

11. **One question stands behind every list** (`TreeKeep.lists`, asked as `isIn`): in a public copy a capture is a project's by
    its client and its title, in the staff build by its title, to the letter as before. The lists, the counts, the tiles,
    the exports, the room codes, the recent rooms, the rooms chosen for a site and the room packs all ask it.
12. **A room that was left behind under its client's old name does not vanish.** A client renamed on a build before run 420
    left its sent rooms there, and only the shared title showed them. As this build starts for the first time they are
    listed under the client they are filed under (`RoomsBack.split`), once: the old name is on the list of clients again,
    at S5's own site where that is known and otherwise at "(no site)". Nobody's client is changed, here or at S5. A room
    that nothing showed stays unlisted; one whose project was deleted here, but which another client's project of the same
    title went on showing, is listed once more, and stays away when that project is deleted again. **To put them under the
    new name** the person gives the old client's project a title that the new client has not, and then renames the old
    client; every room follows, at S5 too ("there and back", §26's way until now, is refused, for the old name is taken
    again). That the app joins two clients by itself was not built. By which tree this is judged, and when it is due
    once more: choice 15.

**After the review**

13. **No delete waits for its account to come back.** A sign-out takes back every delete that MCFT has not answered, as
    "Keep this capture" takes one back, and the captures stay, here and at MCFT. So does a sign-in with another Google
    account than the one that was signed in, and the first sign-in on a phone that held none: a backup carries the rooms
    to a new phone, and what was noted of them with them. Left noted, such a delete said nothing while its account was
    away — the line, the button and the lock on the room are for the account that is signed in — the room opened for
    marking, and the first sync after that account was back asked MCFT for the delete, unasked; signing in to tap "Keep
    this capture" did not help, for that sign-in started it. **Nothing is said as it is taken back**: with the account
    back the capture reads "On web ✓" as it did, and whoever still wants it gone deletes it again. Had MCFT deleted it in
    the moment of the sign-out, choice 5 holds: the phone's copy stays and says that MCFT does not have it. The other
    way — keep the wish, and ask once more when the account is back — was not built: it is a question about a capture
    the person may have marked since, on a screen that has only just opened.
14. **The newest capture stays the current one also where the older one's send is cut short, or its answer never comes**
    (§26, choice 14; choice 8 here). Two things kept it from that:
    - A capture that nobody saved, or that an earlier build left waiting, is sent as for a Save. That Save was ended only
      by the end of its send, so while its pictures could not go — no signal, memory, an error of S5's — every try sent
      its record again; and as such a record goes by itself, every newer capture of the room went after it again, at
      every sync, with the older one left as the current one each time. **S5's answer to that record now ends that
      Save.** The try that follows completes the pictures and sends no record; the newer ones go after it once. And a
      capture that MCFT deletes in that time is not put back by the next try, which the Save that still counted did
      (§26, choice 24).
    - An older capture's record went by itself and landed, and its answer never came, or the app was ended before the
      answer was noted. The next try found S5's record to be its own, had nothing left to say, and no newer capture went
      after it: the older one stayed the current one until somebody saved the newest. A record on its way is noted by
      what it says (§26, choice 10), so **the look before a send now sees that it is there after all**
      (`PublicSend.arrived`: S5 has another version than the one this phone knew, saying what was on its way) and sends
      the newer ones after it, as an answer does. After an answer and after that look alike they are marked before the
      version is noted as known, so that nothing which ends the app in between leaves them out. This one is older than
      this build.
15. **The one-time listing of choice 12 goes by the tree a public copy shows, and is due again after a staff build.** It
    runs as the app's process starts, and ran before any screen forgot a staff sign-in that an earlier staff build had
    left (§24, choice 14). With that sign-in stored a project stands under the client S5 names; without it, under the
    one the phone's own list has. So the step judged by a tree the app then stopped showing, found nothing to list and
    noted itself as done, and the rooms filed under S5's name were in no project. **The staff sign-in is now forgotten
    first, in that step.** And where one is found — anything of an S5 sign-in, or an ERP key pair — the step is due once
    more: a staff build ran here since, signed in, and that one lists rooms by their title alone. So a phone that goes
    from a public copy to a staff build and back has its rooms listed. That it is due is noted before the sign-in goes:
    a start that is cut off there finds it again.
16. **A pack's rooms go into the project the tree lists, and no second one is made for a client and title** (a public
    copy; a staff build takes packs in as it always did).
    - A room pack made its project's row at "Main site" every time. Where the client's project of that title stands at
      another site, or at "(no site)" as rooms that came back without one do, there were then two projects of one client
      and title, which §26's choice 13 rules out: both listed every room, and the site of whichever sorts first went
      into the rooms' records at the next sync. Now the room joins the project the tree lists, at the site it stands at,
      and a row is made only where the tree lists none (`TreeNav.existing`, which "New site" asks too). Older than this
      build.
    - A project pack or a client pack took a project for "here" by any capture of its client and title, also one that
      no project lists because its project was deleted from the list (choice 10), and then made no row: the new photos
      were counted as taken in, and nothing showed them. "Here" is a project of the tree, as the screens list it.

**Texts**: 8 new, English as their Marathi value, in `mr-pending.tsv`. The review added none.

**Not covered, or not certain**

- What another phone put into the capture since this phone last looked goes with the delete; that phone keeps its own copy.
  So does a figure that staff corrected on their page: by S5's rule that does not make a capture MCFT's.
- With the app closed Android chooses when a delete that found no answer is tried again: after half a minute at first, then
  later and later, at most five hours; opening the app, the internet coming back and the hourly pass try it at once.
- On a phone that comes straight from run 417 such a project stands at "(no site)", for that build noted no site. S5 keeps
  the site of the rooms it has; a NEW room taken in that project has none there either, until the person moves the project to
  its site on the phone, which every room of it then follows.
- The codes staff typed for rooms are kept by the project's title and the room, so two clients whose projects have one title
  share them on the phone.
- Another phone that still has the capture goes on saying "On web ✓" until something of it would go from there: nobody
  tells it of the delete.
- That MCFT has worked on a capture or frozen its room is learnt by asking, so the question offers the delete there too.
  Staff's page has nothing today that makes a capture so; the two refusals were seen on the Mac alone.
- **A store that stays full, where the room has a newer capture too** (seen by the review; older than this build). A capture
  that S5 has no space for sends its record at each try — it has to say which pictures it brings, and to take that back
  when they are refused — and that record goes by itself, so every newer capture of the room goes after it. Their send
  then reads as "S5 has taken a room since", which is what starts the try again (§26, choice 12). So the tries come with
  every sync instead of every six hours, each with a look and a record for every newer capture and one picture that is
  refused. Nothing is lost, and it ends when there is space; with no newer capture of that room the six hours hold.
- A capture that an earlier build had sent in part, whose lines were moved since, and whose first send by this build is
  cut short after its record (choice 14): the pictures that build sent stay as it cut them until the next Save. Before,
  the try that followed sent them again with the record.
- A staff build that was signed out again before the public copy came back leaves nothing by which this build can tell
  that it ran (choice 15). Rooms it filed under a name the phone's own list does not have stay unlisted until the person
  asks for their rooms: "Bring back my rooms" lists them again.
- Two projects of one client and title that a room pack made on a build up to 0.3.420 stay until the person deletes one
  of them from the list (choice 16); the site MCFT has follows at the next sync.
- A pack taken in for a client and title whose project was deleted from this phone's list makes that project again, at
  "Main site". The rooms that were left unlisted stand in it again, as they would in one made by hand, and MCFT is told
  that site for those it has.

**A short test for Amit, on the stage copy, once this build is on his phone from Play:**

1. Open the app. Each client should show its own rooms and no others; "(no client)" only the older ones. If a client's old
   name is on the list again, those are rooms left behind by a rename (choice 12).
2. In a TEST room whose line says "On web ✓", tap Details, then Delete at the bottom, then "Delete here and at MCFT". It
   should say that it is being deleted, and within a minute be gone from the phone and from
   `https://stage.estimate.woodugift.com/projects`. "Bring back my rooms" should not bring it.
3. The same with another test capture and the phone in flight mode: it stays and says so. With the internet back it should
   go by itself.
4. Delete one more test capture with "Delete from this phone": staff's page should keep it, and "Bring back my rooms"
   should bring it back, as before.
5. In flight mode, "Delete here and at MCFT" on one more test capture; then "Sign out of Google" in the drawer, switch
   the internet on, and sign in again with the same account. The capture should still be there, say "On web ✓" and still
   be on staff's page: the sign-out took the delete back.

## 28. The camera maker's software waits for the person's yes (28 Dec 2026)

The prod copy, which is in internal testing on Play, carries Insta360's camera software (the SDK; Amit, 19 Dec 2026: "In
now"). For a public release the SDK's licence (its section 16; read on 19 Dec 2026, `mcft-workspace`
`docs/s2-proposals/2026-12-19-public-release/LICENCE-360.md`) wants a person pointed to the privacy policy and asked, at
their first start, before the SDK is initialised. This slice does that. **Both public copies** (`-PappEnv=stage|prod`);
the staff build behaves as it did. **CI compiled it in every copy (run 423, 28 Dec 2026); it was not run on a phone**
("Tests and texts"). Every numbered choice is Claude's and Amit's to turn round.

Where it is: the rule and the two addresses in `PANO/CameraConsent.kt`; the wait in `APP/CameraCapability.kt`, which was
already the only way from the app to the SDK; the page in `APP/PublicSigninUi.kt` (`CameraConsentPage`), in the dress of
the sign-in pages; the line that asks again in the Capture 360 sheet (`APP/TreeShell.kt`); the proof in
`TEST/CameraConsentTest.kt` and in one new step of `android-app.yml`.

**What is known of the SDK, and what is not.** Its maker's documents for this version (1.10.1) say where to initialise
it — in the app's `Application`, before anything else of it is used — and not what that does. They have no word on
privacy, consent or statistics (searched on 28 Dec 2026: the README of `Insta360Develop/Android-SDK` and the Android pages
of its developer docs). The licence does: Insta360 may collect usage statistics through the SDK, with consent. The SDK's
libraries are not in this repository and were not opened for this slice, so the page says of it only what its maker says,
as its maker's word, and makes no claim of its own about data.

1. **Until the yes nothing of the SDK runs.** `CameraCapability.port` is null, so no screen reaches it, and the bridge —
   the one class that names the SDK — is not even initialised. The app is then what a build without the SDK is. That is
   more than holding back the start: the room screen used to ask the SDK whether a camera is connected as it was drawn.
2. **The question is a page of its own, after the welcome page** and before the app, once. On an update, where the welcome
   page was seen long ago, it is the first thing. "Allow" and "Not now" stand one under the other; Back is "Not now", so
   nobody is kept on the page and nobody says yes by leaving it.
3. **A no takes nothing else away and is not asked about at every start.** The Capture 360 sheet has everything it had but
   the camera's own two rows; in their place stands "360 camera: not allowed yet", and a tap on it brings the page again.
   The sheet comes back under the answer, with the sizes typed in it, and the app does not ask for the gallery again as it
   does on its way in: the page stands in place of the app, so what the app starts with is started anew behind it, and with
   the sheet open it is no way in (corrected on 28 Dec 2026, after the review). Tapping Capture 360 itself does not bring
   the page: a person with no such camera would be asked at every photo.
4. **A yes starts the SDK at once**, and from then on as the app's process starts, where its maker wants it — also when
   the hourly sync starts that process with the app closed, as in the staff build. The page says so ("now and each time
   this app runs").
5. **The answer is this installation's**: one more value (`camera_sdk`) in `public_signin`, the file that no backup and no
   device transfer carries, so a new phone asks. It is not the Google account's: signing out leaves it. Nothing in that
   file or anywhere else is cleared, so an update keeps the rooms and the sign-in.
6. **The stage copy asks too, though it has no SDK in it** (CI builds it without, §25): so that Amit sees the page and the
   way back on the copy he tests on. It says so in amber: his answer is kept and nothing starts.
7. **What the page says**: what the SDK is for, who made it (Insta360 is named because the licence asks for it, and nobody
   else is), when it starts, what its maker says it may collect, that the rest of the app works without it, and where the
   question is found again. It does not say that rooms stay on the phone. Two links stand before the buttons: Mallet
   Crafts' own policy (the page this repository publishes, `docs/privacy.html`) and Insta360's.
8. **The maker's own way in is watched by CI.** Code of ours cannot hold back a part that a library declares in its
   manifest: Android creates a `<provider>` before the app's first line runs, and wakes a `<receiver>` by itself. Nobody
   here has seen which parts the SDK declares. So after the Play bundle is built, a step of the `apk` job reads the
   manifest that was really merged and stops the run, naming it, if anything but ours, AndroidX's or Google's could start
   unasked. **Its first run (423, 28 Dec 2026) found 18 parts that can start by themselves and none of them the SDK's.** Were
   a later version of the SDK to bring one, the step is right to be red: that part comes out of the public copy's manifest,
   or the SDK is not in a public copy.
9. **The welcome page speaks of the rooms alone** (`signin.welcome.note`). It ended "Nothing leaves this phone", which is
   more than anybody can say of a phone on which the SDK is allowed. It now says that none of the rooms is sent to Mallet
   Crafts, which the code shows: without a Google sign-in no job of a public copy sends anything (§24, choice 2).

**Owed before a truly public release, and not in this slice**

- **The policy at the first link is to be the new one**, written for the public app and naming the SDK, as the licence asks.
  Today's page (22 Oct 2026) was written for the internal app. The draft is `privacy-draft.html` beside this file: a whole
  page for `docs/privacy.html`, each part with the code it was read from, and highlighted brackets for what only Amit
  knows. He checks and publishes it, with the first build on Play that asks this question and not before. The address can
  stay; if it changes, it is `CameraConsent.POLICY`.
- **Taking a yes back has no button**: it means removing the app or clearing its storage, which takes its rooms too. Nobody
  asked for one.

**What only a phone can show**: whether an SDK that is started by the tap, and not with the app, connects to the camera in
that same run (its maker describes only the start with the app; if it does not, closing and opening the app is enough);
how the page reads at 360 dp and with a large font; the two links; the sheet coming back.

**A short test for Amit**, on the stage copy once it is on his phone from Play:

1. Open the app. The page "Allow the 360 camera software?" should be the first thing, once. Every room should be there
   behind it, and Google should not ask again.
2. Tap "Not now". Open a room and tap Capture 360: "360 camera: not allowed yet" should stand above the two gallery
   buttons, and those and Camera should work as before.
3. Tap that line, then "Allow". The sheet should come back without the line. Close the app and open it: it should not ask.
4. On the prod copy the same, with the camera: after "Allow" the sheet should show "X3 not connected", and connecting and
   shooting should work as before.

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
   refuses the sign-in on the phone, and the app says "Google sign-in is not available on this phone right now." The copy
   on Play's internal-testing track is signed with another key, the upload key, and Play keeps that signature: there is
   no separate app-signing key (corrected 24 Dec 2026). Its SHA-1 (Play Console → the app → App signing shows it) is
   therefore the second Android client; with it the Play-installed copy signs in (Amit, 24 Dec 2026). An Android client's
   own id is never pasted anywhere; it only has to exist.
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

- The public (prod) copy is on Play's internal testing since 21 Dec 2026 and cannot sign in until S5 production is
  deployed (a manual run that asks Amit). Then a closed test, then production.
- P4's content: one site and one project, the storage meter (500 MB is a placeholder), Survey and Wish-list layers only,
  "Last sent"; and the project manager's and Amit's own accounts seeing every option. S5 has none of these either.
- What an approved person may send is built (§24), and so are its own rooms coming back and learning of an approval
  without a tap (§26); S5 stage has the routes, S5 production does not yet. Still owed: hiding the Vendor review layer
  and Freeze on the public copy's own screens (§24 item 7).
- A real "full" signal from S5 (§12); P6's cards and the launcher-icon ribbon; Google's official button art; the
  banner inside Mark, 360 and survey prep (§15). The staff-only Server and ERP sign-out rows are hidden from a public
  copy's drawer since the send slice, and a staff sign-in left by an earlier staff build is forgotten there
  (§24 item 14).
- The 360-camera kit is in the prod copy since 21 Dec 2026 (Amit: "In now") and not in the stage copy; what is still owed
  for it before a truly public release is listed in §28.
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

Sign in once, send by itself, rooms back (§26), on Amit's Mac, where the Android SDK is: `gradle :pano:test` — the whole
`:pano` suite, 148 suites, 2255 tests, none failed, none skipped — and `gradle -PwithApp :app:compileDebugKotlin` three
times, as the staff build and with `-PappEnv=stage` and `-PappEnv=prod`, each without an error. New are `FaceFileTest`,
`PublicRestoreTest` (a synthetic 360 squared as the phone squares it, sent, given back and squared again: the same
pictures, sizes and marks) and `RoomsBackPinsTest`; `PublicSendTest`, `PublicSigninTest`, `UploadNoteTest` and
`RenameRouteTest` hold the rest of the rules, and pins on the `:app` sources hold the order in which a room is filed, the
one ask of Google, whose rooms a sync goes round, and what a job may send. Each rule the review added was broken once on
purpose (44 times in all): a test noticed every one. The stage debug APK was assembled once as CI does, before the review.

The upload job, the sync's public leg, the session, the tree's store and `RoomsBack` were also RUN, as they stand, on the
Mac against stand-ins for the few Android classes they touch, in three ways, none of them part of the repository: against
a small stand-in for S5 written from its two contract files (26 cases, 478 checks), and, on the two benches the review was
made with, against **S5 QUOTE's own code from its repository** (`functions/_lib`, `feature/public-readback`), in memory on
this Mac, with made-up Google keys: 38 cases of sending (66 checks), and 26 (59 checks) most of which begin on the build
before this one, are updated and go on. Every fault the review found was shown there before its correction and gone after
it, but for the network callback, which no bench has. A phone that was bringing eight rooms back was killed at random
moments: before, 6 of 12 kills left a room the tree did not list; after, none of 31.

After the second review of that slice (25 Dec 2026), the same commands: `gradle :pano:test` — 148 suites, 2263 tests, none
failed, none skipped — and the three compiles, each without an error. The rules that changed, the new ones and those that
stand were each broken once on purpose, 87 in all, and a test noticed every one; one it did not notice at first (an earlier
build's record on a phone that has looked already) is held now. On the benches, against S5 QUOTE's own code:

- every case of the second review and of its verifiers was shown before the correction and is right after it. Three things
  are other than the first correction had them, on purpose: no client is changed by itself, a room without a site joins no
  project that has one, and a waiting room of an account whose e-mail changed before the update asks once;
- 90 random histories of one phone with the update in the middle, 219 rooms: before, 54 of 224 were asked about although
  nobody else had touched them; after, none, and S5 had of every room what the phone has;
- 120 random histories of two accounts, 90 of them begun on the earlier build: a room that ended in both accounts'
  projects was put there by the earlier build, by a Save under that account, or by the first sign-in while it waited for
  one (choice 23), and by nothing else. They also showed a fault from before this correction: a figure measured under the
  second account stayed on the phone, unsaid, when the first one's Save went. It goes with its mark now;
- 95 random afternoons with renames, moves, deletes, "Bring back", naming a client and a reinstall, 50 of them with
  renames, moves and new rooms on the updated phone: no room carried another flat's client, site or title, nor a title only
  this phone gave, and a quiet sync wrote nothing;
- the app ended right after every single durable write, in seven scenarios (216 points, and 106 more with the preferences
  Android had not written yet lost): right in the end every time. Before, 6 of 81 were not;
- rooms that Android copied to a second phone, and a phone's clock a year ahead, nine minutes behind and an hour behind.

**Not run:** the app itself, on a phone or an emulator; any screen, the question with its ticks among them; Google's sheet;
any request to S5's servers; a release bundle.

Deleting at MCFT and whose rooms a project lists (§27), on the same Mac: `gradle :pano:test` — 148 suites, 2269 tests, none
failed, none skipped — and the three compiles, each without an error. 59 rules of this slice and the 87 of before were each
broken once on purpose, and a test noticed every one; one pin had to be tightened first. The app's own files, as they stand,
ran against S5 QUOTE's own code at `780f7fa`, in memory, with made-up Google keys:

- 22 cases of deleting (105 checks): where it is offered; offline, five kinds of failed answer, a lost answer, a sign-in that
  is over; MCFT's own work and a frozen room; a send that waits, one that runs, a last record that lands after the delete;
  taking it back by the button or by a Save; the newest of several captures; a second phone, on this build and on 0.3.420;
  another account; a single photo; a project deleted on the phone;
- 10 cases of the lists (41 checks) on phones updated from run 417 and from run 420. On 0.3.420 eight of the checks fail: what
  Amit saw is one of them;
- the app ended right after every single durable write of a delete and of the first start after the update, in nine
  scenarios: 104 points, 96 with the preferences Android had not written yet lost, 104 with no job kept by Android. Right
  in the end every time;
- 267 random histories of one or two phones that begin on run 417, on run 420 or on this build and go on with deletes here
  and at MCFT, deletes from the phone alone, Saves, marks, renames, MCFT's own work and deletes, answers that never come and
  an app that is ended: no capture nobody deleted was lost or halved, none that was deleted came back but by a person's Save,
  and every one was listed (the last 100 were also asked whether under its own client alone: they were). They showed that
  an older capture nobody had saved took the newest one's place on staff's page (§26, choice 14), which 0.3.420 does too.
  Six versions of the app with one rule broken each were run the same way: the histories or the cases caught five, and the
  sixth breaks nothing, for a second look catches it;
- the benches of the slice before this one again: the same results but for two things, both from choice 12. Rooms left
  behind by a rename are listed now; and in 6 of 50 random afternoons a new room was taken in a project listed that way on a
  phone updated from run 417, and had no site at S5 (see "Not covered").

**Not run:** the app on a phone or an emulator; any screen, the new question among them; WorkManager itself, whose place a
stand-in took; any request to S5's servers; a release bundle.

After the review of that slice (25 Dec 2026; §27, choices 2, 5, 12 and 13 to 16), the same commands: `gradle :pano:test` —
148 suites, 2274 tests, none failed, none skipped — and the three compiles, each without an error. New are five tests and
one rule in `PANO/` (`PublicSend.arrived`, tried on a record that landed, one that never did, one that says what S5 had
already and another phone's); the rest is held by pins on the `:app` sources. 21 rules of the corrections were each broken
once on purpose, and a test noticed every one. Three pins were replaced by ones that hold more: where the newer captures
are marked (the line moved into one place that the answer and the look both ask, and the order of marking and noting is
pinned with it), the row a room pack makes (now with the question it asks first), and the order of the one-time listing
(now with the staff sign-in forgotten before it). **Not run:** the benches against S5 QUOTE's own code, on which none of
the seven was shown before its correction or seen gone after it; and, as before, the app on a phone or an emulator, any
screen, and any request to S5's servers.

The camera software's wait (§28, 28 Dec 2026), on the same Mac: `gradle :pano:test` alone — 149 suites, 2281 tests, none
failed, none skipped. New is `CameraConsentTest` (7): the rule's whole table, and pins on the sources that there is one way
to the SDK and the rule stands on it, that one button says yes, and that a no takes nothing else of the sheet away.
13 things were broken once on purpose, in the seam, the start, the page, the sheet and the workflow, and a test noticed every
one. The new workflow step's own script was run on the merged manifest of an earlier local build of the prod copy, which has
no camera in it (it passes), and on the same file with a provider, a receiver, an exported activity and a start-up
initialiser of another maker added (each stops it, by name). CI (run 423, on `b801b5d`) then compiled `:app` as the staff
copy with and without the SDK, as the stage copy and as the prod bundle with the SDK, and ran that step on the prod bundle's
manifest: 18 parts, none of them the SDK's.

After the review (28 Dec 2026; choices 3 and 9): one test more, one that holds more, and four more things broken once on
purpose, each noticed. Ran `gradle :pano:test` for the 15 suites that read what was changed: 262 tests, none failed, none
skipped. The whole suite and `:app` are CI's.
**Not run:** nothing of it was tried on a phone, the question and the sheet's return among it.

To try on a phone once Amit's setup is done and CI has built the stage APK:
1. Install it beside today's app; the label says "(Stage)" and the welcome page has the STAGE ribbon.
2. "Use without signing in": the app opens with no ERP sign-in page; make a room and a mark; export and Share work.
3. Drawer → "Sign in with Google" → chooser → the amber banner; "Send to MCFT" → the waiting page.
4. Staff approve or decline on S5's page; "Check again" → the green banner, or the closed page.
5. Aeroplane mode: the offline line shows, and nothing already done is lost.
6. Both apps open; Share works in each (§4).
