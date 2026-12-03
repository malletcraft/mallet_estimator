# android/i18n: the phone's two string tables

S2 APK shows Marathi from a table generated from the two string files in this folder, which the phone
and the prototype share. Since port 61c slice L2 (28 Oct 2026) this folder is their AUTHORITATIVE copy
(decision 3): nothing imports a prototype's tables over them any more, and a new or changed key is a
reviewed commit here. It is not the only copy yet, because the prototype has not switched to reading
them from here. Prototype v61c.1 (Version 69) was built before L2. It embeds the 1,607-key pair that L1
landed, which lacks L2's 194 keys and still has the old Marathi of `app.x_over_x`. Until the next
prototype build reads this folder at a pinned commit, the old prototype builders refuse to run (decision
3 below says how). The design note (`DESIGN-marathi.md`, 27 Oct 2026) lives in the session's notes, not
in this repository, so this README carries every rule it sets for this folder. The work ships in
slices. Slice 1a (this folder, the generator and its checks) changes nothing on the phone. Slice 1b
(the provider, the pref and the settings drawer keyed) changes nothing visible either: the row is
hidden, so every screen is `Tx.EN`, whose English is byte-for-byte what the drawer said before. Slice
1c (the project list, the result banner and the counts) is the same: keyed English, identical on
screen. Port 61c slice L2 adds keys and no reader.

## Amit's decisions, 27 Oct 2026 (~06:05 IST)

1. **Mechanism: a generated Kotlin table, `Tx`, in `:pano`.** Not Android resources. `:pano` holds
   691 of the shown texts and cannot see `R.string`. Play's `.aab` would also split `values-mr` away
   from a phone whose system language is English.
2. **The भाषा · Language row stayed HIDDEN until every screen was translated** — REVERSED 28 Oct 2026
   (~13:10 IST): Amit asked "Why marathi is still not available in 0.3.264?" and chose "Show it now,
   translate alongside". The row is shown from the build that carries port slices L1, L2 and W.
   Under मराठी a screen not keyed yet stays English until its slice; `unkeyed.tsv` is the list of
   those texts and only shrinks; English stays the default on first run. The row is still behind one
   constant, `LangRow.VISIBLE` in `pano/.../i18n/Msg.kt`, now `true`, so turning Marathi off again is
   that one line; `I18nLiteralTest` pins it shown.
3. **This folder is the ONE home of the two tables.** The prototype builder is to read them from here,
   at a pinned commit, from its next build on. Up to v61c.1 each prototype version was imported over
   them (`i18nImport`, checked with `i18nCheckProto`); L2 deleted both tasks, so no prototype table can
   be imported over the card again, and a new prototype key is a reviewed commit here like any other.
   A lost session loses no table.

   **Where the prototype's switch stands (L2 review, 28 Oct 2026).** The prototype builders live in the
   session's notes, not in this repository. Their shared reader there, `i18nhome.py`, does two things:
   - `tables(pin)` gives a build this folder's pair at a pinned commit. It refuses a pin older than the
     newest commit that changed the pair, and an uncommitted edit to it.
   - `refuse_copy` is the drift guard. Before anything is written, it refuses any table pair that is not
     this folder's, byte for byte, as committed.

   The v61c builders (`_keys61c.py`, `fix61c.py` and `integrate61c.py`) call `refuse_copy`, so they
   refuse today. A page rebuilt their way would draw the Marathi that L2 fixed. On the prototype's side,
   this guard replaces the drift check that `i18nCheckProto` was. No prototype has been built from this
   folder yet: that is the next prototype build, and it reads its pair with `tables(pin)`.
4. **The Marathi for new phone texts is approved ONCE, as the whole prototype v61c card, before
   slice 2.** Slices 1a, 1b and 1c went ahead first: they key only texts that already have a
   prototype key, and they show nothing new. The card was approved with v61c on 28 Oct 2026 and
   landed in port 61c slice L2 (below).

## Amit's decisions, 28 Oct 2026 (~07:15 IST)

5. **The prototype's English wins.** Where the phone's English and the prototype's differ (case, a joined
   word, one word), the phone takes the prototype's key, English and Marathi, screen by screen, in the
   slice that keys that screen; each such commit lists the English that changed.
6. **"Claude will do all Marathi translation at full authority. Amit will test it directly on fone apk".**
   The screens the prototype never had (Face Prep, Annotate and voice notes, the Laser test, the S5
   sign-in sheet) get Marathi written by Claude straight into these tables, in the slice that keys the
   screen; Claude also finalises the card's wording. Amit tests it on the phone once the row is on.

## Amit's decision, 16 Nov 2026: English first

7. **"Survey to Quote journey is priority. Let amit verify it end to end in English then only start Marathi
   transformation."** Said on resuming after his first use of the app on a client site (15 Nov). It NARROWS decision 6
   for the texts of the survey → quote journey (port 63), it does not undo it: a NEW key is still born keyed, here, so
   the later Marathi pass is a table edit and no code change -- but nobody composes its Marathi yet. Its value in
   `strings-mr.json` is its ENGLISH for the time being, and the key is listed in **`mr-pending.tsv`**
   (`key<TAB>English`). When Amit has verified the journey end to end in English, the Marathi is written by Claude as
   decision 6 says, and each key leaves the list in the commit that translates it. **No existing Marathi value is
   removed or changed by this**: every text the app already showed in Marathi still does, and under मराठी a screen
   reads Marathi with its pending texts in English, exactly as a screen not yet keyed did during the port.
   What keeps the list honest is below, under "What the checks refuse".

## The v61c card (port 61c slice L2, 28 Oct 2026)

L2 added 194 keys (1,607 -> 1,801) and no reader: 171 are the phone's own texts on screens the prototype
has (group 1), 23 are the 14 English-alternative templates split into whole keys (group 2; the card
reuses 6 keys the table already had for the rest). The 8 pairs the card decided are among the 171. The 14
old templates stay in both tables, refused, until the prototype's own sites use the split keys
(`PINNED_REFUSED` in I18nTableTest only shrinks); the phone calls the split keys.

- **A phone text's entry** (group 1) carries the flag `phone-text` and a `where` list naming the phone
  source (`S2 APK phone text · MainActivity.kt:1045 at 6575b85 · …`): it has no prototype site, so the
  prototype builder draws it nowhere. Its `placeholders` use the generator's grammar in the phone's
  names: a `{pl}` is `n===1?'':'s'` and folds into `{n}` (an `Int`); every other value is a description,
  so the accessor takes it as a `String`, shown as given.
- **A split key** (group 2) keeps its old template's `where` and flags byte for byte, so the site checks
  (I18nTableTest 9, TxRenderTest's doubled separator) see it where the prototype draws it; its Marathi
  `note` names the template and the case it covers.
- **Marathi Claude finalised** (decision 6), each with an `L2 finalised` note on the key:
  `app.x_over_x` (left off the card: "2 दिवस मध्ये 3 फोटो" became "3 फोटो · 2 दिवस", as `app.over_x`'s
  review fix), and nine card values: a doubled मीटर in `sp.laser.not_metric_x`, ब्लूटूथ for the one
  Latin Bluetooth, the gendered त्याची / त्याचे / त्याच्या that was wrong for a wall or the floor in five
  `sp.*` keys, and a plural गोष्टी that read "1 गोष्टी" in the two `sp.file.part_unreadable_*` keys.

## Port 61c slice K1b (3 Nov 2026): the album is keyed

`pano/Album.kt` joined `ported.txt` and its 165 `unkeyed.tsv` rows went. Every text it shows is a `tx.<key>` read
through a function that takes a `Tx` (`Refusal.text`, `workName`, `payOf`, `dayOf`, `decidedText`, `roleLabel`…);
its work names, five states and 39 worksite stages are S5's identity values, shown through `Masters` and marked
`// text:value` on their lines.

- **Deleted, 14 keys** (SPEC61c §6.4 ORPHAN: rendered nowhere since v60, deleted with their last Kotlin reader, the
  v59 block of `Album.kt`): `album.site_is_at`, `album.stage_caps`, `album.moved_by`, `album.stage_log_x`,
  `album.no_moves_yet`, `album.via_sheet`, `album.via_nudge`, `album.nudge_x`, `album.aria.nudge`,
  `album.move_project`, `album.moved_x`, `album.work_stage_moves`, `album.closed_handover`, `album.closes_handover`.
  `album.filed_x` stays (§6.4: still rendered).
- **Added, 4 phone texts** (flag `phone-text`; Marathi by Claude, decision 6), the album gates' refusals the card
  did not have: `refuse.album.cr_not_approved` (a change request is raised and answered only at Client approved,
  §14.8), `refuse.album.cr_off_scope_remove` and `refuse.album.cr_off_scope_change` (S5's own 409 for a remove or a
  change on a work outside the scope, one whole key per kind so no English word fills a placeholder) and
  `refuse.album.review_no_image` (S5's 409 before the JPEG lands, without "; not saved").

## Port 61c slice M4 (3 Nov 2026): the wish list is keyed

`WishListScreen.kt`, `WishSync.kt` and `pano/WishList.kt` joined `ported.txt` and their 34 `unkeyed.tsv` rows went.
Every text the Wish list draws but one is a `tx.<key>` (the exception is the top bar's sub-line, below), through functions that take a `Tx` (`chip`, `total`, `subLine`,
`rowLine`, `savedText`, `banners`, `noteLine`, `statusLine`); the twelve services and their two descriptions are S5's
identity values, marked `// text:value` and shown through `Masters.service` / `Masters.service_note` (`WishList.name`,
`WishList.detail`), and a room through `Masters.room` (`WishList.roomName`), a typed one as typed. Every key the screen
draws but one (below) was already in the tables; their Marathi is the prototype v61c.1 table's, word for word, and the
four phone texts from L2's card that it draws (`wish.not_sent_s5`, `wish.s5_newer_list_replaced`, `wish.on_s5_since_x`,
`wish.water_drain_points_taps`) are unchanged.

- **Stored in English, drawn through a key.** The two notes the phone writes into its copy of a list, `REPLACED` and
  `NOT_SENT` before S5's reason, stay byte for byte what every earlier build stored, so a list kept before M4 is drawn
  in the language too and nothing is migrated: `noteLine` draws them as `wish.s5_newer_list_replaced` and
  `wish.not_sent_s5`, S5's own reason as sent.
- **Added, 1 phone text** (flag `phone-text`; Marathi by Claude, decision 6): `wish.s5_answered_x`, "S5 answered
  {code}", WishSync's stand-in when S5 refused a save with no `error` of its own (`WishList.s5Answered`, stored in
  English like the rest of the note), worded as `app.note.web_answered_x`.
- **masters.tsv** gains the row `service_note` → `wish.water_drain_points_taps`, the 12th service's description, and MastersTest's
  pass-through list loses it.
- **Still English under मराठी: the top bar's sub-line** (corrected by the M4 review; the M4 commit said every text was
  Marathi). It is QuoteStage's quote line, `QUOTE STAGE · Client wish list` (or `· not read yet`, `· not on S5 yet`),
  built by `QuoteStage.lineFor` / `phoneOnly`, which take no `Tx`; its texts are still `unkeyed.tsv` rows of
  `QuoteStage.kt`. Slice PL replaces it with the one derived project line, keyed, and deletes `lineFor`, so it is not
  keyed here. Until then it is the one English text on the Wish list, and a difference from the prototype, whose bar
  draws `projectLine(p).text` through its text layer (`index61c1.html:8562`). With the stage unread the English
  `QUOTE STAGE · not read yet` sits over the Marathi banner `wish.quote_stage_not_read`.
- **Added by the M4 review, 1 phone text** (flag `phone-text`; Marathi by Claude, decision 6): `refuse.wish.staff_only`,
  S5's 403 for a caller who is not staff, `Only MCFT staff can change the wish list` byte for byte (asis.js at 9a51733)
  -> `इच्छा-यादी फक्त स्टाफ बदलू शकतो`, worded as `refuse.stage.staff_only`, the stage route's 403. It is the one
  refusal for good a correctly built phone meets (a 400 needs a phone bug, a 413 a body past 2 MiB), and before it the
  note read `S5 ला पाठवले नाही — Only MCFT staff can change the wish list`: `WishList.reasonLine` matches the stored
  reason against the key's English, as `statusLine` matches `refuse.stage.approved_final`, so `noteLine` and
  `statusLine` draw it in the language. The stored note stays S5's English. A 400's words name the input and are still
  drawn as S5 sent them.

## Port 61c slice QM0 (3 Nov 2026): the project line and the quote move are born keyed

