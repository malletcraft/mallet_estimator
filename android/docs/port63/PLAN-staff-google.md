# PLAN-staff-google — the staff copy signs in with Google, and asks for no ERP password

28 Dec 2026. **A plan; nothing of it is built.** Amit, 22 Dec 2026: "lets park erp till i tell you"; "Staff sign in with
Google too". Phone lines are of this branch (`APP/` as in `DESIGN-public-signin.md`); S5 lines are of
`mcft-interior-estimate` `stage` at `780f7fa` (`LIB/` = `functions/_lib/`).

## What happens today

- The staff copy is the build with no `-PappEnv`. With no sign-in on the phone it opens the ERP e-mail and password page
  (`APP/MainActivity.kt:236`). S5 stage passes them to ERP (`LIB/asis.js:1918-1939`), and the phone keeps the password to
  renew S5's 12-hour session (`APP/S5Session.kt:26-30, 160-193`).
- **It is the same app to Android as the public copy on Play**: one application id (`app/build.gradle.kts:43-44`), one
  signing key, one version number per run (`android-app.yml:71, 227, 243`). So they replace each other on a phone. The Mac
  puts the staff copy over Play's (`tools/mac/mcft-auto-update.sh:10, 199`); a public copy that follows forgets the staff
  sign-in (`APP/MainActivity.kt:128`); the next staff copy asks for ERP again. Read in the code, that is what Amit sees.

## S5 QUOTE: one small slice, stage first

1. **The staff door for Google exists, for the web page only** (`LIB/public.js:386-401`): an account of MCFT's Google
   Workspace gets the same staff session the ERP login gives (`LIB/asis.js:638-642`). It refuses a phone's token on purpose
   (`LIB/public.js:392-394`), so that a public copy's token never opens it. Let it also take a token that Google gave to
   **the staff app**: the token's `azp` is then that app's own Android client id, a new setting. Nothing else in the check changes.
2. **A session that lasts longer for the phone.** It is 12 hours for everybody (`LIB/asis.js:585`). A phone cannot ask
   Google with the app closed (`APP/PublicToken.kt:24-29`), so after 12 hours a send would wait until somebody opens the
   app. S5 should give the staff app a longer one and say when it ends. No new table is needed.
3. **Settings, Amit's**: `STAFF_GOOGLE_DOMAIN` on `estimate-stage` (off today: `/api/health` says `staff_google: false`),
   and in Google Cloud an Android client for the staff app's id and signing key.

## The phone: one build

1. Compile the real Google file and its libraries into the staff copy too; today they come with a public copy only
   (`app/build.gradle.kts:21, 156, 181-186`). `PUBLIC_SIGNIN` stays false, so no public page or rule comes with them.
2. `APP/S5Session.kt` is the one place that signs in. It gains a sign-in with Google's token beside the one with a password
   (`:104-149`), "signed in" without a password (`:50-53`), and a renewal that asks Google silently while the app is
   open (`:160-180`). A stored ERP password is deleted at the first Google sign-in.
3. The sign-in page (`APP/MainActivity.kt:4250`) becomes one button, "Continue with Google", with S5's own sentence when
   it refuses. The "ERP key (legacy)" link (`:4304`) is hidden, its code kept.

**The layers need no work.** Vendor review, the vendor's answers, Freeze and Unfreeze ask S5 with whatever staff session
the phone holds (`APP/LayerSync.kt:131-140`, `APP/S5Session.kt:268-277`), and S5 asks only for `kind: staff`. Every
account of the Workspace is staff, and project manager where a project names none (S5 `docs/staff-google-signin.md:20-24, 69-72`).

## One application id or two

**Two, recommended: `com.malletcrafts.interiorestimate.staff`.** It ends the two copies replacing each other, both can
stand on one phone, and only so can S5 tell the staff app from the public one: with one id and one key Google gives both
the same `azp`, and step 1 above would open the staff door to the public copy as well.

What it costs: a Google client for the new id; the updater reads the version back by the old id (`mcft-auto-update.sh:206`);
a Play listing of its own if it is to update itself (its present updater asks ERP: `APP/SyncWorker.kt:124-136`); and the
rooms, next.

## Rooms already on a phone

- **With the same id** nothing moves. One condition: the Google e-mail must be the person's ERP login. S5 names the staff
  member by it (`LIB/public.js:396-400`), and album work still waiting on the phone is kept by login (`APP/S5Session.kt:73-84`).
- **With a new id the staff app starts empty**: Android gives each app its own storage. S5 has every room that was sent —
  marks, figures, six pictures — but gives rooms back to a public account only (`LIB/public.js:21-23`). **The 360 itself is
  only on the phone.** So: every room to "On web ✓" first, and the old app stays installed until its jobs are finished.
- **Already true today, and worth knowing**: where a public copy lands on a staff phone, rooms never sent are queued for
  the Google account that signs in there, into its public project (`DESIGN-public-signin.md` §24, choice 14). Send first.

## The simplest first step

**Set `STAFF_GOOGLE_DOMAIN` on stage** and add the site's address to the Web client (S5 `docs/staff-google-signin.md:113-130`),
deploy stage once more (a setting counts from the next deployment), and sign in at
`https://stage.estimate.woodugift.com/projects` with a Workspace account. No code, and it proves with a real account what
every later step rests on; that was never tried (`:143`). Then the S5 slice, then the phone build.

To stop the ERP question on one phone meanwhile: send its rooms, stop the Mac's updater, and let Play's public copy take the
staff copy's place. That phone then has no Freeze and no vendor answers with S5.

## Amit's choices

| | Recommended | The other way |
|---|---|---|
| 1. The staff copy's id | its own | shared: less work, and they go on replacing each other |
| 2. How long a staff phone stays signed in | 7 days, renewed as the app is opened | 12 hours: sends wait for the app to be opened. 90 days, as a public copy: somebody who left could still use S5 that long |
| 3. Which S5 it talks to | stage, as today, until production's staff sign-in is proven | production, or one copy for each |
| 4. How it reaches phones | its own Play listing, internal testing: it updates itself | the Mac, as today |
| 5. Rooms on staff phones | send all, keep the old app for a while | first build "bring back my rooms" for staff |
| 6. Later | leave it at three copies | ONE app in which S5 says who is staff: no staff copy at all, but a large change, after the public release |
