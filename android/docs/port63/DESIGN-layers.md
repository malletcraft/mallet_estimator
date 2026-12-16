# DESIGN-layers — layers on a photo, a room's Freeze and its numbered revisions

S2 APK, port 63. Written 7 Dec 2026 (IST) with the build it describes. **Built, phone side only; not yet on Play,
not yet on the phone, and `:app` not yet compiled** (no Android SDK where it was written: CI compiles it). The S5
QUOTE side has been on stage since 07:12 IST, 7 Dec 2026 (`mcft-interior-estimate` `36ddf04`, migration `0013`); its
contract is `mcft-interior-estimate` `docs/layers-revisions.md`, and this file only says what the phone does with it.

**Since then** (7 Dec 2026): that build is 0.3.374 on Google Play (`e052480`), and Amit's answer on it is §11 — the
old project stages are hidden while layers are on.

- `SPS` = `android/app/src/main/kotlin/com/malletcrafts/interiorestimate/SurveyPrepScreen.kt`, `APP/` that folder,
  `PANO/` = `android/pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/`, `TEST/` the same under `src/test`.
- Pictures Amit approved: `docs/s2-proposals/2026-12-04-layers/` (layers) and `docs/s2-proposals/2026-12-06-revisions/`
  (revisions), in `mcft-workspace`.
- Flag: `Features.LAYERS` (on). With it off the screen is the one before this slice, phase band included. Since §11
  the same switch also hides the old project stages outside survey prep.

## 0. Amit's words

4 Dec 2026, on the layers pictures: "pictures look good. what about revisions after estimate?" — and the stage is
**layers**: NO stage to move; every mark belongs to one layer (Survey, Wish list, Vendor review); the photo has a
switch to show one layer or all; Freeze locks the wish list for the estimate.

6 Dec 2026, his eight answers: Freeze locks "The room"; a wish about something already there is a "New wish mark
tied to it"; Freeze with an unanswered wish is "Warn and allow"; unfreeze is "Project manager, with reason"; "Yes,
numbered revisions" (R1, R2 …, each kept as frozen, the next set beside the old with the difference listed); a
changed wish loses its vendor answer; R is counted per room and E per project ("Both"), E going up "On every Freeze
of any room"; the client sees "Latest + what changed" (NOT in this slice). Then: "Yes, build this".

## 1. The record (PANO/Layers.kt)

- A mark's layer is its `born` key (`MarkLife.KEY_BORN`): absent = **Survey**, as S5 reads it, so every room saved
  before this slice is all Survey and opens unchanged. A Line, an area and a chain carry the same key in their
  `extra`. Survey writes nothing (`Layers.joinNew` returns false for it).
- A wish may be `tied` to ONE surveyed mark of its own surface (`Layers.tie` / `untie` / `tieable`); a tie whose
  mark is gone is pruned on save (`Layers.prune`).
- The vendor's answers ride on the surface as `answers: [{id, on, ans, note}]`, `ans` one of `agree`, `change`,
  `cannot`. Answers are entered by MCFT staff on the phone; there is no vendor login.
- **A wish that changes in place, size, type or figures loses its answer** (Amit; contract "What the phone does"
  §5: the PHONE strips it, the server does not). `SPS` `changed()` compares the answered ids before and after each
  edit step and says which wish lost its answer. A copy of a wish joins its source's layer and tie, never its answer.
- New items join a layer by `Layers.joinsAt(stage, picked)`: the layer the switch shows; under All, the layer of
  the item last picked (Survey when none); while frozen, Survey — the only layer still open.

## 2. The layer row (APP/LayerViews.kt `SpLayerRow`)

One row of 36 dp, where the phase band stood (portrait: over the bar; landscape: over the foot of the photo, on
black). The phase band's code stays, behind the flag.

- **The switch**: All · Survey · Wish list · Vendor, each with its count on this photo; the one shown is gold. The
  photo, the plan and the 360 show only that layer (`Layers.shown`, through `seen()` in `SPS`).
- **The picked item's cell** `FD1 ▸` — the VISIBLE handle to its layer, tie and answer (§3). No long press.
- **The room's cell**, apart past a divider: `Freeze R<n>` while open, `Frozen R<n>` while frozen, with
  `Estimate E<n>` under it once the project has one. It opens the room's sheet (§4). The room cell fires nothing by
  itself — Freeze is a button inside the sheet, apart from Cancel — so no firing control sits beside the switch.