`pano/QuoteMove.kt` (new) joined `ported.txt`: the guarded `PUT …/stage` and `PUT …/album/scope` and S5's answers to
them, every status line a `tx.<key>` through `QuoteMove.text` / `localText` (the `refuse.stage.*` keys, each S5's
asis.js words verbatim, and `wish.not_s5_yet_project`; since the slice's review, S5's 401 through the phone's existing
sign-in words, `app.sign_again_menu_server_x`, with S5's own words as its `why`); S5's 400 words and its not-yet 409 are
data, shown as sent.
`QuoteStage.projectLine` and `coverageParts` (the one derived line, SURVEY COVERAGE) are keyed through existing keys
(`common.quote_x`, `app.execution`, `app.x_in_progress`, `app.x_done`, `app.x_on_hold`, `app.x_abandoned`,
`app.no_work_started`, `wish.*`, `phase.*`); `QuoteStage.kt` itself stays out of `ported.txt` until slice PL deletes
`lineFor`, `phoneOnly`, `TITLE` and the `NOT_*` texts, whose `unkeyed.tsv` rows go with them.

- **Added, 1 phone text** (flag `phone-text`; Marathi by Claude, decision 6): `refuse.stage.scope_final`, S5's 409 to
  Record the approved scope at Client approved with a scope stored, `Approved — the scope changes only through change
  requests; not saved` byte for byte (asis.js `FINAL_SCOPE` at 9a51733) -> `मंजूर झाले — स्कोप फक्त "बदल विनंती" मधूनच
  बदलतो; सेव्ह झाले नाही`, worded as `refuse.stage.approved_final`. The prototype's recordScope has no such answer.

## Port 61c slice PL (3 Nov 2026): the one project line, keyed; PROJECT IS AT leaves the phone

`pano/QuoteStage.kt` and `BrowseScreens.kt` joined `ported.txt`, and `JsonRead.kt` (new; org.json read through
`AlbumWire.Read`, no shown text) with them. Their 36 `unkeyed.tsv` rows went, and the project sheet's 8 stage rows of
`TreeShell.kt` with the code. The project screen, the project list row and the Wish list's top bar draw ONE line,
`QuoteStage.projectLine` (QM0's keys, above): the last English text on the Wish list, M4's exception, is keyed now. The
six stages, the months, the zone id, the ✓ and the two badges (`PRJ`, `SITE`, the prototype's own unkeyed literals) are
marked `// text:value`. Deleted with their readers: the old QUOTE STAGE line (`lineFor`, `Line`, `phoneOnly`, `TITLE`,
the `NOT_*` texts and `since`), StageBar and the project sheet's At stage, Phase, Phases and Stages rows.

- **Deleted, 2 keys** (SPEC61c §6.4 ORPHAN: no phone reader and no prototype renderer): `phase.aria.quote_journey_done`
  and `phase.aria.quote_stage_estimated_four`. 1,792 keys each.
- **Kept, no phone reader any more** (LENS-ONLY, SPEC61c §6.4: the prototype's v53 lens still draws them):
  `app.project_is_at`, `app.no_stage_set_tap`, `app.x_not_shot_stage`, `app.every_photographed_room_current`,
  `app.since_x`, and the project sheet's `app.at_stage`, `app.phase`, `app.phases`, `app.stages`,
  `app.x_master_job_type` (the sheet's texts were never keyed on the phone).
- **Fixed by the PL review: identity values drawn raw.** PL listed `BrowseScreens.kt` as fully keyed while it drew the
  room tile's name (and the photo's description), the project row's job type and the site row's type as stored, and
  the dates and the pill from `Catalogue`'s English: under मराठी the row read `… · Supply & install · from 5 Oct  ACTIVE`
  where the prototype draws `… · पुरवठा व बसवणे · 5 Oct पासून  चालू`. A value with no literal is invisible to
  `I18nLiteralTest`, so no check caught it. They are drawn through `Masters.room`, `Masters.job` and `Masters.site`
  now (the badge and the room token stay from the English), and `Catalogue.Project.dateRange` and `statusLabel` take
  the `Tx` (`app.from_x`, `app.due_x`, `app.offline`, `app.done`, `app.cancelled`, `app.active`; a whole range stays
  `5 Oct → 30 Nov`, as the prototype draws it). MainActivity's top bar draws its job type through `Masters.job`.
  Their 7 `unkeyed.tsv` rows went. No new key.
- **The pips are labelled** (PL review): `QuoteStage.ProjectLine.pips`, the prototype's aria-label, read by TalkBack:
  `export.x_x` (`2 of 6`, under मराठी `2 / 6`, the key the prototype's text layer renders it with), `wish.not_read_yet`
  and `wish.not_on_s5_yet`. A stage named without its stamp reads `<stage> · not read yet` on the second line
  (`wish.not_read_yet`), never `not set on S5 yet`. No new key.

## Port 61c slice QV (3 Nov 2026): the album mirror and the approved quote view, born keyed

`pano/QuoteView.kt` (new), `ScopeSheet.kt` (new) and `AlbumSync.kt` (new) joined `ported.txt`. At Client approved the
project line is the tap that opens the quote view (the five ticked steps, the Approved chip, the APPROVED SCOPE row)
and the scope sheet in its view and record modes; every text they draw is a `tx.<key>` through `QuoteView` (`segments`,
`approvedChip`, `scopeRow`, `title`, `note`, `countLine`, `closeLabel`, `submitLabel`, `emptyRefusal`), a work's name
through `Masters.work` (`Album.workName`), the stamps through `Album.whenOf`. **No new key**: the view and the sheet are
the prototype's own keys (`phase.scope_*`, `phase.tap_view`, `phase.approved_chip`, `phase.aria.approved_fold`,
`phase.aria.phase_x_of_5_x`, `refuse.stage.pm_scope`, `common.close`, `common.cancel`), the five steps are the strip's
(`quote.survey`, `common.wish_list`, `life.vrev`, `common.estimation`, `common.revisions`), and the row's `since` part is
`app.since_x` -- LENS-ONLY since PL, with a phone reader again. The refusal a Record meets is `QuoteMove.text` /
`localText` (QM0's keys); the one new local refusal, a phone with nothing to send with, reads the existing
`app.sign_first_menu_server`. Tx is not regenerated: the tables are unchanged. `AlbumSync.kt` shows nothing; its log
lines are marked `// text:value`.

## Port 61c slice QM1 (3 Nov 2026): the phase strip and the guarded stage move, born keyed

`pano/Phases.kt` (new) and `PhaseStrip.kt` (new) joined `ported.txt`. Through the quote journey the project screen
draws the phase strip under the line -- the five segments, the does-line, the refusal line, the backward confirm,
SURVEY COVERAGE at Survey and IN REVISION at Revisions (the listed subset of the prototype's strip, Amit's answer 1 of
28 Oct: no VENDOR PACKS, no GOES TO ESTIMATION, no hand-off counts; Approve the estimate ▸ is QM2's) -- and a tap on a
segment is the phone's guarded move of the quote stage (`QuoteStageSync.move`). Every text is a `tx.<key>` through
`Phases` (`all`, `segments`, `doesLine`, `ask`, `coverageRow`, `revisionRow`, `groupLabel`): the five names
(`quote.survey`, `common.wish_list`, `life.vrev`, `common.estimation`, `common.revisions`, now the one home of the five
that QuoteView's ticked steps read too), the does-lines (`phase.capture_bound_walls_mark`,
`phase.walk_client_through_mark`, `phase.trades_vendor_packs_wishes`, `phase.hand_off_estimate_nothing`,
`phase.rev_does`), the unread line (`phase.phase_not_read_yet`), the never-sent words (`wish.not_s5_yet_project`,
v61c.2), the segment labels (`phase.aria.phase_x_of_5_x`, `phase.aria.phase_x_of_5_x_now`), the confirm
(`phase.back_x_quote_stage`, `phase.every_mark_stays_tools`, `phase.keep_x`, `phase.move_back`,
`phase.aria.move_phase_back`), the rows (`phase.survey_coverage` with QuoteStage.coverageParts' `phase.x_x_shot`,
`phase.x_not_shot_yet`, `phase.every_room_scope_shot`; `phase.in_revision`, `phase.open_client_vendors`) and the
group's label (`phase.aria.phase_project`); a quote stage in the confirm goes through `Masters.quote`. The refusal a
move meets is `QuoteMove.text` / `localText` (QM0's keys). **No new key**; Tx is not regenerated. The row separator in
`Phases` and the circle's ✓ in `PhaseStrip` are marked `// text:value`.

## Port 61c slice QM2 (3 Nov 2026): Approve the estimate, born keyed

No file is added: `Phases.kt`, `PhaseStrip.kt`, `QuoteView.kt`, `ScopeSheet.kt`, `QuoteStageSync.kt`, `MainActivity.kt`
and `SyncWorker.kt` change, every one already in `ported.txt`. At Revisions the panel's right end carries
`Approve the estimate ▸` for the Project Manager (`phase.approve_estimate`, through `Phases.approve`), and for anyone
else S5's own 403 words on a line of their own (`refuse.stage.pm_approves`, the same key QM0 gave the 403's status
line, so the panel and the sheet never say two things); before the mirror has said the role, neither. The button
opens the scope sheet's approve mode (QV's keys: `phase.scope_title`, `phase.scope_note`, `phase.scope_ticked_x`,
`phase.scope_move_approved`, `common.cancel`), pre-ticked from the mirror's scope (`QuoteView.openTicks`), and its
Move to Client approved is the guarded move carrying the ticks (`QuoteStageSync.approve`), whose every refusal is
`QuoteMove.text` / `localText` (QM0's keys: `refuse.stage.pm_approves`, `refuse.stage.scope_changed`,
`refuse.stage.scope_missing`, `refuse.stage.changed_x`, `refuse.stage.approved_final`, the sign-in, no-answer and
offline lines). **No new key**, no text changed; Tx is not regenerated; `unkeyed.tsv`, `ported.txt` and
`literal-counts.tsv` are unchanged.

## Port 61c slice M3a (3 Nov 2026): survey prep's chrome is keyed

`SurveyPrepScreen.kt`, `SurveyPrepTools.kt`, `SurveyPrepLocks.kt`, `pano/SurveyPrep.kt`, `pano/SurveyPrepPalette.kt`,
`pano/SurveyPrepEdit.kt`, `pano/StepRoute.kt` and `pano/SurveyGuide.kt` joined `ported.txt` and their 245 `unkeyed.tsv` rows went
(1,171 -> 926). Every word of the tabs, the step strip, the Show row, the captions, the status and bounded lines, 1 · Lines' panel,
2 · Mark's selection rows and D2 strip, the palette, More ▸, the tool chip, the long-press menu, the clears, Start over, Discard,
the room size sheet, the List's table and its chain rows, the snackbars and the notes is a `tx.<key>` or a `Masters` name. **No
new key**: every text had one in the tables (the card's 37 survey-prep keys and its group-2 splits among them), so Tx is not
regenerated and the tables hold 1,792 keys as before.

- **Identity values, drawn through Masters.** `SurveyPrep.NAME` and `TAB` (a surface's name and its tab's short name:
  `Masters.surface`, `Masters.surface_tab`), `SurveyPrep.TYPES` (a mark type's name: the `when` key of its icon, what
  Pano360.placeRefusal compares, the English every menu composes from: `Masters.type`, through `SurveyPrep.typeName`) and
  `SurveyPrepPalette.SHORT` (its short form: `Masters.type_short`, through `SurveyPrepPalette.short`) stay English constants,
  marked `// text:value`. So do the laser's axis letters L, W and H (`sizeTag`, the size sheet, ⋮'s size line), the glyphs
  (←, ↶, ⋮, ✎, ✓, ✕, Δ, the nudge arrows) and the unit `mm` in an empty reading box. A lock group's `name` ("tapes",
  "Line marks", a type) is an identity drawn through `SurveyPrepEdit.groupName`.
- **A mark's checklist labels are a `Msg` each.** `SurveyPrep.Measure.what` is `(Tx) -> String` over the `measure.*` keys
  (", to centre" joined as sp.js joins `measure.to_centre`), so `measures0` / `measures` take no `Tx` and SurveyPlan's four
  keys-only readers are untouched. The String constructor is for the two checklists not keyed yet, a Line's (`SurveyMeas.measures`)
  and a chain's (`SurveyChain.measures`), port M3b's; it goes with M3b.
- **The four boundary lines' names** are `SurveyPrep.lineName(tx, s, slot)` (`edge.*`). `lineNames(s)` now RENDERS those keys in
  English for the two readers that draw no language yet -- the on-photo painter (`SurveyPrepDraw.drawLines`) and the salvage
  notes (`SurveyPrepFile`), both M3b's -- so the words live once, in the keys.
- **Functions that took no language now do** (`tx: Tx` first): `SurveyPrepEdit.refusal`, `linesRefusal` (was the constant
  `LINES_REFUSAL`), `deleted`, `linesSaid`, `linesState`, `linesAction`, `lockedSnack`, `startOverLabel` / `startOverArmed` (were
  the constants `START_OVER` / `START_OVER_ARMED`), `startedOver`, `clearedSnack`, `clearLabel`, `labelOf`, `deleteLabel`, `menuHeader`,
  `menuHeaderOf`, `menuItems`, `menuItemsOf`; `SurveyPrepPalette.toolName`, `short`, `moreLabel`, `chipText`, `sheetTitle`;
  `StepRoute.tabName`, `label`, `stepName` (new; `STEPS` is the four keys alone), `stripFace`; `SurveyPrep.sizeHint` (was
  `SIZE_HINT` / `SIZE_HINT_BAD`), `outNote`, `Prep.outsideNote`, `placeMiss`; `SurveyGuide.lockedEnd`; and, because they call those,
  `SurveyChain.lockedNode` and `SurveyRef.lockedSaid` (the latter now `refuse.sp.x_reference_locked_unlock`, the prototype's own
  whole key). The tests keep their English literals with `Tx.EN` added: SurveyPrepTest, PaletteTest, LockTest, ClearTest,
  StartOverTest, StepRouteTest, MeasTest, ChainTest, Pano360Test, EndMoveTest, RefFrameTest, RoomSizeTest and OnFaceTest
  (GuideTest pins no text; `lockedEnd` is pinned in EndMoveTest and ChainTest).
- **The prototype's English wins (decision 5)**, so these change on the phone: the eye's state is read out as `on` / `off`
  (`sp.on`, `sp.off`); the List's size tag ends `· Ref` (`common.ref`, the card's row for the phone's `ref`) and `· Laser`
  (`app.laser`: Claude's extension of that row to the tag's other branch, decision 6 -- the card's only `· laser` row is the
  chain total's, which is keyed whole as `sp.total_laser`) where the phone wrote `ref` / `laser`; the room
  List's two lines name the surface, `Front wall · set its four lines` (`sp.x_set_four_lines_2`) and `Front wall · set its four
  lines in 1 · Lines to see it squared` (`sp.x_set_four_lines`), where the phone said `Set its four lines first.` and `Set its four
  lines in 1 · Lines to see it squared.`; and a face's 3 · List status always writes `measurements` (`sp.x_x_mark_x`), where the
  phone wrote `1 measurement`. Nothing else Amit sees changes in English: the snackbar's `UNDO` and ⋮'s `THIS 360` stay as
  they were, drawn through `sp.aria.undo` / `sp.this_360` upper-cased, as the prototype's CSS (`.spv .spmenu .mh`
  `text-transform: uppercase`) and its raw `UNDO` button literal draw them; `uppercase()` is a no-op on Devanagari, so
  हा 360 and मागे घ्या are untouched (the M3a review: the slice's first version drew `Undo` / `This 360`, which the card's two
  'case only' rows had compared with the key text rather than with the prototype's screen).
- **The four Marathi-only line heights** (design-marathi §4, each `if (tx.mr) … else <today's value>`, `Tx.mr` being the one
  layout flag): the face tabs 17 sp (SpTab), the reading rows 17 sp (the table's reading and chain rows) and the + strip's tile
  names 14 sp (SpPlusStrip, which took the More ▸ sheet's place). The fourth, More ▸'s ROW LABELS, has no element on the
  phone: the prototype's v53 More sheet groups the types by trade with a label per row, and the phone's + strip shows no
  trade names (a hairline stands between two trades), so there is nothing to size.
- **Long-lived messages are a `Msg`**: `savedMsg` (the bar's `Saved ✓ 12:34`) and `readingsMsg` (⋮'s web line) are drawn in the
  language on when they are drawn. `say()` and the snackbar keep a String (2.6 s and 5 s): a note raised before a language flip
  is not redrawn. **Still English under मराठी on survey prep**, each a later slice's: the opened file's own words
  (`SurveyPrepFile.savedText`, `openedNote`, `pointsNote`), the readings' conflict texts and not-yet line (`ReadingsSync`,
  `Readings`), the 360 caption and refusals (`Pano360`), the Size from row, the reference's own texts (`SurveyRef`), a Tape's,
  Line's and chain's labels, chips and rows (`SurveyMeas`, `SurveyChain`), the words drawn on the photo (`SurveyPrepDraw`), all
  M3b; the laser's states (`DistoClient`), M6; the upload status line (`AsIsUpload`), M2.
- **Review fixes, 3 Nov 2026** (seven confirmed findings on M3a, fixed by Claude). (1) `SurveyPrepScreen.kt`'s SECOND reader
  of the deleted `SurveyPrepEdit.LINES_REFUSAL` (the SpPhoto callback) now calls `linesRefusal(tx)`: `:app` would not have
  compiled, and nothing here said so, since (f) scans `tx.<name>` alone. `I18nLiteralTest` gains check (i), the other half
  of the compiler stand-in: every `Name.member` of a `:pano` object read from `:app` or `:camera` must resolve by reflection.
  (2) `THIS 360` and `UNDO` kept, above. (3) `Laser` recorded as Claude's extension, above. (4) `StepRoute.tabRowDp(land,
  list, mr)`: a landscape list's tab row is 27 dp under मराठी, since SpTab's 17 sp name over a Ref line's 9 sp is 26 and the
  24 dp row gave the Ref line the 7 dp left and clipped it (`budgetDp` takes `mr` too: 74 for a face's 3 · List, 54 for the
  room's List); pinned in StepRouteTest; the phone is the only proof of the drawing. (5) Three Marathi values L2-finalised,
  `{s}: रेषा लॉक`, `{s}: रेषा अनलॉक` and `{s}: संदर्भ लॉक आहे — आधी अनलॉक करा`: the nominative name straight before रेषा /
  संदर्भ read as two nouns (समोरील भिंत रेषा लॉक) where Marathi wants the genitive, which changes the name itself (भिंतीच्या,
  जमिनीच्या, छताच्या) and no filled placeholder can give, so the name is set off by `:` as `sp.aria.lock_x_four_lines` and the
  `sp.file.x_*` keys do; Tx regenerated (`TxMr.kt`); English untouched. (6) The three `{ t: Tx -> … }` Msg lambdas in
  `SurveyPrepScreen.kt` name their parameter `tx` (shadowing the composable's: a warning), so (f) resolves their five reads,
  and a check refuses a Tx parameter named otherwise. (7) `SurveyPrepMarathiTest`: a hand-typed Marathi pin per Masters-backed
  M3a lookup (`typeName`, `short`, `groupName`, `tabName`, `stripFace`, `label`, `lockedSaid`, `linesSaid`, the checklist
  labels), because every Masters map passes an unknown value through unchanged, so a lookup wired to the wrong map or fed the
  wrong identity prints the same English in every `Tx.EN` pin and leaks Latin only under मराठी (the PL review's fault).

## Port 61c slice FW1 (3 Nov 2026): the room screen reads photos by work

No file is added to `ported.txt`: `CaptureScreens.kt` keeps its STG row and the rest of its texts until FW2, and
`MainActivity.kt` and `Catalogue.kt` are far from keyed. The room screen groups a room's captures by WORK (the
prototype v61c.2 room screen, SPEC61c §4.5: work ids high to low, then the Quote journey, then not filed to a
work; the order is `Album.filingRank` / `filingOrder`, pure and tested), with work chips in place of the phase
chips, and every text it draws is a `tx.<key>` or a Masters name -- **no new key**: the empty line
(`app.no_captures_room_yet`), the `All n` chip (`app.all_x`), the header's `n photos (over n days)`
(`app.x_over_x`, `noun.photo`, as before), the Quote journey and not filed to a work (`album.quote_journey`,
`album.unfiled`, through `Album.workName`) and the sixteen work names (`Masters.work`). The capture title is
`date · <where filed>` and the viewer's sub-line drops the stage, both through `Album.workName`. Tx is not
regenerated; the tables hold 1,792 keys as before. Their 7 `unkeyed.tsv` rows went (958 -> 951): CaptureScreens'
`All ${captures.size}`, `No captures in this room yet. Use Capture 360 below.`, `No stage` and the tile's
`${c.date} ${c.stage}` (its TalkBack label, now `date · <where filed>` like the title); MainActivity's
`${cap.date} · ${cap.stage.ifBlank { "no stage" }}`, `no stage` and ` · ${cap.stage}`. **Still English under
मराठी on the room screen**, FW2's: the tile's `Details`, `PHOTO`, `synced` / `on phone`, `Survey prep` and its
hint, `No work tagged`, and the capture screen's rows. `literal-counts.tsv` gains the row `AsIsPath.kt 0` that
slice AS1's new file never had: `i18nRatchet` rewrites the whole list, and the count is what the check expects.

## Port 61c slice FW2 (3 Nov 2026): new photos and re-files are written by work; the last stage pickers go

`CaptureScreens.kt` joined `ported.txt` and its 52 `unkeyed.tsv` rows went; the capture sheet (`TreeShell.kt`'s
`CaptureSheet`, and the new `WorkSheet`, Which work?) is keyed too, and its 37 rows and the stage picker's went with
it, with `MainActivity.kt`'s two picker headings (951 -> 860, the file's lines as the slices above count them; 919 -> 828 rows). **No new key**: every text the capture sheet,
the capture screen (the WORK line, the SKU row, the folder block, Remove local copy, Delete) and the face viewer draw
had one -- the prototype's own `album.*` row and line words (`album.work_caps`, `album.quote_journey`,
`album.pick_work`, `album.unfiled`, `album.tap_to_change`, `album.which_work`, `app.stg_locked_quote`, the five states
through `Masters.state`, a quote stage through `Masters.quote`, `wish.not_read_yet`, `wish.not_on_s5_yet`) and the
card's capture texts -- so Tx is not regenerated and the tables hold 1,792 keys as before. The WORK row's and line's
texts are built in `:pano` (`Album.filingHead`, `Album.quoteLead`, `Album.workSub`, each taking the `Tx`; pinned in
English and in Marathi by CaptureFilingTest), as the project line is.

- **The prototype's English wins (decision 5)**, so these change on the phone: the tile's corner chip is the noun
  `noun.photo` upper-cased (`PHOTO`, the card: case only; a no-op on Devanagari); Remove local copy always carries its
  size, `Remove local copy (12.3 MB)` (`app.remove_local_copy_x`, the unit in the key; the phone's blank-size branch
  went -- the row exists only for a kept file, so the size is always known); the height hint's range is the key's
  own `1829–6096` (`app.height_mm_1829_6096`), which is `mm(72 in)`–`mm(240 in)` as the phone computed it.
- **Marked `// text:value`**: the lead tokens `SKU` and `SVY` (the prototype's own raw leads; `WORK` is keyed,
  `album.work_caps`), the kept 360's file name `<id>.jpg`, the pen badge's `n/6` (no Latin), and in the new
  `WorkRefile.kt` the request's content type and its log lines.
- **Deleted with their readers**: the thirty-nine-stage picker (`StageSheet`, "Move the project to", "Stage for new
  photos", "Stage of this photo", the job-type narrowing and its "n more … does not normally reach" rows) and the
  capture screen's STG row ("No stage set", "no phase", " · tap to correct (recorded)"). Nothing on the phone shows
  or picks a stage any more; `common.no_stage_set`, `app.no_phase`, `app.tap_correct_recorded` and
  `app.tap_change_can_corrected` keep their prototype readers (the v53 lens) and lose their phone sites.
- **Still English under मराठी on the capture screen**, each a later slice's: the survey-prep row's note (`surveyNote`
  in `MainActivity.kt`: "Opening the 360…", "n of 6 surfaces bounded · …", "Not done yet · …", "The 360 is no longer on
  this phone · tap for why"), the FAB's `Capture 360`, the face viewer's sub-line (an id and a date) and the bench
  refusals ("Could not re-file on the bench: …"), all `MainActivity.kt`'s (M2); the camera's own note on the X3 row
  (`cameraNote`, the camera module's, M6).

**The FW2 review (3 Nov 2026)** adds ONE phone text, born keyed: `app.not_refiled_web_x` — `Not re-filed on the
web: {why}` / `वेबवर पुन्हा फाइल झाले नाही: {why}` (worded as `app.not_on_web_x` and `app.msg.could_not_refile_x`;
`{why}` is S5's own message, data), drawn under survey prep's web line (`SurveyPrepScreen.kt`, which stays in
`ported.txt`) when S5 refused a re-file by work, so the disagreement between the phone's filing and S5's is on the
screen and not only in logcat; the tables hold 1,793 keys and Tx was regenerated. No other text changes: the photo's
WORK line for a project only on this phone now reads `Survey` (`Masters.quote`, the prototype's own photo line,
index61c2.html:7249) where FW2 drew `wish.not_on_s5_yet`, and `wish.not_read_yet` is read on the same line wherever
the phone cannot place the capture's stage (`Album.quoteTakenAt`) — both keys the tables had.

## Port 61c slice K3 (9 Nov 2026): the album, read-only, born keyed

`pano/AlbumPage.kt` (new: the page's model), `app/AlbumScreen.kt` (new: draws it) and `app/AlbumImages.kt` (new: the JPEG
cache, no shown text) joined `ported.txt`. The Album tile closes the project's rooms grid, and the album opens in place of
the rooms: the header (`album.viewing_as_x` with the role through `Album.roleLabel`, `album.open_x`, `album.no_open_work`,
`album.to_review_x`, `album.change_requests_x`, the project line's own text, `album.work_log_x` and `album.no_work_log`),
chapter 0 (`album.quote_journey`, `album.quote_journey_sub`, `noun.photo`, `album.no_photos_yet`, `album.not_your_work`,
the six stages through `Masters.quote`, `album.now`, `app.since_x`, `album.not_reached`, `album.no_photos`,
`album.unfiled`), the banner (`album.exec_lock_banner`), the sixteen works (`Masters.work`, `album.last_photo_x`, the
state through `Masters.state` (K3 also drew `wish.not_read_yet` there; its review took it out, below), `crkind.*`, `album.payment_x` over `album.pay_before_x` /
`album.pay_when_x`, `album.cr_raised_x`, the decided requests through `Album.decidedText`), the end line
(`album.closes_cleaning`, `album.closed_cleaning`), the cards (`album.staff`, `common.vendor`, `album.awaiting_review`,
`album.not_for_client`, a room through `Masters.room` else `common.whole_project`) and the viewer (`common.close`,
`album.photo_x_of_x`, `album.change_request`, `album.no_caption`, `album.accepted_by`, `album.aria.previous_photo` /
`next_photo`), with the TalkBack labels `album.aria.tile_x`, `album.aria.chapter_x`, `album.aria.state_x`,
`album.aria.payment_x` and `album.aria.cr_kind_x` -- every one a key the tables had, Marathi the prototype's.

**Three phone texts, born keyed** (flag `phone-text`; Marathi by Claude, decision 6), 1,793 -> 1,796 keys, Tx regenerated:
- `album.locked_until_approved` — `locked until the estimate is approved` / `अंदाजपत्रक मंजूर होईपर्यंत लॉक`: the prototype's
  own English under a locked work (index61c2.html 7453), drawn there with no key and so English under मराठी; worded as
  `app.stg_locked_quote`.
- `album.work_log_unread` — `Work log · not read yet` / `कामांची नोंद · अजून वाचलेले नाही`: the log of a listed project whose
  album the phone has not read; `Work log (0)` would say there is none. A WHOLE template, never `album.work_log_x`'s words
  glued to `wish.not_read_yet`.
- `album.newest_x` — `Showing the newest {pl}` / `सर्वात नवीन {pl} दाखवत आहे`, `{pl}` = `plural(n,'photo')` as in
  `album.sub_x` (the accessor takes `plN: Int`): S5 lists the newest 1000 photos a caller may see and says `more`.

Marked `// text:value`: `AlbumPage.SEP` (` · `), the Work log's ` → `, S5's surface name `front`, the ▾ / ▴ caret and the
‹ › glyphs, `AlbumImages`' log lines and cache-file name parts. `unkeyed.tsv` is unchanged (860 lines, 828 rows):
every new literal is keyed or a value. `literal-counts.tsv` gains the three new files at 0 (`i18nRatchet`).

**The K3 review (9 Nov 2026) takes two of the three phone texts out again**, 1,796 -> 1,794 keys, Tx regenerated with
`:pano:i18nGen`: `album.work_log_unread` (`Work log · not read yet`) and `album.newest_x` (`Showing the newest {pl}`)
drew states the approved prototype does not have, and an S2 UI change reaches batch-next only after Amit approves it
on the prototype (11 Oct 2026). Until he does, the album draws what the prototype draws there: `Work log (N)` over the
rows the phone holds, and no line for S5's `more` (DESIGN-port61c.md §18, "The K3 review", finding 2, which lists them
as proposals for the prototype, with the `not read yet` chip and `Open:`, `Staff` in an empty who pill, and an unread
stage's groups). A key comes back with the approval, born keyed again. `wish.not_read_yet` and `album.staff` stay (other
readers; `album.staff` is still the who pill's TalkBack label). `album.locked_until_approved` stays: it is the
prototype's own English (7453). `unkeyed.tsv` and `ported.txt` are unchanged.

## Port 61c slice K4 (9 Nov 2026): the Project Manager's writes, no new key

`pano/AlbumWrite.kt` (new: each tap as its op, no shown text), `app/AlbumOutbox.kt` (new: the outbox and its drain, no
shown text) and `app/AlbumSheets.kt` (new: the three sheets) joined `ported.txt`. Every text K4 draws is a key the
tables already held -- L1 landed the prototype's album and change-request keys, K1b the refusals: the state sheet
(`album.state_of_x`, the five states through `Masters.state`, `album.done_reason_label`, `album.done_reason_need`,
`album.state_pm_only`), Accept / Not for client under a card and in the viewer (`album.accept`, `album.not_for_client`,
the group's TalkBack label `life.vrev` -- the prototype's own `aria-label`, `Vendor review` / `व्हेंडर तपासणी`), the result
line (`album.accepted_res`, `album.kept_res`), the raise sheet (`album.change_request` with the work, `crkind.*`,
`album.cr_kind_*_sub`, `album.cr_note_client`, `album.cr_raise`) and the client's-answer sheet (`album.cr_answer`, the
head line through `album.change_request` and `crkind.*`, `album.cr_out_*`, `album.cr_client_at`, its refusal
`refuse.album.client_at_day` -- S5's 400 verbatim -- `album.cr_how`, `album.cr_how_eg`, `album.cr_answer_note`), all in
the prototype's English and Marathi. The ` ▾` after the PM's state chip is marked `// text:value` (aria-hidden, the
prototype's caret), as are AlbumOutbox's log lines, its WorkManager name, the body's content type and AlbumSync's temp
file suffix. 1,794 keys, unchanged; Tx is not regenerated. `unkeyed.tsv` is unchanged (860 lines): every new literal is
keyed or a value. `literal-counts.tsv` gains the three new files at 0 (`i18nRatchet`).

## Port 61c slice K5 (9 Nov 2026): the progress shot, no new key

`pano/AlbumShot.kt` (new: the shot's file rules, no shown text), `app/AlbumShots.kt` (new: writes, keeps and trims the
shot files, no shown text) and `app/AlbumCamera.kt` (new: the camera) joined `ported.txt`. Every text K5 draws is a key the
tables already held -- L1 landed the prototype's album camera keys (v59 and v60): the button (`album.progress_shot`, its
TalkBack label `album.aria.take_progress`), the camera's WORK row (`album.work_caps`; while locked `album.quote_journey`
and `app.stg_locked_quote` on a line of its own, its leading space collapsing as HTML draws it; unlocked the work through
`Masters.work` or `album.pick_work`, then `album.tap_to_change`), ROOM (`album.room_caps`, the room through `Masters.room`
or `common.whole_project`), the caption (`album.caption_optional`), `common.cancel`, the shutter's TalkBack label
`album.aria.take_photo`, the dialog's pane title `album.progress_shot`, Which work? (`album.which_work`, the states through
`Masters.state`), Which room? (`album.which_room`) and the result line (`album.filed_x`, its `stage` the work's name, the
Quote journey for 0), all in the prototype's English and Marathi. The shutter's rings are drawn, not text. AlbumShots's
log lines and file names, AlbumShot's file-name prefix, AlbumQueue's NO_FILE note (a dropped op's, never shown),
AlbumOutbox's new log lines and preference key, and the store's kind and state values MainActivity and AlbumOutbox
compare against (`Photo`, `SYNCED`) are marked `// text:value`. 1,794 keys, unchanged; Tx is not regenerated.
`unkeyed.tsv` is unchanged (860 lines). `literal-counts.tsv` gains the three new files at 0 (`i18nRatchet`).

## Port 61c slice M3b (9 Nov 2026): the measures, the readings and the words drawn on the photo

`pano/SurveyMeas.kt`, `pano/SurveyChain.kt`, `pano/SurveyRef.kt`, `pano/SurveyPrepFile.kt`, `pano/Pano360.kt`,
`pano/Readings.kt`, `SurveyPrepDraw.kt`, `SurveyPrep360.kt`, `ReadingsSync.kt` and `FacePrepDraw.kt` joined
`ported.txt` and their 145 `unkeyed.tsv` rows went (829 -> 684; `FacePrep.kt` 37 -> 17 -- only the words
`FacePrepDraw` draws are keyed, the Measure sheet's Dim labels, the capitalised side names and the piece labels stay
M8's rows). The constants of M3a's boundary became functions taking `tx: Tx` first (the Tape's and Line's chips,
refusals, names, list rows and selection rows; the chain's chip, ✓ label, refusals, list name, row and total; the
reference's words, menu, aria labels and refText; the 360 caption, the placing refusal and the lines-first refusal),
and the salvage notes, the saved state, the opened note and the points note are each a `Msg`, drawn in the language
on when they are drawn -- the stored FILE, its aside names and every wire value stay byte-identical.

- **Three new keys**, the only ones (the card is otherwise consumed, not extended): `fp.x_wall_corrected_x`,
  `fp.x_wall_depth_unknown` and `fp.x_plan_x_deep`, Face Prep's two plate-guide labels and its plan-guide label --
  screens the prototype never had, so flag `phone-text`, Marathi by Claude (decision 6). 1,794 -> 1,797 keys; Tx
  regenerated with `i18nGen`. **depth = डेप्थ in all three** (what staff say; खोली would read as 'room' on these
  screens -- the M3b critic's finding 1, matching the five shipped `measure.*depth*` rows).
- **The words DRAWN ON THE PHOTO take the language**: `SurveyPrepDraw.drawMarks` / `drawLines` / `drawRef` and
  `FacePrepDraw.draw` take a `tx` PARAMETER, never a field on `Marks` (the two callers deliberately differ), so the
  four boundary-line names, the reference's "संदर्भ 905 × 2053" tag and the chain total's " लेझर" translate on
  screen -- while FaceWriter's survey sheets and FacePrepScreen.exportAll's ImageMeter photos pass `Tx.EN` (decision
  4: EXPORTS STAY ENGLISH; check (h) permits exactly that literal in FaceWriter and its companion pins both call
  sites -- the M3b critic's findings 2 and 3; M8 flips only FacePrepScreen's screen-Canvas argument).
  `SurveyPrep.lineNames(s)` and `SurveyPrep.Measure`'s String constructor are DELETED -- no fallback stays.
- **What stays Latin on the photo, on purpose**: the code-and-figure tags (`tapeTag`, `lineTag`, `segFigure`,
  `zoomText`) take no Tx at all -- byte-equal in every language -- and the chain's derived " d" marker stays Latin
  because the prototype's own screen draws "3310 d" under मराठी (its fragment dictionary admits only 3+-letter
  words); a Marathi single-letter marker would be a state the prototype does not draw. `SurveyDrawMarathiTest` pins
  each drawn word byte-exact under `Tx.MR`, the figure tags wordless, a width proxy with a mojibake guard, and that
  `tapeTagAt` keeps a text 1.6 × the English width inside the canvas; `SurveyPrepMarathiTest`'s M3b block pins every
  Masters-backed fill against the strings the served prototype's own text layer answered.
- **The readings line colours by a KIND, never by string equality** (critic note 3): `Readings.NoteKind`
  (OK / NOT_YET / FAILED) with `noteKind(ok, notYet, clean)` -- OK only when the pull succeeded AND nothing had to
  be said, so a conflict-carrying pull stays amber, today's behaviour exactly (the M3b critic's finding 4).
  `conflictText` moved from ReadingsSync into `pano/Readings.kt` so the :pano suite pins it under both Tx; the PUSH
  path's stored note composes `Tx.EN` until M2 (the stored-note twin of M4's REPLACED / NOT_SENT rule).
- **Identity values, drawn through their words**: `FacePrep.EDGE_NAMES` resolves through the six `measure.*` from-
  keys (`fromWord`; a named mark through `app.from_x` -- "230 जमिनीपासून", "दरवाजा 1 पासून"), `STEP_KINDS` /
  `DETAIL_TYPES` through `stepName` / `detName` (Masters.type; "Electrical" through `trade.electrical`);
  `SurveyChain.GROUP` stays the identity "chains". `FacePrep.dims` and `locators` take a tx; `csvRows` and
  `faceStatus` keep their signatures and use `Tx.EN` inside (the CSV is an export; the status reads no label).

## Port 62 slice A2 (11 Nov 2026): the site's rename dialog says why, 7 keys

Amit approved prototype item P0 (mock-up v62a, Version 87) on 11 Nov 2026: a site renames through S5, and a rename
that cannot be saved says why in a red line under the name while the dialog stays open. Its seven texts are added
under the prototype's own keys, English and Marathi byte for byte as the page's dictionary has them (the commit's
script compared each with `RAW` of the Version 87 page), 1,895 -> 1,902 keys:

| key | drawn |
|---|---|
| `app.site_on_s5_so_new` | the grey line for a site S5 holds (P0 b), in place of `app.x_server_so_new`'s "ERP and every other device" |
| `app.site_not_renamed_here` | in the grey line's place, the name not editable: a site that cannot be renamed from this phone (P0 c) |
| `refuse.site.offline` | under the name: no signal, or no answer of S5's (P0 a) |
| `refuse.site.signed_out` | under the name: no S5 sign-in, said at once; also S5's 401 (P0 a) |
| `refuse.site.renamed_x` | under the name: S5's 409, built from the reply's `site_by` and `site` -- data, passed through (P0 a) |
| `refuse.site.part_x` | under the name: `{done}` of `{of}` projects renamed (two counts, `Int`s), Save again finishes (P0 a) |
| `refuse.site.capture_on_way` | under the name: a capture of the site has not reached S5 yet (P0 d); the Marathi is the review's corrected neuter line |

They are PROTOTYPE keys (a `where` list naming `android/docs/port62/proto/build87.py`, no `phone-text` flag). Not added:
the page's two `room.*` texts (item P2, the room's plan chip, is not approved) and its sixteen `proto.rn.*` texts (the
Prototype test row, which never ships). No new text was written for a client's or a project's failed rename, which the
prototype does not draw: `pano/RenameRoute.kt` says those through the approved `app.msg.could_not_rename_x`, with the
bench's own words, `app.no_server_configured`, or the row's name as `{why}`. S5's other refusals (its 400, 403, 404
and the two rarer 409s) are shown as S5 sent them: data, like every S5 refusal the phone shows.

## Port 62 slice L1 (11 Nov 2026): the wish-marks models, born keyed, no new key and no screen

`pano/MarkLife.kt`, `pano/PhaseTools.kt` and `pano/Trades.kt` (all new) joined `ported.txt`. They are the pure half of the
wish-marks port (DESIGN-port62 §3.1) and NO SCREEN READS THEM YET, so nothing changes on the phone in either language;
slices L2, L3, L4 and L6 draw from them. Every text they can produce is a `tx.<key>` the tables already held -- the
prototype's own v53 / v54 keys, unused on the phone until now (the count of accessors nothing calls went 757 -> 678):

- **MarkLife**: the eight state names (`life.exist`, `life.wish`, `life.vrev`, `life.vok`, `life.vadd`, `life.cok`,
  `life.scope`, `life.drop`), the four acts (`life.replace`, `life.shift`, `job.repair`, `common.remove`), the words on a
  move's button and its hint (`life.client_wish`, `life.client_wish_2`, `life.vendor_review`, `life.dropped`,
  `life.back_existing`, `life.vendor_approved`, `life.client_approved`, `life.scope_2`, `life.out_scope`, `life.restore`,
  `life.vendor_added`; `life.client_wants_changed`, `life.vendor_asks_change`, `life.vendor_cannot_do`,
  `life.client_changes`, `life.to_x`), the refusals (`refuse.life.x_x_cannot_move`, `life.note_has_no_state`,
  `life.why_least_3_characters`, `refuse.life.x_scope_take_out`), the notes (`life.after_estimate_tell_office`,
  `life.quote_stage_not_read`, `life.msg.x_restored_x`), Delete / Drop / Restore (`common.delete`, `type.cdp.short` -- the
  key the prototype's own text layer gives delWord's `Drop`, as the key's `where` says; since the L2 review the verb has
  its own key, `life.drop.verb`, below -- and `common.restore`) and what a
  clear kept (`life.x_item_x_cleared`, `life.cleared_x_item_x`, `life.x_locked_kept`, `life.x_mark_x_past`,
  `life.x_mark_x_past_2`, `life.x_scope_mark_x`).
- **PhaseTools**: the band (`phase.band.*`, `phase.phase_x_4_x`, `phase.phase_not_read_yet`, a phase's name through
  `Phases`, Client approved through `Masters.quote`), the gate's line (`refuse.life.finish_survey_first_stage`; at Client
  approved `refuse.readonly.wishlist_approved`, the Wish list's own banner there), the no-move line (`refuse.phase.no_move_x`,
  `refuse.phase.x_estimation_moves_nothing`, `refuse.phase.x_next_move_vendor`, `refuse.phase.x_wish_marked_wish`) and the
  refusals (`refuse.phase.x_was_marked_x`, `refuse.phase.x_estimation_changes_nothing`, `phase.this`,
  `refuse.phase.clearing_locking_every_mark`, `refuse.phase.start_over_survey_tool`, `refuse.readonly.readings`).
- **Trades**: each trade's name and short name (`trade.*`, `trade.*.short`; Electrical, Tiling and General are short
  already, so their one key serves both; AC & ventilation's short, `trade.hvac.short`, is a phone text added by the L1
  review, below).

**Stored in English, never through a key**: the state ids (`wish`, `vrev` …), the act ids, who decided (`client`, `vendor`,
`staff`), the ten key names a mark gains (`life`, `lifeAt`, `lifeAs`, `why`, `born`, `act`, `note`, `vis`, `sub`, `cat`), the
trade ids, the type tokens and the wish-service ids. MastersTest's wire check names every reader and writer of them
(`MarkLife.move`, `placeAs`, `withNote` …, `Trades.tradeOf`, `withCat` …, `PhaseTools.asFor`, `moveOk` …): none takes a `Tx`.
Marked `// text:value`: the ` · ` separator alone (the same in both languages, and the prototype's own join).

**Two texts these models do NOT produce, each left to the slice that first draws it** (what the prototype's own text layer
shows under मराठी was run for this slice with `docs/port62/proto-tables.mjs`):
- `decided by staff`, on the Mark sheet's now-line (L3). `life.the_surveyor`, `life.the_client` and `life.the_vendor` exist;
  `staff` has no `life.*` key. The prototype shows `ठरवणारे: स्टाफ`: its layer looks a lower-cased value up capitalised and
  finds `album.staff` (`Staff` / `स्टाफ`). So no key is missing -- L3 draws `tx.album_staff.lowercase()` (case done in code,
  a no-op on Devanagari, as M3a's `uppercase()` is for `UNDO`), never the bare English word.
- the roll-up `Marks: 8 existing · 4 wish` beside the quote stage (L9). Four of the eight short state words have NO key --
  `existing`, `wish`, `scope`, `dropped` (only `life.vrev.short`, `life.vok.short`, `life.vadd.short` and `life.cok.short`
  exist) -- and the prototype shows the whole line in English under मराठी (`Marks: 8 existing · 4 wish`, unchanged), so
  there is no prototype Marathi to copy. L9 adds the four keys from the prototype's own English (Marathi by Claude,
  decision 6) before it draws the line; L1 ports the COUNTS only (`MarkLife.countLife`, `rollUp`).

No table changed in L1 itself (1,895 keys each), so Tx was not regenerated by it. `unkeyed.tsv` stays empty.
`literal-counts.tsv` gains the three new files at 0, and the six rows the tour slice's new files never had
(`HelpScreen.kt`, `TourOverlay.kt`, `pano/Tour.kt`, `TourDemo.kt`, `TourMachine.kt`, `TourPlace.kt`, each 0): `i18nRatchet`
rewrites the whole list, and 0 is what check (b) expects of a file with no row.

**The L1 review (11 Nov 2026): one key added, `trade.hvac.short`.** L1 drew AC & ventilation's short name from a literal,
`"AC" // text:value`. The mark is for a wire or stored value, a product name, a unit or a code; this is a text a person
sees on a chip, a row label and the Mark sheet's head, and it was the only shown text of the three objects that did not
come from the tables. It is keyed now: English `AC`, the prototype's own word (index61c2.html 2385, TRADES `short:'AC'`,
which the page draws with no key), Marathi `AC` -- as the prototype shows it under मराठी (run through
`docs/port62/proto-tables.mjs`), as `trade.hvac`'s own `AC व व्हेंटिलेशन` keeps it, and as `latin-ok.txt` lists it ("Trade
and material abbreviations as staff say them"). Flag `phone-text`, since the prototype has no site for the key. What the
phone shows does not change in either language. `TradesTest` asks a table whose every cell is a marker for each trade's
name and short name: a literal in the code now fails it. 1,895 -> 1,896 keys; Tx regenerated (`trade_hvac_short`; 1,825
accessors); `i18nRatchet` lowered nothing (`Trades.kt` was already at 0); the accessors nothing calls stay 678.

## Port 62 slice L2 (11 Nov 2026): a mark's state on the face -- the first of these texts a screen can show, no new key

`pano/SheetMarks.kt` (new) joined `ported.txt`: it has no shown literal and names no language at all (below). L2 is the
first READER of L1's models on the phone (DESIGN-port62 §3.2): survey prep's painter draws a mark's state, a delete
control reads Drop or Restore, and the clears, Start over and the padlock say what they kept. **No control sets a state
yet** (L3's Mark sheet, L4's placement), so none of this can be reached on the phone until B2 = L1–L4 is merged. No table
changed (1,896 keys each); Tx was not regenerated; `unkeyed.tsv` stays empty; `i18nRatchet` added `SheetMarks.kt` at 0 and
lowered nothing. The accessors nothing calls went 678 -> 677 (`sp.msg.started_over_x`, below).

What the screen now draws from keys the tables already held:

- **On the face, in the live language** (`app/SurveyPrepDraw.kt`, through `MarkLife.tag`): a state's name on its pill --
  the seven `life.*` state keys (`life.wish` … `life.drop`; Existing has no pill). A box under 90 u wide shows the name's
  FIRST WORD AS SHOWN, as the prototype cuts it after its text layer (`ग्राहकाची`, `व्हेंडर`, `ग्राहक`; English `Client`,
  `Vendor`): the cut is `substringBefore(' ')` of the rendered name, no key of its own. The act's glyph (↻ ⇢ ⚒ ✕) and the
  note badge `✎` are glyphs, the badge marked `// text:value` in `MarkLife`. `V+`, the badge of a mark a vendor added, was
  marked so too; it is LETTERS, and since the L2 review it is `life.vadd.badge` (below).
- **A delete control's word** (`SurveyPrepEdit.deleteWord`, the menu's first row): `common.delete`, `common.restore` and,
  for Drop, `life.drop.verb` (the L2 review, below; L2 itself read `type.cdp.short`). **Its screen-reader label on a mark
  past Existing is the word, a space and the mark** -- `Drop FW1 Window`, `वगळा FW1 खिडकी` -- because no whole key holds
  `Drop {label}`: the prototype joins them itself (`${delWord} ${code}`, index61c2.html 6660). `Delete …` keeps its whole
  key (`sp.delete_x`). The space is marked `// text:value`.
- **Restore**: `life.msg.x_restored_x`; refused, the gate's or the move's own line (`refuse.life.finish_survey_first_stage`
  is the one L2 can reach: the dialog is given the project's stage in L3, and until then it is Survey's).
- **A clear that kept a wish**: `life.cleared_x_item_x` with `life.x_locked_kept` and `life.x_mark_x_past` (through
  `MarkLife.clearText`); with none kept, v52's `sp.cleared_x_item_x` / `sp.x_item_x_cleared`, word for word.
- **Start over that kept a wish**: `sp.msg.started_over_x` -- v52's own `Started over — {v}`, unused on the phone until
  now -- around `life.x_mark_x_past_2`, as the prototype composes it (index61c2.html 6942).
- **The padlock on a mark in Scope**: `refuse.life.x_scope_take_out`; **Unlock all**: `life.x_scope_mark_x`, said alone or
  after v52's `sp.msg.unlocked_x_item_x`, joined by the prototype's ` · ` (marked `// text:value`). Two whole sentences
  joined, each in its own key's Marathi -- NOT the prototype's rendering of the joined line, which its text layer garbles
  under मराठी (`स्कोपमधील 2 आयटम अनलॉक केले · front wall · 1 मार्क लॉक राहतात`, run with `docs/port62/proto-tables.mjs`).

**The saved "survey marks" pictures get no new text and no language.** `FaceWriter` still passes the literal `Tx.EN`
(check (h) and its companion are unchanged) and now also `SheetMarks.Audience.OTHERS`: the painter is handed the room as
surveyed, so no state name, act or note badge is drawn into a picture that leaves the phone -- in either language.
`SheetMarks` decides an export's content, so MastersTest holds it among the WHOLE wire and export builders: its
compiled bytes may not name the i18n package. Since the L2 review the Plan tab's exported A4 sheet is drawn from the
room as surveyed too (`SheetMarks.prep`, through `SurveyExport.sheet`): still `Tx.EN`, and no new word on it.

**The L2 review (11 Nov 2026): two keys added, `life.vadd.badge` and `life.drop.verb`** (DESIGN-port62 §3.2, findings 2
and 3). Both are the prototype's own English, flag `phone-text`, Marathi by Claude (decision 6).

- `life.vadd.badge` -- `V+` / `V+`. L2 drew the badge from a literal marked `// text:value`. The mark is for a wire or
  stored value, a product name, a unit or a code; V+ is the abbreviation of Vendor added, letters a person reads on the
  face -- the L1 review's ruling for `AC`. The prototype paints it from a literal as well, outside its text layer, so it
  reads `V+` under मराठी there; `tour.vendor.6.body` already calls it "the V+ badge" / `V+ बॅज`. `V` on `latin-ok.txt`
  now names both keys. `MarkLife.Tag.vplus` carries the text and `MarkLife.VPLUS` is gone. Nothing changes on screen.
- `life.drop.verb` -- `Drop` / `वगळा`: the word on the delete control of a mark past Existing. L2 read `type.cdp.short`,
  the key the prototype's text layer finds for the English word -- the Ceiling drop TYPE's short name, `ड्रॉप` -- because
  that layer looks a text up by its English. The tables already say the verb: `life.drop` is `वगळले`, `life.dropped`
  `→ वगळले`, and "drop them one by one" (`life.x_mark_x_past`, shown after a clear) `… एकेक करून वगळा`. So under मराठी
  the control now reads `वगळा`, and its label `वगळा FW1 खिडकी`; the English is unchanged. `type.cdp.short` keeps its
  `where` (both prototype sites) and its `ड्रॉप`, for the type (slices L5 and L6); it has no reader on the phone again
  until then.

1,896 -> 1,898 keys; Tx regenerated (`life_drop_verb`, `life_vadd_badge`; 1,827 accessors); `i18nRatchet` lowered nothing;
`unkeyed.tsv` stays empty; the accessors nothing calls go 677 -> 678 (`type_cdp_short`). `MarkLifeTest` asks a table whose
every cell is a marker for every state's pill, the badge and the three delete words: a literal, or Drop read from another
text's key, fails it.

## Port 62 slice L3 (11 Nov 2026): the Mark sheet, born keyed -- two keys added

`pano/MarkSheet.kt` and `app/MarkSheet.kt` (both new) joined `ported.txt`. L3 is the first control that SETS a mark's state
(DESIGN-port62 §3.3): a tap on a mark's code opens the sheet the prototype draws, and every text on it is a `tx.<key>` --
through `MarkSheet.view` in `:pano`, which hands the screen each text whole; `app/MarkSheet.kt` reads no table at all
(`MarkSheetTest` reads its source: no `tx`, no `LocalTx`). It reaches Play only with L4 (B2 = L1-L4).

What the sheet draws, from keys the tables already held unless said:

- **What a screen reader calls it, and its buttons**: `life.aria.mark_sheet`, `common.close` (✕), `common.done`; a code that
  opens it, `life.aria.open_mark_sheet_x` ("Open the Mark sheet for FW1" -- the picked mark's label, a picked Line's or area's
  code, a list row's code).
- **The head**: the code, ` · `, the type's name through `Masters.type` (a Line `common.marked_length`, an area
  `common.marked_area`, through `SurveyMeas.typeName`), and the trade's short name through `Trades.short`.
- **The labels**: `life.trade` (TRADE), `life.note` (NOTE) and, for STATE, **`common.state` in capitals**. No key holds the
  word in capitals; under मराठी the prototype shows `स्थिती` for it (run with `docs/port62/proto-tables.mjs`), which is the
  Marathi of `common.state` ("State"), the one key whose English is that word -- as its layer shows `staff` through
  `album.staff`. The capitals are done in code (`uppercase()`, Locale.ROOT, a no-op on Devanagari), as M3a draws
  `sp.this_360`.
- **The now-line**: the state's name (`life.*`), then ` · ` and `life.since_x_x_ist` ("since 11 Nov, 10:30 IST": the day and
  the time through `QuoteStage.day` / `hm`, the prototype's en-GB months in both languages), then `life.decided_x` -- a
  fragment that carries its own separator -- around who decided: `life.the_surveyor`, `life.the_client`, `life.the_vendor`
  and, for staff, **`album.staff` lower-cased**, as slice L1's note said this slice would draw it (`decided by staff`,
  `ठरवणारे: स्टाफ`). A `lifeAs` that is none of the four is shown as stored. The badge of a mark a vendor added is
  `life.vadd.badge`.
