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
| built by CI | the `apk` job (Play, as today) | the `stage` job (artifact) | nobody |

The default build keeps talking to stage, as it did. Production keeps today's application id on purpose: it is the
listing that becomes the public app, and Amit's "Separate app id, internal only" is the stage copy. The production
address is spelled ONCE in `build.gradle.kts`, behind `appEnv == "prod"`, so a stage copy cannot reach production
("Stage always talks to stage, prod to prod"); a test pins that it appears once and where.

## 3. CI builds the stage copy in a job of its own and publishes nothing

`.github/workflows/android-app.yml` gains a second job, `stage`, after `apk`. The `apk` job — tests, debug and release
assemble, the `android-latest` release, the Google Play internal upload (`packageName:
com.malletcrafts.interiorestimate`), the Drive channel — is not touched and builds WITHOUT `-PappEnv`, so a push gives
Play exactly what it gave before, and a stage app cannot land on the production-id listing (nothing that uploads
builds it, and Play would refuse the package name anyway).

The `stage` job has `permissions: contents: read`, runs `gradle -PwithApp -PappEnv=stage :app:assembleDebug`, and
uploads the APK as the workflow artifact `mcft-estimator-stage-apk` (30 days). It has no release, Play, Drive or
keystore step; its one secret is `GOOGLE_WEB_CLIENT_ID` (§5). It is a job of its own because `apk` publishes what
matches `mcft-interior-estimate-*.apk` in the repo root (to the rolling `android-latest` release, on `main`), and a
second APK built inside that job could be swept into it. The stage APK is signed with `signingConfigs.debug`, the
committed sideload keystore (its SHA-1 is in "Google setup"). It does not run `:pano:test`: `apk` does, on the same
push. The prod identity is not built by CI at all.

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
- The Google Cloud, Cloudflare and GitHub-secret setup above, and the stage copy's own Play listing
  (`com.malletcrafts.interiorestimate.stage`, made by hand in Play Console) with a bundle upload for it in CI; today
  the stage APK is a workflow artifact for sideloading.
- P4's content: one site and one project, the storage meter (500 MB is a placeholder), Survey and Wish-list layers only,
  "Last sent"; and the project manager's and Amit's own accounts seeing every option. S5 has none of these either.
- What an approved person may send: no server route, no call site (§13).
- Learning of a change without a tap: pending is checked only on "Check again", a removal while approved only on the
  next ask. A silent refresh when the app opens is the obvious next step.
- A real "full" signal from S5 (§12); P6's cards and the launcher-icon ribbon; Google's official button art; the
  banner inside Mark, 360 and survey prep (§15); hiding the staff-only Server and ERP rows from a public copy's drawer.
- The 360-camera kit stays out of both identities (no `-PwithCamera`) until a licence that allows it has been read.
- Marathi (§21).
- What a public listing needs from Play: a privacy-policy page, the Data safety form, a content rating, and possibly an
  account-deletion route (NOTES §3 item 7). Claude drafts them later.

## Tests and texts

Ran where this was written: `gradle -p android :pano:test --offline` — the whole `:pano` suite, including
`PublicSigninTest` (18) and the i18n guards — and `:pano:i18nGen`. **Not run:** `:app` (no Android SDK; CI is the first
compile of the Compose code, the Google files and `build.gradle.kts`'s `appEnv` code, which `-PappEnv` and
`-PwithApp` alone evaluate), the new workflow job on Actions, a real Google sign-in, and any round trip to S5.

To try on a phone once Amit's setup is done and CI has built the stage APK:
1. Install it beside today's app; the label says "(Stage)" and the welcome page has the STAGE ribbon.
2. "Use without signing in": the app opens with no ERP sign-in page; make a room and a mark; export and Share work.
3. Drawer → "Sign in with Google" → chooser → the amber banner; "Send to MCFT" → the waiting page.
4. Staff approve or decline on S5's page; "Check again" → the green banner, or the closed page.
5. Aeroplane mode: the offline line shows, and nothing already done is lost.
6. Both apps open; Share works in each (§4).