- On the photo (`Marks.Over.look`, APP/SurveyPrepDraw.kt): a wish and a Vendor mark in their layer's colour, ❄ on
  them while frozen, the open revision's `+` / `~` against R<n>, and a wish that lost its answer drawn struck (an
  answer given back since is no longer struck).
- The toolbar (+ strip, Undo, Redo, ▲ Tools, Delete) and AIM / FIRE keep their places; the row adds no button to them.

## 3. One item's sheet (`SpItemSheet`)

From the item's cell. Its layer (`Move to` Survey / Wish list / Vendor), for a wish its tie (the surveyed marks of
its surface, or `Untie`), and for a wish its answer (Agree / Change / Cannot, a note). Each act is ONE undo step
that says what it did (`itemAct` in `SPS`); an act refused by the gate says why in amber and changes nothing.

## 4. The room's sheet (`SpRoomSheet`)

- **Open**: the room's state `Open · R<n>`; the tally photo by photo (wishes, answered, Vendor marks); the unanswered
  wishes named and `Freeze anyway` when any is unanswered (warn and allow) — Cancel kept apart from it; once the
  room was ever frozen, what changed since R<n> (+ new · ~ changed · – removed).
- **Frozen**: `Frozen · R<n>`, who froze it and when, the estimate it is in, what Unfreeze will do, a reason
  (needed; S5's limits, `RoomFreeze.reasonError`) and `Unfreeze`.
- Under both: the room's revisions (a tap reads what that one changed, a second tap hides it) and the project's
  estimates. While a Freeze or Unfreeze is on its way the sheet says so and both buttons wait; a scrim keeps the
  photo from being edited meanwhile, and Back does not close the sheet.
- Over both, when S5 refused THIS photo's own Wish-list or Vendor edit (§5, the upload's 409 `changed`): a red line
  that says nothing of the photo reaches S5, not even its Survey, and `Take S5's frozen marks`.

## 5. Freeze and Unfreeze (APP/LayerSync.kt; words in PANO/RoomFreeze.kt)

- **Online only, sent once, never queued** (contract). No network is said as such and nothing is kept for later.
- **Freeze** first saves the room and waits for its upload (polled every 2 s, at most 90 s): S5 freezes what S5
  holds, so a Freeze over an unsent edit would freeze the wrong marks. Upload not done → "not sent", nothing frozen.
  Before that, every OTHER photo of the room on this phone must be on S5: one whose upload is waiting, failed or
  refused refuses the Freeze ("Another photo of this room has not reached S5 yet …"); a photo never queued is not
  waited for. After the wait, an upload that ended done but with its figures refused (`readings not sent: …`) also
  freezes nothing ("The room's figures did not reach S5 …"). Then `PUT …/freeze {base}`. On yes: the room is
  Frozen · R<n+1>, the project's E goes up, the sheet closes.
- **Unfreeze** `PUT …/unfreeze {base, reason}`; on yes the room is Open and the capture's upload is queued again,
  and so is every other capture of the room on this phone whose upload a frozen 409 ended, so what S5 refused while
  frozen goes up now. A read that finds a room open which the copy had frozen (an Unfreeze on S5 or another phone)
  re-queues them the same way (`LayerSync.requeueFrozenRefused`).
- **Answers**: 409 (already frozen / unfrozen by someone else, or a stale `base`) keeps the freeze S5 sent and says
  so; 403 says plainly that only the project manager may unfreeze; 400 names what was wrong with the reason; 503 is
  "send it again"; a missing login says to sign in. Whatever freeze an answer carries is kept.
- **The copy kept**: the last read of a room's freeze and the project's latest E are kept in preferences, so the
  screen opens offline on the last state read. The room's state is read again on opening, on resume, when an upload lands and when the
  room's sheet opens; not signed in or offline, the copy is shown and nothing is said until the sheet is opened.
- **The upload's 409** (`AsIsUpload`): a record refused because the room is frozen marks the upload "refused" (not
  retried) with S5's kind of refusal kept beside it (`frozen` in the upload's state file), keeps the freeze its body
  carries (`LayerSync.keepRefused`) and the phone's record stays as it is — no work is lost; it goes up after the
  Unfreeze. Other captures, other rooms and readings keep syncing.
- **A frozen room's photos** (the behaviour review of 7 Dec 2026): S5 refuses every photo of a capture that holds a
  Wish-list or Vendor item or an answer while the room is frozen. Such a capture sends its record and its Survey
  figures and NO photo (`RoomFreeze.sendsPhotos`, on the copy); a photo refused so under a stale copy is held, not
  the job's end (`RoomFreeze.photoHeld`): no surface is marked missing, the record is not sent again, the freeze is
  kept and the job goes on to the readings. The photos S5 holds are what it froze.