- **The act chips**: `act.replace.sym`, `act.shift.sym`, `act.repair.sym`, `act.remove.sym` -- "↻ Replace" … "✕ Remove", each
  ONE text of the tables. The plan named the four name keys (`life.replace`, `life.shift`, `job.repair`, `common.remove`),
  which `MarkLife.actName` reads; a chip is the act's glyph, a space and that name, and the tables already hold exactly that
  as a whole text -- the one the prototype's own layer finds for the chip -- so no glyph is glued to a word in code.
  `MarkSheetTest` holds the two equal in both languages (`"${glyph} ${actName}" == actText`).
- **The moves and their hints**: `MarkLife.label` / `hint` (slice L1's keys); the Why box's placeholder
  `life.why_least_3_characters`.
- **Where the phase offers no move**: the gate's line through `PhaseTools.gateText` (`refuse.life.finish_survey_first_stage`;
  at Client approved `refuse.readonly.wishlist_approved`) or `PhaseTools.noMoveText` (`refuse.phase.*`); the amber line
  `life.after_estimate_tell_office`; the unread stage's foot `life.quote_stage_not_read`; a locked mark's
  `life.x_locked_only_note`.
- **NOTE**: the count is digits and `/` (`20/280`); the audience `common.client_vendors` and `common.office_only`; the
  placeholder `life.note_mark_optional`, a Note's `life.what_should_office_vendor`, and for a Line and an area the two keys
  below. Done on a Note with no words says `refuse.life.note_needs_words_type`.
- **TRADE**: the picked trade's short name and ` ▾` (a glyph, marked `// text:value`); the picker's title `life.trade_x`
  ("Trade · FX1") and the 13 short names.

**Two keys added, both the prototype's own English, flag `phone-text`, Marathi by Claude (decision 6):**

- `life.note_length_optional` -- `A note on this length (optional)` / `या लांबीवर नोंद (ऐच्छिक)`
- `life.note_area_optional` -- `A note on this area (optional)` / `या क्षेत्रफळावर नोंद (ऐच्छिक)`

The prototype glues this placeholder from three pieces (index61c2.html 3054: `'A note on this '+(…'length':'area')+' (optional)'`):
`life.a_note_on_this` and `life.length` / `life.area` are in the tables as fragments, ` (optional)` has no key, and so the
page shows the whole placeholder in ENGLISH under मराठी (run with `docs/port62/proto-tables.mjs`). Gluing the fragments here
would give `या ` + `लांबी` + an English tail. Each is one whole text instead, worded as `life.note_mark_optional` is
(`या मार्कवर नोंद (ऐच्छिक)`) with `life.length`'s and `life.area`'s own nouns. The three fragments stay uncalled.

**Stored in English, never through a key**: everything Done writes -- the state, `lifeAs`, the act, the why and the note as
typed, `vis`, `cat`. MastersTest's wire check names `MarkSheet`'s opening, every tap and keystroke, and `apply`: none takes
a `Tx`; only `view` and the four small texts it composes (`sinceText`, `decidedBy`, `actText`, `needsWords`) do.

1,898 -> 1,900 keys; Tx regenerated (`life_note_area_optional`, `life_note_length_optional`; 1,829 accessors); `i18nRatchet`
added the two new files at 0 and lowered nothing; `unkeyed.tsv` stays empty; the accessors nothing calls go 678 -> 657 (21
of the tables' own, read for the first time: the four `act.*.sym`, `common.client_vendors`, `common.office_only`,
`common.state`, `life.aria.mark_sheet`, `life.aria.open_mark_sheet_x`, `life.decided_x`, `life.note`,
`life.note_mark_optional`, `life.since_x_x_ist`, `life.the_client`, `life.the_surveyor`, `life.the_vendor`, `life.trade`,
`life.trade_x`, `life.what_should_office_vendor`, `life.x_locked_only_note`, `refuse.life.note_needs_words_type`).
`MarkSheetTest` asks a table whose every cell is a marker for every word the sheet shows: a literal fails it.

## Port 62 slice L4 (11 Nov 2026): the phase in survey prep, and a mark placed "as …" -- no new key