- **This photo's own locked edit refused** (409 `changed`: a wish edited while the copy still read the room open):
  the whole record is refused, Survey included. Survey prep says so once when it sees it, and the room's sheet offers
  `Take S5's frozen marks`: the capture as S5 stores it (`GET …/c/<capture>`) is read, its Wish-list and Vendor items,
  their answers and their figures put back over the phone's (`RoomFreeze.takeLocked`), the phone's Survey kept, the
  undo steps cleared, and the capture saved and sent again.

## 6. What a frozen room holds (PANO/Layers.kt `gate`, `hold`, `selectOnly`; PANO/PhaseTools.kt `toolFor`)

The screen hands every existing rule a GATE (`Layers.gate(view, frozen)`) in place of the old quote stage; no stage
moves. While frozen: Wish-list and Vendor marks are read-only (no move, resize, delete, figure, tie, answer, layer
change); Survey stays editable. Under the Wish list or Vendor view while frozen, the only tool is Select.

## 7. Claude's choices (his to turn round)

1. Select-only in the Wish-list and Vendor views while frozen; under All and Survey the tools stay and draw Survey.
2. While frozen nothing moves between layers, Survey included, and no answer is given or cleared: either would
   change what S5 locked. A vendor answer after Freeze therefore needs an Unfreeze (as on S5).
3. Freeze uploads first and waits up to 90 s; the scrim blocks edits meanwhile.
4. The undo stacks are cleared when the room's freeze state changes, so no undo reaches across a Freeze.
5. Lines, areas and chains are filtered by the switch but not drawn in their layer's colour; the 360 filters but
   has no layer colours; a tie draws no arrow.