No file joined `ported.txt` and no key was added: every text this slice puts on a screen was already in the tables, most of
them read by `pano/PhaseTools.kt` since slice L1 and now, for the first time, drawn (DESIGN-port62 §3.4). L4 closes build
B2 (L1-L4 reach `main` together).

- **The band over survey prep** (`SpPhaseBand`, from `PhaseTools.band`): the phase's number and name through `Phases`
  (`phase.*`), then `phase.band.survey`, `phase.band.wish`, `phase.band.vendor`, `phase.band.estimation`, `phase.band.rev`;
  at Client approved the stage's name through `Masters.quote` and the project's one derived line (`QuoteStage.projectLine`,
  keyed since slice PL); unread, `phase.phase_not_read_yet`; what a screen reader is told, `phase.phase_x_4_x`. The dot
  between its two parts is the prototype's separator, marked `// text:value`.
- **The tool chip's second half** (`SurveyPrepPalette.chip`): `sp.toolchip.as_wish`, `sp.toolchip.as_vadd`,
  `sp.toolchip.as_existing` after `sp.placing_x_tap_photo` / `sp.placing_x_tap_360`; what a screen reader is told for it,
  `life.aria.marks_are_placed_x` (plain words, where the phase fixes it) and `life.aria.place_marks_x_tap` (the cycling
  button, only while the stage is unread). ` · ` and ` ▾` are a separator and a glyph, marked.
- **What a refused act says** (`PhaseTools.refuseText` / `refuseBulk` / `refuseStartOver`, said as a note):
  `refuse.phase.x_was_marked_x` ("FW1 was marked in Survey — move the phase back to change it", the phase's name through
  `Phases`), `refuse.phase.x_estimation_changes_nothing` (with `phase.this` for a clear),
  `refuse.phase.clearing_locking_every_mark`, `refuse.phase.start_over_survey_tool`.
- **After a mark is placed at Revisions**: `life.after_estimate_tell_office`.

**Stored in English, never through a key**: what a placement writes -- `born`, `life`, `lifeAt`, `lifeAs`
(`MarkLife.placeAs`, through `PhaseTools.place`, which takes no `Tx`) -- and the capture's remembered "as" (`exist`, `wish`,
`vadd`, a file beside the prep, never uploaded).

1,900 keys, unchanged; Tx regenerated to the same file (1,829 accessors); `i18nRatchet` lowered nothing; `unkeyed.tsv` stays
empty; the accessors nothing calls go 657 -> 652 (the three `sp.toolchip.as_*`, `life.aria.marks_are_placed_x`,
`life.aria.place_marks_x_tap`). `PaletteTest` holds the chip in both languages to what the prototype's page draws.

## Port 62 build 2 (11 Nov 2026): the merge of slice A2 and slices L1-L4 -- 1,907 keys, no new key

Slices L1-L4 were built on a branch cut before slice A2, so each section above counts from its own side's table: A2 went
1,895 -> 1,902 (its 7 prototype keys), L1-L4 went 1,895 -> 1,900 (their 5 phone texts). The merge holds the UNION, 1,907
keys in each table: no key was on both sides, neither side changed or removed a key the other had, and every entry is
byte for byte its own side's. `Tx.kt`, `TxEn.kt` and `TxMr.kt` were not merged by hand: one side's files were taken and
`i18nGen` rewrote them from the joined tables (1,836 accessors = L4's 1,829 + A2's 7; the same 14 refused; 19 master
maps; `Masters.kt` came out unchanged, as on both sides, and `index.tsv` as the two sides' own rows joined).
`i18nRatchet` lowered nothing and no file is gone; `literal-counts.tsv` and `ported.txt` carry both sides' rows;
`unkeyed.tsv` stays empty; the accessors nothing calls stay 652. Where a section above says "1,900 keys" or "1,902
keys", read it as that slice's own branch on 11 Nov.

## Port 62 slice L5 (12 Nov 2026): the ten new mark types and their sub-kinds, pure -- three keys added

`pano/MarkTypes.kt` (new) joins `ported.txt`: the prototype's T53 tables for the ten new types -- NOTE GRL AC CDP PLB CTR CRP
LV SAN DEF -- their sub-kinds, default boxes, measures and where each may go (DESIGN-port62 §3.5). Pure models; **no screen
is built for them** (More ▸ by trade, the kind picker and the Note pin are slice L6's, and L5 reaches `main` only with L6).
What the tables are read for, all of it already on the prototype's card:

- **A type's name** (`Masters.type`, ten rows added to `masters.tsv`): `type.note`, `type.grl`, `type.ac`, `type.cdp`,
  `type.plb`, `type.ctr`, `type.crp`, `type.lv`, `type.san`, `type.def`. **Its short name on a slot and a More tile**
  (`Masters.type_short`, ten rows): `type.cdp.short`, `type.ctr.short`, `type.crp.short`, `type.lv.short`,
  `type.san.short`; Note, Grill and Defect are short already (their one key serves both); AC and Plumbing are a trade's
  short name too, so each is that one key (`trade.hvac.short`, `trade.plumbing.short`).
- **A sub-kind's label** (`Masters.type_sub`, a NEW map, 57 rows; the stored value is the sub-kind's id, never the label):
  the 55 `type.sub.*` keys, `type.ctr` (Curtain track is the type's name and its first sub-kind) and `type.sub.wc`, below.
  A Plumbing point keeps its type's name first: `t53.plumbing_point_x` ("Plumbing point · Cold").
- **A new type's measures** (`MarkTypes.measures`, each a `Msg`): `measure.width`, `measure.height`,
  `measure.width_left_right`, `measure.depth_front_back`, the four corner / wall offsets and `measure.front_wall`,
  `measure.back_wall`, `measure.from_floor`, `measure.from_ceiling` (with `measure.to_centre` after a point's two, joined as
  `SurveyPrep.measures0` joins it), and the ones v52 had no use for: `measure.track_length`, `measure.depth_wall`,
  `measure.drop_below_slab`; `measure.projection_wall`, `measure.underside_floor` and `measure.drop_below_ceiling` are read for
  the new types too.
- **Where a new type may not go** (`MarkTypes.placeRefusal`, asked first by `Pano360.placeRefusal`):
  `refuse.t53.x_x_cannot_go` with `t53.the_ceiling` / `t53.the_floor` / `t53.a_wall`, and `refuse.t53.x_x_goes_ceiling`.

**Three keys added**, each a phone text holding the prototype's own English (flag `phone-text`; Marathi by Claude, decision 6
of 28 Oct 2026; Amit tests it on the phone):

- `type.sub.wc` -- `WC` / `WC`. The floor's first Sanitary ware sub-kind (T53 `SUBS.SAN.floor`, `{id:'wc',label:'WC'}`), the one
  label of the 57 the prototype draws with no key, so it reads WC under मराठी there too. Kept as written: the abbreviation
  staff say, as `type.sub.wall_hung_wc`'s own "वॉल-हँग WC" keeps it; `latin-ok.txt`'s WC row names the new key, and
  `MastersTest` lists `WC` (and `AC`, the AC unit's short name) among the values shown as written.
- `t53.a` -- `A` / empty, and `t53.an` -- `An` / empty. The article before a type's name in the two refusals: the prototype
  picks it in code (`/^[AEIOU]/.test(n.name)?'An':'A'`) and glues it in as `{a}`, so it had no key. Marathi has no article,
  and the two templates' own notes say so ("{a} is the English article — supply ''"), so both are EMPTY in `strings-mr.json`
  -- which until now only `sp.the` (the article "the ") was allowed to be. **`GenTx.EMPTY_OK` is therefore the SET of the
  three English articles** (`sp.the`, `t53.a`, `t53.an`), and check 2 names them; nothing else may be empty. The phone's
  Marathi sentence starts at the name: "AC युनिट जमिनीवर लावता येत नाही". (The prototype's own text layer, which finds a
  sentence by its English, shows v54's `refuse.v360` wording for "A …" and leaves "An" standing: DESIGN-port62 Q-list 13.)

**Stored in English, never through a key**: a type's token (a mark's `t`), a sub-kind's id (`sub`, written only when it is
not the type's first), a reading's key (`FPLB1.cl`) and the code grammar. `MastersTest`'s wire check names `MarkTypes`'
readers and writers of them, none of which takes a `Tx`.

1,910 keys (1,907 + 3); Tx regenerated with `:pano:i18nGen` (1,839 accessors, the same 14 refused, 20 master maps -- `type_sub`
is the new one); `i18nRatchet` lowered nothing (`MarkTypes.kt` enters `literal-counts.tsv` at 0); `unkeyed.tsv` stays empty;
the accessors nothing calls BY NAME go 652 -> 643: ten gain a reader (`measure.track_length`, `measure.depth_wall`,
`measure.drop_below_slab`, `t53.plumbing_point_x`, the two `refuse.t53.*`, `t53.the_ceiling`, `t53.the_floor`, `t53.a_wall`,
`type.s.floor`), `t53.a` and `t53.an` are born read, and `type.sub.wc` is read through `Masters.type_sub` alone. That
report scans the hand-written sources for an accessor's name, so a key read only through a `Masters` map still shows on
its list: the 56 `type.sub.*` labels, nine of the ten names (`type.note` is also the wish list's Note label) and the five
`type.*.short`. `MarkTypesTest` holds every name, short name, label, measure and refusal to cells of the tables, and
the Marathi of each name and label to what the prototype's page shows.

## Port 62 slice L6 (12 Nov 2026): More ▸ by trade, the kind picker and the Note pin -- one key added

The screens of slice L5's tables (DESIGN-port62 §3.6): More ▸ as one row per trade, the tool chip's kind button and its
list, KIND in the Mark sheet, the ten new types drawn, and the Note -- a pin with its tag, whose sheet opens on its words.
`pano/NotePin.kt` (new) joins `ported.txt` at 0 in `literal-counts.tsv`: it has no word of its own (its `✎` and `…` are
glyphs, marked `// text:value`). What is read, all of it on the prototype's card but the one key below:

- **A row of More ▸** (`SurveyPrepPalette.moreRows`): the trade's short name through `Trades.short` -- the eleven
  `trade.*.short` -- and its tiles through `Masters.type` and `Masters.type_short`, as a slot's are. The More slot itself is
  still `sp.more`.
- **The tool chip's kind button** (`SurveyPrepPalette.chip`): the chip's own sentence (`sp.placing_x_tap_photo`,
  `sp.placing_x_tap_360`, the two `life.aria.*` of L4) with the type's DISPLAY name and ` ▾` in it -- "Carpentry unit ·
  Wardrobe ▾" -- and, for a screen reader, `sp.aria.kind_x_tap_change`. **Its list** (`SurveyPrepPalette.kindList`): the
  title `sp.x_kind` over the type's name, the kinds through `Masters.type_sub`. The ` ▾`, the marker that finds the
  button in the rendered sentence and the memory's key (`CRP@wall`) are marked `// text:value`.
- **KIND in the Mark sheet** (`MarkSheet.view`): its chips through `Masters.type_sub`, under the label `life.kind`, below.
- **A new Note's sheet** (`MarkSheet.apply` / `emptyRemoved`): `life.msg.empty_note_removed`. Its field's question,
  `life.what_should_office_vendor`, and `life.trade` have been read since L3.
- **The ten icons of More ▸** (`app/SurveyPrepTools.kt` `drawNewIcon`): a `when` over the type's NAME, as v52's icons
  are -- an identity, each marked `// text:value`; the name is shown only through `Masters.type`.

**One key added**, a phone text holding the prototype's own word (flag `phone-text`; Marathi by Claude, decision 6 of
28 Oct 2026; Amit tests it on the phone):

- `life.kind` -- `KIND` / `प्रकार`. The label over the sub-kind chips of the Mark sheet. The prototype draws it as a literal
  with no key (`'<div class="l53lab">KIND</div>'`, index61c2.html 3030), so there it reads KIND under मराठी too; on the phone
  every word the sheet shows is keyed, and the kind list's own title already says `· प्रकार` (`sp.x_kind`). Capitals as the
  sheet's other labels (`life.trade`, `life.note`).

**Stored in English, never through a key**: a sub-kind's id (`sub`, in the record and in the tool's memory), a type's
token, a Note's words exactly as typed (`note`) and its audience (`vis`). A Note's tag on the photo is its code, `✎` and
those words, cut -- nothing from a table.

1,911 keys (1,910 + 1); Tx regenerated with `:pano:i18nGen` (1,840 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and no file left the list; `unkeyed.tsv` stays empty; the accessors nothing calls BY NAME
go 643 -> 640 -- `sp.x_kind`, `sp.aria.kind_x_tap_change` and `life.msg.empty_note_removed` gain a reader, and `life.kind`
is born read. `PaletteTest` holds every More row, tile, chip and kind list to the prototype's own output in English and
Marathi (`proto-palette-rows.txt`, printed by `docs/port62/proto-tables.mjs` from the page's modules); `MarkSheetTest`
holds KIND and the Note's sheet to it row for row (`proto-sheet-rows.txt`).

## Port 63 slice M1 (16 Nov 2026): the models of measuring on the photo, born keyed -- 13 keys added, English first

Port 63 is the measuring screen Amit asked for on 15 Nov 2026, after his first use of the app on a client site: "Having
both measurements foto and measured and both is very confusing while using app. The laundry list of measurements shown
below screen is also frustrating. … imagemeter shows all dimensions on the annotation there itself which is easy to
use." (`android/docs/port63/DESIGN-port63.md`). Slice M1 is its pure models, **nothing on screen**: five new `:pano`
files join `ported.txt` at 0 in `literal-counts.tsv` -- `pano/MarkDims.kt` (a mark's dimensions, by its checklist's own
keys; its glyphs `▶ ⊥ ! ✓` are marked `// text:value`), `pano/DimLayout.kt` (where each plate goes), `pano/MeasureWalk.kt`
(the order and the counts), `pano/MeasurePad.kt` (the pad's digits) and `pano/MeasureText.kt` (the measure bar's texts).
What is read:

- **The bar's first line** (`MeasureText.label`): the measure's own words, alone -- the `measure.*` keys, `life.length`,
  `measure.perimeter`, `sp.segment` and `measure.total`, exactly as the checklist's `Msg` already gave them.
- **The label cell** (`MeasureText.cell`): a mark's code over its type's short name (`Masters.type_short`, as a palette
  slot prints it) or `sp.locked`.
- **Six of the new keys** (`MeasureText.progress`, `faceDone`, `nextFace`, `roomDone`, `photoSays`, `notInRoom`), a
  face's name through `Masters.surface`.

**Thirteen keys added**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above): the Marathi value of
each IS its English for now, with a note saying so, and all thirteen are listed in `mr-pending.tsv`.

| Key | English | Read by |
|---|---|---|
| `sp.measure.x_of_x` | `{read} of {total} measured` | `MeasureText.progress` |
| `sp.measure.face_done_x` | `{face} · all {total} measured ✓` | `MeasureText.faceDone` |
| `sp.measure.next_face_x` | `Next: {face} · {n} to measure ▸` | `MeasureText.nextFace` |
| `sp.measure.room_done_x` | `Room measured · all {total} ✓` | `MeasureText.roomDone` |
| `sp.measure.photo_says_x` | `The photo says ≈{est} mm. Check the mark, or shoot again.` | `MeasureText.photoSays` |
| `sp.measure.not_in_room` | `Not in the room — a mark placed after the survey has nothing to measure` | `MeasureText.notInRoom` |
| `sp.measure.x_to_measure` | `{n} to measure` | slice M2 (a face tab's count, read out) |
| `sp.measure.all` | `all` | slice M2 (the toggle beside fit and grid; lower case as they are -- `common.all` is the capitalised chip) |
| `sp.measure.aria.all` | `Every figure on this face` | slice M2 |
| `sp.measure.aria.previous` | `The measurement before` | slice M2 (`‹`) |
| `sp.measure.aria.skip` | `Skip to the next measurement` | slice M2 (`›`) |
| `sp.measure.aria.type` | `Type the figure` | slice M2 (the bar's figure box) |
| `sp.reference_shown_measure` | `Reference shown on 2 · Mark, 3 · Measure and 4 · 360` | slice M2 (`SurveyRef`, in place of `sp.reference_shown_2_mark`, whose step 3 is the list) |

Every placeholder is a description, so each is a `String` parameter (a count goes in as its digits). **No existing key
is changed, and no existing Marathi value**: the diff of `strings-mr.json` is thirteen additions. `sp.reference_shown_2_mark`
keeps its reader until slice M2 changes the step, and stays in the tables after it.

**Stored in English, never through a key**: a reading's key (`FD1.w`, `F-M1.len`, `FK1.2`) and a mark's code, which
`MarkDims`, `MeasureWalk` and `DimLayout` pass about and never show through a table; `SurveyMeas.lineTag`'s new figures
(`F-M1 ≈1234 mm`, `F-M2 1.86 m² · 5734 mm`) are codes and figures, byte-equal in both languages as its old ones are.

1,924 keys (1,911 + 13); Tx regenerated with `:pano:i18nGen` (1,853 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and entered the five new files at 0; `unkeyed.tsv` stays empty; the accessors nothing
calls BY NAME go 640 -> 647: the seven keys slice M2 will read.

## Port 63 slice M2 (16 Nov 2026): the measuring screen -- no key added, seven of M1's now read, seventeen left without a reader

Slice M2 is the screen itself (`android/docs/port63/DESIGN-port63.md` §4 and §10): 3 · List is 3 · Measure, every
dimension is drawn on its mark with one figure, and the list under the photo, its LIST tab, its typed boxes and the Show
row (≈ Photo / Measured / Both) are deleted. **No key is added and no table changes**, so `Tx` is not regenerated: the
thirteen keys this screen reads came, English first, with slice M1 and are still the thirteen of `mr-pending.tsv`.

Two files join `ported.txt` at 0 in `literal-counts.tsv`:

- `pano/MeasureFlow.kt` -- the screen's own rules, pure: what a tap on a figure or on a mark does, what may be
  measured in which phase, what a reading leaves active, the measure bar as drawn, when the photo pans. Its texts are
  `MeasureText`'s, `fp.nothing_measure_face_yet` and, through `PhaseTools.readingRefusal`, `refuse.readonly.readings`.
  Its one literal, an item's stored kind (`"mark"`), is marked `// text:value`.
- `app/SurveyMeasure.kt` -- draws the measure bar and its pad from `MeasureFlow.Bar`. Its words are accessors
  (`life.aria.open_mark_sheet_x`, `sp.measure.aria.previous`, `sp.measure.aria.skip`, `sp.measure.aria.type`,
  `fp.clear`, `common.next`); its glyphs `‹ › ⌫ ⌄ ▸`, the laser's name `D2` and the unit `mm` are marked
  `// text:value`, and a digit of the pad is a number's own text.

**The seven keys M1 added for this slice are read now**: `sp.measure.all` and `sp.measure.aria.all` (the toggle beside
fit and grid, in 3 · Measure only), `sp.measure.x_to_measure` (a face tab's count, read out), `sp.measure.aria.previous`
/ `skip` / `type` (the bar), and `sp.reference_shown_measure` (`SurveyRef.shownSaid`, in place of
`sp.reference_shown_2_mark`). The step's name is `common.measure`, which the tables already had (`मोजा`, unchanged).

**Seventeen keys lose their only reader by name and STAY in the tables**, each with its Marathi untouched -- a key is
never removed because a screen stopped showing it, and the saved pictures (slice M3) and the tour's rewrite may read
some again: `common.show`, `common.photo`, `common.both`, `common.measured`, `common.list`, `common.ref`,
`sp.x_its_list`, `sp.site_only`, `sp.derived`, `sp.total_x`, `sp.total_laser`, `sp.total_laser_x`, `sp.total_derived`,
`sp.aria.delete_x`, `sp.no_marks_yet_add`, `sp.nothing_marked_surface` and `sp.reference_shown_2_mark`. So the
accessors nothing calls BY NAME go 647 -> 657 (seven fewer, seventeen more).

**Under मराठी the new screen is English where its text is one of the thirteen pending keys** (the progress line, a
finished face, the next face, the room done, the check's sentence, "not in the room", `all`, the four spoken labels and
the reference eye's sentence) and Marathi everywhere else (the step's name, a measure's own words, a face's name,
Clear, Next, the read-only sentence). That is decision 7's state, not a gap: nobody writes those thirteen before Amit
has verified the survey to quote journey in English.

**Stored in English, never through a key**, as before: a reading's key, a mark's code, the figures themselves, and the
plate's glyphs `▶ ⊥ ! ✓` (`MarkDims`, marked `// text:value` since M1); the painter's ` × ` between a mark's two
figures is marked the same way.

1,924 keys (none added); `i18nRatchet` lowered nothing and entered the two new files at 0; `unkeyed.tsv` stays empty.

## Port 63 slice Q1 (16 Nov 2026): a mark with four free corners, as pure models -- 14 keys added, English first

Amit, 16 Nov 2026, after a balcony window job surveyed with the phone: "while marking window, I realised that it can draw
only rectangular windows. there are scenarios when i need to draw trapezoidal windows as well like one just exported." --
and, on the selector, "Four corners": every box mark can become a four-corner shape, and each of its four sides carries
its own figure (`android/docs/port63/DESIGN-quad.md`). Slice Q1 is its pure models, **nothing on screen**: one new
`:pano` file, `pano/Quad.kt`, joins `ported.txt` at 0 in `literal-counts.tsv` (the record key `quad`, the corner drag,
the four side figures and the closing check; its words are `tx.<key>` reads and it has no other literal a person sees).

**Fourteen keys added**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above): the Marathi value of
each IS its English for now, with a note saying so, and all fourteen are listed in `mr-pending.tsv` (13 -> 27).

| Key | English | Read by |
|---|---|---|
| `measure.side_bottom` | `bottom side` | `Quad.sideWhat` -- the bar's first line, a wall |
| `measure.side_right` | `right side` | `Quad.sideWhat` |
| `measure.side_top` | `top side` | `Quad.sideWhat` -- a wall |
| `measure.side_left` | `left side` | `Quad.sideWhat` |
| `measure.side_back` | `back side` | `Quad.sideWhat` -- the floor and the ceiling: side `bottom` |
| `measure.side_front` | `front side` | `Quad.sideWhat` -- the floor and the ceiling: side `top` |
| `measure.diagonal` | `diagonal, bottom-left to top-right` | `Quad.asked` -- a wall |
| `measure.diagonal_plan` | `diagonal, back-left to front-right` | `Quad.asked` -- the floor and the ceiling |
| `measure.to_nearest_corner` | `, to its nearest corner` | `Quad.asked` -- a FRAGMENT (flag `fragment`) after a position's words, as `measure.to_centre` is after a point's: "from left corner, to its nearest corner" |
| `sp.shape.four_corners` | `Four corners` | `SurveyPrepEdit.shapeRow` -- the long-press menu's row on a rectangle; on screen from slice Q2 |
| `sp.shape.rectangle` | `Rectangle` | `SurveyPrepEdit.shapeRow` -- the row on a four-corner mark; on screen from slice Q2 |
| `sp.shape.drag_corners` | `Drag a corner. A side near upright or level snaps straight.` | slice Q2 (the message line after "Four corners"); no reader yet |
| `sp.measure.sides_say_x` | `The other sides make the {side} ≈{est} mm. Check the readings, or the corners.` | `MeasureText.sidesSay` -- `{side}` is the sloping side's own words (a `measure.side_*` text), `{est}` whole mm |
| `sp.file.x_mark_x_shape_unreadable` | `{surface}: mark {code}'s four corners were unreadable, kept as its box` | `SurveyPrepFile.decode` -- a salvage note |

Every placeholder is a description, so each is a `String` parameter. **No existing key is changed, and no existing
Marathi value**: the diff of `strings-mr.json` is fourteen additions. The picked mark's row will say "corner" with the
key the app already has, `sp.corner` (`कोपरा`, unchanged).

`{side}` is filled with ANOTHER key's text (`measure.side_bottom` ...), which is a whole name and not a glued fragment:
the sentence's own Marathi, when it is written, places `{side}` where its grammar wants it. `measure.to_nearest_corner`
IS glued after a position's words, exactly as `measure.to_centre` has been since M3a; both are phone-sited or share no
whole template at a prototype site, so check 9 has nothing to supersede them with.

**Stored in English, never through a key**: the record key `quad`, the parts `q0` ... `q3`, the reading names `bottom`
`right` `top` `left` `diag` (inside S5's key grammar: KeyGrammarTest) and the menu actions `free` / `box`.

1,938 keys (1,924 + 14); Tx regenerated with `:pano:i18nGen` (1,867 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and entered `pano/Quad.kt` at 0; `unkeyed.tsv` stays empty; the accessors nothing calls BY
NAME go 657 -> 658: `sp.shape.drag_corners`, which slice Q2 reads.

## Port 63 slice I1a (16 Nov 2026): one step to mark and measure, the pure rules beside what stands -- 7 keys added, English first

Amit, 16 Nov 2026, on build 0.3.337: "do we really need two screen now? which is mark and measure? as we should be measure
where marking is done." -- and, shown the still pictures of the one-step screen: "No foto estimation at all. It confuses
user" (`android/docs/port63/DESIGN-imagemeter.md`, its section 18 over the rest). Slice I1a is that screen's pure rules,
ADDED BESIDE what the screen calls today -- **nothing on screen, and nothing `:app` reads is changed or deleted**; slice
I1b switches the screen over. Four new `:pano` files join `ported.txt` at 0 in `literal-counts.tsv`: `pano/Pick.kt`
(picked / held / gold, one function per event), `pano/Landing.kt` (where a laser reading goes and what follows it),
`pano/LaserChip.kt` (the chip in the top bar, and when the link is started) and `pano/PhotoFigures.kt` (which figures the
photo draws with no photo estimate). Their words are `tx.<key>` reads; their glyphs (`?`, `▷`, `▸`, `D2`) and part keys are
marked `// text:value`.

**Seven keys added**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above): the Marathi value of each
IS its English for now, with a note saying so, and all seven are listed in `mr-pending.tsv` (27 -> 34).

| Key | English | Read by |
|---|---|---|
| `sp.laser.off` | `Laser not connected · tap to connect` | `LaserChip.label` -- the grey chip, read out (flag `aria-label`) |
| `sp.laser.ready` | `D2 connected · press the meter's own button to read` | `LaserChip.label` and `LaserChip.tap` -- the gold chip read out, and what a tap on it says |
| `sp.laser.on_360_x` | `D2 {mm} mm — not used: readings are taken on the wall's own tab` | `MeasureText.on360`, through `Landing.route` -- a reading that arrives on 3 · 360 |
| `sp.measure.aria.next_x` | `Next figure to measure · {n} left` | `SurveyPrepPalette.nextSlot` -- the row's last slot, `▸`, read out (flag `aria-label`); the count is in its description only |
| `sp.measure.aria.keep` | `Keep this reading · nothing else left on this wall` | `SurveyPrepPalette.nextSlot` -- `▸` read out while a figure is gold and nothing is left (flag `aria-label`) |
| `sp.measure.check_reading` | `This reading does not match the mark. Shoot again, or ▸ to keep it.` | `MeasureText.checkReading`, through `MeasureFlow.guardText` and `Landing.after` -- the check's sentence, WITH NO FIGURE |
| `sp.reference_shown_mark` | `Reference shown on 2 · Mark and 3 · 360` | `SurveyRef.shownOnRoute` |

Every placeholder is a description, so each is a `String` parameter. **No existing key is changed, removed or re-read, and
no existing Marathi value**: the diff of `strings-mr.json` is seven additions. NOTHING IS DELETED IN THIS SLICE -- the keys
the design's section 12 lists as deleted (`sp.measure.all`, `sp.measure.aria.all` / `previous` / `skip`, `sp.measure.x_of_x`,
`sp.measure.next_face_x`, `sp.reference_shown_measure`, `refuse.sp.tap_measurement_first`, and `sp.measure.photo_says_x`,
which section 18 retires) still have their readers on the screen, and go with those readers in slice I1b.

The three steps' names are existing keys (`common.lines`, `common.mark`; 360 is a number), with the Marathi they had.

1,945 keys (1,938 + 7); Tx regenerated with `:pano:i18nGen` (1,874 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and entered the four new files at 0; `unkeyed.tsv` stays empty; the accessors nothing calls BY
NAME stay 658 -- each of the seven has a reader in `:pano`.

## Port 63 slice I1b (23 Nov 2026)

The survey-prep screen switched over to slice I1a's and I1c's rules (`android/docs/port63/DESIGN-imagemeter.md` §20).
**No key is added and no Marathi value is changed.** Fourteen keys are DELETED, from both tables, because this slice
deleted their last reader -- found by diffing the keys nothing calls by name at `4311e1e` against this commit, so the
658 that had no reader before are untouched:

| Key | Its last reader, deleted |
|---|---|
| `sp.measure.all`, `sp.measure.aria.all` | the `all` button |
| `sp.measure.aria.previous`, `sp.measure.aria.skip`, `sp.measure.aria.type` | the measure bar's ‹, › and figure box |
| `sp.measure.x_of_x`, `sp.measure.next_face_x` | `MeasureText.progress`, `MeasureText.nextFace` |
| `sp.measure.photo_says_x`, `sp.measure.sides_say_x` | `MeasureText.photoSays`, `MeasureText.sidesSay` -- both said a photo estimate (§18) |
| `sp.reference_shown_measure` | `SurveyRef.shownSaid` (it named 3 · Measure; `shownOnRoute` and `sp.reference_shown_mark` replace it) |
| `refuse.sp.tap_measurement_first` | `fire()`'s refusal, the on-screen D2 with nothing active |
| `common.select` | the palette's Select slot |
| `sp.tape_x_mm` | `SurveyMeas.rowValue`, a held Tape's value in its row |
| `sp.x_x_mark_x` | 3 · Measure's status line under the strip |

Ten of them were pending, so `mr-pending.tsv` goes 34 -> 24 and `MrPendingTest`'s Q1 list loses `sp.measure.sides_say_x`.
1,931 keys; Tx regenerated with `:pano:i18nGen` (1,860 accessors, the same 14 refused, 20 master maps); `i18nRatchet`
lowered nothing and dropped the deleted `MeasureBarLayout.kt`; `unkeyed.tsv` stays empty.

## Port 63 slice I2a (23 Nov 2026): the panel that slides up, the pure rules beside what stands -- 5 keys added, English first

Amit, 16 Nov 2026: "a slide up screen in imagemeter give more options. imagemeter is gold standard when it comes to image
annotation." (`android/docs/port63/DESIGN-imagemeter.md` §6, and §23.2 for what was built). Slice I2a is that panel's
pure rules, ADDED BESIDE what the screen calls today -- **nothing on screen**; slice I2b switches the screen over. Two new
`:pano` files join `ported.txt` at 0 in `literal-counts.tsv`: `pano/NudgePad.kt` (Fine move's pad) and `pano/PhotoLift.kt`
(how far the photo lifts under the panel; no shown text). Their glyphs (▲ ◀ ▶ ▼ ✓), the unit `mm` and the part keys are
marked `// text:value`.

**Five keys added**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above): the Marathi value of each IS
its English for now, with a note saying so, and all five are listed in `mr-pending.tsv` (24 -> 29).

| Key | English | Read by |
|---|---|---|
| `sp.sheet.fine_move` | `Fine move` | `MarkSheet.acts` -- the panel's act that puts the nudge pad over the photo |
| `sp.sheet.unlock_all` | `Unlock all` | `MarkSheet.acts` -- the panel's Lock all cell when the whole group is locked (`common.lock_all` otherwise) |
| `sp.sheet.aria.open_x` | `Options for {code}` | `MarkSheet.optionsLabel` -- the code chip and the panel, read out (flag `aria-label`) |
| `sp.fine.aria.step_x` | `Step {mm} mm · tap to change` | `NudgePad.stepLabel` -- the pad's centre cell, read out (flag `aria-label`) |
| `sp.fine.aria.done` | `Finish fine move` | `NudgePad.doneLabel` -- the pad's ✓, read out (flag `aria-label`) |

The design's §12 also listed `sp.sheet.unlock`; it is NOT added: `common.unlock` already says "Unlock", with its Marathi.
The panel's other words are existing keys with the Marathi they had (`common.lock`, `common.unlock`, `common.duplicate`,
`common.lock_all`, `common.delete`, `common.done`, `common.tape`, `common.chain`, `sp.shape.four_corners`,
`sp.shape.rectangle`, `sp.lock_all_x`, `sp.unlock_all_x`, `sp.aria.lock_x`, `sp.aria.unlock_x`, `sp.delete_x`). **No
existing key is changed or removed, and no existing Marathi value**: the diff of `strings-mr.json` is five additions. The
keys the menu, the floating trash and the picked item's row read still have their readers on screen, and go with those
readers in slice I2b.

1,936 keys (1,931 + 5); Tx regenerated with `:pano:i18nGen` (1,865 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and entered the two new files at 0; `unkeyed.tsv` stays empty; the accessors nothing calls
BY NAME are 657 -- each of the five has a reader in `:pano`.

## Port 63 slice I2b (23 Nov 2026): the panel on screen -- 4 keys deleted with their last reader, none added

Slice I2b switches the screen over to the panel slice I2a wrote the rules of (`android/docs/port63/DESIGN-imagemeter.md`
§23.3 for what was built): the Mark sheet slides up with Done at the right end of its head, the picked item's code is a
chip that opens it, Fine move is a pad over the photo -- and the held item's row under the photo, the long-press menu and
the floating trash are deleted. **No key is added**: every word the panel, the chip and the pad show was keyed in slice
I2a or before it. The chip's `▾` after the code is a glyph, the same in both languages (`SurveyPrepTouch.chipText`, marked
`// text:value`).

**Four keys deleted**, each with its last reader -- the held item's row in `app/SurveyPrepScreen.kt`, which is gone
(decision 7's other half: a key whose last reader is deleted goes with it). All four were prototype keys with Marathi; the
Marathi is deleted with the English, and nothing else in `strings-mr.json` changes.

| Key | English | Was read by |
|---|---|---|
| `life.aria.open_mark_sheet_x` | `Open the Mark sheet for {code}` | the row's label, read out -- the chip and the panel say `sp.sheet.aria.open_x` now (`MarkSheet.optionsLabel`) |
| `sp.corner` | `corner` | the row's second line, the part its nudges moved |
| `sp.locked` | `locked` | the row's second line on a locked item -- the panel's Lock cell says it now (`common.unlock`) |
| `sp.move` | `move` | the row's second line while the nudges moved the whole item |

The keys the long-press menu and the floating trash read all keep a reader: the panel's acts are built from the same
words (`common.lock`, `common.unlock`, `common.duplicate`, `common.lock_all`, `common.delete`, `sp.shape.four_corners`,
`sp.shape.rectangle`, `sp.lock_all_x`, `sp.unlock_all_x`, `sp.delete_x`, in `pano/MarkSheet.kt` and
`pano/SurveyPrepEdit.kt`). `mr-pending.tsv` is unchanged at 29 keys: none of the four was pending.

1,932 keys (1,936 - 4); Tx regenerated with `:pano:i18nGen` (1,861 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and no file is gone; `unkeyed.tsv` stays empty. No accessor lost its last caller without
going: the accessors nothing calls BY NAME stay 657 (`:pano:i18nReport`) -- the four deleted each had the row as a caller
until now, so none of them was among the 657, and no other accessor's last caller went with this slice.

## Port 63 slice Q2a (23 Nov 2026): the four-corner mark's screen rules, pure -- 2 keys added, English first

Slice Q2 switches the four-corner mark ON, in two commits as I1 and I2 were; Q2a is the pure rules the screen will call
(`android/docs/port63/DESIGN-quad.md` §11), **nothing on screen and no `:app` file edited**. No new `:pano` file: the
rules joined `pano/Quad.kt`, `pano/MarkSheet.kt`, `pano/NudgePad.kt`, `pano/MeasureFlow.kt` and `pano/MeasureText.kt`,
all listed in `ported.txt` already, and their words are `tx.<key>` reads.

**Two keys added**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above): the Marathi value of each
IS its English for now, with a note saying so, and both are listed in `mr-pending.tsv` (29 -> 31).

| Key | English | Read by |
|---|---|---|
| `sp.measure.sides_say_x` | `The four sides do not agree — see the ! on the {side}. Check the readings, or the corners.` | `MeasureText.sidesSay` -- the message line while a four-corner mark's three straight sides and its sloping side do not close; `{side}` is the SLOPING side's own words (a `measure.side_*` text), the side whose plate carries the `!` |
| `sp.shape.corner_stops` | `{code}: the corner stops here. No side goes under {mm} mm, and the shape cannot fold.` | `NudgePad.cornerStops` -- the message line when an arrow of Fine move's pad would break a four-corner mark's shape; `{mm}` is `SurveyPrep.MIN_SIZE`, whole mm |

**`sp.measure.sides_say_x` is a name that existed before.** Slice Q1 added it as `The other sides make the {side}
≈{est} mm. Check the readings, or the corners.`; slice I1b deleted it with its reader, because it quoted a figure nobody
measured (Amit, 16 Nov 2026: "No foto estimation at all. It confuses user"). The CHECK compares readings with readings
and stays, so its sentence is back RE-WORDED: it names the side and has no `{est}` (`MrPendingTest` holds that). No
Marathi value existed for it to carry over: the old one was its English too.

`sp.shape.drag_corners` (slice Q1's, "no reader yet") **has its reader**: `MarkSheet.shapeStep`, the panel's `Four
corners` act as one step. Its `where` says so; its English and its Marathi value are untouched.

Every placeholder is a description, so each is a `String` parameter. **No existing English or Marathi value is
changed**: the diff of `strings-mr.json` is two additions.

1,934 keys (1,932 + 2); Tx regenerated with `:pano:i18nGen` (1,863 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and no file is gone; `unkeyed.tsv` stays empty; the accessors nothing calls BY NAME go
657 -> 656 (`sp.shape.drag_corners` is read now; both new keys are born read).

## Port 63 slice Q2b (23 Nov 2026): the four-corner mark on screen -- no key added, changed or removed

Slice Q2b switches the screen over to the rules slice Q2a wrote (`android/docs/port63/DESIGN-quad.md` §12): the panel's
`Four corners` / `Rectangle`, four round corner handles, a corner dragged by itself, the outline, the dim hole and the
gold frame round the shape, the same on the 360. **No file is added and no text is added, re-worded or removed**: every
word the new screen says is a `tx.<key>` read made in `:pano` (`MarkSheet.shapeStep`, `NudgePad.cornerStops`,
`MeasureText.sidesSay`, `SurveyPrepFile`'s problem line), and `:app` composes no sentence of its own.

1,934 keys; `:pano:i18nGen` regenerated `Tx` with no difference (1,863 accessors, the same 14 refused, 20 master maps);
`:pano:i18nRatchet` lowered nothing; `unkeyed.tsv` stays empty; `mr-pending.tsv` stays at 31; no Marathi was composed
and no existing value changed. The fifteen four-corner texts are still English in both tables (decision 7 above:
English first), each listed in `mr-pending.tsv`.

## Port 63 slices F4a and F4b (23 Nov 2026): the client / site / project tree -- 6 keys added in F4b, English first

Amit, 23 Nov 2026, with build 0.3.350 on his phone: "get rid of any other clients. … verify if renaming a site, client
works actually correct." The design record is `android/docs/port63/DESIGN-tree.md`.

**F4a adds no key and changes no text.** One new `:pano` file, `pano/TreeKeep.kt` (what the tree keeps of an ERP
bootstrap once S5 is the list; no shown text), joined `ported.txt`, and `literal-counts.tsv` gained its row (0). The
search overlay's three hard-coded demo suggestions left `MainActivity.kt` (they were marked `// text:value`, so no count
moved), and its "Try" head (`app.try`, unchanged) is drawn only over a list that is not empty.

**F4b adds six keys**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above): the Marathi value of each
IS its English for now, with a note saying so, and all six are listed in `mr-pending.tsv` (31 -> 37). Each is a WHOLE
KEY PER KIND, as the card where-notes the delete dialog's refusals: a gendered Marathi word cannot share a template.

| Key | English | Read by |
|---|---|---|
| `app.client_office_record_renamed` | `This client is the office's record. It is renamed at the office, not from this phone.` | `Renames.officeRecord` -- the rename dialog, in the grey line's place with the name not editable: a client that carries a bench docname on a phone with no live ERP pair |
| `app.project_office_record_renamed` | `This project is the office's record. It is renamed at the office, not from this phone.` | `Renames.officeRecord` -- the same, for a project |
| `app.client_s5_not_renamed` | `This client cannot be renamed from this phone: a project of it is on S5, or on its way there, and the new name would not reach it.` | `Renames.heldByS5` -- the same place: a client S5 holds a project of, or a capture of which is keyed for S5 |
| `app.project_s5_not_renamed` | `This project cannot be renamed from this phone: it is on S5, or on its way there, and the new name would not reach it.` | `Renames.heldByS5` -- the same, for a project |
| `app.site_s5_not_removed` | `This site has a project on S5, or on its way there. This phone cannot delete it there, so nothing was removed.` | `Deletes.route` -- the dialog's delete half, the blocker in red with no button: a site S5 holds a project of |
| `app.project_s5_not_removed` | `This project is on S5, or on its way there. This phone cannot delete it there, so nothing was removed.` | `Deletes.route` -- the same, for a project S5 lists or one under a phone-minted `S5-…` key |

**What they replace on screen.** The first four stand where a phone with no ERP pair used to say `Could not rename: no
server configured` (`app.msg.could_not_rename_x` over `app.no_server_configured`) -- after Save, with the name editable,
and of a phone that was signed in to S5 -- or where a client made on the phone was renamed on the phone alone and
reported as renamed. The last two stand where a site S5 holds used to be dropped from the phone with `Removed from this
phone — {name} had never reached the office system.` (`app.msg.removed_phone_x_never`). **None of the three old keys
changes or loses its reader**: the bench rename and the bench delete still say "no server configured" when their call
cannot be made, and a row that is only this phone's own is still removed with its sentence.

"S5" is written as the site's rename dialog already writes it (`app.site_not_renamed_here`, `app.site_on_s5_so_new`).
None of the six has a placeholder. **No existing English or Marathi value is changed**: the diff of `strings-mr.json`
is six additions.

1,940 keys (1,934 + 6); Tx regenerated with `:pano:i18nGen` (1,869 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and no file is gone (F4a added `TreeKeep.kt 0`); `unkeyed.tsv` stays empty; the accessors
nothing calls BY NAME stay at 656 (all six new keys are born read). Two new literals are marked `// text:value`: the
phone-minted key's prefix `S5-` in `pano/RenameRoute.kt` and a line of SQL in `app/CaptureStore.kt`; the capture
store's state `SYNCED` is marked where `app/S5Session.kt` and `app/MainActivity.kt` newly compare it.

## Port 63 slice F4c (23 Nov 2026): one project, one site -- 4 keys added, English first

Amit, 23 Nov 2026, with build 0.3.350 on his phone: a project of his was listed outside its flat's site, and "site
switch is not happening correctly. fix it." Nothing on the phone gave ONE project a site. Since F4c a project's dialog
has a Site row (`android/docs/port63/DESIGN-tree.md` §7).

**Four keys**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above): the Marathi value of each IS its
English for now, with a note saying so, and all four are listed in `mr-pending.tsv` (37 -> 41).

| Key | English | Read by |
|---|---|---|
| `app.msg.moved_to_x` | `Moved to {site}` | `MainActivity.kt` `moved` -- the banner after ONE project was given another site; `{site}` is the site's name as S5 stored it or as typed, through `Masters.site_name` |
| `app.project_site_not_changed_here` | `This project's site cannot be changed from this phone: S5 does not hold the project and it was not made here.` | `Renames.moveShut` -- under the Site row, which then has no picker: the demo's project, and a project only an ERP bootstrap names on a phone with a live ERP pair. The project's twin of `app.site_not_renamed_here` |
| `app.project_capture_on_way_not_moved` | `A photo of this project has not reached S5 yet — move it once it has; not moved` | `Renames.moveRoute` -- under the Site row, in red: a capture of a project made on this phone is keyed for S5 and S5's list, read for this move, still does not name the project. The project's twin of `refuse.site.capture_on_way` |
| `app.not_moved_pick_another_site` | `Not moved: pick another site, or type a new site's name.` | `Renames.moveRoute` -- under the Site row, in red: the site typed is blank, is the `(no site)` bucket, or is the site the project is already at |

**Reused, with the Marathi they already have** -- the Site row itself adds no word: its label is `common.site`, the
picker's head `app.move_project` ("Move the project to": the prototype's key for the stage sheet v61c removed, which had
no reader on the phone until now), the field `common.new_site`, its button `app.use_site` (the New site dialog's own),
and `common.saving` while a move is out. Signed out, offline and S5's 409 are the site rename's own lines
(`refuse.site.signed_out`, `refuse.site.offline`, `Renames.text`): a move is that same write, made for one project.
They end "not saved", and the first says "Save again" where a move has no Save; they stand as approved until the phone
says they read wrongly.

**No existing English or Marathi value is changed**: the diff of `strings-mr.json` is four additions. Only
`app.msg.moved_to_x` has a placeholder.

1,944 keys (1,940 + 4); Tx regenerated with `:pano:i18nGen` (1,873 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and no file is gone; `unkeyed.tsv` stays empty; the accessors nothing calls BY NAME go
656 -> 655 (`app.move_project` is read now; all four new keys are born read). One new literal is marked
`// text:value`: the wire kind `project`, compared where `MainActivity.kt` opens a project's dialog.

## Port 63 slice F4d (23 Nov 2026): navigation in the tree -- 1 key added, English first

The plan's Slice 3 (`android/docs/port63/DESIGN-tree.md` §8): every move through client > site > project is a pure rule
(`pano/TreeNav.kt`, new, which shows no text and joined `ported.txt`; `literal-counts.tsv` gained its row, 0).

**One key**, a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above), listed in `mr-pending.tsv` (41 -> 42):

| Key | English | Read by |
|---|---|---|
| `app.project_exists_use_site` | `This client already has this project. To move it to the site you typed, tap Use this site.` | `TreeShell.kt` `RenameDialog` -- under a project's Site row, when the dialog was opened by New site / New project for a client and a title the tree already lists, with another site typed: the project is opened as itself and the move is offered, the site typed standing in the field |

**It quotes a button.** "Use this site" is `app.use_site`, the button under the field. Its Marathi, when written, must
quote that key's Marathi (`ही साइट वापरा`) exactly, or the sentence names a button that is not on screen. `TreeNavTest`
holds the English to it.

**No existing English or Marathi value is changed.** The breadcrumb's "Switch" (`type.s.short`) is unchanged; what
changed is where its chevron is drawn.

1,945 keys (1,944 + 1); Tx regenerated with `:pano:i18nGen` (1,874 accessors, the same 14 refused, 20 master maps);
`i18nRatchet` lowered nothing and added `TreeNav.kt 0`; `unkeyed.tsv` stays empty; the accessors nothing calls BY NAME
stay at 655 (the new key is born read). One new literal is marked `// text:value`: the client bucket's stored value
`(no client)` in `pano/TreeNav.kt`, pinned equal to `S5Masters.NO_CLIENT`.

## Port 63, the review of F4 (23 Nov 2026): the tree's dialogs -- 11 keys added, English first

The review of slices F4a to F4d (`android/docs/port63/DESIGN-tree.md` §10). Two new files, neither showing a text:
`pano/KeyBook.kt` (the rule by which an S5 project key is remembered instead of worked out again from names) and
`app/S5Keys.kt` (its store on the phone: two prefs files). Both joined `ported.txt`; `literal-counts.tsv` gained their rows, 0.

**Eleven keys**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above), listed in `mr-pending.tsv` (42 -> 53):

| Key | English | Read by |
|---|---|---|
| `app.site_x_open` | `Site · {site} ▾` | `BrowseScreens.kt` `RoomsScreen` -- the FIRST chip of a project's chip row: the site the project is listed under, and the visible way into the project's dialog from inside the project. `{site}` through `Masters.site_name` |
| `app.project_office_record_removed` | `This project is the office's record. It is removed at the office, not from this phone.` | `DeleteRoute.kt` `Deletes.officeRecord` -- a delete of a project that carries an office (ERP) id, on a phone with no working ERP key |
| `app.site_office_record_removed` | `This site is the office's record. It is removed at the office, not from this phone.` | the same, for a site |
| `app.project_s5_photos_first` | `Nothing was removed: this project has photos on this phone. Delete its photos first. It is then removed only if S5 does not hold it.` | `DeleteRoute.kt` `Deletes.photosFirst` -- a delete of a project S5 holds, held or is being sent, while a photo of it is on the phone |
| `app.site_s5_photos_first` | `Nothing was removed: this site has photos on this phone. Delete its photos first. It is then removed only if S5 holds no project of it.` | the same, for a site |
| `app.msg.removed_phone_x_s5_gone` | `Removed from this phone — S5 no longer lists {name}.` | `DeleteRoute.kt` `Deletes.goneMessage` -- the banner after a row S5's list, read for that delete, no longer names was removed. `{name}` through `Masters.site_name` |
| `app.not_moved_site_has_project` | `Not moved: that site already has a project with this name.` | `RenameRoute.kt` `Renames.moveRoute` -- under a project's Site row |
| `app.project_not_listed_nothing_moved` | `This project is no longer listed; nothing moved.` | `MainActivity.kt` `moveProject` -- the project went from the tree while its dialog was open |
| `app.nothing_moved_try_again` | `Nothing moved: this phone could not change the project's row. Close this and try again.` | `MainActivity.kt` `moveOnPhone` -- a move on the phone that changed no row |
| `app.project_exists_opened` | `This client already has this project, so it was opened. No new one was made.` | `TreeShell.kt` `RenameDialog` -- under the Site row, when New site opened the dialog and the project's site cannot be changed from this phone |
| `app.project_s5_gone_site_shut` | `S5 no longer holds this project, so its site cannot be changed from this phone. Nothing moved.` | `MainActivity.kt` `moveProject` -- under the Site row, which then has no picker: S5 answered the move with its 404 |

**`app.project_site_not_changed_here` lost three readers in `MainActivity.kt`** and keeps its one true one, `Renames.moveShut`:
the three states it was said in without being true of them have their own sentences above. No existing text changed, and
no Marathi was composed. `i18nRatchet` lowered nothing and no file is gone; `unkeyed.tsv` stays empty. New literals are
marked `// text:value`: two prefs file names and two stored field names in `S5Keys.kt`, the store's state `SYNCED` there,
and S5's own word for a login's kind (`staff`) and a log line in `S5Session.kt`.

## Port 63 slice 5 (24 Nov 2026): the client's name is S5's, and a client rename works -- 8 keys added, English first

The phone half of slice 5 (`android/docs/port63/DESIGN-tree.md` §11). Three new files: `pano/ClientNames.kt` (the rules),
`app/S5Clients.kt` (S5's client names as the phone keeps them: a prefs file) and `app/ClientRename.kt` (the sends). All
three joined `ported.txt`; `literal-counts.tsv` gained their rows, 0.

**Eight keys**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above), listed in `mr-pending.tsv` (53 -> 61):

| Key | English | Read by |
|---|---|---|
| `app.client_on_s5_so_new` | `This client's projects are on S5, so the new name is saved there for each of them and reaches every other phone. Photos already filed keep their place — only the label changes.` | `ClientNames.s5Line`, drawn by `TreeShell.kt` `RenameDialog` -- the grey line under a client's name field when its rename goes through S5 |
| `app.client_bucket_not_named` | `This is not a client: it holds the projects S5 has no client name for, so there is no name here to change.` | `ClientNames.route` -- the "(no client)" row that holds projects S5 lists: the dialog is shut with this sentence |
| `refuse.client.name_bad` | `A client's name is 1 to 140 characters, on one line; not saved` | `MainActivity.kt` `renameClient` -- a name S5 would refuse (`ClientNames.typed`), said before anything is sent |
| `refuse.client.part_x` | `Renamed on {done} of {of} projects` | `ClientNames.text` -- the first line when not every project of the client took the name |
| `refuse.client.left_renamed_x` | `{project}: renamed by {by} meanwhile — now {client}; not saved` | the same -- one line for a project left: S5 answered 409 with another name stored |
| `refuse.client.left_said_x` | `{project}: {why}` | the same -- a project left for a reason said in S5's own words, or in `refuse.site.offline` / `refuse.site.signed_out` |
| `refuse.client.left_gone_x` | `{project}: S5 does not list this project; not saved` | the same -- S5 answered its 404 |
| `refuse.client.left_not_sent_x` | `{project}: not sent` | the same -- the Save stopped before this project |

`{project}` is the project's title as the tree lists it (its S5 id where the tree has none); `{by}` and `{client}` are S5's
own values. Three existing keys gain a reader and keep their words: `refuse.site.offline`, `refuse.site.signed_out` and
`refuse.site.renamed_x` say the one-sentence case of a client's rename as they say a site's. No existing text changed, and
no Marathi was composed. `i18nRatchet` lowered nothing and no file is gone; `unkeyed.tsv` stays empty. New literals are
marked `// text:value`: the prefs file name and two stored field names in `S5Clients.kt`, the store's state `SYNCED` there
and in `ClientRename.kt`, a content type and log lines in `ClientRename.kt`, and the wire kind `client` where it is compared.

## Port 63 slice 5, its review (24 Nov 2026): the two stores are written together, and a rename never lands on another client's project -- 3 keys added, English first

The review of slice 5 and its fixes (`android/docs/port63/DESIGN-tree.md` §11.6). No file is new: the rules are in
`pano/ClientNames.kt` (`writes`, `bench`, `next`, `notRead`, `refusal`, `owner`, `kept`, `forgets`, `shown`, and `text`
with the office's state), and `app/MainActivity.kt`, `app/ClientRename.kt`, `app/S5Clients.kt`, `app/AsIsUpload.kt`,
`app/S5Session.kt` and `app/FrappeClient.kt` call them.

**Three keys**, each a phone text (flag `phone-text`), ENGLISH FIRST (decision 7 above), listed in `mr-pending.tsv` (61 -> 64):

| Key | English | Read by |
|---|---|---|
| `refuse.client.has_project_x` | `Not renamed: {client} already has a project called {project}.` | `ClientNames.refusal`, asked by `MainActivity.kt` `clientClash` -- at Save before any route, and again on the list a client's Save reads |
| `refuse.client.name_reserved` | `Not renamed: that name cannot be a client's — type another.` | the same -- the "(no client)" bucket's name or the demo client's |
| `refuse.client.office_only_x` | `The office's record is now {client}, but S5 has not taken the name for every project — Save again. S5's answer:` | `ClientNames.text` -- the first line when the bench took the name and S5 then left a project behind; S5's own lines follow it |

`{client}` in the first is the existing client as the tree lists it and `{project}` that client's project; in the third it
is the name just given. One existing key gains a reader and keeps its words: `app.msg.could_not_rename_x` says a bench
refusal on a client's S5 Save (`Renames.benchRefused`), as it says one on the bench's own route. A list read that failed
is said through `ClientNames.notRead` (`refuse.site.offline`, or `refuse.site.signed_out` where the phone holds nothing
to call S5 with). No existing text changed and no Marathi was composed. `i18nRatchet` lowered nothing and no file is
gone; `unkeyed.tsv` stays empty. New literals are marked `// text:value`: the owner mark's prefs file and field in
`S5Clients.kt`, the two login kinds and the digest's name in `ClientNames.owner`, and the wire kind `client`.

## What is here

| File | What it is | Who writes it |
|---|---|---|
| `strings-en.json`, `strings-mr.json` | The two tables, 1,968 keys each (counted 30 Nov 2026: the 1,967 of the review of port 63 slice 5 and the 1 of port 63 slice M3, `sp.x_of_6_bounded_save_one`; that 1,967 counted 24 Nov 2026: the 1,964 of port 63 slice 5 and the 3 of its review; that 1,964 is the 1,956 of the review of F4 and the 8 of port 63 slice 5; that 1,956 is the 1,945 of port 63 slice F4d and the 11 of the review of F4; that 1,945 is the 1,944 of port 63 slice F4c and the 1 of its slice F4d; that 1,944 is the 1,940 of port 63 slice F4b and the 4 of slice F4c; that 1,940 is the 1,934 of port 63 slice Q2b and the 6 of slice F4b; that 1,934 is the 1,931 of port 63 slice I1b and 5 in its slice I2a, less the 4 its slice I2b deleted with their last reader, plus the 2 of its slice Q2a; that 1,931 is the 1,945 below less the 14 slice I1b deleted with their last readers -- the one key the review of I1 added, port 63 P2N deleted again; each step from that commit's own table; 1,907 at the build 2 merge, above, 3 in slice L5, 1 in slice L6, 13 in port 63 slice M1, 14 in its slice Q1 and 7 in its slice I1a): the prototype's 1,607 (v61c.1) and the v61c card's 194 (L2), less the 14 ORPHAN v59 album keys (K1b) and the 2 ORPHAN phase.aria keys (PL), plus the 7 prototype keys of port 62 slice A2 (item P0, above), plus 153 phone texts added since the card: 9 through K3 (4 in K1b, 2 in M4 and its review, 1 in QM0, 1 in the FW2 review, 1 in K3 after its review, above), 3 in M3b, 1 in M2, 16 in M6, 81 in M8, 1 in the L1 review of port 62 (`trade.hvac.short`), 2 in its L2 review (`life.vadd.badge`, `life.drop.verb`), 2 in its slice L3 (`life.note_length_optional`, `life.note_area_optional`) 3 in its slice L5 (`t53.a`, `t53.an`, `type.sub.wc`), 1 in its slice L6 (`life.kind`), 13 in port 63 slice M1 (the twelve `sp.measure.*` keys and `sp.reference_shown_measure`, whose Marathi is pending: `mr-pending.tsv`) 14 in its slice Q1 (a four-corner mark's nine `measure.*` words, the three `sp.shape.*`, `sp.measure.sides_say_x` and `sp.file.x_mark_x_shape_unreadable`, pending likewise) and 7 in its slice I1a (`sp.laser.off` / `ready` / `on_360_x`, `sp.measure.aria.next_x` / `keep`, `sp.measure.check_reading` and `sp.reference_shown_mark`, pending likewise). 355 of the 1,968 carry the flag `phone-text` (counted 30 Nov 2026 from the table itself; the breakdown before this sentence stops at port 63 slice I1a and was not carried through the slices since). In the prototype's byte format (one-space JSON, no trailing newline) and key order (family, then key); never reformatted. | a reviewed commit here |
| `masters.tsv` | Which keys show an identity value (a room, a stage, a mark type) whose key is not in its own family. Read into `Masters.kt`. | by hand |
| `index.tsv` | One row per key: key, accessor on `Tx`, kind, parameters (or why it has none). Grep it in either direction. | GENERATED |
| `unkeyed.tsv` | The worklist: each shown text that is not keyed yet (file, text exactly as in the source). It only shrinks. | each slice removes its rows |
| `ported.txt` | Files whose every shown text is keyed. | each slice adds its files |
| `literal-counts.tsv` | Per-file count of prose literals outside UI positions, minus those listed in `unkeyed.tsv` or marked `// text:value`: the ratchet. | `i18nRatchet` (only lowers counts) |
| `latin-ok.txt` | The Latin words a Marathi text may contain: units, product names, codes, demo names, months. | by hand, with a reason |
| `mr-pending.tsv` | The keys whose Marathi is still their English (decision 7, 16 Nov 2026: English first): `key<TAB>English`. They wait for Amit's end-to-end verification of the survey → quote journey in English. It only shrinks once that Marathi is written. | the slice that adds a key in English adds its row; the commit that translates it removes it |
| `deny-patterns.txt` | The shapes that must never be in the tables, keys included: email, mobile and landline numbers, 10-digit number, currency figure, lakh/crore, PIN code. | by hand |

GenTx also writes `Tx.kt`, `TxEn.kt`, `TxMr.kt` and `Masters.kt` into
`android/pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/i18n/`. Each starts
`// GENERATED by GenTx`. Never edit them by hand. `Msg.kt` in the same folder is written by hand.

## How to

```sh
# Regenerate after editing a table or masters.tsv (both tables, same keys in the same place):
gradle -p /home/user/mallet_estimator/android :pano:i18nGen --offline

# After keying literals, lower the ratchet (it never raises a count):
gradle -p /home/user/mallet_estimator/android :pano:i18nRatchet --offline

# Everything below runs inside the projection tests, the first step of android-app.yml:
gradle -p /home/user/mallet_estimator/android :pano:test --offline
```

Accessor names follow the key: every `.` and `-` becomes `_`, so `app.display` is `tx.app_display` and
`noun.room` is `tx.noun_room(n)` with `tx.pl_room(n)` giving "3 rooms". A `{name}` placeholder becomes a named
parameter. A plural suffix (`n===1?'':'s'`) folds into the count it agrees with. Each `{name}` is filled
in one pass, so a typed note that contains `{x}` is shown as typed.

Parameters follow the ENGLISH placeholder order, so a prototype that rewords its English can reorder
them. A call to an accessor with two or more parameters therefore NAMES every argument
(`tx.app_x_x_rooms(size = done, length = total)`); check (f) refuses a positional one, which would still
compile with the two values swapped.

An optional tail (`{v}`, `String?`) is one of two kinds, and the KDoc says which. "the tail; ' · ' is
put before it": pass the bare value. "the WHOLE tail from its own key": the tail holds more than a
separator and a value (`· 2 skipped`), so pass the rendering of its fragment key, separator included
(`tx.export_x_x_client_approved(moved = 3, v = tx.export_x_skipped_2(v = "2"), r = …)`).

On the phone (slice 1b): `AppScreen` in MainActivity.kt provides the table ONCE, above every screen, as
`LocalTx` (`app/.../Lang.kt`, a static local with no default). A composable reads
`val tx = LocalTx.current`; a plain function takes a parameter that is always named `tx: Tx`. The choice
is the `lang` string in the `capture` prefs file (`AppPrefs.lang`, flipped by `AppPrefs.flip(p, "lang")`),
read only under `LangRow.VISIBLE` (on since 28 Oct 2026), so it is English on first run whatever the
phone's system language, and मराठी once picked in the drawer.
`app/build.gradle.kts` keeps only `en` library resources (`resourceConfigurations`), so Compose's and
material3's own strings are English by decision rather than the system language's.

The transient messages (slice 1c) hold a `Msg` (`pano/.../i18n/Msg.kt`, `(Tx) -> String`), not a String,
so a message raised before the language changes is drawn in the new one: `lastResult = { tx ->
tx.app_msg_renamed_x(newName) }`, or `lastResult = { _ -> "Could not rename: ${it.message}" }` for one
still English, drawn with `Text(it(tx))`. Name the lambda's parameter, always (a check below refuses an
implicit one): with an implicit `it`, an `it.message` inside would mean the Tx. A literal in such a lambda keeps the assignment's UI position, so
(a) judges it. Any value computed from state that may change (a text field's `typed`) is read into a `val`
BEFORE the lambda, or the banner shows what the field says when it is drawn. Counts use the generated
`tx.pl_<noun>(n)` ("3 rooms"); the old `plural()` helper is gone. Where the table has a WHOLE template for a
site, call it rather than a count glued to a fragment: `tx.app_x_shot(n)`, never `tx.pl_room(n) + tx.app_shot`,
which the English cannot tell apart but which keeps the English word order in Marathi ("3 खोल्या फोटो" where
the prototype draws "फोटो झाले: 3 खोल्या"). A fragment may stand alone as a label (design §9).

## What the checks refuse (`gradle :pano:test` fails)

Each check puts all of its offenders in one assertion message. On CI each check also writes one
`::error` annotation that names up to 25 of them.

- **The table** (`I18nTableTest`):
  - the two files differ in their keys or in key order;
  - a key the phone can call has no Marathi (`sp.the` is the one key allowed to be empty), contains `⟦`,
    uses a Devanagari digit, or contains markup;
  - a Marathi value has a placeholder the English lacks, or drops one that is not a plural suffix;
  - the refused templates differ from the pinned 14 (that list may only shrink);
  - two keys give the same accessor;
  - the committed generated files differ from what GenTx writes. The fix is `gradle :pano:i18nGen`;
  - (9) a fragment key that a whole template at the same prototype site contains (`app.shot` inside
    `app.x_shot`, both v53 app.js:460) glued into a sentence in any scanned module -- `+` or `+=` on
    either side, or inside a string. Call the whole template; the fragment may still stand alone;
  - (10) a `phone-text` key whose `where` is not a list naming the phone source in every entry, or a
    `where` naming the phone on a key without the flag (the v61c card, L2).
- **The public repository**:
  - a currency figure (`₹`, `Rs`, `INR` before a digit) anywhere in either file, notes included;
  - anything matching `deny-patterns.txt`;
  - when one is present, a name from the client-name list. On CI that list is the `I18N_DENY_NAMES`
    secret; locally it is `-Pi18n.deny=<file>` (a relative path is resolved against `android/pano`). It
    is never committed. Without it the step stays green on the structural patterns and prints a
    `::warning` that names were NOT checked: a fork or a run without secrets is protected against
    figures, emails and phone numbers, NOT against names. **The secret is not set yet (27 Oct 2026), so
    CI checks no client names today.** A list that was asked for and cannot be used -- a
    `-Pi18n.deny` path that is not a readable file, or a list with no usable name -- fails the check;
    a usable one prints a `::notice` with its count.

  Keys are checked as well as values: a key is built from the English and never renamed. These failures
  name the key and the pattern, never the matched text, because CI logs are public; when a KEY matched,
  only the entry's position is named.
- **Rendering** (`TxRenderTest`):
  - a Latin word in a Marathi rendering that is not in `latin-ok.txt`, or an entry in that list that
    nothing uses any more. Both scans SKIP the keys listed in `mr-pending.tsv`, and only those (decision 7): a
    pending key's "Marathi" is its English, so it neither fails the leak scan nor keeps a `latin-ok.txt` entry alive;
  - a `{placeholder}` left in any rendering;
  - a separator printed twice, with each optional tail filled from the fragment key at its prototype
    location;
  - the plural and placeholder-fill rules break, or `Tx.of()` stops treating everything except exactly
    `"mr"` as English;
  - a split template's case (the v61c card's group 2) stops rendering as its whole sentence, in English
    or in Marathi: each one is pinned with a literal.
- **The Marathi-pending list** (`MrPendingTest`), which is what keeps that skip the size of the list:
  - a key listed twice; a listed key that is not in both tables;
  - a listed key whose Marathi is not BYTE FOR BYTE its English, or whose English is not the list's own second
    column -- so a key that has been translated cannot stay listed, and no existing key with real Marathi can be put
    behind the skip;
  - a listed key that is not a phone text (flag `phone-text`);
  - `TxRenderTest`'s leak scan skipping anything but the laser test's log lines and this list, or either scan no
    longer reading the list (read from the test's own source);
  - the list's `#` header no longer saying what the keys wait for.
- **Identity values** (`MastersTest`):
  - a stored identity value (a stage, work, state, room, site type, mark type, surface, service) that
    does not show its own English bytes under English, or has no Marathi name. The pass-through list
    (CCTV, Nos, Top/Bottom, the plumbing description) is the exception;
  - a wire, storage or export builder that takes a `Tx`, a `Msg` or any i18n type, or (for the whole
    export objects) whose compiled code names the i18n package at all.
- **The sources** (`I18nLiteralTest`, over `app/`, `camera/` and `pano/` main):
  - (a) a shown Latin literal that is not keyed, not listed in `unkeyed.tsv`, and not marked
    `// text:value <why>`;
  - (b) a per-file count of prose literals that differs from `literal-counts.tsv`. A literal listed in
    `unkeyed.tsv` or marked `// text:value <why>` is not counted, so either remedy lowers the count;
  - (c) an `unkeyed.tsv` row whose text is gone from its file;
  - (d) an `unkeyed.tsv` row for a file listed in `ported.txt`;
  - (e) a `.format(`, `String.format(`, `ofPattern(` or `SimpleDateFormat(` that names no FIXED Locale
    (`Locale.ROOT`, `US` or `ENGLISH`; `Locale.getDefault()` is the system language again). There are
    no exceptions: the 7 `:pano` sites took `Locale.ROOT` in slice 1a, the 8 `:app` ones in 1c;
  - (f) a `tx.<name>` or `Masters.<name>` in `:app` or `:camera` that does not exist, has the wrong
    number of arguments, or passes two or more arguments without naming each. This stands in for the
    compiler of those two modules, which this container lacks;
  - (g) any read of the system language, in any module;
  - (h) `Tx` in `PlanExport.kt`, `FaceWriter.kt` or the upload worker;
  - (i) a `Name.member` of a `:pano` object (`SurveyPrepEdit.linesRefusal`, `StepRoute.TAB_ROWS`, `SurveyPrep.Measure`)
    read from `:app` or `:camera` that the object does not have -- a function, a property's getter, a constant or a nested
    class, by reflection: the other half of the compiler stand-in, added by the M3a review after a reader of a deleted
    constant passed (f);
  - a lambda whose parameter is typed `Tx` and named other than `tx` or `_` (`{ t: Tx -> … }`): (f) scans `tx.<name>`
    alone, so its reads would go unresolved (M3a review);
  - a lambda assigned to `lastResult`, `busy` or `note` that does not name its parameter (`{ tx -> … }`,
    `{ _ -> … }`): its `it` would be the Tx, a break only `:app`'s compiler would find;
  - the language row turned on early;
  - the भाषा · Language row drawn other than as exactly
    `if (LangRow.VISIBLE) DrawerLine("भाषा · Language", …) else null`, a `Tx.of(` in `:app` or `:camera`
    other than exactly `Tx.of(if (LangRow.VISIBLE) <the stored choice> else null)`, or a `Tx.MR` named
    there: the row and the ability to pick मराठी switch on together, by that one constant. A mention of
    the constant is not a gate, so an inverted (`if (LangRow.VISIBLE) null else …`), negated or
    commented-out gate is refused too.
- **The tests themselves** (`I18nTestHygieneTest`): an `assertEquals(Tx.…)`; a test that reads the
  tables or the model built from them (`I18n.model`, `byKey`) other than `I18nTableTest` (properties
  only), `TxRenderTest` (accessor names and types only) and `MrPendingTest` (one property: a pending key's Marathi
  is its English and the list's own column); or `TxRenderTest` reading an entry's text.
  Comparing the table with itself proves nothing.

## Rules that do not change

- **Storage never sees Marathi.** Identity values (rooms, stages, services, works, mark types, surfaces)
  stay English constants on the wire, in the preps and in stored notes. They are shown through
  `Masters`, and a typed name is shown as typed. PDFs and exported images stay English (decision 4 of
  21 Oct). Digits stay Latin, and months stay Jan–Dec (decision 3 of 21 Oct).
- **No text is invented on the phone.** A text with no key stays English and listed in `unkeyed.tsv`
  until a reviewed commit here keys it: the v61c card's 194 (L2), or, for a screen the prototype never
  had, the Marathi Claude writes in the slice that keys it (decision 6) -- and, for the survey → quote journey
  (decision 7, 16 Nov 2026), a key born in English whose Marathi waits in `mr-pending.tsv` until Amit has verified
  the journey.
- **This repository is public.** The tables hold no client names, phone numbers, emails, rates or vendor
  names, and the checks above refuse any.