6. The item's acts are behind the `code ▸` cell only (a visible handle), not in the toolbar. **Turned round for a
   picked wish on 16 Dec 2026** (Amit: "export - tied to is blank"; "I am not sure how vendor is answering to wish
   list ?"): a picked wish has the named cells `Tie to` and `Vendor's answer` in that cell's place, and a wish may be
   tied to the wall, floor or ceiling it is on — `DESIGN-imagemeter.md` §34. Every other picked item keeps `code ▸`.
7. The room cell reads `Freeze R<n>` / `Frozen R<n>`; the sheet states `Open · R<n>` / `Frozen · R<n>`.
8. The layer row takes the phase band's place and is 16 dp taller than it was.
9. A reading of a wish changed from elsewhere (a remote reading) counts as a change of that wish and loses its
   answer. The reconcile of the copy against S5 is conservative: the phone keeps its own record and only takes S5's
   freeze.
10. A wish that lost its answer stays drawn struck until the next Freeze; given an answer again, it is no longer
    struck.
11. Unfreeze says "sending" while on its way (the existing `app.sending`), not a new text.
12. Three keys are written but not called yet: `layer.showing_all`, `layer.frozen`, `layer.ans_cleared`.
13. (Behaviour review, 7 Dec 2026.) A frozen room's photos are not sent while the capture holds a wish or a vendor
    item, and the upload still ends done with its photos counted as on S5 (no "photos not on the web" line): the
    photos S5 froze are the room's photos.
14. `Take S5's frozen marks` drops EVERY Wish-list and Vendor edit of that photo the phone holds and S5 does not —
    not only the refused one — because S5 takes the record only when all its locked layers match. The alternative is
    to wait for an Unfreeze, after which the phone's edit goes up as it is.
15. After an Unfreeze (or a read that finds the room open) every refused-while-frozen upload of the room is queued
    again, a refused locked edit (`changed`) included: once the room is open S5 takes it.
16. Freeze waits for no photo of the room that was never queued on this phone; one waiting, failed or refused blocks
    it until it is saved again with the network on.
17. A Freeze is refused while the photo's own figures were refused by S5 (finding 5), as a revision would freeze the
    photo without them.

## 8. Not built in this slice

The removed-wish ghost (a wish removed since R<n> drawn faint on the photo); the client page ("Latest + what
changed"); the export of a layer or revision; the room tiles' Open / Frozen pills (the copy they would read is kept);
the Colour button (waits behind this build).

## 9. Gaps in the contract, as the phone meets them

1. There is no route for what changed in an OPEN room since its last revision; the phone reads `R<n>`'s marks
   (`GET …/revisions/<n>`) and compares them with its own record.
2. Freeze locks only what S5 holds; hence §5's upload-first.
3. A frozen 409 on the record refuses the WHOLE record, its Survey readings included, when any wish or vendor
   item differs; the phone re-sends wishes unchanged because it holds them read-only. A wish edited under a stale
   copy is undone only by `Take S5's frozen marks` (§5) or by an Unfreeze.
4. An images 409 refuses every photo of a capture that holds a wish, vendor item or answer while frozen, even
   one that is the same as S5's; the phone does not send them while frozen (§5): the
   photos S5 holds are those it froze, sent before the Freeze (§5's upload-first).
5. The server does not strip a changed wish's answer; the phone must (§1).
6. A tie to a Survey mark deleted while the room is frozen dangles on S5 until the next Unfreeze lets the pruned
   wish go up.
7. A readings PATCH is refused WHOLE when any of its keys is a figure of a locked item (`RoomFreeze.figuresRefused`
   states the rule); the Survey figures alone go through.

## 10. Tests and texts

- JVM tests in `TEST/LayersTest.kt` and `TEST/RoomFreezeTest.kt` cover the layer rules, the gate, the holds, the
  joins, the answer loss, ties, the tally and every answer of the contract, a frozen 360 capture's photos held while
  its Survey figure still goes, and S5's frozen marks taken back over a refused wish edit; the source-scan pins in
  `PhaseToolsTest`, `FeaturesTest`, `MeasureScreenTest` follow the screen's new `seen()` and sheets.
- New texts are keyed in `android/i18n/` with English as their Marathi value and listed in `mr-pending.tsv`
  (ENGLISH FIRST); no existing Marathi changed. No approximate figure is shown; site progress, CHAIN, TAPE and the tours stay off.

## 11. The old project stages are hidden (7 Dec 2026)

Written 7 Dec 2026 (IST) with the slice it describes, the one after §§0–10 (which are 0.3.374 on Google Play,
`e052480`). **Phone side only and screens only; `:app` not yet compiled** (CI compiles it). Nothing new is drawn:
things are taken off the screen, and no text is added.

Amit, 7 Dec 2026, on 0.3.374: "the earlier project stages like survey, whish list till revisions  etc should be
discontinued as its of no use and it will confuse users. but layers is what the new thing should be available to end
user". His four answers of the same day: "Both, phone first" (this slice is the phone; S5's `/projects` page is the
next); "Hide, code kept" (nothing is deleted, and the Layers switch decides); the project's 12-service wish list:
"Hide it too"; Approve the estimate and the approved scope: "Hide with site progress".

- **The rule is three pure functions, `PANO/OldStages.kt`**: `shown()` (are the old stages drawn at all),
  `wishChip(stageIdx)` (is the `Wish list N/12` chip drawn) and `capture(stage)` (is `Capture 360` drawn on the Rooms
  screen). Each takes `Features.LAYERS` as the default of its last parameter, and `APP/MainActivity.kt` asks them at
  six entries with no answer of its own. No switch was added: five switches, as before.
- **A project's row** (`ProjectsScreen`, `APP/BrowseScreens.kt`) no longer starts its second line with the stage
  (`Quote · Survey …`, `Quote · not read yet`, `Quote · not on S5 yet`): the map of lines is built empty, a blank
  line is left out, and the row reads its job type and its dates.
- **A project's Rooms screen** (`RoomsScreen`, the same file) draws no stage line (the line, its six pips, `since …
  on S5`), no phase strip and no quote view: the line it is handed is null, and the strip's and the quote view's
  arguments are not built. Nothing stands in their place — the chips row is the first thing under the top bar. So
  nothing reaches the phase moves, SURVEY COVERAGE, IN REVISION, `Approve the estimate ▸`, the move-back question,
  the quote view at Client approved, its APPROVED SCOPE row, or the Record / View scope sheet.
- **The `Wish list N/12` chip** is not drawn, so the project's 12-service wish list (`APP/WishListScreen.kt`) has no
  way in. That is the PROJECT's list, not the Wish-list layer of §1, which stays.
- **`Capture 360`** on the Rooms screen is always drawn. Before, it followed the phase: drawn at Survey, at Client
  approved, and while the stage is unread or the project is only on this phone; not from Client wish list to
  Revisions.
- **No other way in.** `wishFor`, `quoteOpen` and `scopeSheet` are plain remembered state in `MainActivity`
  (`remember`, not `rememberSaveable`): empty at every start, never saved, and set only by taps that are no longer
  there — the one other write to `wishFor` re-keys a list that is already open. The app has one activity, started
  by the launcher alone: no deep link, no notification, no toast, no snackbar; and the switch is a compile-time
  constant. The stage's refusal line (`quoteMsg`) and the scope sheet's status are read only by what is no longer
  built or opened. `TEST/OldStagesTest.kt` pins the entries, the setters and the writes as source.
- **Kept, unseen.** Every screen is still declared (`ProjectLineBox`, `QuoteStrip`, `PhaseStrip`, `ScopeSheet`,
  `WishListScreen`), every rule still declared and tested (`QuoteStage`, `QuoteMove`, `QuoteView`, `Phases`,
  `PhaseTools`, `WishList`), and the three writes still declared (`QuoteStageSync`'s `move`, `approve`,
  `recordScope`). Every text key stays and no Marathi is touched. The stage S5 stores is untouched and still read
  (`GET /api/asis`, `QuoteStageSync.refresh`, on opening a project and on every sync; it carries the site and the
  client names too), and the album mirror is read as before. What was typed in the project wish list stays stored,
  is still fetched (`WishSync.pull`) and, where an edit was still waiting, still sent by the sync (`WishSync.push`).
  **Nothing the phone sends by itself changes**: a stage move, Approve, the scope record and an edit of the project
  wish list were a person's taps, and those taps are gone. Nothing is migrated. With the switch off every screen is
  back as in 0.3.374, and `Capture 360` follows the phase again.

Claude's choices here (his to turn round):

1. `Capture 360` is always shown: no project is in a phase any more, so a room is shot whenever somebody stands in
   it, and what may be marked on it is the layers' own rule (§6).
2. Nothing stands in the stage line's place. Where a room stands is said by its own Freeze cell, on the room's photo
   (§2); the room tiles' Open / Frozen pills are still not built (§8).
3. The stored stage is kept and still read, unseen; nothing is migrated, on the phone or on S5.
4. "Approve the estimate" and the approved scope are hidden by the Layers switch with the stages, not by the
   site-progress switch. Approving IS a stage move today, so the build that brings site progress back owes "client
   approved" a trigger that does not rest on a stage — the frozen estimate (E1, E2 …) is the candidate — and a
   way in of its own.
5. The hidden screens are closed at their entries, not inside themselves: no state can open them, and each entry
   and each setter is pinned by a test (the album's way, `TEST/FeaturesTest.kt`).
6. The chip's `N/12` count and the project's line are still worked out from the phone's own stores, unseen and with
   no call to S5, so that the switch turned off is the old screen with no second code path.

Looked for elsewhere, and left as it is (nothing else shows a stage, the stage line or the project wish list):

- **The WORK row** of the capture sheet and of a photo: with site progress off it is drawn only for a capture filed
  to one of the sixteen works (`Album.workRowShown`), and reads that work's name and state. The quote stage it would
  read under `Quote journey` is never drawn.
- **The filing name `Quote journey`** (`Album.workName`) still heads a room's list of photos (`APP/CaptureScreens.kt`
  `WorkHeading`, and a filter chip where a room holds more than one filing) and follows the date in a photo's title.
  It is the name of a filing, not one of the six stages, and no text may change in this slice: Amit's to rule.
- **A saved picture's caption** prints a stage only for a capture taken before filing by work, which carries its own
  old worksite stage (`Handover.captionText`) — another vocabulary; every capture since is saved with none.
- **In survey prep**, a mark an older build moved past Existing keeps its one STATE line (the mark's state, not the
  project's stage; §6's gate, the layers slice's decision). `Survey prep` itself is the name of the marking screen.
- The tours that name the phases are behind `Features.HELP_TOURS`; the album and its Which-work sheet are behind
  `Features.SITE_PROGRESS`, and with that off a room's dot says only whether the room has a survey capture, whatever
  the stage (`QuoteStage.roomDot`); the home, tree and help screens, the unsent queue and the plan export
  (`PANO/SurveyExport.kt`) name no stage and no project wish list; the pill on a project's row is ERP's status.

Not in this slice: S5's `/projects` page still shows the stage (the next slice, once this build is on Play); no
text key is removed or changed; no switch is added; survey prep, site progress, the layers and their sync are not
touched.

Tests: `TEST/OldStagesTest.kt` holds the three rules for both values of the switch (Survey to Client approved, the
unread stage, a project only on this phone and one S5 does not list) and, read as source, the six entries in
`MainActivity`, what the two screens are handed, the one tap that opens the project wish list, the taps that open
the quote view and the scope sheet, the three writes, that nothing is deleted, that the reads and the wish-list
sync stay, and who reads the Layers switch (the three rules; in `:app`, survey prep alone).
`TEST/MeasureScreenTest.kt`'s pin of `Capture 360` moved to the new rule. `:pano`: 1,869 tests, 18 of them new.
