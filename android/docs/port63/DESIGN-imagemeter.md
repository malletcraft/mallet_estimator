# DESIGN-imagemeter — one screen to mark and measure, worked the way ImageMeter is

S2 APK, port 63. Written 16 Nov 2026 (IST), after Amit's three messages on build 0.3.337 / 0.3.339, and revised the
same day by the plan critic's nineteen findings (§17). **Design only: nothing here is built.** It replaces the
planned slice "F2 · one step for marking and measuring" of `DESIGN-port63.md` §11 and changes where the four-corner
screen (`DESIGN-quad.md` §3, slice Q2) hangs its controls.

- **Read against** `batch-next` `380c72d` (H1 `8455c77`, the phone's 0.3.339, plus slice F1 and its review). Line
  numbers are that commit's. `SPS` = `android/app/src/main/kotlin/com/malletcrafts/interiorestimate/SurveyPrepScreen.kt`,
  `APP/` = that folder, `PANO/` = `android/pano/src/main/kotlin/com/malletcrafts/interiorestimate/pano/`, `TEST/` =
  the same under `src/test`.
- **This file is committed on `port63-im`, whose parent is `8455c77`.** The build starts from `batch-next` once F1 is
  on it (`380c72d` or what follows it), not from this branch's parent.
- **ImageMeter** was read from the vendor's own manual, FAQ, download page and the pictures they embed, and from the
  text and layout files of the vendor's Android package v26.6.0. YouTube, Google Play and the App Store could not be
  opened. A second pass checked every claim; §1 carries its verdicts. We copy PATTERNS only: never ImageMeter's
  artwork, icons, name or branding.
- **No record changes.** Nothing in this design writes a new key into the room record, changes a reading key or
  touches S5. A room saved by 0.3.339 opens unchanged.

Marks used below: **IM** = ImageMeter does this and a vendor source confirms it. **Ours** = our own choice, said as
such. **NC** = not confirmed for ImageMeter; never copied as its way.

---

## 0. Amit's words, and what they mean

All verbatim.

**15 Nov 2026, after the first use on a client site:** "Having both measurements foto and measured and both is very
confusing while using app. The laundry list of measurements shown below screen is also frustrating. Image meter app
which is reference have very elegant annotation ui and end user experience. But do not drop our industry standard
mark items like door window electrical plate etc. imagemeter shows all dimensions on the annotation there itself
which is easy to use."

**16 Nov 2026, evening, on build 0.3.337** (a step "3 · Measure" beside "2 · Mark", one figure per dimension on the
photo, and under the photo a measure bar and a keypad):

- (a) "do we really need two screen now? which is mark and measure? as we should be measure where marking is done.
  also highlight of mark which we aer measuring is not correct . i cant see which mark is being measured as its no
  highlighted on foto"
- (b) "chain mark is rarely used. get rid of it. also navigation button and D2 aer very close where d2 get
  accidentally fired. same for delete button for any item. tape mark does not move unless its end points are moved.
  difficult for moving it from one point to other."
- (c) asked whether the new gold highlight could be seen: "i do not  want explicit box below foto which show the
  measurements. it should follow imagemeter like operation . very less clutter when it comes to measurements. a slide
  up screen in imagemeter  give more options. imagemeter is gold standard when it comes to image annotation. only
  thing it lacks is the business like client / site room etc. it has got lot of good features of annotations. study
  it and use it."

**His two answers on a selector between (b) and (c):** while marking, the photo shows "Every mark's size, always";
and after the laser fills a mark's last figure the screen "Move[s] to the next unmeasured" figure on that wall by
itself.

**Earlier the same day:** a window that is not a rectangle becomes a four-corner mark (`DESIGN-quad.md`; its pure
model is built on `port63-quad`, its screen is not); the saved gallery pictures show "Measured figures only"; a room
is saved "from one surface".

**What they mean.**

1. ONE step where a mark is placed and measured. The steps become **1 · Lines, 2 · Mark, 3 · 360**; the Plan stays a
   tab.
2. NOTHING under the photo shows a measurement: no measure bar, no figure box, no list, no number and no words about
   a dimension — in every slice, the first included. A figure lives on its annotation and only there.
3. The way of working is ImageMeter's: pick an element, its value is on it, the laser's reading goes to the picked
   one, a keypad only when he wants to type, a panel that slides up for the rest.
4. Everything that is ours stays: every mark type and kind, the trades, Notes, wishes and their states, client /
   site / project / room.
5. Far less on screen at once.

**Where the sources do not carry the reading above, said plainly:**

- "a slide up screen in imagemeter" could be any of three things (§1.3). Vendor pictures show two sheets that rise
  from the bottom: the "+" tools sheet and "Tags and properties". This design builds the second for a picked item and
  the first for adding, and asks him which he meant (§15, A1).
- "Move to the next unmeasured figure on that wall by itself" is NOT what ImageMeter does. It steps through the
  labels of ONE element after a reading and never to another element. Crossing to the next mark is ours, by his
  answer.
- ImageMeter shows `?` on an empty value. We show the photo's estimate, marked `≈` (decided in `DESIGN-port63.md`
  §1.1). ImageMeter's nearest thing is a value computed from a reference, which it shows as one plain figure.
- **His (b) asks that the D2 not be fired BY ACCIDENT** ("very close"), said once; it does not ask for the button to
  go, and F1 has already moved it apart. Taking the fire control off the Mark step altogether is OURS (§4.1), and
  whether the phone should ever fire the meter is asked (§15, A5).
- **His message (c) did not answer whether the gold highlight (H1) can be seen**, and his (a) says he could not see
  which mark was being measured. The whole walk without handles (state D) rests on the gold being unmissable —
  ImageMeter's own answer is handles on exactly one element (row 6). So it is asked, on the phone he holds, before
  I1 is built on it (§15, A6).
- **1 · Lines keeps its panel, the reference's W and H boxes included.** They are typed sizes of the reference, not
  a mark's measurements. Said here so that it is a decision and not an oversight: read literally, two figure boxes
  under the photo are "explicit box below foto". If he wants them on the photo too, it is a slice after I4.

---

## 1. What ImageMeter does

### 1.1 Patterns we copy

Each is confirmed by a vendor source, but for row 16, which is kept so that its number stands: there only a
setting's NAME is known.

| # | ImageMeter | Source | What we do with it |
|---|---|---|---|
| 1 | At rest the editor is the photo and ONE toolbar row. No box, bar or list of values under or beside the photo | manual `/manual/editor/editor-screen-overview/`; 12 editor pictures opened | One tool row under the photo and nothing else there; the band, top bar, tabs and strip stay above it (§2) |
| 2 | Every value is written on its annotation and nowhere else | pictures `bluetooth/connect/img/im-use-1.jpg`, `im-use-2.jpg` | The same. Ours: an unread figure is the photo's `≈` estimate, `?` only where the photo cannot show it |
| 3 | A laser reading goes to the ACTIVE measure; no dialog opens; the value entry must stay shut to receive it | `/manual/bluetooth/connect/`, `/manual/faq/` | A reading lands on the gold figure (§4) |
| 4 | After a reading the selection steps to the element's NEXT LABEL by itself | `/manual/bluetooth/connect/` | The same inside a mark; then on to the wall's next unmeasured figure (ours, Amit's answer) |
| 5 | A reading with nothing active is refused with a reason ("no active element") | app text, v26.6.0; how it is shown is NC | Refused and said, as today, with its own buzz (§4.4) |
| 6 | A selected element is shown by its HANDLES, with no colour change: discs on a line's ends; corner circles, a centre move glyph and a rotate glyph on a rectangle | pictures `im-use-1.jpg`, `templates/tutorial-partslist/img/260501-edit.element.properties.png` | Handles mean "this can be moved". The gold of H1 is ours, on top, for "this takes the next shot" |
| 7 | Toolbar buttons that need a selection are greyed while nothing is selected | pictures `tutorial-areasum/…-113241` against `…-113032` | `⋯` in the tool row is grey with nothing picked |
| 8 | "+" opens a sheet over about three-quarters of the screen: headed groups, each tool an icon with its name | picture `editor-screen-overview/img/add-tools-menu.png` | The Add sheet (§7) |
| 9 | The last-used tool has its own place beside "+", to add several of a kind without the sheet | manual text | The fourth slot of the tool row |
| 10 | "Tags and properties" is a sheet over the lower 31-43 % of the screen; the photo above is dimmed and the element stays in view; one OK | pictures `…-113250`, `260501-edit.element.properties.png`; `/manual/templates/properties/` | The FORM of the panel (§6): our Mark sheet, opened half way in portrait, the mark kept in view. What it holds is ours |
| 11 | Lock: a locked element cannot be moved, its other attributes still can | manual text | Our padlock already means this. A locked mark still takes readings (ours) |
| 12 | Delete acts on the selection only; no confirm is evidenced; Undo is one button. Delete, Lock and Duplicate are in its ONE toolbar row | manual text; app strings searched | Ours: Delete is inside the panel, its LAST act, with UNDO for 5 s and ↶ (§6) — never under the thumb |
| 13 | A rectangle can become a free four-sided shape, each corner moved by itself | release note v3.9.13-2 (in an HTML comment of `/download/`); app strings | The four-corner mark (§8.3) |
| 14 | A rectangle's width sits ON its top edge and its height ON a side edge, turned along it, with no separate dimension line | pictures `…-113241`, `East_building_side.jpg` | The size plates of a mark that shows no handles (§2.2). Ours: height on the right edge |
| 15 | The meter's own button is the default. ImageMeter ALSO offers an on-screen "Trigger laser remotely" (with a delay) where the meter supports it; its device table gives the Leica D2 as "?", not established | `/manual/faq/`, `/manual/bluetooth/devices/`, app text | Ours: no fire control in 2 · Mark (§4.1); asked (A5) |
| 16 | A setting NAMED "Auto-connect in editor" exists; what it does is NC. The manual shows connecting on the main screen only | app setting text | Nothing copied. Starting the link by itself is OURS (§4.2) |
| 17 | Snapping to corners, ends, outlines; a guide line shows it; no per-drag override, the escape is to lower it | `/manual/editor/snapping/` | Our snap, guide rays and zoom-to-escape stay as built |

### 1.2 ImageMeter patterns we know and do NOT copy

- **Its value entry** (app layout only, no picture): four tabs (Value, Extra, Unit, Style), unit keys, a text mode.
  Ours is millimetres only: one small keypad (§5).
- **Drawing a new element by one gesture** (app text): a rectangle by its diagonal. Ours: a tap places the type's
  own default box (a door is a door's size), and a drag places and carries it, as today. Tape and Line are already
  point-and-drag.
- **Per-element label switches and styles** (Show length, colour, line width). Ours: what a mark shows is fixed by
  its checklist; a type's colour and a state's outline mean something.
- **Labels drawn in the image's own scale**, growing with zoom. Ours: plates stay 10 / 12 sp at every zoom.
- **A second figure per label** (an alternative unit, opt-in). Ours: one figure, always.
- **Its floating +/− zoom control** at the photo's right edge (seen in a vendor picture). Not copied: a double tap
  costs no space, and `fit` returns (§3, slice I4).
- **Delete, Lock and Duplicate in the toolbar row.** Ours are in the panel (row 12).
- **Its on-screen remote trigger** (row 15). Not on our Mark step; A5 asks whether it comes back, out of reach.

### 1.3 What could not be confirmed, and is not built on

| Claim | Standing |
|---|---|
| Which ImageMeter panel Amit means by "a slide up screen" | NC. Two sheets are seen in vendor pictures ("+" tools; Tags and properties); three more are known from layouts only (colour, value entry, a three-row toolbar) |
| A top bar appears for every selected element | NC. Seen once, for a perspective reference; not with a selected rectangle or circle |
| Pulling the toolbar's handle up reveals more rows | NC. The three-row structure is real; the gesture is an inference |
| What opens ImageMeter's value entry (one tap on a label, a second tap, a double tap) and where it sits | NC. Ours is decided in §5 |
| What "Auto-connect in editor" does | NC. Only the setting's name is known (row 16) |
| Where a dimension line is grabbed to move it whole | NC (likely its body). Our Tape / Line / area body-move is F1's, from Amit's own request |
| Whether the bin asks before deleting; whether a sheet closes by swipe or a tap outside | NC |
| Where the magnifier appears | NC. Ours stays 120 dp, 3× |
| Multi-select, auto-scroll at the edge, the in-editor snapping dialog, value-source icons on the phone | Desktop notes or newer than the Android package read; NC on his phone |

Five of these take two minutes with ImageMeter on Amit's phone. None blocks slice I1.

---

## 2. The screen, state by state

Sizes are for the Mi A3: 360 × 780 dp, a 756 dp window under the status bar. "Today" is `380c72d`.

### 2.1 The frame (portrait)

| Row | dp | Change |
|---|---|---|
| Column padding | 6 + 6 | none |
| Phase band | 20 | none |
| Top bar: ← · title over saved state · **laser chip** · ↶ · ⋮ · ✓ Save | 40 | the chip is new, 44 dp wide, at Survey only (§4.2) |
| Face tabs, two rows; amber count = figures left | 64 | the count shows in the Mark step (today in 3 · Measure only). It is the ONE visible count |
| Step strip: **1 · Lines  2 · Mark  3 · 360** | 28 | three steps. Its lead text becomes the face's W × H (slice I4) |
| Caption (face · W × H) | ≈22 | goes in slice I4 (folded into the strip) |
| PHOTO | the rest | |
| Tool row | 6 + 50 | the ONE row under the photo. No figure, no number and no words about a dimension, ever |

Fixed chrome above the photo: 186 dp today and through I3, 164 dp after I4.

**The tool row** (348 dp wide), left to right, final form (slice I3):

`＋` 48 · three pinned types 44 each · last-used type 44 · free space · `⋯` 48 · `▸` 48  (= 320 of 348 dp)

**From I1 until I3** today's palette stands there without its Select slot: `Tape · Line · three types · More ▸ · ▸`,
seven equal slots of 49.7 dp (with Select kept and `▸` added it would be eight of 43.5). `▸` is the row's last
slot, where I3 keeps it; `⋯` arrives with I3.

- `＋` opens the Add sheet. The four slots arm a type in one tap (§7).
- `⋯` opens the panel for the picked item; grey with nothing picked (IM).
- `▸` moves the gold to the open face's next unread figure. It carries NO number: the open face's tab already shows
  the count, in amber, and the same number in the row would be a figure about measurements under the photo. The
  count is in its content description only (`sp.measure.aria.next_x`). Drawn at Survey while the open face has a
  figure left OR a figure is gold (§9). When it is not drawn its place stays empty: no other slot moves.
- Nothing in the row fires the laser and nothing in it deletes. Nothing above it deletes either: from I1 on no
  delete control stands in a row under the photo (§14).

**Over the photo, costing no height:** the tool chip while a tool is armed (top-left); `fit · grid · zoom %`
(top-right; `all` goes); the picked item's code chip (I2, §2.2); the Fine move pad while he is using it (I2, §6);
the magnifier while a handle is dragged; the note and the snackbar at the foot.

### 2.2 What is drawn on the photo

One figure per dimension, from `SurveyPlan.figure` as today: a reading `1198` white bold on black; no reading
`≈1203` grey on half-black, dashed; `?` amber where the photo cannot show it; `!` after a reading that fails the one
check.

- **A mark that is not picked:** its outline (type colour or state line), its code inside the box as today (with
  `✓` once all its figures are read), and its SIZE only. Width is one plate ON the top edge, height one plate ON the
  right edge, turned to read bottom to top; 10 sp. No dimension line and no arrowheads: the edge is the line (IM,
  row 14). A box too small for two plates takes `DimLayout`'s one compact plate (`≈200 × ≈90`) beside it, and with no
  room a 6 dp dot. A point (E, P, F, PLB, LV) has no size: its spot and code. A Note: its pin. A Tape, a Line, an
  area: its one figure on it, as today (`F-T1 1234 mm`, `F-M1 ≈1234 mm`, `F-M2 1.86 m²`).
- **The picked mark:** the same at 12 sp, plus where it sits — the line from the nearer corner, from the floor or
  ceiling, a Beam's drop, the `⊥` chip — each with its white line and arrowheads as today.
- **Its code is a CHIP** (I2): the code and `▾`, drawn outside the box above its top-left corner (below its
  bottom-left when the mark touches the photo's top), not inside it. Its tap box is at least 44 × 28 dp and at least
  16 dp clear of every tab, corner handle and end; `DimLayout` blocks it as it blocks a tab, so no plate lands on
  it. A tap on it opens the panel (§6). A picked Tape, Line, area or chain has the same chip off its first point.
  An unpicked item's code stays where it is drawn today; so does the state's tag (act glyph, `✎`, `V+`, pill)
  inside the box. Why a chip: today the code is drawn INSIDE the box at its top-left (`APP/SurveyPrepDraw.kt:571`),
  within the `lt` tab's 16 dp reach, and on a switch plate (about 25 × 11 dp) it is larger than the mark — its
  left half would be a handle, its right half the body, and nothing would be "the code".
- **A HELD mark** (picked by his own hand, §3) also has its handles: eight tabs, or four round corners on a
  four-corner mark, or a Line's two ends. **While it shows tabs it keeps today's hand-anchored width and height
  plates, clear of every tab, in every slice** (`SurveyPrepTouch.widthTag` / `heightTag` with `hand = true`; today
  keyed on `Scope.PICKED`, `PANO/DimLayout.kt:476`, re-keyed to the held mark, §13). On-the-edge plates (I4) are for
  marks that show no tabs: not picked, or picked by the walk.
- **The figure being measured (H1, kept as built):** its mark framed in gold, its own line and arrowheads gold and
  three times as heavy, its plate solid gold with `▶`, the rest of the photo 35 % darker. It is placed first and is
  never reduced to a dot. The `▶` is drawn HOLLOW while the laser chip is not ready (§4.2), so at the figure he is
  looking at he can see that a press of the meter will not arrive. A `⊥` chip that is gold carries its own name
  while it is gold (`⊥ reveal depth ?`, the checklist's existing words), because the photo cannot draw what it is.
- The plate that has just taken a reading keeps a gold ring for one second while the gold moves on, so the eye sees
  where the reading went.

Until slice I4 the sizes of marks without handles are drawn as 0.3.339's 3 · Measure draws them (a line 6 units
outside the edge). I4 moves them onto the edge.

### 2.3 The states (portrait; final form)

Each list is top to bottom and names only what differs from the frame.

**A · Nothing picked.** Photo: every mark as "not picked". Tool row: `⋯` grey; `▸` if figures are left.
Photo 536 dp (I1-I3: 514).

**B · A tool armed.** Over the photo, top-left: the tool chip, "Placing Door · tap the photo" with ✕ and the kind
button ("Wardrobe ▾"); after Survey "· as Client wish". Tool row: that slot lit. Photo 536 (514). One item is
placed and the tool goes off (§7).

**C · A mark held** (a tap on its body, or just placed). Photo: its handles, its code chip, its hand-anchored size
plates and its position figures. At Survey its first unread figure is gold (state D at once). Tool row: `⋯` live.
Nothing appears under the photo. Photo 536 (I2 on: 514). For the one build I1 the held item's row still stands,
reduced to what moves the item — no value, no Delete (§14) — and the photo is ≈466 while an item is held.

**D · A dimension being measured.** Photo: H1's gold on one figure; its mark shows all its figures. If the gold
came BY ITSELF (after a reading, Next ▸ or `▸`) the mark has NO handles and cannot be dragged. Top bar: the laser
chip gold when the D2 is linked; while it is not, the gold plate's `▶` is hollow. Under the photo: nothing new.
Photo 536 (514).

**E · The keypad open.** A keypad 182 dp high (6 + 4 × 44) stands IN THE COLUMN in place of the tool row, as
today's pad does: the photo's box becomes 182 dp shorter and the whole face is rescaled into it, so nothing is
covered and the gold plate is always in view. It has no display line: the digits appear on the gold plate.
Photo 410 (I1-I3: 388; today 328).

**F · The panel pulled up** (I2). In portrait it opens at half the window (378 dp) when its rows need more, else at
its own height, and pulls up to its full height; **Done is in its head**, so it is on screen at every rest. The
photo above is dimmed and lifted so the picked item stays in view (IM, row 10; `PhotoLift`, §13). Photo 536 laid
out; 214 visible at half (I2-I3: 192). In landscape it opens whole (§6).

**G · After Survey.** Figures are shown and nothing is keyed: no gold, no keypad, no laser chip, no counts, no `▸`.
Wish list, Vendor review, Revisions: the tool row places AS Client wish / Vendor added. Estimation and Client
approved: no tool row at all. Photo 536, or 592 with no row (today 510).

### 2.4 The photo's height against today's

| State, portrait | Today `380c72d` | After I1 | After I2 | Final (I4) |
|---|---|---|---|---|
| Mark, nothing picked | 514 | 514 | 514 | 536 |
| a mark picked, nothing being measured | ≈460 | ≈466 held, 514 not held | 514 | 536 |
| a mark picked and being measured (the usual state at Survey) | ≈404 | ≈466 held, 514 by the walk | 514 | 536 |
| keypad open (in the column, the face rescaled) | 328 | 388 | 388 | 410 |
| panel at half (visible) | none | none | 192 | 214 |
| 3 · Measure, pad shut | 510 | step gone | | |
| Estimation, Client approved | 510 | 570 | 570 | 592 |
| 1 · Lines (Reference on) | ≈403 (≈351) | same | same | ≈425 (≈373) |
| 360 | 514 | 514 | 514 | 536 |
| Plan (drawing box) | ≈576 | same | same | same |

≈466 is 570 less the palette's 56 and the held item's row of ≈48; the 6 dp of dead space F1 put under the row's
Delete goes with that Delete.

**Landscape** (780 × 336 dp window). The photo is ≈302 dp high and ≈436 wide in every state today, because every
row lives in the 318 dp right column. It stays 302 through I3 and becomes ≈324 in I4, in every state. In the
column: top bar 32, tabs 56, strip 24, then 212 dp for the tool row (two rows of 44: `＋` and the four slots; `⋯`
and `▸`). The keypad (6 + 4 × 36 = 150 dp) takes the tool row's place while open. The panel opens WHOLE across the
780 dp sheet, with no grip and its acts on ONE line of 40 dp (§6). Nothing is lifted: nothing covers the photo but
the panel.

---

## 3. Every gesture in 2 · Mark

This section is the final form. I1 brings `Pick` (§3.1), the figure taps, the empty tap, the drag rules, the tool
that places one item and goes off, and Select gone as a slot; the panel's openings and the code chip are I2's (until
then the held item's row opens the sheet and a long press opens today's menu); `＋`, `⋯` and keep-on are I3's; the
double tap is I4's.

Three things can be true of an item, held in one value (`Pick`, §3.1):

- **picked** — one item at most; it shows all its figures;
- **held** — picked by his own hand; it shows handles and it can move. A locked item, and one the phase holds
  read-only, is never held;
- **gold** — one dimension at most, at Survey only, on a face only, always a dimension of the picked item.

The rule that replaces 3 · Measure's "nothing can be dragged" (ours): **only a held item moves, and whenever a
reading lands or the gold moves by itself the handles go.** A mark the walk has reached cannot be dragged by the
thumb of the hand that is not holding the laser. One tap on it gives the handles back.

**With no tool armed**

| Touch | On | Does |
|---|---|---|
| Tap | a figure | It turns gold; its mark is picked (held only if it already was). After Survey, or on a mark not in the room: picks the mark and says the existing refusal **(SUPERSEDED for a Client wish 15 Dec 2026, §33.4: a wish's figure turns gold as any other; the refusal stays for a mark a vendor added.)** |
| Tap | the gold figure | The keypad opens (§5) |
| Tap | an item's body (mark, Tape band, Line, area, chain) | Picked and held. At Survey the gold stays where it is if it is already one of this item's figures, else the item's first unread figure turns gold |
| Tap | the picked item's code chip (I2) | The panel opens (§6) |
| Tap | a handle of the held item | Nothing moves (`SurveyGuide.EndGate`, today a Line's ends; now tabs and corners too). That part becomes the one Fine move nudges |
| Tap | empty photo, an item HELD | Handles, pick and gold all clear; an open keypad stores what is typed and shuts. (Today: nothing, `SPS:3020`) |
| Tap | empty photo, a figure gold and NOTHING held | NOTHING, as 3 · Measure today: "a stray thumb must not lose the dimension the laser is about to fill" (`SPS:3023-3025`). An open keypad stores what is typed and shuts; the gold stays. To let it go: tap the mark (held), then empty photo |
| Tap | empty photo, an item picked, not held, nothing gold | The pick clears |
| Long press | any item | Picked and held; the panel opens when the finger LIFTS (I2). Until I2: today's menu |
| Double tap | empty photo | Zooms 2× about the point and changes nothing else; `fit` returns (ours, slice I4: one thumb cannot pinch) |
| Drag | a handle of the held item (16 dp reach; a Line's end 14 dp) | Resizes, or moves that corner or end; magnifier, guide rays, snap as today |
| Drag | the held item's body | Moves it whole after 8 dp (today from the first pixel), snapping as today. Tape, Line, area: F1's body-move |
| Drag | anything else, an unpicked mark included | Pans. (Today a press on any mark picks and drags it) |
| Pinch | | Zoom ⅓ of fit to 8×, as today |

**With a tool armed**

| Touch | Does |
|---|---|
| Tap | A type: places its default box centred there (a point: its spot), picked and held, first figure gold at Survey. Then the tool goes off (I1), unless it was kept on (I3, §7) |
| Drag | A type: places and carries it. Tape, Line: pulls one out, 5° snap; once it is plotted the tool goes off. All else as today |
| Tap, Line on | A corner of an area; a double tap closes it, as today, and then the tool goes off |
| ✕ on the chip, or the lit slot again | The tool goes off |

**The hit order under a press** is today's (`SPS:3053-3078`, `SurveyPrepTouch.hit`) with one new entry: the held
item's handles, THE PICKED ITEM'S CODE CHIP (I2, `Hit.Code`), a figure, the picked Tape / Line / area's body, then
marks topmost first. A handle beats the chip; the chip beats a figure and a body. What else changes is that a press
on an item that is not held does nothing until the finger lifts.

**The double tap and the tap before it.** `GestureClassifier` reports `Tap` on the first lift and `DoubleTap` on
the second, so the first tap of a double tap has already cleared a held mark at the moment he zooms in to place its
handle. So `Pick` keeps the state the first tap cleared for the double-tap window (450 ms) and puts it back on
`DoubleTap`. A keypad the first tap shut stays shut; what it stored stays stored.

**The 360 step** keeps its own gestures as built. Nothing is ever gold there and `▸` is not drawn (§11), so it needs
no guard.

### 3.1 `Pick`, event by event

The whole rule, in `:pano`, with one test case per row (`PickTest`). "–" = unchanged. "X may be held" = the phase
lets it be edited (`PhaseTools.editable`) and it is not locked; where it may not, every "yes" below is "no".

| # | Event | picked | held | gold |
|---|---|---|---|---|
| 1 | Tap on the body of X, not the picked item | X | yes | at Survey X's first unread figure (`MeasureFlow.firstOpen`); none when it has none, is not in the room, or after Survey |
| 2 | Tap on the body of X, already picked | X | yes | UNCHANGED while it is one of X's figures (`MeasureFlow.body`'s rule, kept: a second tap must not throw away the dimension he chose); else X's first unread |
| 3 | Long press on X | X | yes | as rows 1 and 2. The panel opens when the finger lifts |
| 4 | Tap on a figure F of X that takes a reading | X | kept if X was already held, else no | F |
| 5 | Tap on the gold figure | – | – | –. The keypad opens |
| 6 | Tap on a figure after Survey, or of a mark not in the room | X | kept if X was already held, else no | none. The refusal is said |
| 7 | Tap on the picked item's code chip, or `⋯` | – | – | –. The panel opens |
| 8 | Tap on a handle of the held item | – | – | –. That part is the nudge target; nothing moves |
| 9 | Drag of the held item's body or handle | – | – | –. Its live `≈` figures follow |
| 10 | Tap on empty photo, an item held | none | no | none. An open keypad stores and shuts |
| 11 | Tap on empty photo, a figure gold, nothing held | – | – | –. An open keypad stores and shuts |
| 12 | Tap on empty photo, picked but not held, nothing gold | none | no | none |
| 13 | Double tap on empty photo (I4) | as before its first tap | as before | as before. Zoom 2× |
| 14 | A type placed; a Tape, Line or area plotted | the new item | yes | at Survey its first unread figure (a Tape has none). The tool goes off |
| 15 | `Duplicate` | the copy | yes | the copy's first unread |
| 16 | `Four corners`, `Rectangle`, `Fine move` | X | yes | –. An act that edits shape or position holds the item, so a mark the walk reached shows the handles the act needs |
| 17 | `Lock` | X | no | –. (`Unlock`: picked, not held until it is tapped) |
| 18 | A reading lands on the gold figure and passes the check; or Next ▸ stores a typed figure | the new gold's owner; unchanged when nothing is left | NO | the same item's next unread, else the face's next unread (`MeasureWalk.next`), else none and the wall-finished note |
| 19 | A reading lands and fails the check | – | NO | stays where it is (`1234!`) |
| 20 | A reading lands while the panel or the Add sheet is open, or a finger is down on a grab | – | – | stays; row 18 or 19 applies when the sheet closes or the finger lifts (§4.3, 6) |
| 21 | `▸`, a figure gold | the new gold's owner; unchanged when nothing is left | NO | the face's next unread after it, accepting a `!`; nothing left: cleared, and the wall-finished note |
| 22 | `▸`, nothing gold | the new gold's owner | NO | the picked item's first unread, else the face's first unread (`MeasureWalk.next` from the top) |
| 23 | ↶ | the gold's owner if the gold is kept, else none | NO | cleared if its owner is gone, else kept |
| 24 | The picked item deleted | none | no | cleared if it was that item's |
| 25 | Another face tab, another step, the Plan | none | no | none. NOTHING is gold on entry: he may be about to mark; `▸` or a tap on a figure starts |
| 26 | The open face's own tab, the open step, or a thumb under the strip routed to it | – | – | –. No change at all (today's `Move.STAY`, kept: restarting there dropped the dimension he had chosen) |
| 27 | Anything on 3 · 360, or after Survey | as above | as above | NEVER set. `▸` is not drawn |
| 28 | 2 · Mark asked for on a face whose four lines do not close | – | – | –. Refused in every phase with the existing `refuse.sp.these_four_lines_do_2` (`SPS:1292`); `PhaseTools.prepMode` falls to 1 · Lines, not to a step that no longer exists |

**(SUPERSEDED for a Client wish 15 Dec 2026, §33.4:** row 1 golds a wish's first figure not given (w11); row 6 no
longer refuses a wish's figure, and row 4 applies; rows 18 and 21 go on to the picked wish's own next figure not
given and, after its last, clear the gold, the wish still picked and not held, with no note and no walk on to
another mark (`Pick.wishWalk`, w10). A mark a vendor added keeps the rows as written.**)**

---

## 4. The laser

### 4.1 No control in 2 · Mark fires it

The meter's own button takes the reading — ImageMeter's default too (row 15). Amit asked that the D2 not be fired
by accident ("navigation button and D2 aer very close where d2 get accidentally fired"); F1 moved it apart, and with
the bar gone it has no place under the photo. **Taking it off the Mark step is ours, not ImageMeter's:** ImageMeter
carries an on-screen "Trigger laser remotely" where the meter supports it, its table gives the D2 as "?" (not
established), and our own `g` command fires his D2 today. With one hand on the meter its button is already under a
thumb.

- **I1** deletes survey prep's `fire()` (`SPS:610-615`) and the bar's D2.
- **Until I4** the two D2 buttons beside the reference's W and H in 1 · Lines (`fireRef`, `SPS:1051`, `:1820`) still
  fire; I4 deletes them, and a reference box is then armed by a tap.
- **`DistoClient.measure()` STAYS** (`APP/DistoClient.kt:166`): the Laser test screen (`LaserTestScreen.kt:111`),
  Face prep (`FacePrepScreen.kt:174`) and Annotate (`AnnotateScreen.kt:296`) call it. Deleting it would be a red
  build in a container that cannot compile `:app`.
- Whether the phone should ever fire the meter from survey prep is asked (§15, A5). I1 ships "never".

### 4.2 The link, and the chip that shows it

Today the Bluetooth link starts only when the on-screen D2 is pressed (`SPS:518-527`, `:603-609`) — that is, at the
moment of measuring, with the meter on. With that button gone:

- **The link is started, with the Bluetooth permission already held, whenever a figure TURNS GOLD while the client
  is OFF** (a tap on a figure or a body, a placement, `▸`) **and when survey prep opens at Survey**; never more often
  than once in 30 s (Android throttles scans, and each attempt scans for 20 s, `DistoClient.kt:121-147`). Starting it
  once at open, as this design first had it, would usually fail: at open he is still marking and the meter is off, so
  every room would end in "no DISTO found" after 20 s; and a D2 that switches itself off is a clean disconnect with
  no retry (`DistoClient.kt:234-248`), after which the meter's button would do nothing on the phone, silently. A
  figure turning gold is the moment of measuring now.
- **An attempt nobody asked for says NOTHING when it fails** — no meter found, Bluetooth off, a scan refused. The
  chip alone shows it. Only a tap on the chip speaks (`sp.laser.no_disto_found` and the client's other words), and
  only a tap on the chip asks for the permission.
- **The laser chip** in the top bar: grey = off, pulsing = connecting, gold = ready. A tap on grey connects (asking
  for the permission if needed) and speaks; a tap on gold says `sp.laser.ready`. It never fires. It is in the top
  bar, out of the thumb's reach while measuring, and beside nothing he presses often.
- **At the figure itself:** the gold plate's `▶` is hollow while the chip is not ready (§2.2). That is the sign
  where his eyes are; the chip is the sign that stands.
- A link that WAS ready and drops says its existing line once (`sp.laser.disconnected_x`, or the meter's own
  switch-off line) and the chip turns grey; the next figure that turns gold starts it again.
- After Survey there is no chip and no link.

`LaserChip` (pure, beside `LaserNote`) holds all of it, with tests: OFF and a figure turns gold → start; a second
turn inside 30 s → no start; an attempt nobody asked for that fails → no words; the chip tapped → words.

### 4.3 A reading arrives (the routing stays `SurveyRef`'s, `PANO/SurveyRef.kt:396`)

1. **A figure is gold.** The reading is written to it; one haptic tick; typed digits, if the keypad was open, are
   dropped and the keypad shuts (as today, `SPS:640-642`).
2. **The gold moves by itself** (Amit's answer). First to the same item's next unread figure — width, height, then
   position, the checklist's order — then to the face's next unread figure in `MeasureWalk`'s order, whose mark
   becomes the picked one without handles. The photo pans only when the new gold figure is off screen
   (`MeasureFlow.panTo`).
3. **The wall is finished:** nothing is gold, and the note says `sp.measure.face_done_x` ("Front wall · all 9
   measured ✓"), or `sp.measure.room_done_x` when it was the room's last. The face never changes by itself: the
   tabs' amber counts show where figures are left.
4. **A reading that fails the check does not move on** (ours; today it is stored and the walk moves on). Double
   buzz, the plate reads `1234!`, the note says `sp.measure.photo_says_x`. The next reading replaces it. `▸` accepts
   it and moves on, and a tap on another figure accepts it too. When it was the wall's last unread figure nothing is
   "left" — a reading that fails is stored (`MeasureWalk.open`) — so `▸` is drawn while a figure is gold (§9): it
   then clears the gold and the note says the wall is finished. So a double press of the meter cannot quietly put a
   door's width into its height.
5. **Redoing a reading:** tap the figure, shoot again. ↶ does not undo a reading, as today.
6. **While the panel or the Add sheet is open, or a finger is down on a grab,** a reading is written to the gold
   figure and the gold STAYS, as after a failed check; it moves on when the sheet closes or the finger lifts. So the
   picked item never changes under a sheet that holds a draft for it, and a handle is never taken from under a
   finger. **Fine move does not hold it back:** a reading that lands while its pad is up ends Fine move as ✓ does
   (every nudge is already written) and then moves on as any reading.

### 4.4 A reading with nothing gold

Refused, said, not stored — ImageMeter's rule (row 5) and today's (`SPS:638`): `sp.msg.d2_x_tap_measurement`, "D2
1203 mm — tap a measurement first, then read again". Nothing is held back for a later tap, and nothing lands on a
figure he was not looking at. A tap on any figure, or `▸`, starts measuring.

**A refused reading gives its own haptic** — one long buzz, unlike the landing tick (`SPS:642`, today the only
haptic) and the failed check's double buzz — **and its note stays until the next touch** (every other note goes
after 2.6 s). His eyes are on the wall when he shoots; a reading thrown away must be felt.

Other landings, unchanged: an armed reference box in 1 · Lines takes it as the reference's W or H; after Survey it
is refused in the phase's words; on the 360 it is refused with `sp.laser.on_360_x` (§11).

A locked mark still takes readings: our lock holds its position, not its figures.

---

## 5. Typing a value

- **What opens the keypad:** a tap on the gold figure — so, on a figure that is not yet gold, two taps. Never the
  laser. (What opens ImageMeter's is NC; this is ours.)
- **Where and what:** it stands in the column in place of the tool row, 182 dp, as today's pad stands in place of
  the row and the palette (`SPS:1867-1868`, `:1986`, `:1996`), and it is gone when it is not in use. The photo's box
  is 182 dp shorter while it is up and the whole face is rescaled into it, so the gold plate is never covered. Four
  rows of 44 dp, today's keys (`MeasurePad`): `1 2 3 ⌫` / `4 5 6 Clear` / `7 8 9 Next ▸` / `⌄ 0`. Millimetres only.
- **No display line** (ours). The digits appear on the gold plate as they are typed (`MeasurePad.live`).
- **Next ▸** stores the figure and moves the gold as a reading that passes the check does; the keypad stays up. A
  typed figure is deliberate: one that fails the check keeps its `!`, the note says so, and the gold still moves.
- **Clear** empties the plate. Leaving an emptied plate that held a reading removes the reading, and the estimate
  returns (today's `commitPad`, `SPS:591`).
- **It goes away** by `⌄`, Back, a tap on the photo, or a laser reading. The first three store what was typed.
- In landscape it takes the tool row's place in the right column and covers no photo.
- **Not an overlay in I1.** This design first had the keypad rise OVER the photo with the photo lifted. That shows
  the same 388 dp of photo as the column does (570 − 182) and adds a translated photo whose touches must be mapped
  through the lift, in the slice that already rewrites the gesture loop. The lift is built in I2, where the panel
  needs it; the keypad takes it there only if the rescale proves distracting on the phone.

---

## 6. The panel that slides up

Our Mark sheet (`APP/MarkSheet.kt`, `PANO/MarkSheet.kt`) with the acts that today stand in rows under the photo.
Its FORM is ImageMeter's sheet over a selected element (row 10); what it holds is ours.

- **What opens it:** a tap on the picked item's code chip (§2.2); a long press on any item; `⋯` in the tool row
  (I3). (Today: the label in the picked item's row.) A long press opens it when the finger LIFTS, and **the panel
  takes no tap for its first 300 ms**: the chip and the long press are both pressed over the photo, where the
  half-open panel then stands.
- **How it rests, portrait:** it opens at half the window when its rows need more than that, else at its own
  height, and pulls up to its full height (`ModalBottomSheet` with its half rest on). The photo above is dimmed, and
  lifted so the item stays in view. There is no collapsed strip: at rest the tool row is all there is.
- **How it rests, landscape:** it opens WHOLE (`skipPartiallyExpanded = true` there), with no grip.
- **Why Done is in the head.** The half rest was switched OFF after the K4 review, because it hid Done under the
  fold (`APP/MarkSheet.kt:86-89`; `APP/AlbumSheets.kt:47-50`: "hid the state sheet's foot, the answer sheet's button
  and, at 780 x 360, every sheet below its first rows"). The sheet is a draft, so a chip tapped with Done out of
  sight is lost to the first swipe down. This design switches the half rest back on in portrait only, and moves
  Done to where the fold cannot hide it: the RIGHT END OF THE HEAD, in place of ✕. Back, the dimmed photo and a
  swipe down cancel, as today. The foot's Done row goes.
- **A Tape and a chain get the panel too** (today they have none): head and acts only.

**Rows, top to bottom (portrait)**

| Row | dp | Holds |
|---|---|---|
| Grip | 16 | a small bar to pull by |
| Head | 40 | `FW1 · Window` · the trade's dot and short name · **Done** at the right end |
| Acts, line 1 | 44 | `Lock` / `Unlock` · `Duplicate` · `Fine move` |
| Acts, line 2 | 44 | `Four corners` / `Rectangle` (Q2; only a type that may take four corners) · `Lock all` · 24 dp gap · **Delete** LAST, at the right end (red outline) |
| KIND | 32 | the type's kinds as chips, as today |
| STATE | varies | the now-line, the four acts (↻ Replace ⇢ Shift ⚒ Repair ✕ Remove), the moves with their Why boxes, as today |
| TRADE | 40 | on an Other, a Note, a Line, an area, as today |
| NOTE | ≈96 | two lines and who reads it, as today |

At the half rest (378 dp) the grip, the head with Done and both lines of acts are above the fold (16 + 40 + 88 =
144 dp), with KIND and the top of STATE under them.

- **The type is shown, never changed here:** changing it would rename the code and every reading key.
- **Why Delete is where it is.** It is the LAST act, apart, by F1's own rule: "the menu opens with its head under
  the finger, so its first row is the one a hurried second tap lands on" (`PANO/SurveyPrepEdit.kt:361-366`,
  `DeleteGuard.last`, kept and re-used by `MarkSheet.acts`). A long press and a tap on the code are made ON THE
  PHOTO, and the half-open panel covers the photo's lower 322 of 514 dp: its first act row stands 248-292 dp down
  the photo, about switch-plate height on a wall at fit — under the finger that opened it. That row holds nothing
  that loses anything. Delete is a whole act row (44 dp) below Done; what stands between them, `Fine move`, loses
  nothing. Deleting closes the panel and shows "FW1 deleted · UNDO" for 5 s (`sp.msg.x_deleted`); ↶ restores it
  too. **Delete has this ONE place:** the picked item's row loses it in I1, and the floating trash and the
  long-press menu go in I2.
- **A mark past Existing has NO delete cell.** Drop and Restore are the STATE section's moves, in the one place they
  already are: a Drop needs its why, typed there, and its Done takes the one step (`SPS:962-984`); Restore is the
  Dropped mark's own move there, and at a phase gate the section draws the gate's line, as today. A panel opened
  for such a mark by a long press opens with STATE in view.
- **The sheet stays a draft** for kind, trade, state and note: Done writes them in one undo step; Back, a swipe
  down and a tap on the dimmed photo drop them, as today. **An act is Done followed by the act** — what was typed is
  kept, and Done's step and the act's step are ONE ↶ step — except Delete, which drops the draft and deletes. Each
  act closes the panel.
- **What the phase forbids is not drawn** (`SurveyPrepEdit.menuItemsOf`'s rules, which become the acts' rules): no
  Delete, Duplicate, Lock or shape on a mark of an earlier phase; on a locked mark Delete is drawn and answers the
  lock's words.
- **Fine move** closes the panel, holds the item, and puts a small nudge pad over the photo, in the bottom corner
  farthest from the item: ▲ ◀ ▶ ▼ round a centre cell that switches the step between 1 and 5 mm, and ✓. 3 × 3 cells
  of 40 dp. It nudges the part last touched (the whole item, an edge, a corner, an end), drawn solid. **While the
  pad is up, a tap on another handle, corner or end of the same item makes THAT the part nudged**; only ✓, a tap on
  empty photo, or a reading that lands (§4.3, 6) ends it. So four corners are four taps, not four trips through the
  panel. It never snaps. It is offered only for an item the phase and the lock let move. It is there only while he
  is using it; it replaces the standing row of nudges.
- **In landscape** the acts are ONE line of 40 dp across the sheet, Delete last. That line ends 16 dp short of
  Done's left edge, so nothing — Delete least of all — stands under Done. The foot's Done (48 dp, at the foot of
  the left column) goes and the act line (40 dp) comes, so the left column is 8 dp shorter than today's and the
  STATE column 40 dp taller; where the blocks then need more than the window leaves they scroll under the head and
  the acts, as they do today with the keyboard up.

---

## 7. The tools

- **A tool places ONE item and switches itself off** (ours; today it stays on) — **from I1**, not I3, because from
  I1 he measures on the screen where he places. With a type left on, a tap on empty photo — I1's "the pick clears"
  — would place another Door (`tapAt` → `placeGrab`, `SPS:3020-3022`); with Tape or Line left on, nothing under the
  finger is picked (`SPS:2986-2988`), so a tap on a figure would add an area corner and no figure could be measured
  until he found the lit slot. Today that cost nothing, because measuring lived in 3 · Measure, where no tool acts.
  After a mark is placed, or a Tape, a Line or an area is plotted, the tool is off (`SurveyPrepPalette.afterPlaced`,
  one pure line, tested).
- **Select is no longer a tool** (I1): with no tool armed, a touch selects. Its slot goes; `▸` is the row's last.
- **Three pinned types and the last one used** sit in the tool row (I3; ours, on IM's row 9):
  - wall: Door · Window · Switch plate, then last-used, seeded Electric point;
  - floor: Column · Step · Electric point, seeded Carpentry unit;
  - ceiling: Beam · Electric point · Bulb point, seeded Fan.
  The pinned three never move. A type chosen in the Add sheet that is not pinned takes the fourth slot.
- **Door, Window and Switch plate are always ONE tap** and then the photo; the electric point while it holds the
  last-used slot. Every other type and kind is two: `＋`, then its tile.
- **`＋` opens the Add sheet** (I3; IM, row 8), headed groups, each tile an icon with its name:
  1. **Most used here** — the surface's three pinned types and its seed;
  2. **Measure** — Tape, Line (the Chain is off, `Features.CHAINS`) — **the Line alone since §24.3: the Tape is off
     too, `Features.TAPES`**;
  3. **By trade** — today's More ▸ rows as built (`SurveyPrepPalette.moreRows`), General first; it scrolls.
- **A long press on a slot keeps it on** (I3; six sockets on one wall): the chip says `sp.tool.stays_on_x` until ✕.
  Until I3 six sockets are six taps on the slot.
- **The kind** is on the tool chip before placing ("Wardrobe ▾") and in the panel after; remembered per type and
  surface, as today.
- After Survey the row places AS Client wish or Vendor added; at Estimation and Client approved it is not drawn.

---

## 8. Moving and reshaping

### 8.1 Marks, Tapes, Lines, areas

- Only a HELD item moves (§3). Its body moves it whole after 8 dp; a handle resizes it or moves that corner or end.
- A Tape, a Line and an area move by the body (F1, `SPS:2760`, `SurveyGuide.kt:340`), and by an end with its 4 dp
  dead zone, guide and magnifier, as built.
- The magnifier (120 dp, 3×), the guide rays and the snap are today's. The escape from a snap is to zoom in — by a
  double tap, which keeps the item held (§3) — and the last millimetres go by Fine move, which never snaps.
- A locked item shows its padlock and no handles; a drag on it says the refusal once, in today's words. A mark an
  earlier phase holds read-only: the same, with the phase's words.
- One undo step per drag.

### 8.2 What `DESIGN-quad.md` §3 keeps, and what moves

Kept as written: `freeId` and the one rule `Quad.free(e, freeId, part)`; the parts `q0…q3`; four round handles of
5.5 dp pressed within 16 dp; the corner snap, its guide rays and its escape; "a corner that would break the shape
stops"; duplicate, undo, lock, phases; the outline, the hit inside the shape; `Role.SIDE` and `Role.DIAG`; the 360.

Moved by this design:

| `DESIGN-quad.md` says | Now |
|---|---|
| §3.1 the long-press menu gains the row `Four corners` / `Rectangle` | the panel's Acts line 2 holds it. I2 carries the row and its off-switch (`menuItemsOf(…, shape = false)`, already on `port63-quad`) into `MarkSheet.acts`; Q2 turns the switch on |
| §3.2 "the row then reads `FW1` over 'corner' and shows the ◀ ▶ ▼ ▲ nudges" — the documented way past the corner snap ("The last millimetres go by the nudges, which never snap") | Fine move's pad nudges the corner last touched, and while it is up a tap on another corner makes that the one nudged (§6): one trip through the panel for all four |
| §3.4 "the floating trash keep[s] the bounding box" | there is no floating trash. The code chip keeps the bounding box's top-left, 16 dp clear of every corner handle |
| §3.5 "What 3 · Measure draws" | what 2 · Mark draws; sides and the diagonal count as size, so every four-corner mark shows them |
| §3.5 "The bar says the side's words" | dropped. Each side's plate sits on its own side, and the gold plate is on the side being measured |

### 8.3 The four-corner mark on this screen

Pick the window; open the panel; `Four corners`. The panel closes, the mark is held and shows four round corners,
and the note says `sp.shape.drag_corners`. Each corner is dragged by itself under the magnifier. Each side shows its
own figure on that side, the diagonal inside if asked. The walk inside the mark is bottom, right, top, left, the
diagonal, then the type's own, as `DESIGN-quad.md` §3.5 orders it. `Rectangle` in the panel puts it back.

---

## 9. What is left to measure, without a bar

- **The face tabs' amber counts** — the room at a glance, and the ONE visible count. They now show in the Mark
  step, from the first mark placed.
- **`▸` at the end of the tool row** — the way to the next unread figure by hand. No number on it. A wrong tap only
  moves the highlight. Drawn at Survey while the open face has a figure left OR a figure is gold; so a failed
  reading on a wall's last figure can still be accepted (§4.3, 4). Not drawn after Survey, nor on the 360.
- **`✓` after a mark's code** once all its figures are read.
- **The note** when a wall, and then the room, is finished (§4.3).
- No `‹`: to go back to a figure, tap it. No "7 of 18 measured" and no next-face button.

---

## 10. Phases, locks, wishes

- **2 · Mark is in every phase.** After Survey it is the view: figures show, nothing turns gold, no keypad, no
  laser chip, no counts, no `▸`. A tap on a figure picks its mark and says the phase's existing refusal
  (`PhaseTools.readingRefusal`). Today those phases are sent to 3 · Measure (`PhaseTools.prepMode`).
- **A face whose four lines do not close** cannot open 2 · Mark in any phase: the existing
  `refuse.sp.these_four_lines_do_2`, and `prepMode` falls to 1 · Lines (§3.1, row 28).
- **Placing:** as Client wish in the Wish list, as Vendor added in Vendor review and Revisions (`PhaseTools.place`),
  unchanged. No tool row at Estimation and Client approved.
- **Editing:** `PhaseTools.editable` decides who can be held. A mark that cannot be held shows no handles, and the
  panel does not draw the acts the phase forbids.
- **A mark past Existing is never deleted:** Drop and Restore are the panel's STATE moves and nowhere else (§6).
- **A mark that is not in the room** (born a wish or Vendor added) shows estimate-style figures, never turns gold
  and is not counted. A tap on its figure picks it and says `sp.measure.not_in_room`.
  **(SUPERSEDED for a Client wish 15 Dec 2026, §33.4: a wish shows its own size, turns gold while a figure is
  given, and is still not counted; a mark a vendor added is as before, §18 rule 6.)**
- **Locked marks** take readings and do not move.

---

## 11. The 360 and the Plan

- **3 · 360** (today's 4 · 360): the same tool row and the same panel (opened by a long press, and `⋯` from I3). It
  draws no figures, so nothing is measured there: nothing is ever gold, `▸` is not drawn, and a reading is refused
  with `sp.laser.on_360_x`. This is a loss against today, where the bar let a figure be lasered from the 360. Its
  gestures stay as built.
- **The Plan tab:** unchanged.
- `sp.reference_shown_measure` ("Reference shown on 2 · Mark, 3 · Measure and 4 · 360") is replaced by
  `sp.reference_shown_mark`.

---

## 12. The texts

English first: each new key's Marathi value is its English for now, and each is listed in
`android/i18n/mr-pending.tsv`.

| Key | English | Slice |
|---|---|---|
| `sp.laser.off` | Laser not connected · tap to connect | I1 |
| `sp.laser.ready` | D2 connected · press the meter's own button to read | I1 |
| `sp.laser.on_360_x` | D2 {mm} mm — not used: readings are taken on the wall's own tab | I1 |
| `sp.measure.aria.next_x` | Next figure to measure · {n} left | I1 |
| `sp.measure.aria.keep` | Keep this reading · nothing else left on this wall | I1 |
| `sp.reference_shown_mark` | Reference shown on 2 · Mark and 3 · 360 | I1 |
| `sp.sheet.aria.open_x` | Options for {code} (the code chip, and `⋯`) | I2 |
| `sp.sheet.fine_move` | Fine move | I2 |
| `sp.sheet.unlock` | Unlock | I2 |
| `sp.fine.aria.step_x` | Step {mm} mm · tap to change | I2 |
| `sp.fine.aria.done` | Finish fine move | I2 |
| `sp.shape.four_corners` · `sp.shape.rectangle` · `sp.shape.drag_corners` | as `DESIGN-quad.md` §3.1 | Q2 |
| `sp.add.aria.open` | Add a mark or a measure | I3 |
| `sp.add.most_used` | Most used here | I3 |
| `sp.add.measure` | Measure | I3 |
| `sp.add.by_trade` | By trade | I3 |
| `sp.tool.aria.again_x` | {type} again | I3 |
| `sp.tool.stays_on_x` | {type} stays on — ✕ to stop | I3 |

**Reused as they are:** `sp.msg.d2_x_tap_measurement`, `sp.msg.laser_still_connecting`, every `sp.laser.*` the
client already says (`sp.laser.no_disto_found` among them, now only after a tap on the chip),
`refuse.sp.these_four_lines_do_2`, `sp.measure.face_done_x`, `.room_done_x`, `.photo_says_x`, `.not_in_room`,
`.x_to_measure`, `.aria.type` (on the gold plate), `sp.msg.x_deleted`, `common.lock`, `common.duplicate`,
`common.delete`, `common.lock_all`, `common.done`, `sp.corner`, and the checklist's own names for a `⊥` figure.

**Deleted:** `sp.measure.all`, `sp.measure.aria.all`, `sp.measure.aria.previous`, `sp.measure.aria.skip` (replaced
by `.aria.next_x`), `sp.measure.x_of_x`, `sp.measure.next_face_x`, `sp.reference_shown_measure`,
`refuse.sp.tap_measurement_first` (its only reader is `fire()`, `SPS:613`; I1); and `common.measure`,
`common.more`, `common.select`, the row's `sp.tape_x_mm` and the sheet's ✕ description where nothing else reads
them.

---

## 13. What goes, what stays

Prefer deleting to hiding: none of this holds a user's data.

**Deleted**

| What | Where | Slice |
|---|---|---|
| The measure bar: `SpMeasureBar`, `MbArrow` | `APP/SurveyMeasure.kt:72-200` | I1 |
| Its layout model and test | `PANO/MeasureBarLayout.kt`, `TEST/MeasureBarLayoutTest.kt` (6) | I1 |
| The step 3 · Measure: `StepRoute.MEASURE`, `measureBarDp`; `measurePanel` (`SPS:2006-2019`); `barStep` (`SPS:1184`); the Measure pane's tap rule (`SPS:2993-2996, 3026-3032`) — its "empty photo does nothing" is KEPT, in `Pick` (§3.1, row 11) | `PANO/StepRoute.kt`, `SPS` | I1 |
| `MeasureFlow.Bar`, `Kind`, `onFace`, `onItem`, `move` (WALK / STAY / DROP) — `STAY` is KEPT, in `Pick` (row 26); `body`'s rule is KEPT (row 2) | `PANO/MeasureFlow.kt`; `TEST/OnFaceTest.kt` (4) and those cases of `MeasureFlowTest` | I1 |
| `MeasureText`'s progress and next-face texts | `PANO/MeasureText.kt`; cases of `MeasureTextTest` | I1 |
| `all`, and `DimLayout.Scope` with it (the Mark step always shows what `Scope.FACE` shows). The hand-anchored `w` / `h` plates and the eight blocked tab boxes are KEPT, re-keyed from `Scope.PICKED` to `mk.tabs`: the HELD box mark that shows its tabs | `SPS:3449-3473`, `PANO/DimLayout.kt:114-121`, `:476` | I1 |
| Survey prep's on-screen D2 and `fire()`. `DistoClient.measure()` stays (§4.1) | `SPS:610-615` | I1 |
| From the held item's row: its Delete control with `SpDeleteGap`, and every value it prints — `SurveyMeas.rowValue`, `SurveyChain.rowValue` (the row is their only reader) | `SPS:1906-1913, 1931, 1936-1941, 1955, 1960-1965`; `PANO/SurveyMeas.kt:287`, `PANO/SurveyChain.kt:216`; their cases in `MeasTest`, `ChainTest`, `FeaturesTest` | I1 |
| The row's and the bar's delete clearances: `DeleteGuard.rowGapDp`, `rowClearDp`, `rowToBarDp`, `clearOfD2Dp`, `rowToPaletteDp`, `clearOfPaletteDp` | `PANO/DeleteGuard.kt`; those cases of `TEST/DeleteGuardTest.kt` | I1 |
| Select as a slot, and the tool that stays on | `SurveyPrepPalette.SlotKind.SELECT`, `slots`, `next`'s "sticky"; `drawSelectIcon` (`APP/SurveyPrepTools.kt`) | I1 |
| The rest of the held item's rows (label, nudges, padlock) | `SPS:1869-1966` | I2 |
| The long-press menu `SpCtxMenu` and `ctxPick`; `DeleteGuard.menuTop`, `menuClear` | `APP/SurveyPrepLocks.kt:123`, `SPS:1107` | I2 |
| The floating trash: `trashSpot`, `keepOfMark`, `keepOfLine` | `PANO/SurveyPrepTouch.kt:175-300`; `TEST/TrashSpotTest.kt` (12) | I2 |
| The palette row, More ▸ as a list | `SpPalette`, `SpMoreSheet` (`APP/SurveyPrepTools.kt`); `SurveyPrepPalette.slots`, `MAIN` | I3 |
| The caption row | `SPS:1580-1594` | I4 |
| The two D2 buttons in 1 · Lines (`fireRef`'s firing; the box is armed by a tap) | `SPS:1820, 1051` | I4 |

`DeleteGuard.last`, `CLEAR_DP`, `OUTLINE` and `INK` STAY: the panel's Delete is the last act, apart, in the delete
control's own look.

**Kept behind a switch:** only what already is — `Features.CHAINS` (off). A room that has a chain keeps it: drawn,
picked, its segments gold in turn and counted, deleted from the panel.

**New pure rules in `:pano`** (this container cannot compile `:app`, so every rule the screen follows is a pure
function with its own test):

- `Pick` (`PickTest`, I1): picked / held / gold as one value and one function per event; §3.1's table is its
  specification, one test case per row. It lives here and nowhere in `:app`.
- `SurveyPrepPalette.afterPlaced` (I1): a tool that has placed its item is off, unless kept (never, until I3).
- The landing in `SurveyRef`'s route gains "a reading that fails the check stays", "a reading with a sheet open or
  a finger on a grab is written and the gold waits" and the refused reading's buzz (§4.3, §4.4; I1).
- `LaserChip` (beside `LaserNote`, I1): the client's state → off / connecting / ready; when a start is made (OFF and
  a figure turns gold, or the room opens; once in 30 s); when a failure speaks (only after a tap on the chip).
- `DimLayoutTest` gains (I1): no DRAWN plate of the held mark overlaps one of its tab squares. `SurveyPrepTouchTest`
  gains: a tap at the centre of a held mark's width plate, and of its height plate, is `Hit.Tag` — so the gold
  width plate of a mark just placed always opens the keypad.
- `SurveyPrepTouch.codeChip` and `Hit.Code` (I2): where the picked item's chip stands and what it beats — the chip
  beats a figure and a body; a handle beats the chip; a switch plate's chip is 16 dp clear of its tabs.
- `MarkSheet.acts` (from `SurveyPrepEdit.menuItemsOf`, `:312-365`, through `DeleteGuard.last`), Tape and chain as
  sheet items, Done in the head, and the fold: at the half rest the head and both lines of acts are above it (I2).
- `PhotoLift` (`PhotoLiftTest`, I2): how far the photo is lifted for a panel of a given height.
- `NudgePad` (`NudgePadTest`, I2): which corner the pad stands in, what a press moves, a tap on another handle
  changing the part.
- `ToolRow` (`ToolRowTest`, I3): the pinned three, the last-used slot, kept-on.

**Tests that are rewritten, not deleted:** `MeasureScreenTest` (15; it reads the two screen sources by name, and
gains: no figure text under the photo in any state, no delete control in a row under the photo, the trash drawn and
pressed only for a held item), `StepRouteTest` (`:143-147`, `:186-211`), `PhaseToolsTest` (`toolOf`, `prepSteps`,
`prepMode`), `MarkSheetTest` (the bar's label cell; then the head's Done), `BodyMoveTest` ("this step moves things"
becomes "this item is held"), `PaletteTest`, `DeleteGuardTest` (what stays), `MeasureFlowTest`, `MeasureTextTest`;
`i18n/literal-counts.tsv` and `mr-pending.tsv`.

**Stays as it is:** `MeasurePad` and `SpMeasurePad` (in the column), `MeasureWalk`, `MarkDims` (H1's constants
included), `DimLayout`'s placing, `SurveyPlan.figure`, `GestureClassifier`, `SurveyGuide`, `SurveyRef`'s routing,
`DistoClient` whole (its link and its `measure()`), the Mark sheet's own blocks and its draft, the phase band, the
face tabs, the ⋮ menu, the Plan, the 360's gestures, 1 · Lines' panel, the record and every reading key.

---

## 14. The slices

Each is one Play build, reviewed before it ships. Sizes: S, M, L.

**F1 · the chain off, a Tape moved by its body** (built and reviewed: `136b4c7`, `380c72d` on `batch-next`).
It ships first, as it stands. What survives this design: `Features.CHAINS`, the body-move of a Tape, Line and area,
and `DeleteGuard.last`. What I1 and I2 then delete: its rearranged bar and its row and menu clearances. Its build is
on the phone for the day or two before I1.

**I1 · one step, and nothing about measuring under the photo (L).**
The steps are Lines, Mark, 360. The measure bar, the figure box, `all` and survey prep's on-screen D2 are deleted.
In 2 · Mark every mark shows its size; a tap on a figure makes it gold; a reading lands there and the gold walks on
along the wall; a failed check stays; a refused reading buzzes. A tap on the gold figure brings the keypad up IN THE
COLUMN, in place of the tool row as today's pad does (photo 388 dp, the whole face rescaled, nothing covered); it
has no display line — the digits are on the gold plate. `Pick` (§3.1) holds picked / held / gold: only a held item
moves, and an empty tap never takes the gold from under the laser. A tool places ONE item and goes off; the Select
slot goes; today's `›` becomes `▸`, the palette row's seventh and last slot, with no number on it. The laser chip
is in the top bar, and the link starts when a figure turns gold. The tabs' counts show in Mark.
Still for this one build: the long-press menu; the floating trash, drawn and pressed ONLY while the item is held;
and the held item's row REDUCED to what moves it — a mark's label (which still opens its sheet), its nudges and its
padlock; a Tape's, Line's, area's and chain's code and padlock. The row prints no value and has no Delete (the trash
and the menu delete for this build, both with UNDO), so nothing under the photo shows a measurement and nothing
destructive stands over `▸`. One jump is left in the photo's height, ≈466 ↔ 514 dp as the handles come and go; I2
ends it.
*Amit sees:* one step; no box and no figure under the photo; the photo keeps its height while he lasers along a wall
(514 dp where it was ≈404); nothing in 2 · Mark can fire the D2 (the reference's two D2 buttons in 1 · Lines stay
until I4); no second door under a stray tap.

**I2 · the panel slides up; the standing rows go (M).**
`port63-quad` merges to `batch-next` BEFORE I2 starts, as its own step with its own green run: it forks at
`7c49835`, before H1 and F1, and both sides changed `SurveyPrepEdit.kt`, `SurveyPrepTouch.kt`, `SurveyGuide.kt`,
`Pano360.kt`, `MarkDims.kt`, `i18n/literal-counts.tsv` and three tests (`LockTest`, `MarkDimsTest`, `Pano360Test`).
I2 then carries its shape row and its off-switch from `menuItemsOf` into `MarkSheet.acts`.
The Mark sheet opens half way in portrait and pulls up, whole in landscape; Done in its head; its two lines of
acts, Delete last; no delete cell past Existing; Tape and chain get it. The picked item's code becomes a chip, and
a tap on it and a long press (on the lift) open the panel (`⋯` joins the row in I3); the panel takes no tap for its
first 300 ms. Fine move's pad, re-aimed by a tap on another handle. The photo lifts under the panel (`PhotoLift`;
the keypad stays in the column unless the rescale proves distracting on the phone). The held item's row, the menu
and the floating trash are deleted.
*Amit sees:* picking a mark changes nothing under the photo (514 dp in every state); Delete in one place, behind a
deliberate tap, last in its row, one UNDO away.

**Q2 · the four-corner screen (M, `DESIGN-quad.md` §6 with §8.2 above).**
After I2, because its `Four corners` / `Rectangle` control and its corner nudges live in the panel: Q2 turns on the
switch I2 carried over. If Amit wants it before I2 it can ship on the long-press menu as `DESIGN-quad.md` wrote it,
and I2 then moves the row; Claude recommends after.
*Amit sees:* a sloping window marked corner by corner, each side with its own figure.

**I3 · the tool row and the Add sheet (M).**
**SUPERSEDED BY THE + (Amit, 1 Dec 2026, with 0.3.360 on his phone: "it should come up when i click + like imagemeter
tool bar").** The three pinned types and the More slot are not built and the old row is gone. Built instead
(`PlusBar` in `:pano`, `SpPlusRow` and `SpMoreSheet` on the phone): in 2 · Mark ONE row under the photo — Undo, the
`+`, `▸` where a figure is unread, ✓ Save. The `+` is one ring with two halves: the left opens a panel from the
bottom, "Add to <Face>", listing the Line and then EVERY mark type by trade, the photo still in view above; the right
shows the type used last on that kind of surface (remembered for the app run, never stored) and arms it again in one
tap. A pick closes the panel and arms the type as the old row did. `⋯`, Redo and keep-on are not in this build. What
follows is the design as it stood.

**AND THE + ROW ITSELF IS REPLACED BY THE ONE TOOLBAR (Amit, 1 Dec 2026: "Yes, this layout") — §26.** `SpPlusRow` is
gone; the panel the `+` opens is kept as it is.

`＋`, three pinned types, the last-used slot, `⋯`, a long press to keep a tool on, the Add sheet in place of
More ▸.
*Amit sees:* Door, Window, Switch plate one tap away; every other type under `＋`; six sockets without six arms.

**I4 · less on the photo and above it (S-M).**
The sizes of marks that show no handles sit on their edges with no lines; the caption folds into the step strip
(the photo gains 22 dp); a double tap zooms and keeps what is held; the reference's W and H boxes in 1 · Lines are
armed by a tap and their two D2 buttons are deleted.
*Amit sees:* a calmer busy wall; a taller photo; no control in survey prep that fires the laser.

Not in these slices, and not changed by them: the saved gallery pictures ("Measured figures only") and saving a room
from one surface — port 63's own later slices. I4's on-the-edge drawing is the screen's; whether the saved pictures
take it is decided in that slice.

---

## 15. Open questions for Amit

Six, named A1-A6 so that "Q2" means only the four-corner slice. Each goes to him as a selector when its slice comes
up, never more than four at once: A6 now; A4 and A5 with I1, which is built with their first options; A1 before I2;
A2 before I3; A3 before I4. A1-A4 are each answerable from one static picture of the screen; A6 only on the phone.

**A1 · S2 APK — the panel that slides up (before I2).** Which is the "slide up screen" Amit means?
1. **(Recommended) The picked mark's options**, opened half way: Lock · Duplicate · Fine move · Four corners · Lock
   all · Delete, then kind, state, note. The FORM is ImageMeter's sheet over a selected element, the mark still in
   view; putting Delete, Lock and Duplicate in it is OURS (ImageMeter keeps them in its toolbar) — chosen so that
   Delete is never under the thumb.
2. A low strip of the quick acts only, about a fifth of the screen, pulled up for kind, state and note.
3. He means the sheet "+" opens — the tools — and the mark's options can stay a full sheet as today.

**A2 · S2 APK — the one row under the photo (before I3).**
1. **(Recommended) `＋` · Door · Window · Switch plate · last-used · `⋯` · `▸`**: his common types one tap away.
2. ImageMeter's own: `＋` · last-used · `⋯` · `▸`. Emptier; a door is two taps.
3. No row at all: `＋` and `⋯` float on the photo's corners. Tallest photo; they cover a corner of it.

**A3 · S2 APK — a busy wall, "every mark's size, always" (before I4).** Claude draws his busiest wall (about twenty
figures) both ways.
1. **(Recommended) Sizes on the edges, no lines; a switch plate's size is one small plate beside it; a point shows
   no size.**
2. The same, but a mark narrower than 40 dp on screen shows its size only when picked or zoomed in.

**A4 · S2 APK — typing a figure (I1 ships option 1).**
1. **(Recommended) The keypad alone; the digits appear on the gold plate on the photo.**
2. The keypad with one line above it naming the figure ("FW1 · width  1198"). Easier to read while typing; it is a
   line about a measurement under the photo, there only while the keys are up.

**A5 · S2 APK — firing the D2 from the phone (I1 ships option 1).**
1. **(Recommended) Never: the meter's own button only.**
2. A long press on the laser chip in the top bar fires it — out of the thumb's reach, never a slip.

**A6 · S2 APK — on 0.3.339, measuring a mark (now, before I1 is built on it).** At arm's length, can Amit see which
figure takes the next shot?
1. Yes.
2. No — Claude makes the gold frame heavier and pulses the plate before I1.

---

## 16. Risks

1. **Crowding at 360 dp.** Every mark's size always, plus the held mark's handles, its code chip and its position
   plates, on a 348 dp photo. A switch plate is about 25 × 11 dp, under its own 32 dp tap box and under its own 44 ×
   28 dp chip, so a tab, a plate, a chip and a body compete. A3's picture comes before I4; the gold figure is always
   placed first and always whole.
2. **A reading in a figure he was not looking at.** The gold moves by itself, so he shoots without looking. The
   check passes anything within 150 mm or 15 % of the photo, so a near-square window can take its width as its
   height unseen. Answers: the order never varies, a failed check stays, the plate that took the reading rings gold
   for a second, the gold must read from arm's length (A6). ↶ still does not undo a reading.
3. **A slip while lasering.** The read-only step is gone, and with it the guard the M2 review wrote on purpose: "a
   thumb resting on the photo while the other hand holds the laser must change nothing" (`SPS:2993-2995`) and "empty
   photo does nothing" (`SPS:3023-3025`). `Pick` keeps both halves — nothing but a held item drags, a landed reading
   drops the hold (rows 18, 19), and an empty tap leaves a gold figure alone unless he is holding the item (rows 10,
   11) — and it lives in one tested function for that reason. If it leaks, estimates drift under his thumb or
   readings are refused with his eyes on the wall.
4. **A silent laser, and a scanning phone.** With no D2 button, a failed link looks like a meter not yet pressed.
   The design's answers are in §4.2: the link is tried when a figure turns gold, the gold plate's `▶` is hollow
   while it is down, a refused reading buzzes. What is new to watch on the phone: while he marks with the meter off,
   each placement may start a 20 s scan (once in 30 s at most), which costs battery and says nothing.
5. **No remote trigger on the Mark step.** Pressing the meter's own button can nudge its aim. It is ours, not
   ImageMeter's, and he asked only that it not be hit by accident — so it is asked (A5), and option 2 brings it back
   out of reach.
6. **The lift** (I2, the panel only). The photo is moved, not rescaled, under the panel. Touches must map through
   the lift. The keypad does not use it unless the phone says it should.
7. **The half-open panel.** It rests at half the window by the stock sheet's own rule, not at a height we choose.
   That rest was switched off after the K4 review for hiding Done; this design switches it on in portrait only, with
   Done moved to the head where the fold cannot hide it. If A1's answer is the low strip, the sheet becomes our own
   drag code: more to build and to test on the phone.
8. **Measuring from the 360 is lost** (§11). If he used it, a row in the panel that opens the mark's own wall is the
   repair.
9. **The phase table.** `PhaseTools` copies the approved prototype's table, whose third step is the list. Keeping
   2 · Mark in every phase as the view departs from that row; S5 reads none of it.
10. **`:app` cannot be compiled here.** I1 rewrites the centre of a 3,669-line screen. Every rule goes into `:pano`
    first; CI on `batch-next` is the only compiler, and each slice merges only on a green run of every workflow.
    I1 carries no overlay and no lift for that reason.
11. **Volume of test change.** More than fifty tests are deleted or rewritten in I1 alone (§13). A rule that
    survives must be re-anchored, not dropped with its old test — the M2 guard, `Move.STAY` and `MeasureFlow.body`
    are named in §13 so that they are.
12. **F1 and this design overlap.** F1's bar work lives for one build. That is the price of shipping what is built
    and reviewed instead of holding the chain and the Tape fix behind a larger change.
13. **Landscape** gains nothing in photo height until I4. Accepted on the assumption that he surveys in portrait;
    nobody has asked him.
14. **The tours** (off) keep anchors on a step that no longer exists. They are rewritten when Amit lifts the hold.
15. **One tool, one item, with no keep-on until I3.** Six sockets on a wall are six taps on the slot for two
    builds. If it grates on the phone, the long press that keeps a tool on is pulled forward from I3.
16. **No ✕ on the panel.** Cancel is Back, a swipe down or a tap on the dimmed photo; the grip is the only sign of
    it. If he looks for a way out and finds only Done, the head gains a quiet ✕ at its LEFT end.

---

## 18. No photo estimate, anywhere (Amit, 16 Nov 2026, ~22:55 IST) — this section OVERRIDES every `≈` above

Amit was sent the seven pictures of this design (`imagemeter-pictures/`, their first set) and answered in his own
words: **"No foto estimation at all. It confuses user"**. Every figure drawn `≈` in those pictures — the photo's
estimate of a side nobody had measured — goes. It overrides §0 ("an unread figure is the photo's `≈` estimate"), §2.2,
§4.3 item 4, §5, §9, §15 A3, `DESIGN-port63.md` §1.1 (which chose the estimate over a blank), and his own earlier
choice "Every mark's size, always", which now reads: every mark's MEASURED size, always. The pictures are redrawn; the
folder holds the new set and the first set is gone from it.

**As built for the saved pictures (port 63 slice M3, 30 Nov 2026; §25):** a `-survey.jpg` carries READ figures only
— no `≈`, no `?`, no gold, nothing picked. The Plan tab and the six drawings (`SurveyPlan.figure`) still print `≈`;
they are not M3's and are left for their own slice.

**The rules.** Builders follow these where the sections above differ.

1. **The phone never shows a figure nobody measured.** No `≈` on the photo, on the 360, in the note line, on the Plan
   or the six drawings, in the saved pictures (already "Measured figures only", his answer the same evening) or in
   an export a person reads. A dimension has two looks only: READ — its figure, white bold on black — and NOT READ.
2. **Not read is shown only where it can be acted on.**
   - **A mark that is not picked shows only what has been read**: each read size figure on its own edge; nothing at
     all for an unread side. A wall nobody has measured is outlines and codes. What is left is said by the tabs'
     amber counts, by the code's missing `✓`, and found by `▸`.
   - **The picked mark shows every dimension it asks** — size and position — read ones as figures, unread ones as a
     quiet `?` plate (grey, dashed: the old estimate's plate with `?` in it), each a tap target; the one being
     measured is H1's gold plate reading `▶ ?` until the reading lands or digits are typed. This is ImageMeter's own
     sign for a measure with no value (§0), kept to the one element that is selected.
   - A small box's compact plate carries its read halves; an unread half is `?` only while the mark is picked. A
     `⊥` depth is `⊥ ?` in the same quiet style as any other unread figure (it was amber: there is now one "not
     read", not two).
3. **A Line** shows its reading once read; until then its code alone, and `?` after it while it is picked. **An
   area's m² is computed from the photo, so it is not shown**; its perimeter is, once read. **A chain** (kept only
   where a room already has one) shows read segments and a read total; no derived and no photo figure.
4. **The Tape is the one exception, and it is asked** (A7): it is a ruler the surveyor lays on the photo with his own
   hand, its band and ticks say so, and its figure IS what the photo says — that is the tool. It stays as built
   until he rules; he moved one that evening and asked only that it move by its body.
   **(SUPERSEDED 23 Nov 2026, §24.3: he asked "does tape tool make any sense now? as we don't want any foto measured
   dimensions on fone." — the Tape tool is off, `Features.TAPES`, and a Tape a room already has shows no figure and no
   graduation on the phone.)**
5. **The check keeps no number and becomes a gross guard.** `sp.measure.photo_says_x` ("The photo says ≈640 mm…")
   goes: it quoted an estimate. What stays is the guard against a shot that landed on the wrong thing while the gold
   moved by itself (§16 risk 2): a reading more than TWICE, or less than HALF, the side as the mark is drawn keeps
   its `!`, does not move on, double-buzzes, and the note says, with no figure, that the reading does not match the
   mark (`sp.measure.check_reading`, new, English first). The 150 mm / 15 % rule goes: with loosely drawn marks it
   would cry wolf, and nobody now sees the estimate it was compared with. Whether even this `!` stays is asked (A8).
   The estimate itself lives on in the model for this guard and for nothing a person reads.
6. **A mark that is not in the room** (a Client wish, a Vendor-added mark) asks no reading and so shows no figure at
   all on the phone. How a wished thing's intended size is given — typed, in the panel — belongs to the wish round's
   own design; nothing is built for it here.
   **(SUPERSEDED for a Client wish 15 Dec 2026, §33.4: a wish is asked its own size, typed on the keypad or read by
   the D2; a mark a vendor added still asks none.)**
7. Unchanged: the room's W, L and H and the reference rectangle's W and H are readings or typed figures, never
   estimates. S5 `/projects` still shows the office the photo's figure beside each reading (its Diff column); that
   page is not the surveyor's screen and is asked separately (A9), not changed here.

**In the models.** `MarkDims.value` answers MEASURED or UNKNOWN; the ESTIMATE state and its style go from the
screen's path (the saved pictures' old painter, which still prints both, goes with slice M3). `DimLayout.place` is
handed only the figures rule 2 shows, so an unpicked, unmeasured mark costs it nothing. `MeasureWalk`'s order and
counts are unchanged: they count what is asked and not read.

**In the slices.** I1 carries rules 1, 2, 3 and 5 for the photo in 2 · Mark and for the 360's tags — it is the slice
that rewrites what the photo draws. The Plan, the six drawings and the exports follow in M3 with the saved pictures
("Measured figures only" is the same rule). Nothing else in §14 moves.

**Asked of Amit when their slice comes up, not before** (he closed a four-question selector that evening and
answered in a line; a question is put to him only when a build waits on it): **A7** the Tape's photo figure (stays /
goes / shown only while picked) — **no longer asked: he raised it himself on 23 Nov 2026, and it goes (§24.3, decided
by Claude, one switch)**; **A8** the gross-mismatch `!` (stays / goes); **A9** the office's web page still
showing the photo figure beside a reading. **A3 is answered by this section** and is no longer asked.

## 17. The critic

The plan critic read the first version of this file (`744925b`) and returned nineteen findings. Each was checked
against `380c72d` and the ImageMeter study before it was applied. **All nineteen are confirmed and applied.** Nothing
was declined whole; five details were changed in applying, and are listed under the table.

| # | Finding | Confirmed by | Applied in |
|---|---|---|---|
| C1 | I1 still showed a measurement in a row under the photo, and put `▸` under that row's Delete (blocker) | The row prints `SurveyMeas.rowValue` and `SurveyChain.rowValue` (`SPS:1931`, `:1955`); its Delete is its last control (`SPS:1906-1913`); the trash is taken for the picked item, held or not (`SPS:2946`) | §0, §2.1, §2.3 C, §2.4, §13, §14 I1 |
| C2 | I1 left tools sticky and Select a slot on the screen where he measures | `tapAt` → `placeGrab` (`SPS:3020-3022`); with Tape or Line on nothing under the finger is picked (`SPS:2986-2988`) | §2.1, §3, §7, §13, §14 I1 and I3 |
| C3 | The on-screen fire removed though he asked only that it not be hit by accident; ImageMeter cited one-sidedly; the shoot command has three other callers | His (b), once; the verifier's "Trigger laser remotely"; `LaserTestScreen.kt:111`, `FacePrepScreen.kt:174`, `AnnotateScreen.kt:296`; `fireRef` (`SPS:1051`, `:1820`) | §0, §1.1 row 15, §1.2, §4.1, §13, §14 I1 and I4, A5 |
| C4 | A link started once at open will usually fail, and nothing reconnects it | 20 s scan then `noDistoFound` (`DistoClient.kt:144-147`); a clean disconnect is OFF with no retry (`:234-248`); today the D2 press starts it (`SPS:603-609`) | §1.1 row 16, §1.3, §2.2, §4.2, §13, risk 4 |
| C5 | With `DimLayout.Scope` deleted the held mark's size plates land on its own tabs | `val hand = scope == Scope.PICKED && mk.picked && mk.tabs` (`DimLayout.kt:476`); `tabOrTag` gives a tie to the tab (`SurveyPrepTouch.kt:90`) | §2.2, §13 |
| C6 | Delete was the first cell of the panel's first act row, under the finger that opens it | F1's own rule, `SurveyPrepEdit.kt:361-366` and `DeleteGuard.last` | §1.1 row 12, §6, §13, A1 |
| C7 | The half-open panel hides Done while the sheet is a draft | `MarkSheet.kt:86-89`, `AlbumSheets.kt:47-50` (the K4 review) | §2.3 F, §2.4, §6, risk 7 |
| C8 | "Tap on the picked item's code" had no place in the hit order | The code is drawn inside the box at its top-left (`SurveyPrepDraw.kt:571-572`), in the `lt` tab's reach | §2.2, §3, §13 |
| C9 | An empty tap cleared the gold: the M2 review's guard dropped, and a refused reading silent | `SPS:2993-2995`, `:3023-3025`; the only haptic is the landing tick (`SPS:642`) | §3, §3.1 rows 10-12, §4.4, risk 3 |
| C10 | `Pick` described but not specified: nine events without an outcome | `MeasureFlow.body`, `move`; `showTab` and `setMode` (`SPS:1272-1310`); `prepMode` → MEASURE (`PhaseTools.kt:203-208`) | §3.1 (28 rows), §10, §11 |
| C11 | A failed check on a wall's last figure left no way to accept it | A failed reading is stored, so nothing is "left" (`MeasureWalk.kt:48-49`) | §4.3 item 4, §9, `sp.measure.aria.keep` |
| C12 | `9 ▸` was a number about measurements under the photo, repeating the tab's count | §2.1's own sentence beside it | §2.1, §9, A2 |
| C13 | Double tap to zoom first clears the pick it was meant to help | `GestureClassifier` reports `Tap`, then `DoubleTap` | §1.2, §3, §3.1 row 13, §8.1 |
| C14 | `Drop` / `Restore` as a quick act contradicts how Drop works | `DROP_SHEET` opens the sheet (`SPS:984`); Drop and Restore are both STATE moves (`MarkLife.kt:278-298`) | §6, §10 |
| C15 | No rule for a reading that arrives with a sheet open or a finger dragging | §4.3 covered the keypad only | §3.1 row 20, §4.3 item 6 |
| C16 | Four-corner nudging cost three steps a corner; the merge order of `port63-quad` not fixed | `DESIGN-quad.md` §3.2; `SHAPE_FREE` / `SHAPE_BOX` already on `port63-quad` (`SurveyPrepEdit.kt:293-380` there) | §6, §8.2, §14 I2 and Q2 |
| C17 | Two things settled silently: whether H1's gold can be seen, and 1 · Lines' W and H boxes | His (a) and (c); `SPS:1812-1824` | §0, A6 |
| C18 | "Q2" meant two things; three overclaims | §15 against §14 and §16; the verifier on IM's toolbar; `refuse.sp.tap_measurement_first` read only by `fire()` (`SPS:613`) | §1.1 rows 1 and 12, §7, §12, §15 (A1-A6), §16 |
| C19 | I1 carried a lift it does not need: the keypad in the column shows the same 388 dp | 570 − 182 = 388; today's pad already stands in the column (`SPS:1867-1868`, `:1986`, `:1996`) | §2.3 E, §2.4, §5, §13, §14 I1 and I2, risks 6 and 10 |

**Changed in applying, each with its reason**

1. **C5's first test, as worded, is refuted by the code it is meant to keep.** "No plate's tap box of the held mark
   within 16 dp of any of its tabs" fails on today's hand-anchored plates: the width plate's drawn box ends 10.6 dp
   above the top edge and its tap box 4.1 dp above the `t` tab (`SurveyPrepTouch.clearance` is 6 dp; `tapOf` grows a
   19 dp plate to 32), and the height plate starts 10.4 dp right of the `r` tab. What keeps them apart today is
   `tabOrTag`, the nearer of the tab and the plate's centre. So what is pinned instead (§13) is what holds: no DRAWN
   plate overlaps a tab square, and a tap at the centre of the held mark's width plate and of its height plate is
   `Hit.Tag` (the finding's own second test, with the height added). One precision on the finding itself: in I1 a
   tap on the upper part of a mid-span plate would still have reached the figure (the plate's centre stands 6 units
   off the tab), the lower part going to the tab; from I4 the two share one point, and the tab wins the tie.
2. **C2: `▸` is the row's LAST slot, not the slot Select leaves.** The row is seven slots either way. Last is where
   I3 keeps it, so it does not move between builds, and with C1 applied nothing destructive stands over it.
3. **C6 and C7 together put Delete under Done in landscape** (Done at the head's right end, Delete last on the one
   act line directly below). So in landscape the act line ends 16 dp short of Done's left edge (§6), and there is
   no grip: the sheet opens whole, so there is nothing to pull.
4. **C15: "Fine move does not hold it back" needed an end.** A landed reading drops the hold (§3.1, row 18), and
   Fine move holds its item (C16), so a reading that lands while the pad is up ends Fine move as ✓ does and then
   moves on (§4.3, 6).
5. **C12 is decided, not asked.** `▸` carries no number. A2's options show it so; if he asks for the count in the
   chip it is one word in his answer.

**Found while confirming, and written into the design**

- `SurveyMeas.rowValue` and `SurveyChain.rowValue` have no reader but the row, so C1 deletes them with their tests;
  the Tape's, Line's and area's own figures are already on the photo, so nothing is lost.
- With the row's Delete gone, the 6 dp of dead space under it goes: the held state in I1 is ≈466 dp of photo, not
  ≈460.
- The code is drawn at `SurveyPrepDraw.kt:571-572` (C8 cited 568-569).
- No double buzz exists today; the failed check's is this design's own, and the refused reading's long buzz is told
  apart from it.
- `port63-quad` forks at `7c49835`, before H1 and F1; five source files, the literal counts and three tests changed
  on both sides, so its merge before I2 is a step with its own green run (§14).

---

## 19. I1a as built — the pure rules, beside what stands (16 Nov 2026)

Slice I1 is built in two commits. **I1a (this one) adds every pure rule I1 needs to `:pano`, with its tests, and changes
or deletes NOTHING that `:app` calls**: the only edited line of existing logic is `DimLayout.place`, whose body moved
into a private `lay` that both it and the new `placeShown` call (its 1,436 earlier tests are unchanged and green).
**I1b switches the screen over by calling what is listed here and deleting the old** (§13's "Deleted" rows for I1).
Nothing of I1a is on screen; `:app` is compiled only by CI and has not been touched.

Built on `port63-i1` at `3c377c3` (the phone's 0.3.341 plus the four-corner mark's pure models). **Line numbers below
are that commit's — and this commit's, since no `:app` file changed.** `SPS` = `SurveyPrepScreen.kt`, `SPD` =
`SurveyPrepDraw.kt`, `SP360` = `SurveyPrep360.kt`, `SPT` = `SurveyPrepTools.kt`, `SM` = `SurveyMeasure.kt`, all under
`APP/`. `:pano` after I1a: 106 test classes, 1,522 tests, 0 failures (before: 101 and 1,436).

### 19.1 New functions, and the `:app` call site each is meant to replace

**`Pick` (new file `PANO/Pick.kt`; `PickTest`, 40 tests — one per row of §3.1, named by its row)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `Pick.State` | `data class State(picked: String? = null, held: Boolean = false, gold: String? = null)`; `Pick.NONE` | the two states `sel` (`SPS:299`) and `active` (`SPS:300`); `SpSel.part` stays as the nudge's part |
| `Pick.Scene` | `class Scene(prep, stage: Int?, step: String, ab: (String) -> DoubleArray)` | built where `prep`, `quoteStage`, `mode` and `ab` (`SPS:389`) are in scope |
| `Pick.Out` | `state, pad: Pad, refused: MeasureFlow.Refused?, options, nudge: String?, finished: Finished?, stay, byItself, waits, zoom` | what each handler below then does; `Pad` = `KEEP / OPEN / SHUT_STORE / SHUT_DROP` drives `padOpen` (`SPS:308`) and `commitPad` (`SPS:591`) |
| `Pick.mayHold` | `(sc: Scene, id: String): Boolean` | the `tabs = …editable…` of `SPS:3331`, and the locked / phase checks at the head of every drag |
| `Pick.goldOk` | `(sc: Scene): Boolean` | `mode == StepRoute.MEASURE && …` and `MeasureFlow.canRead(quoteStage)` wherever `active` is set (`SPS:492`, `553`, `566`) |
| `Pick.settle` | `(sc: Scene, st: State): State` | the stage-moved effect `SPS:902-908` (its line 907) |
| `Pick.turnedGold` | `(before: State, after: State): Boolean` | where `sayCheck` (`SPS:533`) and, new, `LaserChip.gold` are asked |
| `Pick.body` (rows 1, 2) | `(sc, st, id: String): Out` | `selectMark` `SPS:760-766`, `grabbed` `SPS:769-782`, `markTap` `SPS:1169-1176`, `selectChain` `SPS:1121-1128`, `selectMeas` `SPS:1131-1138` |
| `Pick.longPress` (row 3) | `(sc, st, id: String): Out` | the `LongPress` branch `SPS:3183` (opens today's `ctx` menu until I2) |
| `Pick.figure` (rows 4-6) | `(sc, st, code: String): Out` | `figureTap` `SPS:1147-1163` |
| `Pick.options` (row 7) | `(st): Out` | I2 (the code chip, `⋯`); until then the held row's label, `SPS:1891` |
| `Pick.handle` (row 8) | `(st, part: String): Out` | the grab of a tab with no drag — `sel.part`, read by the row at `SPS:1870` |
| `Pick.handleId` | `(st): String?` | the `selId` handed to `SurveyPrepTouch.hit` at `SPS:2794` (and the `null` at `SPS:2746`) |
| `Pick.tap` | `(sc, st, hit: SurveyPrepTouch.Hit?, line: String? = null): Out` | `hitMarks` `SPS:2780-2825` with `hitChain` / `hitMeas` (`SPS:3072-3076`), and `measureTap` `SPS:3026-3032` |
| `Pick.drag` (row 9) | `(sc, st, on: String?): Drag` — `MOVE / PAN / LOCKED / READ_ONLY`; `Pick.BODY_SLOP_DP = 8.0` | the `Down` branch that grabs on press, `SPS:3053-3078`, and `val measuring` `SPS:2996`; `Pick.dragged(st)` is row 9's no-change |
| `Pick.empty` (rows 10-12) | `(st): Out` | `tapAt` `SPS:3020-3022` when no tool is armed; the `else -> Unit` of `SPS:3030` |
| `Pick.emptied`, `Pick.doubleTap` (row 13) | `(before: State, now: Long): Emptied`; `(sc, st, first: Emptied?, now: Long): Out` | slice I4, the `DoubleTap` branch `SPS:3170` |
| `Pick.placed` (row 14) | `(sc, id: String): Out` | `SPS:815` (`placeMark`), `837` (`place360`), `856-857` (`finishChain`), `1208` (`endDrag`), `1231` (`areaTap`) |
| `Pick.duplicated` (row 15) | `(sc, copy: String): Out` | `SPS:1092`, `1097`, `1102` |
| `Pick.shaped` (row 16) | `(sc, st, id: String): Out` | I2 / Q2 (`Fine move`, `Four corners`, `Rectangle`) |
| `Pick.locked` (row 17) | `(sc, st, id: String): Out` | `toggleLock` `SPS:1009` |
| `Pick.landed` (rows 18-20), `Pick.released` | `(sc, st, code: String, busy: Boolean, typed: Boolean = false): Out`; `(sc, st, code): Out` | the `moveOn` half of `reading` `SPS:565-570` — asked through `Landing`, below |
| `Pick.next` (rows 21, 22) | `(sc, st, face: String): Out` | `barStep` `SPS:1184-1194`, `walkOn` `SPS:551-556`, `measureAt` `SPS:538-543` |
| `Pick.finishedText` | `(tx, sc, face: String, f: Finished): String` | the bar's `Kind.DONE` line (`MeasureFlow.onFace`, `SPS:2009`), now said by `say` |
| `Pick.undone` (row 23) | `(sc, st): Out` | `SPS:486-493` in `undo` |
| `Pick.deleted` (row 24) | `(st, id: String): Out` | `deleteMark` `SPS:951` |
| `Pick.tab` (rows 25, 26) | `(st, from: String, to: String): Out` | `showTab` `SPS:1272-1287` (`MeasureFlow.move`, `SPS:1275`) |
| `Pick.step` (rows 25, 26, 28) | `(st, from, to, face, ask: PhaseTools.Ask): Out` | `setMode` `SPS:1288-1311` (`MeasureFlow.move`, `SPS:1295`) |
| `Pick.handles` | `(st, id: String): Boolean` | `ends = …` and `tabs = …` handed to `SurveyPrepDraw.Marks`, `SPS:3328`, `3331` |
| `Pick.trash` | `(sc, st, toolArmed: Boolean): Boolean` | the disc's press `SPS:2946` and its drawing `SPS:3342` |
| `Pick.row` | `(sc, st): Row?` — `Row(sheet, nudges, padlock)` | the three rows of `markPanel`, `SPS:1868-1967`: the value texts (`SPS:1931`, `1955`) and the Deletes with `SpDeleteGap` (`SPS:1909-1913`, `1937-1941`, `1961-1965`) go |

**`Landing` (new file `PANO/Landing.kt`; `LandingTest`, 9 tests)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `Landing.route` | `(shot: SurveyRef.Shot?, sc: Pick.Scene, st: Pick.State, mm: Int, now: Long): Route` — `Ref(s, k)` / `Gold(code)` / `Refused(text: Msg, haptic = LONG, stays = true)` | `disto.onReading`'s `when`, `SPS:627-646` |
| `Landing.after` | `(sc, st, code: String, busy: Boolean): After` — `state, pad, haptic: Haptic?, note: Msg?, ring: String?, byItself, waits` | `SPS:640-642` (`dropTyped`, `reading`, the one haptic) and `sayCheck` `SPS:571` |
| `Landing.released` | `(sc, st, code: String): After` | new: asked when the Mark sheet (`markSheet`, `SPS:787`), the More sheet or the menu closes, and when the last finger lifts (`photoBusy`, `SPS:353`) |
| `Landing.keyed` | `(sc, st, code: String): After` | the pad's `onNext`, `SPS:1986`, when `MeasurePad.commit` wrote a value (else `Pick.next`) |
| `Landing.Haptic`, `Landing.RING_MS` | `TICK / DOUBLE / LONG`; `1000L` | `HapticFeedbackType.TextHandleMove` at `SPS:642`; the ring is new |

A `Refused` whose `stays` is true keeps its note until the next touch: `say` (`SPS:367-368`) needs a sibling that does
not start the 2.6 s timer, cleared by the gesture loop's first `Down`.

**`LaserChip` (new file `PANO/LaserChip.kt`; `LaserChipTest`, 7 tests)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `LaserChip.Link`, `look`, `shown`, `ready`, `label`, `TEXT`, `WIDTH_DP` | `enum Link { OFF, SCANNING, CONNECTING, READY }` (= `DistoClient.State` by name); `look(link): Look`; `shown(stage): Boolean`; `ready(link): Boolean`; `label(tx, link): String` | the chip is new, in the top bar between the title and ↶; `ready` feeds `PhotoFigures`' `ready` |
| `LaserChip.Mem`, `Step` | `data class Mem(startedAt: Long?, asked: Boolean, wasReady: Boolean)`; `class Step(mem, start, askPermission, say: Msg?)` | one `remember`ed `Mem` beside `distoState`, `SPS:519` |
| `LaserChip.gold`, `opened` | `(mem, link, permitted: Boolean, stage: Int?, now: Long): Step` | `fire()` `SPS:610-615` and `distoGo()` `SPS:603-609` are DELETED from survey prep (`fireRef`, `SPS:1051`, keeps its own until I4); `opened` in a `LaunchedEffect(Unit)` |
| `LaserChip.tap` | `(mem, link, permitted, now): Step` | the chip's click; `askBle.launch` at `SPS:605` moves here |
| `LaserChip.permission` | `(mem, granted: Boolean, now): Step` | the launcher's result, `SPS:525-527` |
| `LaserChip.state` | `(mem, link, note: Msg?): Step` | `disto.onState`, `SPS:625` (`if (n != null) say(n(tx))` becomes `step.say?.let { say(it(tx)) }`) |

**The three steps (`StepRoute`, `PhaseTools`; `OneStepTest`, 11 tests)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `StepRoute.LINES / MARK / PANO`, `ROUTE` | `const`s; `val ROUTE = listOf("lines", "mark", "360")` | `StepRoute.STEPS` and every `"mark"`, `"lines"`, `"360"`, `StepRoute.MEASURE` literal in `SPS` |
| `StepRoute.routeName`, `routeIndex`, `routeLabel`, `routeOf` | `(tx, key)`, `(mode): Int`, `(tx, i: Int)`, `(mode): String` | `stepName` `SPS:1570`, `stepIndex` `SPS:1536`, `1547`, `label` `SPS:1551` |
| `PhaseTools.routeTool`, `routeSteps` | `(step): Tool?`; `(stage): List<String>` | `prepSteps` at `SPS:1291`, `1374`, `1546` |
| `PhaseTools.routeMode` | `(mode, stage, markable: () -> Boolean): String` | `prepMode` at `SPS:398` |
| `PhaseTools.routeAsk`, `Ask`, `routeRefusal` | `(step, stage, markable): Ask` — `OPEN / HIDDEN / LINES_OPEN`; `(tx): String` | the two guards at the head of `setMode`, `SPS:1291-1292` |
| `PhaseTools.holds` | `(stage: Int?): Boolean` | new (see 19.3, decision 3) |
| `StepRoute.toolRowDp`, `keypadDp`, `heldRowDp`, `Under`, `underDp`, `underMark`, `markPhotoDp`, `landUnderDp`, `landFits` | `(land): Int` x 3; `enum Under { NOTHING, TOOLS, HELD, KEYPAD }`; `underMark(toolRow, held, keypad): Under` | which of the rows `markPanel` draws, `SPS:1866-1868`, `1976-1997`; `measurePanel` `SPS:2006-2019` and its dispatch at `SPS:2188`, `2217` are deleted; the pad's height at `SM:212` gains the 6 dp the bar's padding gave |

**The row and its tools (`SurveyPrepPalette`; in `OneStepTest`)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `SurveyPrepPalette.afterPlaced`, `armed` | `(tool, keep: Boolean = false): String`; `(tool): Boolean` | after each placement (`SPS:815`, `837`, `1208`, `1231`): `toolSet = SurveyPrepPalette.afterPlaced(tool)`; `armed` for every `tool == SurveyPrepPalette.SEL` test (`SPS:2946`, `3072`, `3328`, `3342`) |
| `SurveyPrepPalette.row`, `RowKind`, `RowSlot`, `rowOn`, `NEXT_GLYPH` | `(kind, tools = offered()): List<RowSlot>`; `enum RowKind { TOOL, TYPE, MORE, NEXT }`; `(slot, kind, tool): Boolean` | `slots`, `SlotKind`, `isOn` in `SpPalette`, `SPT:104-147`; `drawSelectIcon`, `SPT:393`, goes |
| `SurveyPrepPalette.nextSlot`, `NextSlot` | `(tx, prep, face, gold: String?, stage, step, ab): NextSlot` — `shown`, `label` | the bar's `›`, `SM:177` / `SPS:1983`, `2014` |

**No photo estimate (`PhotoFigures` new, `MarkDims`, `DimLayout`, `SurveyMeas`, `SurveyChain`, `MeasureFlow`, `MeasureText`, `SurveyRef`; `PhotoFiguresTest` 16 tests, two more in `DimLayoutTest`, one in `SurveyPrepTouchTest`)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `PhotoFigures.ofMark`, `Figure`, `Look` | `(tx, actual, s, e, a, b, picked: Boolean, gold: String?, live: String? = null, ready: Boolean = true): List<Figure>`; `Look { READ, ASK, GOLD }` | the rule itself; asked by the two below |
| `PhotoFigures.onFace` | `(tx, prep, s, a, b, pick: Pick.State, live, ready): List<Pair<Mark, List<Figure>>>` | for a test or a reader that wants the figures without a canvas |
| `PhotoFigures.layout` | `(tx, prep, s, a, b, pick, toPx, u, dp, textW, live = null, ready = true, free = { false }): List<DimLayout.Mark>` | the `laid` list, `SPD:942-948` |
| `DimLayout.markShown` | `(tx, actual, s, e, a, b, picked, held, gold, toPx, u, dp, textW, live = null, free = false, ready = true): Mark` | `DimLayout.mark`, `SPD:947` |
| `DimLayout.placeShown` | `(marks, width, height, keep, u, dp, times = 0.0): Out` | `DimLayout.place(…, o.scope, …)`, `SPD:950`; `Marks.scope` (`SPD:236`), `figScope` (`SPS:3303`), `allFigs` (`SPS:303`) and the `all` button (`SPS:3463-3470`) go |
| `MarkDims.read`, `plate`, `figureText`, `ASK_TEXT`, `WAIT_GLYPH`, `ASK_INK` | `read(actual, s, e, d: Dim, a, b): Value`; `plate(state, gold): Style`; `figureText(v, role, gold, ready = true, name: String? = null): String` | `MarkDims.style(f.state, f.active)` at `SPD:1023` becomes `MarkDims.plate(…)`; `value`, `shown`, `style` stay for the saved pictures until M3 |
| `MarkDims.gross`, `guarded`, `guard`, `GROSS_OVER`, `GROSS_UNDER` | `gross(read, drawn, inPlane): Boolean`; `guarded(role): Boolean`; `guard(actual, s, e, d, a, b): Boolean` | inside `read`; `check` / `photoCheck` stay for the old path |
| `MeasureFlow.flagged`, `guardText` | `(prep, code, ab): Boolean`; `(tx, prep, code, ab): String?` | `sayCheck`, `SPS:533-536` (`checkEst` + `MeasureText.photoSays`) |
| `MeasureText.checkReading`, `on360` | `(tx): String`; `(tx, mm: Int): String` | through the two above and `Landing.route` |
| `PhotoFigures.line`, `Tag`, `DRAFT_TAG` | `(m: Meas, actual, pick, ready = true): Tag` — `text, key: String?, gold, colour: Int?` | `SurveyMeas.lineTag` + the glyph + `figureTag`, `SPD:747-757`; a draft (`SPD:695-697`) draws `DRAFT_TAG` |
| `PhotoFigures.chainSeg`, `chainTotal` | `(c, v: Vals, i: Int, pick, ready = true): Tag?`; `(tx, c, v, pick, ready = true): Tag` | `SPD:888-894` and `SPD:896-906`; a chain being drawn (`SPD:837-838`, the `≈` at `SPD:889`) draws no figure |
| `PhotoFigures.line360`, `chainSeg360`, `chainTotal360` | `(m, actual): String`; `(v, i): Pair<String, Int>?`; `(tx, code, v): String` | `SP360:1080-1083`, `SP360:1180-1182`, `SP360:1186` |
| `SurveyMeas.shownTag`, `tagTaps` | `(code: String?, kind, reading: Double?, ask: Boolean): String`; `(reading, ask): Boolean` | under `PhotoFigures.line` |
| `SurveyChain.segShown`, `totalShown` | `(v, i, ask): Pair<String, Int>?`; `(tx, code, v, ask): String` | under `PhotoFigures.chainSeg` / `chainTotal` |
| `SurveyRef.shownOnRoute` | `(tx, s, shown: Boolean): String` | `SurveyRef.shownSaid`, `SPS:1048` |
| `MeasureFlow.tabLeft` (unchanged) | `(prep, s, stage, a, b): Int` | already the tabs' count in EVERY step, `SPS:1522` — see 19.3, 9 |

**Texts (English first; `mr-pending.tsv` 27 → 34):** `sp.laser.off`, `sp.laser.ready`, `sp.laser.on_360_x`,
`sp.measure.aria.next_x`, `sp.measure.aria.keep`, `sp.reference_shown_mark` as §12 words them, and
`sp.measure.check_reading` = "This reading does not match the mark. Shoot again, or ▸ to keep it." No key is deleted
in I1a: §12's "Deleted" keys and `sp.measure.photo_says_x` still have their readers on the screen and go with them in I1b.

### 19.2 The order the screen calls them in (I1b)

- **A tap on the photo, no tool armed:** `val o = Pick.tap(sc, pick, hit, line)`; then the pad as `o.pad` says
  (`SHUT_STORE`: `commitPad()` then shut — NOT before asking `Pick`, or a tap on the gold plate would store half a
  figure); `pick = o.state`; say `o.refused`; if `Pick.turnedGold(before, o.state)`: `LaserChip.gold(…)` and
  `MeasureFlow.guardText`. A press does nothing until it lifts unless `Pick.drag(sc, pick, id) == MOVE`.
- **A reading:** `Landing.route` → for `Gold(code)`: write it (`reading(code, v)`, the one place), then
  `Landing.after(sc, pick, code, busy)` where `busy` = a sheet or the menu is open, or `photoBusy`; apply
  `state`, `pad` (drop the typed digits, shut), `haptic`, `note`, `ring`; if `byItself`, `MeasureFlow.panTo`; if
  `waits`, keep `code` and ask `Landing.released` on close / lift.
- **Next ▸ on the keypad:** `MeasurePad.commit` → a value: write it, `Landing.keyed`; nothing written: `Pick.next`.
- **`sc.step`** is `PhaseTools.routeMode(modeSet, quoteStage) { … }`; `Pick.settle` runs where `SPS:902` runs.

### 19.3 Where the design was not exact enough, and what was decided

1. **Rule 5's "the side as the mark is drawn"** is read as the mark's SIZE: `w`, `h`, a four-corner mark's sides and
   diagonal (`MarkDims.guarded`). Position figures are not guarded: a door drawn 300 mm from a corner that is really
   90 mm away would keep its `!`, stop the walk and double-buzz at every door. One line to widen if Amit wants it (A8).
2. **The new sentence** (§18 gives no words): "This reading does not match the mark. Shoot again, or ▸ to keep it." It
   names `▸` because a failed reading no longer moves on, and `▸` is the way out.
3. **§10's "`PhaseTools.editable` decides who can be held" would let a mark born Vendor added be dragged at Client
   approved** — `editable` answers true there, as the prototype's code does, and until now it could not be reached
   because those phases had no 2 · Mark. So `PhaseTools.holds(stage)` (the prototype's own `mark` row) is asked first:
   at Estimation and Client approved 2 · Mark is the view and NOTHING is held, exactly as 3 · Measure left it.
4. **Every reading thrown away is felt and its note stays** — nothing gold (§4.4), and also on the 360, after Survey
   and a reference box that was left. §4.4 names the first only; one rule for "a reading thrown away must be felt".
5. **A tap on the photo shuts the keypad and stores** (§5), in every row but row 5 — a tap on another figure
   included: the second figure is then gold and the keypad is one more tap. Next ▸ is the way to type along a wall.
6. **Row 13 (the double tap) is built now** though the gesture is I4's, because the table is the specification.
7. **A chain's total the laser gives is shown** ("FK1 Σ 2678 laser"): it is the room's own W, L or H, a reading by
   rule 7, not an estimate. A total that is only the sum of its segments, and a derived segment, are not shown; while
   the chain is picked each is a `?`, since it still takes a reading.
8. **A Line's or an area's tag takes a tap only when it shows a figure or `?`**; the code alone is not a tap target
   (a tap on the Line's body picks it, which is what puts the `?` there). **A Line being pulled and an area being
   tapped show no figure at all** — their length and m² are the photo's; rule 3 names only plotted ones. The Tape's
   draft keeps its figure, with the Tape (rule 4).
9. **"The tabs' counts show in Mark" needs nothing new:** `MeasureFlow.tabLeft` takes no step and `SPS:1522` already
   draws it in every step (§2.1 and §9 say "today in 3 · Measure only"; the code at `3c377c3` says otherwise).
   `OneStepTest` pins that the rule names no step.
10. **§18 rule 6 against `MarkDims.asked`'s own note:** a mark not in the room shows NO figure, a reading an earlier
    build left on it included. Row 6's "figure of a mark not in the room" can then no longer be tapped; the row is
    kept and tested, for a key that arrives any other way.
    **(SUPERSEDED for a Client wish 15 Dec 2026, §33.4: a wish shows the size given to it, w19; a mark a vendor
    added still shows none.)**
11. **A gold `⊥` chip carries its name** (§2.2) with the reading or `?` after it: "▶⊥ reveal depth ?". `markShown`
    and `PhotoFigures` therefore take a `Tx`.
12. **The four-corner mark's closing check** (`sp.measure.sides_say_x`, "The other sides make the bottom side ≈2466
    mm") quotes a figure nobody measured. `guardText` says the no-number sentence for it too. No such mark can exist
    yet (its menu row is off); slice Q2 owns its words.
13. **`▸` with a figure gold** goes to the FACE's next unread figure (row 21, `MeasureWalk.next`), not first to the
    same item's as a landed reading does (row 18): a figure skipped inside a mark comes round at the end of the wall.
14. **The hollow `▶`** is the glyph `▷` (`MarkDims.WAIT_GLYPH`), from `LaserChip.ready`.
15. **Landscape's held row** is taken as 34 dp (`StepRouteTest`'s own "about 34"); portrait's as §2.4's 48.
16. **No `:pano` function or test is deleted in I1a** — `MeasureBarLayout`, `MeasureFlow.Bar / onFace / onItem / move`,
    `SurveyMeas.rowValue`, `SurveyChain.rowValue`, `DeleteGuard`'s row clearances, `SurveyPrepPalette.slots`,
    `StepRoute.MEASURE` and their tests all have `:app` callers at this commit. They go in I1b with those callers;
    after deleting each, grep `:app` AND `:camera`.

---

## 20. I1b as built — the screen switched over (23 Nov 2026)

I1b is the third commit of slice I1 on `port63-i1`, over I1c (`4311e1e`) over I1a (`2b0f7bf`) over `main` (`3c377c3`,
Play 0.3.345). It makes survey prep CALL the pure rules of §19 and §21 and DELETES what they replace (§13's "Deleted"
rows for I1). `:app` holds no rule of its own for any of it: who is picked, held or gold, where a reading goes, what
the chip, the bar, the tool row and the photo show are `:pano`'s answers, and the screen applies them.

**What was checked, and what was not.** `:pano` after I1b: 107 test classes, 1,518 tests, 0 failures (after I1c: 109
and 1,549 — the 31 fewer are the deleted rules' own tests: `MeasureBarLayoutTest` 6, `OnFaceTest` 4, `MeasureFlowTest`
14, `MeasureTextTest` 5, one each of `DeleteGuardTest`, `MeasureScreenTest` and `StepRouteTest`, less one new
`SaveStayTest`). `:app` is compiled only by CI. In this container it was TYPE-CHECKED against stand-ins: kotlinc 2.0.21
(from `~/.gradle`), the real `:pano` classes, and hand-written stubs of the Compose and Android APIs, compiling
`SurveyPrepScreen.kt`, `SurveyPrepDraw.kt`, `SurveyPrep360.kt`, `SurveyPrepTools.kt`, `SurveyMeasure.kt`, `MarkSheet.kt`,
`SurveyPlanScreen.kt` and `SurveyPrepLocks.kt` together, and the same eight files of `4311e1e` against `4311e1e`'s
`:pano` with the same stubs. `SurveyPrepScreen.kt`, `SurveyPrepDraw.kt` and `SurveyMeasure.kt` have NO error at all;
every error left (235 now, 247 before) is in the other five files, in lines this commit did not write, and is a stub
gap (a Compose overload the stubs lack — `Modifier.size(w, h)`, `DrawScope.drawRect(style =)`, `Color(r, g, b, a)`,
`Path`); no kind of error grew. `MainActivity.kt` was NOT type-checked (it reaches most of the app); its two changed
call sites were read against the dialog's new parameters. Nothing has been seen on a phone.

### 20.1 What the phone shows, state by state (Survey, unless said)

- **Opening a face (P1).** A face whose four lines are all placed by hand and close (`PhaseTools.linesSet`) opens on
  **2 · Mark**; any other face on **1 · Lines**. A face tab does the same; the open face's own tab changes nothing
  (Pick row 26); the Plan keeps its step; 3 · 360 stays on 3 · 360. 2 · Mark on a face whose lines do not close is
  refused in the words it always was, and nothing changes.
- **The strip is three steps**, `1 · Lines`, `2 · Mark`, `3 · 360` (`StepRoute.ROUTE`, `routeSteps` per phase). There
  is no 3 · Measure, no measure bar, no figure box, no ‹ ›, no on-screen D2 and no `all` button.
- **2 · Mark, nothing picked.** Every mark's CODE on its box (it names the mark), and every figure of every mark that
  has been READ — its size and its position, the `⊥` depth included — as the number alone, laid along its own
  dimension: a width plate level on its width line, a height plate turned up its height line, a Line's or a Tape's
  figure turned to the line and breaking it, never upside down (P3, P4, P5; `PhotoFigures.layout`,
  `DimLayout.placeShown`). An unread figure shows NOTHING. No photo estimate anywhere, on the photo or the 360 (§18).
  A Line, an area, a Tape and a chain carry no code on the photo.
- **A tap on a mark (or a Line, a Tape's band, an area, a chain): picked and HELD** (Pick rows 1 and 2): its unread
  figures show a quiet `?`, and at Survey its first unread figure is **gold** — `▶ ?` on a gold plate over a dark
  casing — unless one of its figures already was. Its handles show. Under the photo the TOOL ROW gives way to the HELD
  ROW (`StepRoute.underMark`): the mark's label (a tap opens its Mark sheet), its nudges and its padlock; for a Line,
  an area, a Tape or a chain its code (the one place a code is shown, P4) and its padlock. No value and no Delete in
  any row. A second tap keeps the gold he chose.
- **Only the held item moves** (`Pick.drag`): a tab resizes from the first pixel; the body moves once the finger is
  `Pick.BODY_SLOP_DP` (8 dp) away. A drag on anything else pans. A locked item or one the phase holds read-only is
  picked, never held, and a drag on it says why.
- **The trash disc shows only while an item is held and no tool is armed** (`Pick.trash`), and it deletes the held item
  only (Pick row 24). The long-press menu keeps its Delete. A delete is one undo step, as before.
- **A tap on a figure** turns it gold (its owner picked, held only if it already was); a tap on the GOLD figure opens
  the KEYPAD in the tool row's place (`Under.KEYPAD`). Its Next ▸ stores what was typed (`Landing.keyed`) or moves on
  (`Pick.next`). Any other tap on the photo stores what was typed and shuts the keypad.
- **The laser.** The chip in the top bar (`LaserChip`, shown in the phases that take readings): grey "Laser not
  connected · tap to connect" (a tap starts the link and asks for Bluetooth once), connecting, gold "D2 connected ·
  press the meter's own button to read". A figure turning gold starts the link by itself (`LaserChip.gold`). A reading
  from the meter's own button goes to the gold figure (`Landing.route`): one light tick when it lands and passes, two
  when it fails the check (`1234!`, the gold stays, "This reading does not match the mark. Shoot again, or ▸ to keep
  it."), one strong buzz when it is thrown away (nothing gold, the 360, after Survey), whose note stays until the next
  touch. The plate it landed on carries a gold ring for a second. After a pass the gold moves on by itself to the next
  unread figure on the wall, the handles go, and the photo pans to it if it is off screen. A reading that lands while a
  sheet is open or a finger is on a grab waits, and moves on when the sheet closes or the finger lifts.
- **The tool row's last slot is `▸`** (`SurveyPrepPalette.nextSlot`): the next figure to measure on the wall, or, while
  a figure is gold and nothing is left, "keep this reading". There is no Select slot: with a type armed, a tap places
  it, and the tool lets go after one placement (`afterPlaced`); the new item is picked, held and its first figure gold.
- **✓ Save saves and STAYS (P2).** On a kept capture a press does, once each: the read-back save, the as-is upload
  queued, the room size kept, the survey pictures rewritten (one press at a time — a `Mutex` in `MainActivity`). The
  screen stays on the same face, step and zoom, and the bar says "Survey prep saved — writing its pictures…", then
  "… · 6 pictures in the room folder" or why not, until the next change. On a NEW capture a press is the read-back save
  alone and the bar says the autosave's line; ← files the capture, as before, and then queues the upload the press
  held back, once (`SaveStay.Flow.NEW`). Only ← leaves. **Since port 63 P2N (§23.1) a NEW capture's first press files
  it, once, and stays, and it is a kept capture's screen from that answer on.**
- **Estimation and Client approved.** 2 · Mark is the view: nothing is held, nothing is gold, figures are the READ ones
  only; the phase's refusals are as before.

### 20.2 What was deleted

From `:app`: the measure bar `SpMeasureBar` and its arrows, `measurePanel` and its dispatch, the 3 · Measure step and
every branch for it (`measureHit`, the measure-mode taps), `fire()` and `distoGo()` (the on-screen D2 of survey prep;
1 · Lines' reference box keeps its own D2, `fireRef`, until I4), the row Delete buttons and `SpDeleteGap` with their
colours and heights, the row values, the Select slot and its icon (`drawSelectIcon`), the sticky tool, the `all`
button and `figScope` / `allFigs`, `figureTag`, the old plate layout call, the photo estimate on every screen path, and
`onDone` (its body is the kept capture's `onSaved`, its NEW-capture use is `onCancel`).

From `:pano` (each with its tests, where it had any): `MeasureBarLayout` (file); `StepRoute.MEASURE`, `STEPS`,
`stepName`, `label`, `stepIndex`, `measureBarDp`; `PhaseTools.toolOf`, `stepShown`, `steps`, `modeFor`, `prepSteps`,
`prepMode`; `MeasureFlow.Bar`, `Kind`, `onFace`, `onItem`, `Move`, `move`, `body`, `own`, `value`, `checkEst`,
`checkText`; `MeasureText.label`, `Cell`, `cell`, `progress`, `nextFace`, `photoSays`, `sidesSay`; `DeleteGuard.rowGapDp`,
`rowClearDp`, `rowPadDp`, `rowToBarDp`, `clearOfD2Dp`, `rowToPaletteDp`, `clearOfPaletteDp`; `SurveyMeas.rowValue`;
`SurveyChain.rowValue`; `SurveyPrepPalette.SlotKind`, `Slot`, `slots`, `isOn`; `DimLayout.Scope`, `shows`, `place`;
`SurveyRef.shownSaid`.

Keys (from both tables, from `mr-pending.tsv` where listed, and `index.tsv` regenerated): `sp.measure.all`,
`sp.measure.aria.all`, `sp.measure.aria.previous`, `sp.measure.aria.skip`, `sp.measure.aria.type`, `sp.measure.x_of_x`,
`sp.measure.next_face_x`, `sp.measure.photo_says_x`, `sp.measure.sides_say_x`, `sp.reference_shown_measure`,
`refuse.sp.tap_measurement_first`, `common.select`, `sp.tape_x_mm` and `sp.x_x_mark_x` — the fourteen whose last
reader this commit deleted (found by diffing the keys with no reader at `4311e1e` against now; the 658 accessors that
had no reader before are untouched). 1,931 keys; `mr-pending.tsv` 34 → 24 keys (ten of the fourteen were pending); `unkeyed.tsv` stays empty.

### 20.3 Departures, and why

1. **`DimLayout.mark` and the level-plate rule (`DimLayout.placeBy`) stay, with no production caller.** The cases
   of `DimLayoutTest`, `RectanglePinTest` and `TurnedLabelsTest` pin the placing rule through them, case by case and
   in the old scopes; the scopes went to a test helper (`OldPlace`) and `placeBy` is `internal`. Deleting them would
   delete the evidence that `placeShown` keeps every level plate where it was.
2. **`MeasureText.sidesSay` and its key went too** — the four-corner closing check's sentence (Q1), which carried the
   photo's `≈` figure and so cannot be said under §18. Q2 needs a sentence of its own for that check; none is written.
3. **A locked item cannot be held, so its padlock is not in a row.** Unlocking is the long-press menu's Unlock (as the
   held row needs a held item, Pick row 17). One tap more than 0.3.345 for a locked mark. **Reversed by the review
   (§22, finding 1): the picked item's row is drawn held or not, and a locked item's padlock is in it again.**
4. **A double tap is still two taps** until I4 brings the zoom (Pick row 13 is built and not called).
5. **A NEW capture's Save says the autosave's line**, not "writing its pictures…": it writes none (`SaveStay.saved(…,
   pictures = false)`), and a line waiting for an answer that never comes would stay for ever. **Amended by the review
   (§22, finding 2): it now says "Survey prep saved — the capture is filed when you go back".**
6. **The haptics are played as pulses** (`Landing.pulses`: one light tick, two light ticks 140 ms apart, one strong
   buzz), because Compose's haptic API has only two kinds; the double is a second light tick, not a distinct effect.
7. **The tests that pinned `:app` lines were moved, not loosened**: every source pin that named a deleted line now
   names the line that replaced it (`PhaseToolsTest`, `BodyMoveTest`, `PaletteTest`, `MarkSheetTest`, `QuadMeetsF1Test`,
   `FeaturesTest`, `DeleteGuardTest`, `MastersTest`), and `DESIGN-quad` §10 note 6 says that `sayCheck`'s two lines are
   gone and that the plates are now `PhotoFigures.layout`.
8. Carried from I1c (§21.3) unchanged: "lines set" means placed by hand AND closing (an older capture marked without
   ever touching its guessed lines opens on 1 · Lines once); the NEW-capture flow above; `Σ` kept on a chain total;
   the held mark's height plate turned; plates kept apart by their turned rectangles.

### 20.4 Three things for Amit to look at first, on the phone

1. **Open a wall whose lines are set, and one whose are not** — the first opens on 2 · Mark, the second on 1 · Lines —
   then press ✓ Save on a kept capture: it stays, and the bar says the pictures were written.
2. **Unpicked marks show every READ figure as a number along its line, and nothing else** — no code on a Line, no `≈`,
   no `mm`; slanting Lines' figures lie along them. Check that plates on a busy wall do not overlap.
3. **Laser walk**: tap a window, press the meter's button — one tick, the gold `▶ ?` moves to the next figure on its
   own, and the thumb resting on the photo moves nothing; then a bad reading — two ticks, `!`, the gold stays.

## 21. Amit's five points from 0.3.345 (23 Nov 2026)

Build 0.3.345 is 0.3.341's screen (1 · Lines, 2 · Mark, 3 · Measure, the measure bar, photo estimates) on Play. Amit
used it and sent five points. **They override §18 rule 2 and anything else they touch.** Slice I1c (this section) is
their PURE half, in `:pano` with tests, added on top of I1a (§19) and still changing nothing `:app` calls; I1b
switches the screen over to I1a's and I1c's rules together.

### 21.1 His words, verbatim

- **(P1)** "every time i open a foto, it always start from 1 - lines. its annoying. once lines are set, I dont want this
  as default screen but i should be able to change line later on as well if required."
- **(P2)** "Click on save always take me out to room foto. its annoying."
- **(P3)** "When a mark type window is selected, then only its different  measurements are visible. its also annoying. i
  want to see all measurements in its units always visible."
- **(P4)** "Measurements on any mark type alwyas show FM1 , 2 etc. it cosumes lot of space on line."
- **(P5)** "no way to set alignment of measurements  to line direction.  its always  horizontal which overlaps on other
  measurements."

### 21.2 Claude's reading

- **P1 — open on Mark once the lines are set.** Survey prep opens a face on 2 · Mark when that face's four lines are set,
  and on 1 · Lines only when they are not; the same rule when he switches face tab; 1 · Lines stays one tap away on the
  strip whenever he wants to change a line.
- **P2 — ✓ Save saves and stays.** Everything a save does today happens — the read-back save, the as-is upload queued,
  the room size kept, the saved survey pictures rewritten, the result said — but survey prep stays open on the same face,
  step and zoom, and the bar's saved state says it was saved; only ← leaves. Save's rule (all six surfaces bounded) is
  unchanged. Every effect happens exactly once a press; ← after a save neither loses nor repeats anything.
- **P3 — every read figure of every mark, always.** Every mark shows every figure that has been read — its size AND its
  position (from the corner, from the floor or ceiling, a Beam's drop, the `⊥` depth) — picked or not. This amends §18
  rule 2 (which showed a mark that is not picked only its read SIZE) and keeps §18's heart: no photo estimate anywhere,
  so an unread figure shows NOTHING on a mark that is not picked, and a quiet `?` only on the picked mark; the one being
  measured stays H1's gold `▶ ?`. A Line's, area's and chain's read figure likewise always. There is no `all` button.
- **P4 — a figure's label is the number alone.** A Line's, an area's, a Tape's and a chain's label drops its code
  (`F-M1`, `F-T1`, `FK1`) and its unit (`mm`): `1234`, not `F-M1 1234 mm`. An area's m² is not shown (§18 rule 3); its
  read perimeter is the number alone. The item's code is shown only where the item is NAMED — the picked item's own
  label (its row in I1, its chip from I2), never on the line. A mark's plates already carry the number alone. A mark's
  CODE (FW1) on its box stays: it names the mark, it is no measurement.
- **P5 — every figure runs along its dimension.** A Line's and a Tape's label is turned to the line's own angle, centred
  on it and breaking it, as ImageMeter draws a length — never upside down (folded into −90° … +90°; a line within a few
  degrees of upright reads bottom to top, as a turned height plate does); a mark's width plate lies level on its width
  line and its height plate turned up its height line; a position figure along its own line; `DimLayout` places every
  plate by its TURNED box, so two turned labels do not overlap, and a label is moved off its line on a leader only when
  there is no room along it. No per-item alignment setting in this slice (ImageMeter keeps one per element; if Amit asks,
  it belongs in the slide-up panel, I2).

### 21.3 Where the code showed a reading to be wrong, and what was built instead

1. **P1: "the squared frame exists" is NOT "the lines are set".** A fresh capture's four lines are the phone's own guess
   (`SurveyPrep.fresh`) and they already close — `SurveyPrep.frameOf` answers a frame on every face of a capture nobody
   has touched — so "open on Mark when the frame exists" would open every fresh capture on 2 · Mark before a single line
   was placed: the opposite of "once lines are set". **Built instead:** a face's lines are set when all four are PLACED
   by hand (`Surface.done()`, the same "bounded" ✓ Save counts) AND they close (`frameOf`): `PhaseTools.linesSet`. The
   cost, said plainly: a face of an older capture marked without ever touching its guessed lines opens on 1 · Lines
   until its four lines are placed once; 2 · Mark is still one tap away.
2. **P2 on a NEW capture.** Survey prep has two callers: a kept capture's (`MainActivity.kt:546`, its `onDone` keeps the
   room size, rewrites the pictures and closes) and a NEW capture's, straight after the shutter (`MainActivity.kt:4053`),
   whose ✓ Save and ← BOTH call `keepWith` → `onKeep`, which files the capture (its faces, `FaceWriter.commit`, and its
   row, `store.insert`) once. Staying there cannot run the keep on every press (it would file the capture twice), and
   it cannot queue the upload at the press either: the upload worker refuses a capture whose row does not exist after
   five tries (`AsIsUpload.kt:388-393`, "waiting to be filed", then "capture gone"), and staying is exactly what would
   outlast them. **Built instead:** `SaveStay.Flow.NEW` — a press there is the read-back save alone; the keep stays on ←,
   and ← then queues the upload the press held back, once (`SaveStay.Leave.then`). Its room size and pictures are the
   keep's own, as today. **SUPERSEDED by port 63 P2N (§23.1):** the keep is split — one function both the
   press and ← call, one at a time — so the press FILES the capture, once, and stays.
3. **P4 on a chain's total:** `Σ` is kept (`Σ 3310`) — it is no code and no unit, and without it the total under the last
   point reads as the last segment's figure — and the word ` laser` after a laser total goes with the code: it cost the
   line its room. Chains are off (`Features.CHAINS = false`); this reaches only a room that already has one.
4. **P5 on the held mark:** "the height plate turned up its height line (as built)" — as built, the HELD mark's
   hand-anchored height plate (the one kept clear of its tabs) was UPRIGHT. It is now turned up too, from the same left
   edge and the same middle height, so every height reads the same way; its width stays level where it was.
5. **P5, the turned box: the bounding box is not enough at the phone's numbers.** A 48 × 19 dp plate turned 60° has a
   41 × 51 dp bounding box, so two labels on two close, slanting Lines whose plates lie clear of each other would be
   pushed apart by their boxes. The layout keeps the TURNED RECTANGLES apart (`DimLayout.Turned.hits`, separating axes);
   for a level or an upright plate the rectangle IS its box, so a mark's plates are kept apart exactly as before
   (`TurnedLabelsTest` pins both, and that `hits` equals the old box test on a grid of level boxes).

### 21.4 What I1c built, function by function, and the `:app` call site each will replace in I1b

Line numbers are `3c377c3`'s (= this commit's: no `:app` file changed). `SPS` = `SurveyPrepScreen.kt`, `SPD` =
`SurveyPrepDraw.kt`, `SP360` = `SurveyPrep360.kt`, `MA` = `MainActivity.kt`, all under `APP/`.

**P1 — the step a face opens on (`PhaseTools`; `OpenStepTest`, 7 tests)**

| Function | Signature | Replaces in `:app` |
|---|---|---|
| `PhaseTools.linesSet` | `(prep, s, l, w, h): Boolean` — all four placed (`Surface.done`) AND `frameOf` closes; false off a face | new; asked by the two below |
| `PhaseTools.openedStep` | `(tab, stage, linesSet): String` | the initial `modeSet = "lines"`, `SPS:285` |
| `PhaseTools.openStep` | `(tab, from, stage, linesSet): String` — the Plan keeps `from`; on 3 · 360 a face tab keeps 360; else Mark when set, Lines when not, through `routeMode` | `showTab`, `SPS:1272-1287`: `modeSet = PhaseTools.openStep(t, mode, quoteStage, linesSet(t))` after `Pick.tab` (whose row 26 keeps the open face's own tab no change) |

**P2 — ✓ Save saves and stays (`SaveStay`, new file; `SaveStayTest`, 6 tests)**

| Function | Signature | Replaces in `:app` |
|---|---|---|
| `SaveStay.may`, `Effect`, `Flow`, `effects` | `may(bounded)`; `Effect { SAVE, UPLOAD, KEEP_SIZE, PICTURES }`; `Flow { KEPT, NEW }`; `effects(bounded, readBack: Boolean?, flow = KEPT): List<Effect>` | `saveNow`, `SPS:1445-1457`: the read-back save, `AsIsUpload.enqueue`, then a NEW callback in `onDone`'s place (`SPS:1456`) that runs `MA:546-565`'s body WITHOUT `surveyKept = null` — `keepRoomSize`, `FaceWriter.rewriteSurvey` and the result — and reports the result back; `onDone` survives only for the NEW flow's ← (`MA:4053-4054`) |
| `SaveStay.Mem`, `OPENED`, `saved`, `written`, `notWritten` | `Mem(at, readBack, pictures, written, why, seq)`; `saved(m, rev, readBack)`; `written(m, seq, n)`; `notWritten(m, seq, why)` — an older press's answer changes nothing | new: one `remember`ed `Mem` beside `savedMsg` (`SPS:319`); `MA`'s `lastResult` lines at `:552`, `:560-561` become the callback's report |
| `SaveStay.bar` | `(tx, m, rev, auto: Msg): String` — the save's own words until the next change, then the autosave's line | `Text(savedMsg(tx) …)`, `SPS:1475` (the keys are the room screen's own: `app.msg.survey_prep_saved_writing`, `…_saved_x`, `…_saved_not_written_x`, `sp.msg.not_saved_did_not`) |
| `SaveStay.changedSince`, `leave`, `Leave` | `(m, rev)`; `leave(m, rev, flow = KEPT): Leave(repeats, then, changedSince)` | `back()`, `SPS:1443`: ← still calls `onCancel`; for `Flow.NEW` it then queues `then` (the held-back upload) after the keep |

I1b must also SERIALISE the picture rewrite (two presses must not run `FaceWriter.rewriteSurvey` on one folder at once —
a `Mutex` in `MA`); `SaveStay` shows only the newest press's answer, and says nothing about the files.

**P3 — every read figure, always (`PhotoFigures`, `DimLayout`; `PhotoFiguresTest` rewritten, 19 tests)**

| Function | Change | Replaces in `:app` |
|---|---|---|
| `PhotoFigures.ofMark` | an unpicked mark shows every READ figure — size and position, the `⊥` depth included — and nothing for an unread one; the picked mark every figure (`?` unread), the gold one gold | as I1a's §19.1 row: the painter's `laid`, `SPD:942-948` |
| `DimLayout.markShown` | the same, through `ofMark` | `DimLayout.mark`, `SPD:947` |

`PhotoFiguresTest` now walks every mark type on a wall, the floor and the ceiling (`SurveyPrep.TYPES` and
`MarkTypes.typesOn`, 40-odd types): nothing read → nothing unpicked and every figure `?` picked; every other figure read
→ exactly those unpicked, each READ; an unread figure made gold → shown gold; everything read → everything, picked or
not, and never an estimate. §18's "no figure of any mark, in any state, reads an estimate" is kept as it was.

**P4 — the number alone (`SurveyMeas`, `SurveyChain`, `PhotoFigures`)**

| Function | Change | Replaces in `:app` |
|---|---|---|
| `SurveyMeas.shownTag` | `1240` read; `?` asked; else `""` (was `F-M1 1240 mm` / `F-M1 ?` / `F-M1`) | under `PhotoFigures.line`, as §19.1 |
| `SurveyMeas.tapeShown` (new) | `(len): String` — `1234` | `SurveyMeas.tapeTag`, `SPD:813` and `SP360:1125` |
| `SurveyChain.totalShown` | `(v, ask)` (no `tx`, no `code`): `Σ 3310` read or the laser's; `Σ ?` asked; else `""` | under `PhotoFigures.chainTotal` |
| `PhotoFigures.line`, `tape` (new), `chainTotal`, `line360`, `chainTotal360` | the number alone; `chainTotal(c, v, pick, ready)` and `chainTotal360(v)` lose their `tx` | `SPD:747-757`, `SPD:813`, `SPD:896-906`; `SP360:1080-1083`, `1125`, `1186` |
| `PhotoFigures.nameOf` (new) | `(prep, pick): String?` — the picked item's code | the held item's row label (`Pick.row`), `SPS:1891`, `1929`; the code chip from I2 |

**P5 — every figure along its dimension (`LabelAngle`, new; `DimLayout`; `TurnedLabelsTest`, 11 tests)**

| Function | Signature | Replaces in `:app` |
|---|---|---|
| `LabelAngle.of`, `fold`, `upright`, `along`, `across`, `NEAR_UPRIGHT_DEG = 5`, `LEVEL = 0`, `UP = -90` | `of(x1, y1, x2, y2): Double` degrees clockwise on the canvas, folded into (−95, 85]; exact 0 and −90 for a level and an upright line | the painter's `c.rotate(-90f, cx, cy)` in `plate`, `SPD:1028`, becomes `c.rotate(p.angle.toFloat(), cx, cy)` |
| `DimLayout.Turned` | `(cx, cy, hw, hh, deg)`: `corners()`, `bounds`, `hits(o, apart)`, `nearest(x, y)`, `Turned.of(box)` | the plate's outline in `plate`, `SPD:1022-1049` (drawn upright about its middle at `pw` × `ph`, then turned) |
| `DimLayout.Plate.angle`, `pw`, `ph`, `rect` | new, with defaults: an old `place` plate reads `angle` 0 or −90 as before | `val w = if (p.turned) b.h else b.w`, `SPD:1026` → `p.pw`, `p.ph` |
| `DimLayout.placeShown` | every plate turned to its line (`turnOf`) and kept apart by its turned rectangle; on the line, ¼ / ¾ along, then off it on a leader square to the line | `DimLayout.place`, `SPD:950`, as §19.1 |
| `DimLayout.turnOf` | `(f: Fig): Double` | — |
| `DimLayout.item` (new), `MarkDims.Role.ITEM` (new), `Fig.taps` (new, default true) | `item(id, key, text, from, to?, picked, gold, measured, dp, textW): Mark?` — a Tape's, Line's or chain segment's figure along its line, an area's or a chain total's at its point; a Tape's is no tap target | the label and `figureTag` of `line` (`SPD:745-757`), of `tape` (`SPD:813-820`, `SurveyMeas.tapeTagAt`) and of `chain` (`SPD:883-907`) |
| `PhotoFigures.items` (new), `PhotoFigures.layout` | `items(prep, s, a, b, pick, toPx, dp, textW, ready)`: every Line, area, Tape and chain figure of the face; `layout` now returns the marks THEN the items, one list for one `placeShown` | the same; the tap targets they add (`o.tags`, `SPD:772`) come from `Out.tags`, which skips a Tape's |

`DimLayout.place` (the old path the screen still calls) is unchanged: `lay(…, slant = false)` keeps every box, test and
answer it had; its tests are untouched but for one line (§21.5).

### 21.5 Tests changed, not only added

- `PhotoFiguresTest` — rewritten for P3 and P4, as above (16 → 19 tests).
- `DimLayoutTest` — the set of `MarkDims.Role` values gains `ITEM`; I1a's "the old path and the new one agree on the
  hand anchor" now agrees on the width exactly and on the height's left edge and middle, the height stood up.
- `:pano` after I1c: 109 test classes, 1,549 tests, 0 failures (after I1a: 106 and 1,522).

### 21.6 Texts

No key is added, changed or deleted. P2's bar reuses the room screen's own four lines. `mr-pending.tsv` is
unchanged, `unkeyed.tsv` stays empty, and the literal ratchet entered the two new files at 0.

## 22. The review of I1 (23 Nov 2026)

Two reviewers read slice I1 (`2b0f7bf` I1a, `4311e1e` I1c, `dc80b56` I1b) and reported six findings. (This is the
section the review task calls "§20, The review of I1"; §20 was already I1b as built, so it is §22 here.) Each was
checked in the code before anything was changed. **All six are CONFIRMED; none is declined.** One (finding 2) is fixed
only in its minimal half, and the other half is said plainly below. `:pano` after the fixes: 108 test classes, 1,525
tests, 0 failures (before: 107 and 1,518 — `OnFaceTest` back with its 4, and 3 new tests). `:app` is compiled only by
CI; nothing has been seen on a phone.

### 22.1 The findings, the verdicts and the fixes

1. **The Mark sheet could not be opened for an item that cannot be held — CONFIRMED (major).** `Pick.row` answered null
   unless the item was HELD, and `Pick.mayHold` is false for every mark at Estimation and Client approved, a surveyed
   mark at the Wish list, Vendor review and Revisions, and every locked item; the long-press menu has no sheet row. So
   at the Wish list a tapped surveyed window had no row, and its Mark sheet — the only place `→ Client wish` and the
   acts are — could not be reached. 0.3.345 drew the picked mark's row for ANY picked mark ("the label stays, and still
   opens its Mark sheet"). **Fixed:** `Pick.row` answers a row for any PICKED item; its nudges only while it is held
   (`mark && held && mayHold` — only a held item moves); its padlock where the phase has one (`PhaseTools.lockOk`),
   held or not. `StepRoute.underMark(toolRow, row, keypad)` (the parameter renamed from `held`) gains `Under.ROW`: the
   picked item's row ALONE where the phase has no tool row (Estimation, Client approved), 48 dp in portrait, 34 in
   landscape; `markPanel` draws the row for `HELD` and `ROW`. Tests: `PickTest` "a picked item that cannot be held
   still has its row" (a surveyed window at the Wish list, every mark at Estimation and Client approved with
   `Under.ROW`, a locked mark with its padlock); `OneStepTest` and `MeasureScreenTest` moved with it. **This reverses
   §20.3 departure 3**: a locked item's padlock is in its row again, as in 0.3.345 (a tap on it is `Pick.locked`, row 17:
   picked, not held).
2. **A NEW capture's ✓ Save did nothing he could see and filed nothing until ← — CONFIRMED (major).** `SaveStay.bar`
   answered the autosave's own line for a press that writes no pictures, so the bar read exactly as before the press.
   **Fixed, minimally:** such a press is `SaveStay.Pictures.ON_LEAVE`, and the bar says **"Survey prep saved — the
   capture is filed when you go back"** (`sp.msg.saved_filed_on_back`, a new key, English first and listed in
   `mr-pending.tsv`) until the next change, then the autosave's line. `SaveStayTest` pins it. **NOT BUILT, AND SAID
   PLAINLY: filing the capture on the first press.** P2 asks that every effect of a save happen on the press; on a new
   capture the filing (`FaceWriter.commit` + `store.insert`), the upload and the pictures still wait for ←. Doing them
   on the press means splitting `NewCaptureSurvey`'s `onKeep` — which files on a background coroutine and then clears
   `pending`, closing the dialog — into a keep-once that stays, after which survey prep must switch to the KEPT flow
   whose `onSaved` needs the capture's `CaptureStore` row (its `panoPath`, `deviceId`, `room`, `stage`) that exists only
   once that coroutine has returned. Built blind (MainActivity is not even type-checked here), a wrong order files the
   capture twice or rewrites pictures for a row not yet inserted. It is the next S2 change to make for P2, with
   MainActivity under a compiler. **BUILT SINCE, as port 63 P2N: §23.1.** The first ✓ Save files the capture on the
   press, once, and stays; the line "…the capture is filed when you go back" and its key are gone.
3. **A read figure with no free spot became a 6 dp dot — CONFIRMED (minor).** In `DimLayout.lay` only `Rank.ACTIVE` was
   forced onto a plate; a read figure on an unpicked mark (`Rank.MEASURED`) was the first to lose its number, and P3
   now hands the layout every read figure of every mark. **Fixed:** on the one step (`slant`) a READ figure is never a
   dot: with no free spot it steps further off on a longer leader (`farCands`: 3 to 6 plate heights out, at ½, ¼ and ¾
   along, either side, turned along its line; a figure with no line 2 to 5 plate heights round its point), and with
   none free there either it takes its first spot, as the gold one does. A read compact pair steps out the same way.
   An unread `?` may still be a dot. Test: `DimLayoutTest` "a read figure is never a dot on the one step" — a door, a
   window beside it, a second window over it and a point, every figure read, nothing picked, on the round canvas and
   at the phone's numbers — red before the fix.
4. **`OnFaceTest` was deleted though `SurveyPrep.onFace` and `placeMiss` are live — CONFIRMED (minor).** I1b mistook it
   for a test of the deleted `MeasureFlow.onFace`. **Fixed:** restored unchanged (4 tests).
5. **After Survey the picked mark still showed `?` that cannot be acted on — CONFIRMED (minor).** `PhotoFigures.ofMark`
   had no stage. **Fixed:** `ofMark`, `onFace`, `layout`, `items`, `DimLayout.markShown` take `ask` (default true), and
   `line`, `chainSeg`, `chainTotal` take `asks`; false, the picked item shows its READ figures only and no `?`. The
   painter's `Marks` carries `ask`, which survey prep sets to `MeasureFlow.canRead(quoteStage)`. Test: `PhotoFiguresTest`
   "after Survey the picked item asks nothing" at every stage past Survey, for a mark held and not, a Line and a chain.
6. **A Line, Tape or chain picked but not held was named nowhere — CONFIRMED (minor).** **Fixed by finding 1's change:**
   the picked item's row is drawn held or not, and for a Line, an area, a Tape or a chain it carries its code
   (`PhotoFigures.nameOf`). Pinned in the new `PickTest` (a Line the walk reached has a row and is named `F-M1`).

### 22.2 What this changes on the phone, against §20.1

- Under the photo in 2 · Mark: the PICKED item's row (not only the held one's) over the tool row — so a mark the walk
  reached keeps its row while he lasers along the wall, and the photo does not change height at the first reading; at
  Estimation and Client approved the picked item's row stands alone.
- The nudges are still only on a HELD mark; the row still has no value and no Delete.
- After Survey no `?` is drawn anywhere.
- On a crowded wall every reading is a number on the photo, some on longer leaders.
- ✓ Save on a new capture says that it was saved and that ← files it.

### 22.3 Texts

One key added: `sp.msg.saved_filed_on_back` (English as its Marathi value, listed in `mr-pending.tsv`, now 25 keys).
1,932 keys; `unkeyed.tsv` stays empty; Tx regenerated, the ratchet lowered nothing.

### 22.4 Where to look first if CI's `:app` compile is red

1. `SurveyPrepScreen.kt` `markPanel`: `StepRoute.underMark(toolRow, row = row != null, keypad = …)` (the named argument
   is now `row`) and `under == StepRoute.Under.HELD || under == StepRoute.Under.ROW`.
2. `SurveyPrepScreen.kt`, the editing photo's `SurveyPrepDraw.Marks(…, ring = ring, ask = MeasureFlow.canRead(quoteStage))`.
3. `SurveyPrepDraw.kt`: the new last `Marks` field `ask: Boolean = true`, and
   `PhotoFigures.layout(…, o.live, o.ready, ask = o.ask)`.

## 23. The builds after I1 (23 Nov 2026)

Slice I1 shipped as Play 0.3.348 (`main` `494c882`, 14:37 IST, 23 Nov 2026). Each build after it is recorded here as it
is made, one subsection each.

### 23.1 P2N — ✓ Save on a brand-new capture files it on the press, and stays

**Why.** Amit, 23 Nov 2026, on 0.3.345: "Click on save always take me out to room foto. its annoying." (P2, §21). I1
answered it for a capture opened from its room. On a BRAND-NEW capture — survey prep straight after the shutter — the
review of I1 (§22, finding 2) left it half done: ✓ Save was the read-back save alone, the bar said "Survey prep saved —
the capture is filed when you go back", and the capture got its row, its six faces, its pictures and its upload only
when he pressed ←. P2N is the other half. Branch `port63-i2`, over `494c882`. `:app` is compiled only by CI; nothing has
been seen on a phone.

**What the phone does now, on a new capture (all six surfaces bounded, as ✓ Save has always needed).**

| He does | The phone does | He sees |
|---|---|---|
| The FIRST ✓ Save | the read-back save; then the capture is FILED, once — its six faces and survey pictures into the room folder (`FaceWriter.commit`) and its row (`store.insert`), with the prep and the size as they stood at the press; then the as-is upload is queued, if the save read back | survey prep STAYS, same face, step and zoom; the bar says "Survey prep saved — writing its pictures…", then "Survey prep saved · N pictures in the room folder" (N: the six faces and every survey picture); `Discard this 360` and the "New 360 — ← keeps it…" note leave the ⋮ menu |
| ✓ Save again WHILE that filing is still running | the read-back save at once; the rest waits its turn behind the filing, and by then the capture is filed, so it is a kept capture's press: the size kept, the pictures rewritten from the prep as it stood at THIS press. Nothing is filed a second time | "…writing its pictures…" until the newest press is answered |
| ✓ Save after the filing | exactly a kept capture's press (§20.1): the save, the upload, the size, the pictures rewritten | as on a capture opened from its room |
| ← before any ✓ Save | what ← has always done on a new capture: it files it, once, with the prep as it stands; no upload is queued (none ever was without a Save) | the room, "Saving six faces…", then "N pictures saved to …" |
| ← after a ✓ Save that filed | the size kept on its row, as ← does on a kept capture. Nothing is filed again, no picture is written, no upload repeated | the room, and the last Save's result line |
| ← while a ✓ Save is still filing | ←'s own turn waits behind the filing and then keeps the size; the upload that press held back is queued by ← (the upload worker waits for the row, as it always has after ←), and the press's late answer queues no second one | the room, "Saving six faces…" until the filing is done |
| The filing FAILS (the disk is full, say) | nothing was filed: the capture is still a new one. The next ✓ Save, or ←, files it — a failed filing is retried, never repeated | "Survey prep saved on this phone; pictures not written: <why>"; `Discard this 360` is offered again |

**The order of effects is `:pano`'s (`SaveStay`); `:app` only asks and does.** Three places run a save, and each asks:

| Where | Asks | Answer |
|---|---|---|
| The screen, at the press (`SurveyPrepScreen.saveNow`) | `SaveStay.effects(done, readBack, SaveStay.flow(saveMem))` | KEPT: `SAVE`, `UPLOAD` when it read back, `KEEP_SIZE`, `PICTURES` (unchanged). NEW: `SAVE`, `FILE` — the press is handed to the caller's keep, and NO upload is queued yet: there is no row to upload from. `flow` is asked at EVERY press, because it changes under the open screen, once |
| The caller's keep, ONE AT A TIME, for a press and for ← alike (`MainActivity`'s `keepNew`, under `NewKeep.lock`) | `SaveStay.keep(filed = the row exists NOW, leaving)` | not filed: `FILE`. Filed, a press: `KEEP_SIZE`, `PICTURES`. Filed, ←: `KEEP_SIZE`. **This is the one place that decides to file, and it can only while there is no row** — so two presses, a press and a ←, or a ← during a filing can never file twice |
| The screen, at the keep's answer (the `report` callback) | `SaveStay.answered(saveMem, seq, n, why)` | the bar shows the NEWEST press's answer alone; the capture is FILED from the first answer that carries pictures (a filing writes them; a rewrite needs its row), whichever press it answers, and never un-filed; the upload the last press held back is queued at the answer that files, once (`Answer.then`) |
| ← (`SurveyPrepScreen.back`) | `SaveStay.leave(saveMem, dirty)`, then `SaveStay.left` | nothing of a save is repeated; an upload still held is queued by ←, once, and forgotten, so a late answer queues none |

`SaveStay.Mem` gained what the screen must remember for this: `filed` (true from the start for a kept capture:
`SaveStay.opened(filed)`), `keeps` (presses handed to the keep and not answered yet) and `held` (an upload is held
back). `SaveStay.filing` reads them as `NOT_FILED` / `FILING` / `FILED`, and `SaveStay.mayDiscard` is `NOT_FILED` alone:
`Discard this 360` deletes the 360 file, which a filed capture's row points at and a filing is reading. New, too:
`Effect.FILE`, `toKeep`, `Answer`. Gone: `Pictures.ON_LEAVE`, `saved`'s `pictures` parameter, `leave`'s `flow` parameter.

**What changed in `:app`.**

- `SurveyPrepScreen.kt` — `SurveyPrepDialog` takes `filed: Boolean` (no default) and a non-null `onSaved`; `saveMem`
  opens as `SaveStay.opened(filed)`; `saveNow` and `back` as the table above; the two `onDiscard` rows of the ⋮ menu are
  drawn only while `SaveStay.mayDiscard(saveMem)`. The `val flow` that read `onSaved == null` is gone.
- `MainActivity.kt` — the kept capture's call passes `filed = true` and is otherwise untouched. `NewCaptureSurvey` takes
  `onSaved` and `onKeep(prep, size)` and passes `filed = false`; its `keepWith` is gone. At its call site the old `onKeep`
  body became `keepNew(p, size, leaving, report)`: a plain `scope.launch` (the composition's scope, so the turns are
  taken on the main thread in the order asked — a `Mutex` is first come, first served), `newKeep.lock.withLock`, then
  `SaveStay.keep`, with the two slow steps (`FaceWriter.commit` + `store.insert`; `FaceWriter.rewriteSurvey`) inside
  `withContext(Dispatchers.Default)`. The session takes the call's prep and size UNDER the lock, just before the faces
  are written, so a later press cannot change it under a filing. `NewKeep` (the lock, and the row once filed) is
  `remember`ed per pending capture. A press does not clear `pending`; ← does.

**Decided here, where the brief was silent.**

1. **A new capture is filed whatever the read-back save answered** — ← has always filed one whose prep did not read
   back, and a press that filed nothing in that case would bring back "Save did nothing". Only the UPLOAD needs the
   read-back, as everywhere.
2. **One upload for however many presses were held back, and the LAST press decides it** (the rule I1 already had for
   ←): it is queued once the row exists and carries the prep as last saved; if the last held press did not read back,
   none is queued — the web never gets a prep this phone does not hold.
3. **"Filed" is read from the answer itself** — pictures written means the row exists — so `report` kept its shape
   (`(Int?, String?)`) and the kept capture's `onSaved` is byte for byte what shipped in 0.3.348.
4. **A press made during the filing is not dropped and not merged: it is queued**, and becomes a kept capture's press.
   Dropping it would lose the changes made between the two presses from the pictures.
5. **A change made after the last ✓ Save, then ←:** it is kept on the phone and goes to the pictures and the web with
   the next ✓ Save — exactly as on a capture opened from its room (`Leave.changedSince`). Said plainly, because before
   P2N ← on a new capture always wrote the pictures from the prep as it stood: now it does so only when ← itself files.
6. **`Discard this 360` goes from the menu the moment a press is filing**, and comes back only if that filing failed.
7. **The room screen's "Saving six faces…" is shown only by a ← that has something to wait for** (the capture not filed
   yet), and that ← clears only the line it set. A press shows nothing on the room screen: the bar says it.
8. **The first press's count is the filing's own** (`FaceWriter.Result.faceCount`: the faces and the survey pictures),
   in the kept capture's sentence; the room screen's result line stays "N pictures saved to …", as ← always said.
9. **Not changed:** a filing is `FaceWriter.commit` and `store.insert` as one step, as it was. If the faces were written
   and the insert then failed, the retry writes the faces again (the gallery then holds both sets). Before P2N a
   filing could fail only under ←, after the dialog had closed, with no retry at all; a press that fails can now be
   pressed again. The double set is not fixed here.
10. **The filing now runs with survey prep still open.** A kept capture's ✓ Save already decodes the full 360 and
   writes its survey pictures under the open screen (0.3.348), so the filing adds the six full-size faces, one at a
   time, to that. On the Mi A3 the first ✓ Save of a new capture may take as long as ← used to; the bar says
   "writing its pictures…" throughout. To be watched on the phone, not measured here.

**Texts.** No key added. `sp.msg.saved_filed_on_back` lost its last reader and is deleted from both tables, from
`mr-pending.tsv` (24 keys) and from the regenerated `Tx`; 1,931 keys; `unkeyed.tsv` stays empty; the ratchet lowered
nothing. The bar reuses the kept capture's three lines.

**Tests.** `SaveStayTest` (7 → 12): a `Phone` that runs the three places exactly as `:app` does, every effect written
down as it runs — the first press on a new capture (and one that did not read back, and a filing that fails); a second
and a third press during the filing; a press after the filing, equal effect for effect to a kept capture's; ← before
any press; ← after a press — answered, still filing, failed, and failing under ←; the screen's memory (an older answer
shows nothing and still files; a failed rewrite never un-files; `left`); and EVERY order of up to seven events (a press
that reads back, one that does not, a change, one turn of the keep, ←) with 0, 1 or 2 failing filings — 292,968 runs:
at most one filing, nothing after it files, no rewrite or kept size before the row, no upload queued at a press or an
answer without a row, the last read-back press always uploaded once the capture is filed, every press answered.
`MeasureScreenTest` (14 → 15) reads the two sources: the screen asks `flow` at every press and never `keep`;
`FaceWriter.commit(` occurs once in the app, with `store.insert(row)` and `newKeep.row = row` inside the `FILE` branch,
in that order, under `newKeep.lock.withLock`, launched by a plain `scope.launch`; `pending = null` only on leaving.
`CaptureFilingTest`'s pin on the kept 360's row moved with the line (`work = ps.work,`). `:pano`: 108 test classes,
1,531 tests, 0 failures, 0 errors (0.3.348: 108 and 1,525).

**Type-checked here, and what that cannot prove.** kotlinc 2.0.21 from the Gradle cache, the real `:pano` classes and
the hand-written stand-ins of §20 (`scratchpad/i2-typecheck/`): `SurveyPrepScreen.kt` whole, with its seven companions,
has NO error (the 235 left are the same stub gaps in the five files this build did not touch, count for count); and
`MainActivity.kt`'s changed blocks — the `pending` block with `keepNew`, `NewKeep`, `NewCaptureSurvey`, the kept
capture's block and `keepRoomSize`, 241 lines cut VERBATIM by a script — compile clean in an extract beside the real
`SurveyPrepScreen.kt`, so both calls of `SurveyPrepDialog` are checked against its real signature. Errors planted in
each (a wrong name, swapped arguments, a missing `filed`, a lost null check) were all reported. Every name each added
`:app` line uses was also checked by hand to be in scope where it is written: in `SurveyPrepDialog`, its parameters
`filed`, `onSaved`, `onCancel`, `onDiscard` and its own `saveMem`, `dirty`, `done`, `prep`, `roomSize`, `webState`,
`context`, `id`; in `AppScreenBody`, `pending`, `busy`, `lastResult`, `surveyTick`, `scope`, `store`, `context`, `tx`,
`keepRoomSize`, `refreshQueue` (all declared at the function's top level, above the block) and the block's own `ps`,
`newKeep`; `SaveStay` is a NEW import in `MainActivity.kt`. **Not proven:** that the stand-ins of `CaptureStore.Capture`,
`FaceWriter` (`Session`, `commit`, `rewriteSurvey`, `Result`), `SyncWorker`, `SurveyPrepStore`, `QuoteStageSync` and
`WishSync` have the real shapes (copied by reading); anything the Compose compiler plugin or Android lint adds; the
rest of `MainActivity.kt`; and everything about timing on a real phone — that the composition's scope runs the turns
on the main thread in order is read from Compose's contract, not run.

**Where to look first if CI's `:app` compile is red.**

1. `MainActivity.kt`, `import com.malletcrafts.interiorestimate.pano.SaveStay` (new), and in `keepNew` the last
   statement of `newKeep.lock.withLock { … }`, an `if` with no `else`.
2. `MainActivity.kt`, `NewCaptureSurvey(pending = ps, onDiscard = …, onSaved = …, onKeep = …)` against its new
   parameters, and inside it `filed = false, onSaved = onSaved, onCancel = { p, size -> onKeep(p, size) }`.
3. `SurveyPrepScreen.kt`, `onSaved(prep.copy(), roomSize.copyOf()) { n, why -> … }` (no `?.invoke` any more) and
   `SaveStay.leave(saveMem, dirty)` (two arguments).

**Three things for Amit to look at first, on the phone.**

1. Shoot a new 360, set all six surfaces' lines, press ✓ Save: it stays, the bar ends on "Survey prep saved · N
   pictures in the room folder", and the pictures are in the room folder while survey prep is still open.
2. Add a mark, ✓ Save again, then ←: the room shows ONE tile for the capture, its folder ONE set of six faces, and the
   survey pictures show the new mark.
3. A new 360, lines set, ✓ Save and ← at once: one tile, one set of faces, and "Saving six faces…" until it is done.

**Not built.** Saving a room from one surface (✓ Save still needs all six; port 63 J1); the saved pictures' "measured
figures only" (M3); a rewrite of the pictures on ← when something changed since the last Save (decision 5).

### 23.2 I2a — the panel's pure rules, beside what stands

Slice I2 ("the panel slides up; the standing rows go", §14) is built in two commits, as I1 was. **I2a (this one) adds
every pure rule I2 needs to `:pano`, with its tests, and changes NOTHING the screen does:** no function `:app` calls
today answers differently, and `:app` still draws the Mark sheet whole, the long-press menu, the floating trash and the
picked item's row. **I2b switches the screen over by calling what is listed here and deleting the old** (§13's "Deleted"
rows for I2). Branch `port63-i2`, over P2N (`7dacbbc`). `:app` is compiled only by CI; nothing has been seen on a phone.

**One thing had to touch `:app`, and it is two branches that cannot be reached yet.** `SurveyPrepTouch.Hit` is a sealed
class and `SurveyPrepScreen.kt` matches over it exhaustively in two places (`pressId`, `markGrab`), so the new
`Hit.Code` would not compile there without a branch each: `is SurveyPrepTouch.Hit.Code -> pickS.picked` and
`null, is SurveyPrepTouch.Hit.Tag, is SurveyPrepTouch.Hit.Code -> null`. `SurveyPrepTouch.hit` answers `Hit.Code` only
when it is handed a chip, and nothing hands it one until I2b.

Line numbers below are this commit's. `SPS` = `SurveyPrepScreen.kt`, `MS` = `MarkSheet.kt` (the composable),
`SPL` = `SurveyPrepLocks.kt`, `SPD` = `SurveyPrepDraw.kt`, `SP360` = `SurveyPrep360.kt`, all under `APP/`.

**The acts (`MarkSheet` in `:pano`; `MarkSheetPanelTest`, 16 tests)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `MarkSheet.acts`, `Acts`, `Cell`, `FINE` | `acts(tx, p, id, stage, picked, chains = Features.CHAINS, shape = false): Acts`; `Acts(line1, line2)` with `all`, `delete`, `rows`, `has(id)`; `Cell(id, text, aria, delete)` | the long-press menu's rows, `SurveyPrepEdit.menuItemsOf(tx, prep, c.id, quoteStage, asPicked)` at `SPS:2253`, drawn by `SpCtxMenu` (`SPL:123`, `SPS:2259`); the picked item's nudges and padlock in `markPanel` (`SPS:1929-2007`); the floating trash (`SPS:3364-3408`, `SP360:699-705`) |
| `MarkSheet.fineOk` | `(p, id, stage): Boolean` | `Pick.row(…).nudges` at `SPS:1933`, `1976`: where the nudges are offered |
| `MarkSheet.actStep`, `ActStep` | `actStep(tx, p, pn, act, stage, picked, chains, shape): ActStep` — `Refused(panel)` / `Delete` / `Run(act)` | `ctxPick`, `SPS:1212-1223` |
| `MarkSheet.actRuns`, `stepsToDrop` | `(o: Outcome): Boolean`; `(before, afterDone, afterAct): Int` | new: after `panelDone`, before and after `toggleLock` (`SPS:1108`), `duplicateMark` (`SPS:1180`), `lockAllOf` (`SPS:1163`) — the caller drops that many entries from the top of `hist` |

**The panel as a value**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `MarkSheet.panelOpens` | `(p, id): Boolean` | `Pick.row(…).sheet` / `MarkSheet.opens` as "the code is a button", `SPS:1933`, `1967` |
| `MarkSheet.Panel`, `openPanel` | `Panel(id, draft: State?, openedAt, stateFirst, said)` with `with { … }`; `openPanel(p, id, now, longPress = false, focusMove = null, fresh = false, hist = 0): Panel?` | `var markSheet` (`SPS:351`) and `openSheet` (`SPS:889`); `longPressed`'s `ctx = SpCtx(…)` (`SPS:878`) becomes `openPanel(…, longPress = true)` when the finger lifts |
| `MarkSheet.answers`, `DEAF_MS` | `(pn, now): Boolean`; `300L` | new: every `MarkSheetActions` callback (`SPS:2287-2298`) and the sheet state's `confirmValueChange` (`MS:146`) ask it first |
| `MarkSheet.panel`, `PanelView`, `Head`, `optionsLabel` | `panel(tx, p, pn, stage, picked, chains, shape): PanelView?` — `pane, head, acts, said, body: View?, stateFirst` | `MarkSheet.view(tx, prep, st, quoteStage)` at `SPS:2285`; `MsHead` (`MS:218`: its ✕ goes, Done comes) and `MsDone` (`MS:446`, called at `MS:179` and `204`: deleted) |
| `MarkSheet.panelDone`, `panelCancel` | `(p, pn, stage, at, snapshot): Applied`; `(p, pn): Boolean` | `MarkSheet.apply` in `sheetDone` (`SPS:1029`); `MarkSheet.cancel` in `sheetCancel` (`SPS:1044`) |
| `MarkSheet.hasGrip`, `opensWhole`, `halfRestDp`, `opensAtDp`, `foldTopDp`, `doneBottomDp` and the sizes `GRIP_DP`, `HEAD_DP`, `HEAD_LAND_DP`, `ACT_ROW_DP`, `ACT_ROW_LAND_DP`, `SAID_DP` | see the source | `rememberModalBottomSheetState(skipPartiallyExpanded = true)` (`MS:146`) becomes `opensWhole(land)`; `dragHandle = null` (`MS:152`) a grip where `hasGrip(land)` |
| `MarkSheet.slots`, `Slot`, `ACT_COLUMNS`, `ACT_GAP_DP`, `DELETE_GAP_DP`, `DONE_CLEAR_LAND_DP` | `slots(acts, widthDp, land, doneLeftDp = widthDp): List<Slot>` | new: the two act rows between `MsHead` and the blocks in `MsPortrait` (`MS:169`), the one row in `MsLandscape` (`MS:187`) |

**The code chip (`SurveyPrepTouch`; `CodeChipTest`, 14 tests)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `SurveyPrepTouch.codeChip`, `Chip`, `chipLift`, `handlesOf`, `boxDist` and `CHIP_*` | `codeChip(bb, handles, textW, w, h, dp, lift = 16 dp, avoid = []): Chip?`; `Chip(box, tap, how)`; `chipLift(hand, fs, u, dp)`; `handlesOf(bb, spot, corners = null)` | the picked mark's code drawn inside its box (`SPD:530`, its box noted by `codeAt`, `SPD:502-505`); `Chip.tap` joins the layout's `keep` (`SPD:238`, handed to `DimLayout.placeShown` at `SPD:935`) |
| `SurveyPrepTouch.codeChipOfLine` | `(scr, textW, w, h, dp, avoid = []): Chip?` | the code in the picked Tape's / Line's / chain's row (`PhotoFigures.nameOf`, `SPS:1984`) |
| `SurveyPrepTouch.Hit.Code`; `hit(…, chip: Box? = null)` | the last parameter of `hit` | `markHit`, `SPS:2784-2794`, hands the chip's tap box; `pressId` (`SPS:2797`) and `markGrab` (`SPS:2816`) already have their branch |
| `Pick.tap` on `Hit.Code` | answers `Pick.options(st)` (row 7) | `onTap` at `SPS:1709` needs nothing new: `took` opens the panel when `o.options` (as `longPressed` reads it, `SPS:878`) |

**The lift and the pad (`PhotoLift`, `NudgePad`, new files; `PhotoLiftTest` 6, `NudgePadTest` 11)**

| New | Signature | Replaces in `:app` |
|---|---|---|
| `PhotoLift.lift`, `lifts`, `inView`, `onScreen`, `onPhoto`, `MARGIN_DP` | `lift(photoTop, photoBottom, panelTop, itemTop, itemBottom, margin, land = false): Double` | new: a translation of the photo's box where `SpPhoto` is placed, `SPS:1700`, while the panel is open |
| `NudgePad.start`, `State`, `Corner`, `corner`, `box`, `cell`, `keyAt`, `GRID`, `Key`, `glyph` | `start(p, id, stage, part, bb, w, h, dp): State?`; `State(id, part, stepMm, corner, stepTaken)` | the nudge buttons of `markPanel`, `SPS:1970-1977`; `var part` (`SPS:330`) is its `part` as Fine move starts |
| `NudgePad.press`, `Pressed`, `delta`, `live`, `toggle`, `FINE_MM`, `COARSE_MM` | `press(p, st, key, a, b, snapshot): Pressed(state?, moved)` | `nudgeMark`, `SPS:1097-1106` (deleted) |
| `NudgePad.aim`, `parts`, `pointPart`, `pointOf`, `BODY` | `aim(p, st, part): State` | `onHandle` at `SPS:1711` (`Pick.handle(pick, pt).nudge`) hands the part while the pad is up; an end pressed (`SurveyGuide.EndPress.Grab`, `SPS:2900`) hands `pointPart(i)` |
| `NudgePad.after` | `(p, st, pick, stage): State?` | new: asked in `took` (`SPS:646`) after every event, so the pad goes whenever its item is no longer held |
| `NudgePad.stepText`, `stepLabel`, `doneLabel` | texts of the centre cell and ✓ | new |

**The order the screen calls them in (I2b).**

- **A long press** (`longPressed`): `Pick.longPress` as today; when the finger lifts and `o.options`, `panel = MarkSheet.openPanel(prep, id, now, longPress = true, hist = hist.size)`. **A tap on the chip:** `Pick.tap` answers `options`; `openPanel(…)` the same with `longPress = false`. The reference rectangle is no item: `openPanel` answers null for it.
- **Drawing:** `MarkSheet.panel(tx, prep, panel, quoteStage, asPicked)` (null: close). The head from `head`; the acts from `MarkSheet.slots(view.acts, width, land, doneLeft)`; `said` under them; the blocks from `body` with the existing `MsKind`, `MsTrade`, `MsState`, `MsNote`; `stateFirst` scrolls STATE into view once.
- **Every tap and keystroke in the panel:** `if (!MarkSheet.answers(panel, now)) return`, then `panel = panel.with { MarkSheet.pickSub(prep, it, sub) }` and so on for each existing callback.
- **An act:** `when (val s = MarkSheet.actStep(tx, prep, panel, act, quoteStage, asPicked))` — `Refused`: `panel = s.panel`. `Delete`: `panelCancel`, close, `deleteMark(id)`. `Run`: `val before = hist.size; val done = MarkSheet.panelDone(…) { snapshot() }; val mid = hist.size`; the sheet stays or closes as `sheetDone` decides today; `if (MarkSheet.actRuns(done.outcome))` run the act (`toggleLock`, `duplicateMark`, `lockAllOf`, or Fine move below), then drop `MarkSheet.stepsToDrop(before, mid, hist.size)` entries from the top of `hist`.
- **Fine move:** `took(Pick.shaped(scene(), pick, id))`, then `pad = NudgePad.start(prep, id, quoteStage, part, itemBox, w, h, dp)`. The pad's cells are pressed BEFORE anything on the photo (`NudgePad.keyAt`); `val r = NudgePad.press(prep, pad, key, a, b) { snapshot() }; pad = r.state; if (r.moved) changed()`. `Pick.handle`'s `nudge` goes to `NudgePad.aim`. After every `took`, `pad = NudgePad.after(prep, pad, pick, quoteStage)`. The pad is not "busy" for `Landing` (`sheetOrFinger`, `SPS:682`): a reading lands, the hold goes, the pad with it.
- **The chip:** for a picked mark `SurveyPrepTouch.codeChip(bb, SurveyPrepTouch.handlesOf(bb, spot, corners), textW, w, h, dp, SurveyPrepTouch.chipLift(held, fs, u, dp), avoid = the fit · grid column)`; for a picked Tape, Line, area or chain `codeChipOfLine(scr, …)`. Its `tap` goes into the layout's `keep` and to `SurveyPrepTouch.hit(…, chip = tap)`; its `box` is drawn; its label is `MarkSheet.optionsLabel(tx, code)`.
- **The lift:** while the panel is open, `PhotoLift.lift(photoTop, photoBottom, panelTop, chipTop, itemBottom, 12 dp, land)` each frame the panel's top moves.

**Decided here, where the design was silent.**

1. **`Lock all` reads "Lock all" or "Unlock all" on the cell** (the picture shows "Lock all"; the menu's "Lock all Switch plate" does not fit a third of 336 dp) **and names its group to a screen reader in the menu's own words** ("Lock all Door"). "Unlock all" had no bare key: `sp.sheet.unlock_all` is new. §12's `sp.sheet.unlock` is NOT added — `common.unlock` already says it.
2. **No `Fine move` on a chain.** Nothing moves a chain whole, the chain tool is off, and its points still drag along its axis as built. So a chain's panel is `Lock` / `Lock all · Delete`.
3. **A refused act says why IN THE PANEL and leaves it open with what was typed** (`Panel.said`, one line under the acts, gone at the next tap or keystroke): Delete and the shape row on a locked item (the lock's words), Unlock on a mark in Scope, Lock all outside Survey. The photo's note line is under the panel, and closing the panel on a refusal would throw a typed note away for nothing. §6's "on a locked mark Delete is drawn and answers the lock's words" is this.
4. **The first 300 ms cover every way the panel opens** (the chip as well as the long press — §6 says so; the brief named the long press) **and the dimmed photo as well as the panel**: a hurried second tap on the photo above would otherwise cancel the panel he had just opened. Back always answers.
5. **"With STATE in view"** is one flag, `stateFirst`: a long press on a mark past Existing, and any opening on a move's Why box. With two rows of acts STATE already starts about 200 dp down, above the half rest; the flag is for the short window and the keyboard.
6. **Line 1's row is kept whenever there is a delete cell** (`Acts.rows`), so Delete can never move up under Done. It cannot be empty there by today's rules (a delete cell implies a padlock); the rule does not depend on that.
7. **Delete is always in the LAST column of line 2**, the middle column left empty where there is no shape row — it does not move as Q2's switch turns on, and it is 24 dp from whatever stands beside it.
8. **The chip stands above the held mark's hand-anchored width plate** (`chipLift`): the chip is placed first and handed to the layout as a box to keep clear, so a chip in that plate's row would push the gold width plate of a mark just placed off its anchor. A mark with no handles has it 16 dp over its top edge.
9. **Where a mark's chip goes when neither above nor below has room** (a mark as tall as the photo, or one that fills it): left of its top, right of its top, then INSIDE the box 16 dp in from its top-left corner, where it beats the body it lies on. **No chip at all** where no place is 16 dp clear of the handles — a long press still opens the panel.
10. **A Tape's, Line's, area's or chain's chip stands on the side of its first point that points away from the rest of the item** (left of a level tape pulled to the right; under a Line drawn up from the floor), 16 dp clear of every one of its points.
11. **A tap on the body of the item being fine-moved aims the pad at the whole item again**; a tap on one of its figures turns it gold and leaves the pad up (Pick row 4 keeps the hold).
12. **One ↶ step for a whole Fine move**, taken just before its first nudge that moves anything; a press that moves nothing (an arrow an edge does not answer to, an item hard against the face's edge) takes none.
13. **An edge answers two arrows only** (a top or bottom edge ▲ ▼, a left or right edge ◀ ▶), the other two drawn dim, as the row drew two pairs.
14. **A Tape or a Line is never nudged shorter than `SurveyMeas.MIN_LEN`** (20 mm, the length one may be plotted at). A drag of an end has no such floor; the pad's has, because a 1 mm step makes a zero-length line easy.
15. **The pad's corner is chosen once, as Fine move starts**, and kept: a pad that changed sides as the item crossed the middle would leave the thumb pressing it. Where the item lies under both bottom corners (a unit along the whole foot of the wall), the corner whose pad covers less of it; a tie goes right.
16. **The lift keeps the item's TOP in view when both ends cannot be** (its code chip and top edge), and is never more than the panel covers, so no empty band opens under the photo.
17. **`MarkSheet.acts`, `panel` and `actStep` take the chain switch** as `menuItemsOf` does, so `FeaturesTest`'s inventory of who reads `Features.CHAINS` gains `MarkSheet.kt` (3).

**Found while building, for I2b to settle.**

- **The reference rectangle's long press** opens today's menu with its own Lock · Cancel (`SPS:875`). It is no item and has no panel; with `SpCtxMenu` deleted it needs another home (its padlock already stands in 1 · Lines' panel) or the menu survives for it alone.
- **On the 360** the panel opens by a long press only (§11): no chip is drawn there, and the 360's own floating trash (`SP360:699-705`) goes with the photo's.
- **`DimLayout`'s hand-anchored height plate** stands right of the mark; a chip that falls to "right of its top" (a tall mark against the left edge) shares that side, and the layout then moves the plate off its anchor. Rare; to be looked at on the phone.
- **The four-corner closing check's sentence** is still unwritten (§20.3, 2). Q2's.

**Texts.** Five keys, English first, each listed in `mr-pending.tsv` (29 keys): `sp.sheet.fine_move` "Fine move", `sp.sheet.unlock_all` "Unlock all", `sp.sheet.aria.open_x` "Options for {code}", `sp.fine.aria.step_x` "Step {mm} mm · tap to change", `sp.fine.aria.done` "Finish fine move". Each has its reader in `:pano`. 1,936 keys; `Tx` regenerated; `unkeyed.tsv` stays empty; the ratchet lowered nothing and entered `NudgePad.kt` and `PhotoLift.kt` at 0. No key was deleted: every key the menu, the trash and the row read still has its reader on screen until I2b.

**Tests.** `:pano`: 112 test classes, 1,578 tests, 0 failures, 0 errors (P2N: 108 and 1,531). New: `MarkSheetPanelTest` 16, `CodeChipTest` 14, `NudgePadTest` 11, `PhotoLiftTest` 6. Changed: `FeaturesTest`'s inventory (decision 17). No earlier test was loosened or deleted.

**Type-checked here, and what that cannot prove.** kotlinc 2.0.21 from the Gradle cache, the real `:pano` classes and the stand-ins of §20: `SurveyPrepScreen.kt` whole, with its seven companions, has NO error (the 235 left are the same stub gaps in the five files this commit did not touch, count for count). With the two new branches taken out the compiler reports exactly the two `when`s as not exhaustive, so the check sees what it is there for. Both added lines use only `pickS` (declared in `SpPhoto` above them, and used by the branch beside it) and the type `SurveyPrepTouch.Hit.Code`. Not proven: anything the Compose compiler plugin or lint adds, and everything about a phone.

**Where to look first if CI's `:app` compile is red.** `SurveyPrepScreen.kt`, `pressId` (`SPS:2797-2804`) and `markGrab` (`SPS:2816-2820`): the two `Hit.Code` branches. Nothing else in `:app` changed.

### 23.3 I2b — I2 as built: the panel on screen, and nothing in a row under the photo but the tool row

**I2b switches the screen over to the rules of §23.2 and deletes what they replace.** Branch `port63-i2`, over I2a
(`ab47739`). `:app` is compiled only by CI; nothing has been seen on a phone. Nothing on the wire changes: no record
key, no reading key, no route. `Features.HELP_TOURS`, `SITE_PROGRESS` and `CHAINS` stay false; every mark type and kind
stays.

`SPS` = `SurveyPrepScreen.kt`, `MS` = `MarkSheet.kt` (the composable), `SPL` = `SurveyPrepLocks.kt`,
`SPD` = `SurveyPrepDraw.kt`, `SP360` = `SurveyPrep360.kt`, all under `APP/`; line numbers are this commit's.

**What Amit sees (2 · Mark, portrait, unless said).**

1. **Picking a mark changes nothing under the photo.** The row that named the picked item — its code, "move" /
   "corner" / "locked", its four nudges, its padlock — is gone. Under the photo stands the tool row, or the keypad in
   its place while a figure is being typed, or nothing where the phase has no tool row (Estimated, Client approved).
2. **The picked item's code is a chip on the photo**: a dark pill outlined in the item's own colour, reading `FW1 ▾`,
   standing over the item's top edge (or where §23.2's decisions 8–10 put it when that is not clear). It is drawn for
   the picked item whether held or not, at every stage, while no tool is on. Where the chip stands, the item's old
   code label is not drawn a second time.
3. **A tap on the chip opens the panel. So does a long press on any item** — the item is picked and held at the press
   (its handles are the sign that the press took) and the panel opens **when the finger lifts**, not under it.
4. **The panel slides up from the bottom.** It opens at half the window when its rows need more than that, else at its
   own height, with a small grip to pull it up whole. Its head reads the code, the item's name and its trade, with
   **Done at the right end of the head** — there is no ✕ and no Done at the foot. Under the head, **two lines of acts**:
   `Lock` (or `Unlock`) · `Duplicate` · `Fine move`, then `Lock all` (or `Unlock all`) and, **last and apart in a red
   outline, `Delete`**. Then KIND, TRADE, STATE and NOTE as the Mark sheet had them. A Tape and a chain, which had no
   sheet, get the head and the acts. A surveyed mark after Survey has no act at all, as its menu had none.
5. **Back, a swipe down and a tap on the dimmed photo cancel the panel**, losing what was typed, as the sheet did.
   Done keeps it. An act is Done followed by the act; Delete drops what was typed and deletes ("FW1 deleted", with
   UNDO). A refused act says why in the panel, in one line under the acts, and leaves it open.
6. **The panel takes no tap for its first 300 ms**, so the finger that opened it cannot press Delete or close it.
7. **The photo moves up under the panel** so the item the panel is about stays in view above it, and goes back when
   the panel closes. In landscape the panel opens whole, with the acts on one line, and the photo does not move.
8. **`Fine move` closes the panel and puts a pad over the photo**, in the bottom corner farthest from the item: four
   arrows, the step in the middle (1 mm / 5 mm, a tap switches) and a gold `✓` at its top right. The arrows nudge the part last touched
   — the whole item, or the tab, corner or end he last pressed. The pad goes at `✓`, at a tap on empty photo, or when
   a reading lands.
9. **Delete has one place: the panel's last act.** The red disc that floated beside a held mark is gone, on the photo
   and on the 360; the long-press menu is gone; no row deletes.
10. **On the 360** the panel opens by a long press only (no chip is drawn there), and Fine move's pad stands on the
    right.

**What was deleted.**

| Where | What went |
|---|---|
| `SPS` | The held item's row in `markPanel` (label, the two-line "what", the four nudges, the padlock, the open-sheet label) with `nudgeMark`; the long-press menu's state and block (`ctx`, `SpCtx`, `ctxSize`, `rootLeft`, `rootW`) with `ctxPick`; the floating trash — its press block in the gesture, its drawing, `trashAt`, `onDelete`; `markSheet` (the sheet's old state: `panel` holds it now) |
| `SPL` | `SpCtxMenu` with its four colours and the imports only it used |
| `SP360` | The 360's floating trash: `trashAt`, its press block, `P3Draw.trash`, the ink's trash paint, `P3Actions.delete` |
| `MS` | `MsDone` (the foot's Done) and the head's ✕ |
| `:pano` `DeleteGuard` | `menuTop`, `menuClear` and their four `MENU_*` constants. `last`, `CLEAR_DP`, `OUTLINE`, `INK` stay |
| `:pano` `SurveyPrepTouch` | The floating trash: `TRASH_DP`, `TrashKeep`, `keepOfMark`, `keepOfLine`, `trashSpot` |
| `:pano` `Pano360` | `Trash`, `trashOf` |
| `:pano` `Pick` | `trash`, `Row`, `row` (the row's own rules) |
| `:pano` `StepRoute` | `heldRowDp`, `Under.HELD`, `Under.ROW`: under the photo is `NOTHING`, `TOOLS` or `KEYPAD` |
| Tests | `TrashSpotTest` (12 tests) deleted with what it tested. Every other test that pinned what went was REWRITTEN to pin what stands in its place — see Tests below |
| Texts | Four keys, each read only by the row: `life.aria.open_mark_sheet_x`, `sp.corner`, `sp.locked`, `sp.move` |

**Added in `:pano` beside §23.2's, each with its test** — the screen had four small decisions to make that were not
yet rules: `SurveyPrepTouch.chipText` (the chip's words); `MarkSheet.standsWhole`, `opensTyping`, `opensWhole(land,
view)` (when the panel is whole: decision 2 below); `NudgePad.onBody`, `touched`, `afterEvent` (which part Fine move
nudges after each event, and when the pad goes).

**Decided here, where the design was silent — each can be turned round.**

1. **Back always answers; the first 300 ms stop a swipe down and a tap on the dimmed photo.** §23.2's decision 4
   says the same. The sheet asks `MarkSheet.answers` before a swipe or the dimmed photo hides it; the library's own
   back press does not ask, and `onCancel` is not guarded, so a sheet can never be hidden and left with its window up.
2. **The panel stands whole while a box has the keyboard, and opens whole where it opens on a box** (a Note just
   placed, a Drop's Why). At the half rest the keyboard would cover the box he is typing in. In portrait, after the
   keyboard closes, the first Back brings the whole panel to its half rest and the second closes it (the library's).
3. **The reference rectangle's long press is nothing now.** It is no item and has no panel; its padlock already stands
   in 1 · Lines' row, which is the one place it locks. The menu was not kept alive for it alone. A long press on
   1 · Lines does nothing.
4. **Done on a Note with no words says so in the panel** (the line under the acts), not in the note line under the
   photo, which the panel covers.
5. **Fine move's pad is drawn by Compose over the photo pane** (and so over the 360), last, so its cells take a press
   before the photo. A dim arrow still takes its press and does nothing; the three empty cells are the photo's.
6. **A tap on an END of the held Tape, Line or area keeps it held** and makes that end the part last touched. It used
   to fall through as a tap on empty photo and let the item go — which would also have dropped the pad.
7. **The part last touched survives a tap on the chip**, so "press a corner, open the panel, Fine move" nudges that
   corner.
8. **The chip has no screen-reader node of its own** (it is drawn on the photo's canvas); the panel's title reads
   "Options for FW1".
9. **`stateFirst` is not acted on in `:app`.** STATE starts about 200 dp down, above the half rest, and a focused Why
   box brings itself into view; no scroll was added.

**What §23.2 left for I2b to settle.** The reference rectangle's long press: decision 3. The 360: long press only,
its trash gone. The hand-anchored height plate beside a chip that falls right of a tall mark: not changed, still to be
looked at on the phone. The four-corner closing check's sentence: still Q2's.

**Left in `:pano` with no screen caller, not deleted in this slice:** `SurveyPrepEdit.menuHeaderOf` and `menuItems`,
and `SurveyRef.menuHeader` / `menuItems` (the reference rectangle's Lock · Cancel rows), with their tests.
`SurveyPrepEdit.menuItemsOf` stays in use: `MarkSheet.acts` builds the panel's acts from it, so the phase's cuts are
kept in one place. `deleteMark`'s Restore and Drop-sheet branches cannot be reached from the screen any more (a mark
past Existing has no Delete cell) and are kept as they were.

**Tests.** `:pano`: 111 test classes, 1,572 tests, 0 failures, 0 errors (I2a: 112 and 1,578; `TrashSpotTest`'s 12 gone,
6 added). `MeasureScreenTest` (15 → 17) now pins: **nothing stands under the photo but the tool row** (no figure text
in any state, the picked item's row gone); **no delete control anywhere but the panel** (no row, no disc on the photo
or the 360, no menu — and in the panel it is the last act); **Done is in the panel's head** (no close glyph, no foot
Done; half rest in portrait, whole in landscape and while typing); and the chip, the long press at the lift and the
photo's lift. Rewritten, not deleted: `DeleteGuardTest`, `Pano360Test`, `CodeChipTest`, `PickTest`, `OneStepTest`,
`QuadMeetsF1Test` (and `DESIGN-quad.md` §10's notes, which named the row and the trash), `RectanglePinTest` (its
`trash` section is `chip`), `NotePinTest`, `BodyMoveTest`, `FeaturesTest`, `PhaseToolsTest`, `MarkSheetTest`. Added:
`NudgePadTest` +3, `MarkSheetPanelTest` +1.

**Texts.** No key added. Four deleted with their last reader (above); `strings-mr.json` loses those four and nothing
else. 1,932 keys; `Tx` regenerated (1,861 accessors); the ratchet lowered nothing; `unkeyed.tsv` stays empty;
`mr-pending.tsv` unchanged at 29 keys; the accessors nothing calls by name stay 657.

**Type-checked here, and what that cannot prove.** kotlinc 2.0.21 from the Gradle cache, the real `:pano` classes and
hand-written stand-ins for Compose and Android in their real packages: `MS`, `SPS` and `SPD` have NO error; the 192
left are stub gaps in files or lines this commit did not write (`SurveyPrepTools.kt` 134, `SPL` 33 — canvas drawing
calls, `SP360` 13 — bitmaps, `SurveyPlanScreen.kt` 12), none on a changed line. Five errors planted in a copy (a name
used where it is not in scope, twice; a `:pano` function that does not exist; two arguments swapped; a parameter that
does not exist) are each reported. **Every name each added `:app` line uses was checked to be in scope where it is
written** — a parameter of that composable, a `val` of that function declared above it, or an import — the fault of
the last build's one compile error; local functions are declared above their callers. **Not proven:** the stand-ins
are written from memory of the real signatures (`ModalBottomSheet`, `rememberModalBottomSheetState`, `SheetValue`,
`SheetState.expand`, `LocalView`, `onFocusChanged`, `positionInRoot`, `Modifier.offset { }`), though `ScopeSheet.kt`
already compiles the same sheet state with a `confirmValueChange`; anything the Compose compiler plugin or lint adds;
and everything about a phone — above all how the sheet rests, what Back does to it, and whether the grip reports the
panel's top as it moves.

**Where to look first if CI's `:app` compile is red.** (1) `MS:179-219`, `SpMarkSheet`: the sheet state with its veto,
`sheet.expand()`, `dragHandle = grip`; and `MsGrip` (`MS:227`). (2) `MS:494` and `MS:556`, the two `onFocusChanged`.
(3) `SPS:2625-2638`, `liftPx` in `SpPhoto`, and `SPS:3010-3011`, the two boxes with `offset { }`. (4) `SPS:3530`,
`SpNudgePad`. (5) `SPD:537-579` and `SPD:716`, the chip. (6) `SP360:95-131`, `P3Actions`, with its one constructor
call in `SPS`.

**Three things for Amit to look at first, on the phone.**

1. **Pick a window, tap its `FW1 ▾` chip.** The panel should come up half way with Done at the top right, the photo
   should move up so the window is still in view, and Delete should be the last thing in the second line, in red, away
   from the others. Then long-press a door: nothing should open until the finger lifts.
2. **Look under the photo while picking and letting go of marks.** Only the tool row should ever be there. Nothing
   should appear, move or change height as a mark is picked.
3. **`Fine move` on a mark near the bottom of the wall.** The pad should stand in the corner away from the mark, the
   arrows should move it 1 mm a press, and `✓` should take the pad away. Then press one corner of a mark, open its
   panel, `Fine move`: the arrows should move that corner alone.

### 23.4 The review of I2 (23 Nov 2026)

Two reviewers read the three commits of this branch — P2N (`7dacbbc`), I2a (`ab47739`), I2b (`76811cf`) — and reported
six findings: two major, four minor, one of the minor a record with nothing to fix. **All six are confirmed in the code;
none is declined.** Each confirmed fault is fixed in one commit over I2b, each with a `:pano` test that fails without
the fix (proved by putting the old behaviour back and running it: nine tests go red for the pure rules, four for the
`:app` sources). `:app` is compiled only by CI; nothing has been seen on a phone. Nothing on the wire changes.

`MS`, `SPS`, `SPD` as in §23.3; line numbers are this commit's.

#### The findings, the verdicts and the fixes

1. **Portrait: the panel fell back to its half rest whenever it was resized, so the keyboard coming up undid
   `sheet.expand()` and hid the box being typed in — CONFIRMED (major).** Confirmed in the library's own source, read
   here: androidx `ModalBottomSheet.kt` at commit `10ffa70a` answers `PartiallyExpanded` for an EXPANDED sheet whenever
   a half anchor exists (its anchors lambda, lines 256–268: `PartiallyExpanded, Expanded ->` is one branch), and the
   sheet's dialog pads its own content for the keyboard (line 166, `Modifier.fillMaxSize().imePadding()`), so the keys
   rising change the sheet's height, its anchors, and so its target. At commit `0a8673ff` the branch is split and
   `Expanded` stays `Expanded` (lines 312–327). Not verified here: the dates of those two commits, which release each
   is in, and that compose-bom 2024.12.01 is material3 1.3.1 (the reviewer's statements; this session cannot reach
   Google's Maven or GitHub's commit pages). The fix does not depend on them: it is right on a library with or without
   the retarget.
   **Fixed — the half rest is the panel's OWN height, never the library's anchor.** The library's sheet is given NO half
   anchor at all (`skipPartiallyExpanded = MarkSheet.SKIPS_LIBRARY_HALF`, always true; `MS:209`): it is exactly as high
   as its content, so a resize has nowhere to send it. The half rest is a CAP on that content
   (`MarkSheet.contentCapDp(windowDp, land, whole)`: half the window less the grip, in portrait, while the panel is not
   whole; `MS:216`, `MS:274`): the head with Done and the acts stay, the blocks scroll under them. The cap goes when the
   panel is WHOLE (`MarkSheet.wholeAfter`): a box took the keyboard (`MS:211`), or he pulled it up (`MS:213`). Nothing
   calls `sheet.expand()` any more; the coroutine scope it needed is gone.
   What this decides, each of which can be turned round:
   - **He pulls the panel up by dragging its blocks up** — their first scroll makes it whole (`MS:272-273`), as a drag
     up on a library sheet's content expands it. A drag up on the grip or the head alone moves nothing (the sheet has no
     anchor above the one it stands at); a drag down anywhere closes it, as before. The grip takes no tap: a tap that
     misses a 16 dp bar lands on the dimmed photo and cancels the panel.
   - **Once whole it stays whole** until it closes. A panel that shrank again as the keyboard went would move under
     the thumb.
   - **There is ONE Back: it cancels.** §23.3's decision 2 ("the first Back brings the whole panel to its half rest and
     the second closes it") was the library's half anchor, which is gone. With the keyboard up the first Back still
     closes the keyboard.
   - **"Half the window" is half the height the configuration reports** (`LocalConfiguration.screenHeightDp`: the
     app's window less the system bars), so on the Mi A3 the panel's top stands a little under the 378 dp of §6.
   - With the keyboard up the library lifts the whole sheet over the keys (its own `imePadding`), so the panel is all
     above them, whole, and its blocks scroll where the window is too short.
2. **Fine move after something was typed in the panel was two ↶ steps — CONFIRMED (minor).** `panelAct` took Done's
   snapshot, `fineMove` took none, so `stepsToDrop` had nothing to merge; the first nudge then took a second step
   (`NudgePad.press`, `stepTaken` false). **Fixed:** `NudgePad.start(…, stepTaken)` — the Fine move begins with its one
   step already taken when Done took one (`NudgePad.doneTookStep(before, afterDone)`; `SPS:1307`, `SPS:1256-1263`). One
   ↶ takes back the nudges and what was typed together, as for Lock, Duplicate and Lock all. Typed, then Fine move,
   then `✓` with no nudge: Done's step stands, alone.
3. **No compile fault found in the three commits — RECORDED, nothing to fix.** The reviewer ran `:pano` (111 classes,
   1,572 tests, green), the generator and the ratchet (tree clean), and kotlinc against the builder's stand-ins (no
   error in `SPS`, `MS`, `SPD`; four planted errors each reported), and checked by hand the names each changed line
   uses, the deleted symbols, and the run-time traps (panel open on a gone item, Fine move after ↶, ✓ Save twice,
   rotation). Its own limits stand for this commit too: the stand-ins are hand-written, so nothing the Compose compiler
   plugin or lint enforces has been compiled, and nothing has run on a phone. The lines it names as the first to look
   at are listed, with this commit's, below.
4. **Portrait: Delete stood 8 dp under `Fine move` — half of `DeleteGuard.CLEAR_DP` — and no test held the vertical
   gap — CONFIRMED (major).** Two act rows of 44 dp with cells of 36 leave 8 dp between the lines; `slots` puts
   `Fine move` in the last column of line 1 and Delete in the last column of line 2, straight under it; the cell's top
   and height were literals in `:app`, and the tests looked only at same-row neighbours. The build matched the picture
   (8 dp there too) and not his words ("same for delete button for any item").
   **Fixed — the vertical clearance is a `:pano` rule, and `:app` draws every edge from it.** `MarkSheet.Slot` has its
   top and bottom; where line 2 holds Delete the whole line starts `DeleteGuard.CLEAR_DP` (16 dp) under line 1's cells
   (`MarkSheet.deleteDropDp`: 8 dp more; none where there is no Delete); `MarkSheet.actsDp` is the acts' height (96 for
   two lines with Delete). `MsActs` takes each cell's four edges from its slot and the height from `actsDp`
   (`MS:370-380`): the file holds no row arithmetic. Done's height is `MarkSheet.DONE_DP` (`MS:351`), so the test
   measures against the box that is drawn. `DeleteGuardTest` now holds, in portrait AND landscape, that Delete's box is
   at least 16 dp from every other act's and from Done's (portrait: 16 dp under the act over it, 24 dp from the one
   beside it; landscape: 24 dp from the act before it, 16 dp left of and 6 dp under Done, 17 dp in all).
   **The panel is 8 dp taller than the picture** (`mcft-new-5-panel.png`): the grip, the head and the acts are 152 dp,
   not §6's 144, still far above the half rest. The reviewer's other way — leave the column over Delete empty and move
   `Fine move` — departs from the picture more.
5. **Fine move's pad: the gutters between its cells and its three empty cells were live photo — CONFIRMED (minor).**
   Each key's press was on a 36 dp square inside its 40 dp cell, the empty cells were bare spacers, and the pad's
   column took no press — so a press 2 dp off a key went to the photo under the pad, where a tap on empty photo lets
   the item go and ends Fine move. The empty cells being "the photo's" was §23.3's decision 5; the gutters were not
   intended (`NudgePad.keyAt` has none). Both are reversed: a slip between ▶ and ▼ lands on an empty cell.
   **Fixed:** a key takes its press over its WHOLE 40 dp cell (the press comes before the 2 dp inset, which is only how
   the key is drawn; `SPS:3564`), and the pad itself — its empty cells and the 8 dp round it — takes every press no key
   took and does nothing with it (`SPS:3552`; the rule is `NudgePad.swallows`). `:app` still does not call `keyAt`: the
   presses are Compose's, and `MeasureScreenTest` pins the layout against the rule.
6. **Two lines of §6 were not on screen — CONFIRMED (minor), both.**
   - *The part Fine move nudges was not shown ("drawn solid").* I2b deleted the row that said "move" / "corner", with
     no successor, and did not list it as a departure. **Fixed:** the photo is handed the Fine move (`SPS:1770`,
     `SPS:1817`, `SPS:3439`; `SurveyPrepDraw.Marks.nudge`) and draws the handle it nudges SOLID — filled in the item's
     colour, ringed white, the colours of a plain handle turned round — and EVERY handle of the item when the arrows
     move it whole (`NudgePad.solid`; a mark's eight tabs at `SPD:672-682`, a Line's and an area's points at
     `SPD:871-876`, a Tape's ends at `SPD:926-931`). One solid handle: that part moves. All solid: the whole item
     moves. The reviewer suggested a heavier outline for the whole item; all handles solid says the same with the one
     sign. A point (a 50 mm spot) and a Note have no handle and show nothing: only the whole of them moves. A
     four-corner mark's corners are not drawn as handles yet (Q2's).
   - *A mark past Existing, long-pressed, did not open with STATE in view* (§23.3's decision 9 had said so).
     `stateFirst` was computed and tested and nothing read it. **Fixed:** such a panel opens WHOLE in portrait too
     (`MarkSheet.opensWhole(land, view)` reads `stateFirst`), so STATE and its moves are in view as it opens; no scroll
     was added. It applies wherever `stateFirst` is set: a long press on a mark past Existing, and a Drop opened on its
     why (which was whole already).

#### What this changes on the phone, against §23.3

- **§23.3, 4:** the panel still opens half way. It is pulled up by dragging the blocks up, not by the grip; once up,
  or once a box is tapped, it stays up. A long press on a wish (or any mark past Existing) opens it whole.
- **§23.3, 4:** the second line of acts stands 8 dp lower, so Delete is 16 dp under `Fine move`.
- **§23.3, 5:** Back cancels at once (after the keyboard, if it is up).
- **§23.3, 8:** while the pad is up the handle it moves is solid on the item — all of them when the arrows move the
  whole item — and a press on the pad's empty cells, between its keys or just beside it does nothing.
- Typed in the panel, then `Fine move`, then nudges: one ↶ takes all of it back.

#### Tests, texts, and what was type-checked

**`:pano`: 111 test classes, 1,575 tests, 0 failures, 0 errors, 0 skipped** (from the XML; I2b: 111 and 1,572). Added,
`NudgePadTest` +3: "nothing on the pad is the photo's", "Done's undo step is the Fine move's", "the part Fine move
nudges is drawn solid". Rewritten where they pinned the fault: `DeleteGuardTest` (Delete's box against every other
act's and Done's, both layouts; the screen's cell edges from the slot), `MarkSheetPanelTest` (152 and 172 for 144 and
164; every slot's top and bottom; the cap; `wholeAfter`; a long-pressed wish opens whole — and the Drop opened at
Survey's gate, which a test held at half, is whole: it is opened for its STATE), `MarkSheetTest` and
`MeasureScreenTest` (the sheet state with no half anchor, no `expand`, the cap, the pull; the pad's presses; the solid
handles; Fine move's step). No test was deleted.

**Texts.** No key added, moved or deleted. `Tx` regenerated (1,861 accessors) and unchanged; the ratchet lowered
nothing; `unkeyed.tsv` stays empty; `mr-pending.tsv` unchanged.

**Type-checked here, and what that cannot prove.** kotlinc 2.0.21 from the Gradle cache, the real `:pano` classes and
the stand-ins of §23.3 with one more (`derivedStateOf`): `MS`, `SPS` and `SPD` have NO error; the 192 left are the same
stub gaps in the same four files, count for count (`SurveyPrepTools.kt` 134, `SurveyPrepLocks.kt` 33,
`SurveyPrep360.kt` 13, `SurveyPlanScreen.kt` 12). Six errors planted on this commit's lines (a name used outside its
scope in `MsPortrait`, in `SpPhoto` and in `SpNudgePad`; a `:pano` function and a slot member that do not exist; a wrong
argument type) are each reported. **Every name each added `:app` line uses was checked to be in scope where it is
written**: `whole`, `cap`, `boxFocused`, `pulled` are `SpMarkSheet`'s own, above their uses; `MsPortrait` uses only its
parameters and its own `scroll`, `up`, `rest`; `fineNow` is declared at the top of the photo pane's box, above the
`SpPhoto` call and the pad that read it (and the later `val padNow`, which shared a name with the function `padNow()`,
is gone); `fine` is `SpPhoto`'s new parameter, read inside it; `before` and `mid` are `panelAct`'s; `SpNudgePad` uses
its parameters; the imports added are `heightIn`, `derivedStateOf`, `mutableStateOf` (`MS`) and `NudgePad` (`SPD`), and
the two no longer used are removed. **Not proven:** the stand-ins are hand-written (`heightIn`, `derivedStateOf`,
`detectTapGestures` with a trailing lambda, `pointerInput` among them); nothing of the Compose compiler plugin or
lint; and everything about a phone — above all that a column with a pointer input that does nothing keeps a press from
the photo under it (Compose's sibling hit-testing, read, not run), and how the sheet looks as its cap goes.

**Where to look first if CI's `:app` compile is red.** (1) `MS:198-216`, `SpMarkSheet`: `var whole by remember(land)
{ mutableStateOf(…) }`, the two lambdas that assign it, `cap`. (2) `MS:267-275`, `MsPortrait`: `derivedStateOf`,
`LaunchedEffect(up)`, `rest` (an `if` between `Modifier.heightIn(…)` and `Modifier`). (3) `SPS:3552` and `SPS:3564`,
`SpNudgePad`: `pointerInput(Unit) { detectTapGestures { } }` and the key's modifier chain. (4) `SPD:819`, `SPD:825`,
`SPD:843`, `SPD:899`: the `solid` lambda parameter and its two callers. (5) Still the reviewer's from I2b:
`MS:204-218` (the sheet state's veto, the nullable composable `grip`) and the two boxes with `offset { }` in `SpPhoto`.

**For Amit to look at first, on the phone** (before §23.3's three).

1. **Pick a window, tap its chip, drag the panel's lower part up, then tap its note.** The panel should rise whole
   and STAY whole as the keyboard comes up, with the note box above the keys.
2. **Look at `Fine move` and `Delete` in the panel.** Delete should stand clearly under and away from `Fine move`,
   about twice the gap between the other buttons.
3. **`Fine move`, then press between the arrows and on the pad's empty corners.** Nothing should happen, and the pad
   should stay. The handle the arrows move should be filled in; with nothing pressed first, all eight are.

### 23.5 Q2a — the four-corner mark's screen rules, pure (23 Nov 2026)

The slice after I2 is the four-corner mark (§8.2, §8.3; §14's Q2). Its pure half is built on branch `port63-q2`, over
`e892bb2`, and is written up where the four-corner design lives: **`DESIGN-quad.md` §11**. What it settles of THIS
design: the closing check's sentence, "still Q2's" in §23.2 and §23.3, is written with no figure
(`sp.measure.sides_say_x`, re-worded; §18 rule 1 holds for it — what the other sides MAKE the fourth is a figure nobody
measured); a refused corner nudge of Fine move's pad says one line and takes no undo step (`sp.shape.corner_stops`;
§6's pad); the panel's `Four corners` / `Rectangle` run as one pure step (`MarkSheet.shapeStep`), with `shape = false`
still the default until the screen turns it on; and "a four-corner mark's corners are not drawn as handles yet (Q2's)"
of §23.4 has its rule (`Quad.handles`, `NudgePad.solid` on `q0…q3`). No `:app` file changed.

### 23.6 Q2b — the four-corner mark on screen (23 Nov 2026)

Built over Q2a, in `:app`, and written up in **`DESIGN-quad.md` §12** (what Amit sees step by step, what changed in each
file, what was decided where the design was silent, the build note, the lines to look at first if CI's compile is
red). What it settles of THIS design: §8.3's shape row is ON — the panel's two calls name `shape = true` and its `when`
runs `Four corners` / `Rectangle` through `MarkSheet.shapeStep`; §23.4's "a four-corner mark's corners are not drawn as
handles yet" is closed — a held mark whose corners are free shows four round handles where its eight tabs were, the
one Fine move nudges solid; the code chip keeps the bounding box and stands 16 dp clear of the four corners as they
stand (§8.2); and §18 holds for the four sides and the diagonal as for every figure — nothing nobody measured, no `≈`.
`:app` is compiled only by CI and nothing has been seen on a phone.

---

## 24. Amit on 0.3.350 (23 Nov 2026)

Amit updated the Mi A3 to Play build 0.3.350 (slice I2 with its review, `e892bb2`: the panel that slides up) and
wrote one message at about 22:00 IST. Two of its points are about this screen and are this section's; they are built
in two commits, as every slice since I1 was: **F3a (this one) adds the pure rules to `:pano`, with their tests; F3b
switches the screen over.** Branch `port63-f3`, over Q2 (`d9bc010`). `:app` is compiled only by CI; nothing has been
seen on a phone. Nothing on the wire changes: no record key, no reading key, no route.
`Features.HELP_TOURS`, `SITE_PROGRESS` and `CHAINS` stay false.

The rest of the same message is about other things — which clients and projects his phone should hold, and that
renaming a site or a client and switching between sites must work — and names real clients, so it is not copied into
this repository. Those are other builds'.

`SPS` = `SurveyPrepScreen.kt`, `SPD` = `SurveyPrepDraw.kt`, `SP360` = `SurveyPrep360.kt`, `SPT` =
`SurveyPrepTools.kt`, all under `APP/`; line numbers are this commit's.

### 24.1 His words, verbatim

> "does tape tool make any sense now? as we don't want any foto measured dimensions on fone."

> "options like unlock duplicate etc are coming when i tap the mark type very hard. there should be a simple pull out
> dash which will let me pull up those optios."

### 24.2 Claude's reading — the pull-out dash

"When i tap the mark type very hard" is the LONG PRESS. 0.3.350 opens the panel two ways — a tap on the picked item's
small code chip (`FW1 ▾`), or a long press on any item — and he found only the second. So the panel gets a third way
in that looks like what it is: **the handle every bottom sheet has, standing at the foot of the photo whenever there
is a panel to pull up.**

**EVERY DECISION BELOW IS CLAUDE'S, not Amit's** — he asked for "a simple pull out dash" and no more. Each can be
turned round. *(Slice F3b turned three round as it built the screen — the end of 5 "from the CODE CHIP's tap box", and
12 and 13 whole: §24.7. The review of F3 then changed 5 again — only handles that are DRAWN, a held item's — and 7 and 8
— the grip is in no press order, and its press is judged by how far the finger moved: §24.8. They are left as written,
as the record of F3a.)*

1. **What it is.** A dark rounded tab, 72 × 20 dp, with a light 36 × 4 dp dash in it, its foot flush with the foot of
   the photo pane — in portrait directly above the tool row. Its touch box is 96 × 32 dp (the tab, 12 dp either side
   of it and 12 dp over it). It carries no word and no figure.
2. **Nothing new stands in a row under the photo, and the photo keeps its height** (514 dp with the tool row): the
   grip floats ON the photo. `StepRoute.Under` is what it was — nothing, the tool row, or the keypad.
3. **It is the pane's, not the photo's.** Zoom and pan do not move it; `PanelGrip.at` is handed the pane and what is
   drawn on it, and nothing of the view.
4. **When it is there** (`PanelGrip.shows`): an item is PICKED in 2 · Mark and its panel may open
   (`MarkSheet.panelOpens`: every item; never the reference rectangle) — held or not, at every quote stage — and
   - the panel is not already up, the keypad is not up, Fine move's pad is not up (the brief's three);
   - **no tool is armed** — added by Claude: with a tool on a tap places, and the code chip is not drawn either
     (`SPS:3544`), so the two ways in are offered together or not at all;
   - **no item is being dragged** — added by Claude: the grip would hop aside as a handle of the dragged mark neared
     it. It is back, wherever it is then clear, when the finger lifts.
   Not on 1 · Lines (nothing is picked there) and not on 3 · 360, where the panel still opens by a long press only
   and no chip is drawn (§11).
5. **Where it stands along the foot** (`PanelGrip.at`): CENTRED when its touch box is at least 16 dp
   (`PanelGrip.CLEAR_DP`, a tab's own reach, the chip's own clearance) from every HANDLE of the picked item — its
   eight tabs, its four free corners, a spot's middle, a Tape's, a Line's, an area's or a chain's points; the same list
   the chip keeps clear of, whether the item is held just now or not — from the CODE CHIP's tap box, and from any
   other box it is handed. Else **the nearest clear place to the left or the right** along the foot: the least slide
   from the centre that clears everything. **A tie goes RIGHT**, the thumb's side, as Fine move's pad does. Never off
   the pane: 4 dp inside both sides.
6. **No grip where no place along the foot is clear** (an area with a corner every 60 dp along the skirting; a pane
   narrower than 104 dp). The chip and the long press still open the panel. A grip within a handle's reach would
   take the press that resizes the mark — the fault the chip's own rule exists to end.
7. **The item's BODY is not kept clear of.** The grip may lie on the picked item, on a figure or on bare photo, and
   **beats each**: in `SurveyPrepTouch.hit` it comes where the chip does and before it — after the held item's
   handles, before a figure, the picked Tape's band, every mark and the empty tap that would let the pick go. **A
   handle of the held item never lies under it**: rule 5 keeps them 16 dp apart, and a handle is pressed within less
   than 16 dp. Were a caller to hand a grip that lies on a handle all the same, the handle keeps the press.
8. **The press** (`PanelGrip.press`), for a finger that went down in its box:
   - **a tap** — lifted anywhere inside the box — opens the panel;
   - **a pull up of 12 dp or more** from where it went down opens it AT ONCE, the finger still down, however far
     sideways the finger wandered, so the panel rises under the pull;
   - a long hold is a slow tap: it opens when it lifts;
   - a slip — lifted off the box without a pull up — does nothing. It was still the grip's press: it does not pan the
     photo, pick what lies under it or let the pick go.
9. **ONE way in for all three.** The grip is `Pick.options` (row 7), exactly what a tap on the chip is, and the screen
   then opens the panel through the one function the chip and the long press use (`openPanel`, `SPS:932` →
   `MarkSheet.openPanel`), `longPress` false as for the chip. So the grip's panel is the chip's: at its half rest in
   portrait, whole in landscape, and **deaf for its first 300 ms** (`MarkSheet.answers`) whichever way it opened.
   The long press keeps its one difference: on a mark past Existing it opens whole, with STATE in view.
10. **In landscape the phase band lies over the foot of the photo** (`bandOver`, `SPS:1799`; 20 dp), so the grip stands
    ON the band (`PanelGrip.footDp(true)`), not under it. The panel itself opens whole there and has no grip of its
    own; this grip is still the way to it.
11. **What else stands over the photo's foot** — the note line and the snackbar (`notesOver`, `SPS:1802`) — lifts the
    grip by its height when `:app` hands it as `foot`. Whether F3b lifts the grip over a note or lets the note cover it
    for its few seconds is F3b's to settle on the phone; the rule serves both. (As a box to AVOID a note would leave no
    grip at all — it is as wide as the foot.)
12. **Drawn by the photo's painter, on its canvas, and pressed through the photo's own gesture — as the code chip is;
    not a Compose box over the pane, as Fine move's pad is.** The handles and the chip it must keep clear of are
    known where the photo is drawn, in the same frame (`SPD:634`), so the grip can never be a frame behind them; and
    the photo's gesture already owns every press on the pane, with its magnifier, its pan and its long press. Hence
    the new `SurveyPrepTouch.Hit.Grip`.
13. **The code chip stays** (it is where the picked item is NAMED: §21, P4), **and so does the long press.** The grip
    has no screen-reader node of its own, as the chip has none; the panel's title reads "Options for FW1".
14. **No text.** Nothing is keyed for it.

### 24.3 Claude's reading — the Tape

A Tape's figure IS what the photo says: that was the tool (Amit, 14 Oct 2026: "act as a actual tape"). §18's rule 4
kept it as the one exception "until he rules", and A7 was to ask him. He has now asked the question himself, and its
second half answers it: a phone that shows no figure nobody measured has no place for a tool whose only product is
such a figure. **A length the surveyor wants is a Line, which takes a reading** from the D2 or the keypad.

**DECIDED BY CLAUDE — his message is a question, not a ruling — and turned round by ONE line**
(`Features.TAPES = true`). It answers A7 with "goes", and supersedes §18 rule 4, §7's "Measure — Tape, Line" (the Add
sheet's group is the Line alone) and every "Tape · Line" of the row in §2.1, §13 and §23.
*(Half an hour later HE RULED on it himself, on a selector: "Plain band, no figure" — §24.7. So the switch is his now;
and item 4's "an unpicked Tape is the yellow band alone" is superseded there: the band carries ITS CODE.)*

1. **`Features.TAPES = false`, built exactly as `CHAINS` was**: one constant; every rule that reads it is a pure
   function of `:pano` taking it as the default of its LAST parameter; `:app` asks with no answer of its own and never
   names the switch (`FeaturesTest` holds the inventory: 12 reads in 6 sources, none in `:app`).
2. **The Tape tool is offered NOWHERE.**
   - *The tool row*: `SurveyPrepPalette.offered` leaves it out, so `row(kind)` is Line · three types · More ▸ · `▸` —
     **six** slots, each a sixth of the row (`SPT:109` draws whatever the rule gives, every slot weighed alike).
   - *More ▸* lists mark types only and never held a drawing tool; *the palette's types* are types.
   - *The tool that is on*: `PhaseTools.toolFor` answers Select for the Tape's key whatever was last picked
     (`SPS:409`, the one answer the photo, the 360, the chip and the row draw from) — so no drag pulls one on the
     photo or the 360, no chip says "Tape · drag along the face · the photo gives its length", no guide is drawn for
     one, and a press on the end of a Tape that is there starts no new Tape from it.
   - *The last-used slot and any default tool*: there is none today (a tool goes off once it has placed its item, and
     the screen opens with none armed); I3's last-used slot is seeded with a mark TYPE and can never hold a drawing
     tool the row does not offer.
   - *Duplicate on a Tape* — Claude's reading of "offered nowhere": a copy of a Tape is a NEW Tape. Refused
     (`PhaseTools.copyOk`), and its act is not drawn in the panel (`MarkSheet.acts`), as for a chain. A Line and an
     area are copied as before.
   - *The tours*: no flow that would ship names the Tape. The flow `existing`, which never shipped, still lists the
     palette as "Select, Tape, Line, Chain, …"; whoever rewrites the tours drops the word, with the Chain's.
3. **A ROOM THAT ALREADY HAS A TAPE KEEPS IT** in its record, unchanged. It is drawn; a tap picks it; it moves by its
   band, by an end, and under Fine move's pad; its panel opens — `F-T1 · Tape`, with Lock · Fine move / Lock all ·
   Delete; it locks; it is deleted, and one ↶ brings it back. Hiding what a surveyor laid would be a second answer
   about the room.
4. **It is drawn as its plain band, with NOTHING MEASURED FROM THE PHOTO** on the screen's own painters — the editing
   photo and the 360:
   - no length figure (`PhotoFigures.tape`, `SurveyMeas.tapeFigure`: the figures' layout is not handed one);
   - **no graduations** (`SurveyMeas.ticksOf`) — Claude's reading: a tick every 100 mm from the hook, and `500`,
     `1000` printed beside the long ones, are figures measured from the photo as much as the length at its end is.
   **Its code is where every picked item's is: on its chip, `F-T1 ▾`, while it is picked** (§21, P4 — his own "it
   cosumes lot of space on line"). An unpicked Tape is the yellow band alone. *(The brief for this build said "its
   plain band with its code"; no code is added beside an unpicked band, because P4 took exactly that off every line.
   If he wants an old Tape named while it is not picked, that is a line in `PhotoFigures`.)*
   The Plan tab and the six drawings never drew a Tape, a Line or a chain; nothing changes there.
5. **A saved picture is NOT changed by this switch.** Its old painter (the `dims` mode of `drawMeas`, `quiet` false in
   `SPD:974`) still draws an old Tape with its band, its graduations with `500` / `1000`, and its tag
   `F-T1 1234 mm` — the photo's length, in the picture he shares. That goes with the saved pictures' own slice, M3
   ("Measured figures only", his ruling of 16 Nov), which rewrites that painter; `ticksOf(len, screen = false)` keeps
   it as it is until then, whichever way the switch stands.
6. **S5 is not edited.** `/projects` still draws a Tape's band and its photo length for the office (A9, still to be
   asked).
7. **Nothing is deleted.** `SurveyMeas`' Tape, its drag, its ticks, its tag, its icon, its hint and its texts are all
   still there, compiled on every build, and reached again by the one line.

**What changes the moment this commit is compiled, with no `:app` line edited for it** (the pure rules `:app` already
asks answer differently): the row has six slots and no Tape; no Tape can be pulled; an old Tape's panel has no
Duplicate; an old Tape's length is no longer among the photo's figures. **What waits for F3b** (the two painters ask
`:pano` by the old names — `FeaturesTest` pins the four lines as F3b's work list): the graduations on the photo and
the 360, and the 360's own length tag. Between the two commits an old Tape would show its ticks and no length on the
photo, and both on the 360; nothing ships between them.

### 24.4 What F3a built, function by function, and the `:app` site each is for

**The grip (`PanelGrip`, a new object; `PanelGripTest`, 14 tests)**

| New | Signature | The `:app` site that will call it (F3b) |
|---|---|---|
| `PanelGrip.shows` | `shows(p: SurveyPrep.Prep, pick: Pick.State, step: String, tool: String, panelUp: Boolean, keypadUp: Boolean, padUp: Boolean, dragging: Boolean = false): Boolean` | where `SpPhoto` builds the painter's `Marks` (`SPS:3544`, beside `chip = …`): `grip = which == "main" && PanelGrip.shows(prep, pick, mode, tool, panelUp, keypadUp, padUp, dragging)` — `panel != null` (`SPS:375`), `padOpen && pick.gold != null` (`SPS:2098`), `fineNow != null` (`SPS:1815`) are handed to `SpPhoto` as the pad's `fine` already is; `dragging` is the gesture's own `grab != null` |
| `PanelGrip.footDp` | `footDp(land: Boolean): Double` | the same place: `foot = PanelGrip.footDp(land) * dp` (+ the note column's height, if F3b lifts the grip over a note: §24.2, 11) |
| `PanelGrip.at`, `Place`, `CENTRE` / `LEFT` / `RIGHT` | `at(w: Double, h: Double, dp: Double, handles: List<DoubleArray> = emptyList(), avoid: List<Box> = emptyList(), foot: Double = 0.0): Place?`; `Place(tab: Box, dash: Box, touch: Box, how: String)` | `SPD:634`, right after the chip is placed and before the figures: `handles` are the ones the chip was handed (`SurveyPrepTouch.handlesOf(bb, spot, freeAt)`, `SPD:616`) or the item's points on screen (`scr`, `SPD:630`); `avoid = listOfNotNull(chipOf?.tap)`; the result goes into `Shown` (`SPD:277`, a new `var grip: PanelGrip.Place?`, cleared with the rest at `SPS:3552`) and its `touch` into the layout's keep-clear boxes (`codes`, `SPD:637`), as the chip's tap box does |
| the drawing | `Place.tab`, `Place.dash`; `TAB_COLOUR`, `TAB_ALPHA`, `DASH_COLOUR`, `TAB_RADIUS_DP` | `SPD:800`, after the chip is drawn: a round rect for the tab (its top corners `TAB_RADIUS_DP`), a round rect for the dash |
| `SurveyPrepTouch.Hit.Grip`; `hit(…, grip: Box? = null)` | the last parameter of `hit` | `markHit`, `SPS:2939`: `grip = shown.grip?.touch` beside `chip = shown.chip?.tap`. **`pressId` (`SPS:2951`) and `markGrab` (`SPS:2968`) already have their branch** — the one `:app` edit of this commit, forced by the sealed class |
| `Pick.tap` on `Hit.Grip` | answers `Pick.options(st)` (row 7), as for `Hit.Code` | `onTap` at `SPS:1854` needs nothing new: a TAP on the grip arrives there as `Hit.Grip` and opens the panel through `openPanel(pid)` — the chip's own line |
| `PanelGrip.press`, `Press`, `PULL_DP` | `press(g: Place, downY: Double, x: Double, y: Double, lifted: Boolean, dp: Double): Press` — `WAIT` / `OPEN` / `LOST` | the photo's gesture, `SPS:3226-3389`: when the `Down` finds `pressHit is Hit.Grip` (`SPS:3247`) the press is the grip's — on each move and at the lift `PanelGrip.press(…)`; `OPEN` runs the chip's line (`took(PanelGrip.open(pick))`, then `openPanel`) once and swallows the rest of the press; `LOST` ends it with nothing; the `LongPress` branch (`SPS:3372`) treats it as a slow tap (`heldTap = true`), as it does a figure |
| `PanelGrip.open` | `open(st: Pick.State): Pick.Out` — `Pick.options(st)` | the pull's `OPEN` above |
| `PanelGrip.hit` | `hit(g: Place?, x: Double, y: Double): Boolean` | only where F3b needs "is this press the grip's" outside `markHit` |

*(The review of F3, §24.8, took four of these rows out — `hit`'s `grip` parameter, `PanelGrip.open`, `PanelGrip.hit`
and `at`'s `avoid` — and changed `press`'s signature and `handles`'. The table is F3a's record.)*

**The Tape's switch (`Features.TAPES`; `FeaturesTest` +4, `PaletteTest` +1)**

| New or changed | Signature | The `:app` site |
|---|---|---|
| `Features.TAPES` | `const val TAPES: Boolean = false` | none: `:app` never names it |
| `SurveyPrepPalette.offered` (changed) | `offered(chains: Boolean = Features.CHAINS, tapes: Boolean = Features.TAPES): List<String>` | `SurveyPrepPalette.row(kind)` at `SPT:109` — unchanged, and answers six slots now |
| `PhaseTools.toolFor` (changed) | `toolFor(tool: String, stage: Int?, chains: Boolean = Features.CHAINS, tapes: Boolean = Features.TAPES): String` | `SPS:409` — unchanged |
| `PhaseTools.copyOk` (changed) | `copyOk(p: SurveyPrep.Prep, id: String, stage: Int?, picked: String?, chains: Boolean = Features.CHAINS, tapes: Boolean = Features.TAPES): Boolean` | `duplicateMark`'s guard in `SPS` — unchanged |
| `SurveyPrepEdit.menuItemsOf` (changed) | `menuItemsOf(tx, p, id, stage, picked, chains = Features.CHAINS, shape = false, tapes = Features.TAPES)` | through `MarkSheet` |
| `MarkSheet.acts`, `panel`, `actStep` (changed) | each gains `tapes: Boolean = Features.TAPES` after `shape` | the panel's two calls in `SPS` name `shape = true` and nothing else — unchanged |
| `PhotoFigures.tape`, `items`, `layout` (changed) | `tape(m: SurveyPrep.Meas, tapes: Boolean = Features.TAPES): String`; `items(…, ask: Boolean = true, tapes: Boolean = Features.TAPES)`; `layout(…, ask: Boolean = true, tapes: Boolean = Features.TAPES)` | the painter's one `PhotoFigures.layout(…)` call in `SPD` — unchanged |
| `SurveyMeas.ticksOf` (new) | `ticksOf(len: Double, screen: Boolean, tapes: Boolean = Features.TAPES): List<Tick>` | **F3b:** `SPD:993`, `for (tk in SurveyMeas.ticksOf(len, screen = quiet))` (a saved picture keeps its ticks); `SP360:1104`, `ticksOf(len, screen = true)` |
| `SurveyMeas.tapeFigure` (new) | `tapeFigure(len: Double, tapes: Boolean = Features.TAPES): String` — `""` while off | **F3b:** `SPD:1018`, a Tape being pulled on the photo, in `tapeShown(len)`'s place, the label not drawn when it is empty; `SP360:1121`, the 360's tag the same, its padlock then standing where `tapeTagAt` puts a tag of no width |

**The order the screen calls the grip's in (F3b).** Each frame of the editing photo: the chip is placed (`SPD:616`,
`630`) → `PanelGrip.at(w, h, dp, handles, listOfNotNull(chip?.tap), foot)` where `Marks.grip` → its touch box joins the
keep-clear boxes → the figures are laid out → the chip, then the grip, are drawn. Each press: `markHit` hands
`grip = shown.grip?.touch`; a tap arrives at `onTap` as `Hit.Grip` and opens the panel by the chip's line; a pull is
`PanelGrip.press`.

### 24.5 Found while building, not changed here

- **The Line's chip still says a photo length while a Line is PULLED**: "↔ along the face · 1234 mm"
  (`SurveyMeas.dirText`, asked at `SPS:2760` and `SP360:720`). The draft's own tag was taken off in I1
  (`PhotoFigures.DRAFT_TAG`), the chip's words were not. It is a figure nobody measured, on the phone, for as long as
  the finger is down. Taking it out re-words four keyed texts; it is not the Tape's, and is left for Amit's word or
  the next slice.
- **`SurveyMeas.listName` and `tapeNote` have no caller** since the list went (M2): "Tape · 1234 mm · from the photo"
  and "No reading box: a tape's figure is what the photo says…" are keyed and read by `:pano` alone; nothing draws
  them. Not deleted in this slice (their keys have a reader).
- **A wide box in `avoid` leaves no grip**: `PanelGrip.at` finds no place when something as wide as the foot stands
  within 16 dp of its row. That is why the note line is a `foot`, never a box (§24.2, 11).
- **The grip's side-step is not animated.** It is placed anew each frame; a pick that changes which handles stand at
  the foot moves it at once.
- **Two `:app` comments still say "seven slots"** (`SPT:86`, and the screen's header at `SPS:189` names the row with the
  Tape): `:app` was not edited beyond the sealed class's two branches, so they are F3b's to re-word.

### 24.6 Tests, texts, and what was type-checked

**`:pano`: 113 test classes, 1,613 tests, 0 failures, 0 errors, 0 skipped** (from the XML; Q2 at `d9bc010`: 112 and
1,594). New: `PanelGripTest` 14; `FeaturesTest` +4 (the Tape tool off; nothing measured from the photo on a Tape; a
room that has one keeps it; every entry reads the one constant, with F3b's work list); `PaletteTest` +1 (six slots).

**Tests MOVED, each with its reason written beside it — none deleted, none loosened:**
- `FeaturesTest`: "three switches and nothing else" is four; the seven signature pins of the chain's inventory name
  the `tapes` parameter each rule gained after its own.
- `PaletteTest`: F1's test shows what the CHAIN's switch took away with the Tape's switch named ON (seven slots), so
  it still pins F1 alone; "eight slots" names both switches ON; "at most one slot is lit" lost `wall / T` to two lines
  of its own (one lit with the Tape on, none with it off).
- `OneStepTest`: "seven equal slots" is renamed "six equal slots, seven with the Tape tool on" and holds both.
- `PhaseToolsTest`: `T` left the list of tools that follow the phase by default; all five follow it with both
  switches ON; the Tape is Select at every stage with its own off.
- `PhotoFiguresTest`: "the Tape keeps its own figure" is renamed "a Tape shows no figure while its tool is off, the
  number alone with it on" and holds both; the layout test names the switch ON for its old indices and holds the
  OFF layout (no Tape among the figures) first; the "no label carries a code or a unit" walk asks the Tape's label
  with its tool on as well.
- `MarkSheetPanelTest`: the Tape left the list of items whose acts include Duplicate, to lines of its own for both
  sides of the switch; `Lock all tapes` is found by what it is, not by its place.
- `CodeChipTest`: its helper's `when` over `Hit` has the new case.

**Proved by taking each rule out** (17 one-line changes to `:pano`, the whole suite run for each; every one turns tests
red): for the grip — the tie, its two places in the press order, its 16 dp, the boxes it is told of, the foot, the pad and the armed tool in `shows`, the pull that opens at once, and the tap's answer (ten); for the Tape — its figure, its graduations on the screen and in a saved picture, the tool that is on, the copy, the row, and what the figures' layout is handed (seven).

**Texts.** No key added, re-worded or deleted. `Tx` regenerated and unchanged (1,863 accessors); the ratchet lowered
nothing and entered `PanelGrip.kt` at 0; `unkeyed.tsv` stays empty; `mr-pending.tsv` unchanged.

**Type-checked here, and what that cannot prove.** kotlinc 2.0.21 from the Gradle cache, the real `:pano` classes of
this commit and the hand-written stand-ins of §23.4: `SurveyPrepScreen.kt` with its seven companions has NO error on a
line of this commit — the 192 left are the same stub gaps in the same four files, count for count
(`SurveyPrepTools.kt` 134, `SurveyPrepLocks.kt` 33, `SurveyPrep360.kt` 13, `SurveyPlanScreen.kt` 12), so every call
`:app` makes to a rule whose signature grew still resolves. With the two new branches taken out the compiler reports
exactly the two `when`s as not exhaustive; a misspelt case and a name out of scope planted on the same lines are each
reported. **Every name the two added lines use was checked to be in scope where it is written**: `pickS` is declared in
`SpPhoto` above `pressId` and is used by the branch the new case joins; the second line returns `null` and names only
the type `SurveyPrepTouch.Hit.Grip`. **Not proven:** anything the Compose compiler plugin or lint adds, and everything
about a phone — and nothing of the grip is drawn or pressed yet, so F3b's canvas and gesture code is still to be
written and checked.

**Where to look first if CI's `:app` compile is red.** `SurveyPrepScreen.kt`, `pressId` (`SPS:2951`) and `markGrab`
(`SPS:2968`): the two `Hit.Grip` cases. Nothing else in `:app` changed.

**For Amit to look at, once F3b is on the phone.**

1. **Pick a window.** A small dark tab with a light dash should stand at the bottom middle of the photo. Tap it, or
   pull it up: the same panel should come up as from the `FW1 ▾` chip. Let go of the window: the tab should go.
2. **Pick a door that stands on the floor in the middle of the wall.** The tab should stand to one side of the door's
   bottom handles, never on them — and dragging those handles should still resize the door.
3. **Look at the tool row.** Line, three types, More and `▸`: no Tape. A room that already has a tape should still
   show it as a plain yellow band, with no numbers on it, and it should still move and delete.

### 24.7 F3b as built — the grip on the photo, and the Tape off on the screen (23 Nov 2026)

One commit over F3a (`a8c8b2a`), branch `port63-f3`. `:app` is compiled only by CI; **nothing has been seen on a
phone.** Nothing on the wire changes. `Features.HELP_TOURS`, `SITE_PROGRESS` and `CHAINS` stay false. No text was
added, re-worded or deleted. Line numbers below are this commit's.

**Amit ruled on the Tape between the two commits.** On the selector that followed his message (23 Nov 2026, ~22:35 IST,
after he asked "what will happen to tape tool?") he chose **"Plain band, no figure"**: the tool is not offered, and a
Tape already in a room stays on the photo as a plain band **with its code**, no ticks and no number, and can still be
picked, moved and deleted. So §24.3 is no longer Claude's reading alone, A7 is answered by him, and the one place F3a
departed from it — no code beside an unpicked band — is built here as he chose it.

#### What Amit sees

1. **Pick anything on a wall** — tap a window. A small dark tab with a light dash stands at the bottom middle of the
   photo, directly above the tool row. **Tap it, or pull it up:** the options panel slides up — Lock · Duplicate · Fine
   move, Lock all · Delete, then kind, trade, state and note — the same panel the `FW1 ▾` chip opens and the long
   press opens. A pull opens it at once, the finger still down.
2. **It is never on a handle.** A door standing on the floor in the middle of the photo has its bottom handles where
   the tab would be: the tab stands to one side of them (right, on a tie), and they still resize the door. The
   `FW1 ▾` chip and the figures never lie on it either. *(Since the review, §24.8: only while the door shows its
   handles. Picked but not held — after Survey, locked, or reached by the walk — it shows none, and the tab stands in
   the middle.)*
3. **It goes when it has nothing to do:** while the panel is open, while the keypad is up, while Fine move's pad is up,
   while a tool is armed, while he drags the picked item, while a second finger is on the photo — and when nothing is
   picked. It is back when that ends.
4. **A note line or the snackbar at the foot of the photo lifts it:** it stands just above them and drops back to the
   foot when they go. In landscape it stands on the phase band.
5. **Nothing new stands under the photo.** The photo keeps its height; under it is the tool row, or the keypad, as
   before.
6. **The tool row has no Tape:** Line, three types, More ▸ and `▸` — six slots.
7. **A room that already has a tape** shows it as a plain yellow band with its code along it, `F-T1` — no ticks, no
   `500` / `1000`, no length. Tapped, it is picked: the code moves to its chip, `F-T1 ▾`, its two ends are handles,
   the tab stands at the foot. It moves by its band and by an end; its panel has Lock · Fine move / Lock all · Delete.
   On the 360 it is the band with `F-T1` past its far end.
8. **A saved picture is unchanged** — an old Tape still prints its ticks and `F-T1 1234 mm` there (slice M3's).
9. **With a screen reader** the tab is a button, "Options for FW1".

#### What changed in each `:app` file

`SurveyPrepScreen.kt` (SPS):
- `116` — `import …pano.PanelGrip`. The header comment (`187-199`) names the six-slot row, the Tape off and the grip.
- `396` — `var notesPx`: how high the note line and the snackbar stand over the photo's foot, px.
  `1817` — their column measures itself (`.onSizeChanged { notesPx = it.height }`, before its own 8 dp padding, so
  the margins are in it).
- `1883-1884` — `SpPhoto` is handed `panelUp = panel != null`, `keypadUp = padOpen && pick.gold != null` (the
  keypad's own condition, `StepRoute.underMark`'s) and `notesPx` — 0 unless a note or the snackbar is drawn.
  `2589` — the three parameters, after `fine`.
- `2719` — `var pinching`, in `SpPhoto`; `3476` set where the gesture sees a second finger; `3521` cleared in the
  gesture's `finally`. **The only lines of the photo's own gesture this commit touches.**
- `3153-3158` — **`val gripAt`**: the one question, `PanelGrip.onPhoto(…)`, asked as the photo is COMPOSED, with
  `padUp = fine != null`, `dragging = loupe != null || pinching`, the screen's one `free`, the gesture's own mapping
  (`toS`, which is the painter's) and `foot = PanelGrip.foot(land, dp, notesPx)`.
- `3563` — the painter's keep-clear boxes (`figKeep`) gain `gripAt?.touch`: the code chip and every plate keep off it.
- `3697-3700` — the grip itself, the LAST child of the photo's box: `SpPanelGrip(g, PanelGrip.said(tx, prep, pick),
  Modifier.offset { … g.touch.l, g.touch.t … }) { onTap(SurveyPrepTouch.Hit.Grip, null) }`.
- `3720` — **`SpPanelGrip`**, new: a 96 × 32 dp box with its own `pointerInput` (takes the finger as it goes down
  and every move after; asks `PanelGrip.press`; calls `onOpen` on `OPEN`; a system cancel opens nothing) and
  `semantics` (a button named by `said`, activated by the same `onOpen`); in it the 72 × 20 dp tab, top corners
  round, at the bottom centre, and the 36 × 4 dp dash in the tab's middle.
- `2983`, `3001` — F3a's two `Hit.Grip` branches: comments only. They are the sealed class's and are never reached,
  because the photo's gesture is handed no grip.

`SurveyPrepDraw.kt` (SPD): `1000` — `SurveyMeas.ticksOf(len, screen = quiet)` (a saved picture, not `quiet`, keeps
its ticks); `1027-1028` — a Tape being pulled asks `SurveyMeas.tapeFigure(len)` and draws no label for an empty one.
A plotted Tape's code needs no painter line: it is a plate of the figures' layout (`PhotoFigures.tapeLabel`, through
the one `PhotoFigures.layout(…)` call), drawn by `drawPlates` with every other label, turned along the band.

`SurveyPrep360.kt` (SP360): `1105` — `ticksOf(len, screen = true)`; `1125-1129` — the tag past the far end is
`SurveyMeas.tapeSays(if (draft) null else code, len)`: the code with the tool off, the length with it on, nothing for
one being pulled; no label is drawn for an empty one, and the padlock keeps its place.

`SurveyPrepTools.kt` (SPT): `86-91` — the comment over the row says six slots. No code line.

#### What `:pano` gained for it (each with its test)

| New | Signature | Asked at |
|---|---|---|
| `PanelGrip.onPhoto` | `onPhoto(p, pick, step, tool, panelUp, keypadUp, padUp, dragging, s, free, toPx, w, h, dp, foot = 0.0, avoid = emptyList()): Place?` — `shows`, then `handles`, then `at` | `SPS:3154` |
| `PanelGrip.handles` | `handles(p: SurveyPrep.Prep, s: String, id: String?, free: (SurveyPrep.Mark) -> Boolean, toPx: (Double, Double) -> DoubleArray): List<DoubleArray>?` — a mark's eight tabs, four free corners or a spot's middle; a Tape's, Line's, area's or chain's points; null: not on this face | through `onPhoto` |
| `PanelGrip.foot` | `foot(land: Boolean, dp: Double, notes: Double = 0.0): Double` — the taller of the phase band and the notes' column | `SPS:3157` |
| `PanelGrip.said` | `said(tx: Tx, p: SurveyPrep.Prep, pick: Pick.State): String` — `MarkSheet.optionsLabel` of the picked item's code | `SPS:3698` |
| `SurveyMeas.tapeName` | `tapeName(code: String?, chipped: Boolean, tapes: Boolean = Features.TAPES): String` — its code with the tool off; nothing while its chip names it, for one being pulled, or with the tool on | through the two below |
| `SurveyMeas.tapeSays` | `tapeSays(code: String?, len: Double, chipped: Boolean = false, tapes: Boolean = Features.TAPES): String` — `tapeFigure`, else `tapeName`: one label a Tape | `SP360:1125` |
| `PhotoFigures.tapeLabel` | `tapeLabel(m: SurveyPrep.Meas, picked: Boolean, tapes: Boolean = Features.TAPES): String` | `PhotoFigures.items`, in `tape(m, tapes)`'s place |

`Features.TAPES` is read 15 times in 6 sources now (F3a: 12), still none in `:app`.

#### Decided here, where the brief and F3a were silent or disagreed — every one Claude's

1. **The grip is a control of its own laid over the photo, with its own press — not drawn on the photo's canvas and
   pressed through the photo's gesture, as F3a's §24.2 (12) had it.** The brief for this build asked for exactly
   that, and the reasons hold: its press is its own BY CONSTRUCTION (it takes the finger as it goes down, so the
   photo under it never pans, picks, long-presses or lets the pick go, and the photo's 300-line gesture is not
   edited for it); and a screen reader finds it, which nothing drawn on a canvas can be (§24.2 (13) said it had no
   node of its own). F3a's worry — the grip a frame behind the handles it keeps clear of — does not arise: it is
   placed where the photo is COMPOSED, from the same view, pick and model the painter then draws from, in the same
   frame.
2. **So the grip is placed FIRST and the chip AFTER it** (the reverse of §24.2 (5)). Composition cannot know where the
   painter will put the chip; the painter can be told where the grip is. `gripAt.touch` joins the boxes the chip and
   every plate keep off. Either way the two never overlap; where the grip takes the chip's place below a mark, the
   chip takes its next place (left, right, inside), or there is none and the grip is the way in.
3. **ONE function still.** The control calls `onTap(SurveyPrepTouch.Hit.Grip, null)` — the function every tap on the
   photo is handed to — so the dialog asks `Pick.tap`, which answers `Pick.options` for the grip as for the chip, and
   the chip's own line (`SPS:1871`) opens the panel through `openPanel` (`SPS:946`). No `openPanel` call was written
   for the grip. A screen reader's activation runs the same function.
4. **What of F3a's `:pano` the screen does not call, and why it stays:** `SurveyPrepTouch.hit`'s `grip` parameter (the
   screen hands none — the control stands over the canvas, which keeps that order by construction), and
   `PanelGrip.open` (the tap goes through `Pick.tap`). Both are the rule for a caller that presses the grip through
   the photo's gesture; their tests stand. `Hit.Grip` itself IS used: it is what the grip hands the tap's function.
   ***TURNED ROUND BY THE REVIEW (§24.8, finding 2): they do not stay.** A rule nothing calls is a second answer to a
   question that has one — the house rule is no fallbacks. `hit`'s `grip`, `PanelGrip.open`, `PanelGrip.hit` and
   `at`'s `avoid` are deleted, with the tests of them. `Hit.Grip` stays.*
5. **No grip for an item of another face.** The pick can name one (the 360 can leave it on another face); the chip is
   not drawn for it, and neither is the grip (`PanelGrip.handles` answers null).
6. **A note lifts the grip; it does not cover it** (§24.2 (11) left this to F3b). The snackbar comes up as a mark is
   placed — exactly when he may want its options — so the tab stands above it rather than under it for those seconds.
   It is lifted by the notes' column as laid out, margins included; one frame after a note appears.
7. **"Dragging" is the magnifier.** The screen's sign that a grab is moving the item is the loupe, which is up exactly
   then (`loupe != null`); no line of the gesture was added for it. **And a pinch hides the grip too** — added by
   Claude: without it a pinch with one finger on the tab could pull the panel up as that finger moved. This is the one
   edit to the photo's gesture (two assignments).
   ***WRONG AS BUILT, and corrected by the review (§24.8, finding 4).** Those two assignments were in the photo's own
   gesture, and that gesture NEVER STARTS while the first finger is on the grip: the grip takes that finger's press,
   and the gesture waits for a first press nobody has taken. So with the grip's finger down first the photo saw no
   pinch, `pinching` was never set, the grip stayed, and the finger on it could drift up 12 dp and open the panel
   while the other hand "pinched". The two assignments are gone — the photo's gesture is byte for byte what it was
   before F3 — and ONE counter on the photo's box says it instead (`PanelGrip.twoDown`).*
8. **The tab is drawn by the rule's numbers and by alignment** — a `TOUCH_W × TOUCH_H` box at `Place.touch`, the tab at
   its bottom centre, the dash in the tab's middle — not by reading `Place.tab` and `Place.dash`. They are the same
   boxes (`PanelGripTest` holds it wherever the grip stands).
9. **A pull opens with the finger still down, and the rest of that press is nobody's.** The panel opens, the grip
   leaves the screen with it, and the photo's gesture never saw the finger go down, so it does nothing with what is
   left of the press. The panel's own first 300 ms take no tap.
10. **The Tape's code, as he chose it:** along the band of an UNPICKED Tape — a label like every other, turned along
    the band, kept off the chip, the grip and the other labels, and no tap target (a tap on it picks the Tape by its
    line); for the PICKED one on its chip alone, never twice, as a mark's code is not drawn twice. On the 360, which
    draws no chip, past the band's far end, picked or not. It is the one label on the photo that is a code:
    `PhotoFiguresTest`'s walk "no label carries a code" holds it apart, by name, and every other label still goes
    through the walk.
11. **No key.** The grip has no word; a screen reader's name for it is the panel's existing `sp.sheet.aria.open_x`.

#### Decided at the review, and NOT changed (23 Nov 2026)

Three things the two reviewers raised and that were ruled on before the fix was written — **by Claude, none of them
by Amit.** Each is a decision, not an oversight; each can be turned round.

1. **The grip's touch box stays 96 × 32 dp, over a 72 × 20 dp tab.** A mark that lies under that box while ANOTHER
   item is picked cannot be tapped through it. It is reached by tapping empty photo first — which lets the pick go
   and takes the grip away — and then the mark. An easy target for a thumb outranks that case.
2. **An item whose only clear place for its code chip is on the grip gets no chip.** The grip is placed first and the
   chip keeps off it (decision 2 above); where every other place for the chip is within a handle's reach or off the
   photo, there is none, and the grip opens the same panel (`PanelGripTest`: "the code chip keeps off the grip, never
   the reverse").
3. **The code chip's own tap was traced end to end and no fault was found.** The chip is drawn 22 dp high (its tap box
   is 44 × 28 dp at least); the likeliest reason he found only the long press on 0.3.350 is that he tapped the MARK, not the chip. The grip shares
   only the tail `Pick.tap` → `options` → `openPanel` with the chip — the tail the long press uses too — so nothing of
   the chip's own press is under the grip's.

#### Known, and left

- ~~**A pinch that begins with one finger on the tab zooms the photo** (the photo's gesture counts every finger on it)
  and hides the grip; it does not open the panel unless that finger moved 12 dp up before the second landed.~~
  **FALSE, both halves** (the review, §24.8, finding 4). The photo's gesture does not start for a finger the grip
  took, and it does not start for the second finger either while the first is still down — so such a "pinch" zoomed
  nothing, hid nothing, and the panel DID open if the grip's finger rose 12 dp. As fixed: the second finger hides the
  grip and loses the press on it; the photo still does not zoom from that touch (both fingers lift, and the next
  pinch is the photo's). Left so: a pinch that starts on a 72 × 20 dp tab is a slip, not a wish.
- **A note standing over a handle row.** With a note up, the grip stands higher on the photo and keeps clear of the
  handles that are up there; where none of that row is clear there is no grip until the note goes.
- **The grip's side-step is not animated**, and it is not drawn while the picked item is off the photo's edge any
  differently: it is the pane's, so it stays, and opens the panel of an item scrolled out of view.
- **The Line's tool chip still says a photo length while a Line is pulled** (§24.5); `SurveyMeas.listName` and
  `tapeNote` still have no caller. Neither is this build's.
- **S5 `/projects` still shows a Tape's photo length to the office** (A9).

#### Tests

**`:pano`: 113 test classes, 1,620 tests, 0 failures, 0 errors, 0 skipped** (from the XML; F3a: 113 and 1,613).
New: `PanelGripTest` +5 (the handles; the foot; the one question, and the chip kept off the grip; the screen
reader's name; the control's shape and press), `MeasureScreenTest` +2 (**the grip opens the panel by the one function
— and nothing new stands under the photo**; **no Tape tool is offered — and a Tape a room already has is drawn by the
rules as its plain band with its code**).

**Pins MOVED, each with its reason written beside it — none deleted, none loosened:**
- `FeaturesTest`: F3a's four-line work list (`tapeTicks(len)` twice, `tapeShown(len)` twice) is the four lines as
  switched over, and no app source may ask the old names; the inventory counts 2 → 4 (`SurveyMeas`) and 3 → 4
  (`PhotoFigures`) for the code's three rules; the layout's pinned line names `tapeLabel`; "the layout is not handed
  it" is "handed no figure of it — its code, or nothing for the picked one".
- `PhotoFiguresTest`: the tool-off layout holds the unpicked Tape's code plate (and none for the picked one); the
  "no label carries a code" walk holds the band's name apart.
- `QuadMeetsF1Test`: `free = free,` is counted twice — the grip's handles are asked with the same one value — and the
  painter's is the last.

**Proved by taking each rule out** (16 one-line changes to the new `:pano` rules, the whole suite run for each; every
one turns tests red): the foot as a sum; a spot's middle, the free corners, the box's own corners, a chain's points and
the face in `handles`; `shows`, the missing item and the foot in `onPhoto`; the screen reader's name; and for the code —
the chip, the tool on, the name itself, the chip in `tapeSays`, the picked item and "only a Tape" in `tapeLabel`.

**Texts.** None. `Tx` regenerated and unchanged (1,863 accessors); the ratchet lowered nothing; `unkeyed.tsv` and
`mr-pending.tsv` unchanged.

**Type-checked here, and what that cannot prove.** kotlinc 2.0.21 from the Gradle cache, this commit's real `:pano`
classes and the hand-written stand-ins for Android and Compose (`scratchpad/f3-typecheck/`): `SurveyPrepScreen.kt`
with its seven companions has NO error on a line of this commit — the 192 left are the same stub gaps in the same
four files as at F3a, message for message. Fourteen errors planted on this commit's own lines (a misspelt rule, a name
out of scope, swapped arguments, a wrong type, a missing argument, a lambda that returns nothing, a misspelt
property, on all three files) were each reported. **Every name each added `:app` line uses was checked to be in scope
where it is written**: in the dialog, `panel`, `padOpen`, `pick`, `note`, `snackText` and the new `notesPx` are its
own state, declared above `notesOver` and `photoPane`; in `SpPhoto`, `prep`, `pick`, `mode`, `tool`, `tab`, `rect`,
`free`, `fine`, `onTap` and the three new ones are parameters, `loupe`, `boxW`, `boxH`, `density`, `land`, `tx`, `toS`
and the new `pinching` are declared above `gripAt`, and `gripAt` above the canvas and the grip that read it; in
`SpPanelGrip` every name is a parameter, a local or an import the file already had. **Not proven:** the stand-ins are
not Compose — that a child's consumed press keeps the photo's `awaitFirstDown()` out, that `isConsumed` marks a
system cancel, how a screen reader reads the node; anything the Compose compiler plugin or lint adds; and everything
about a phone.

#### Where to look first if CI's `:app` compile is red

1. `SPS:3720`, `SpPanelGrip` — the pointer loop (`ch.isConsumed`, `ch.pressed`, `ch.position`, `ch.id`), the
   `semantics { …; onClick { …; true } }` line, `Color(Int)` twice, `RoundedCornerShape(topStart = …, topEnd = …)`.
2. `SPS:3153-3158`, `gripAt` — the call's positional-then-named arguments against `PanelGrip.onPhoto`, and `toPx`
   (`toS` returns a `FloatArray`).
3. `SPS:1883-1884` and `2589` — the three new arguments and parameters of `SpPhoto`.
4. `SPS:3563` — `… } + listOfNotNull(gripAt?.touch)`: a list of `SurveyPrepTouch.Box` both sides.
5. `SPS:1817` — `.onSizeChanged { notesPx = it.height }`; `SPS:2719`, `3476`, `3521` — `pinching`.
6. `SPD:1000`, `1027-1028`; `SP360:1105`, `1125-1129` — the four Tape lines.

#### Three things for Amit to try first

1. **Tap a window, then pull the little dark tab at the bottom of the photo up.** The options should rise under the
   finger — the same panel as from `FW1 ▾`. Close it, tap the tab instead: the same. Tap empty photo: the window is
   let go and the tab goes.
2. **Zoom in until a door's bottom edge is at the bottom of the photo, and tap the door.** The tab should stand beside
   the door's bottom handles, not on them; dragging a bottom handle should still resize the door, the tab gone while
   it moves and back when the finger lifts. `FD1 ▾` should not sit on the tab.
3. **Look at the tool row, and open a room that already has a tape.** No Tape in the row. The old tape should be a
   plain yellow band with `F-T1` on it and no numbers; tapped, it should show `F-T1 ▾` and the tab; pulled up, Lock ·
   Fine move and Delete — and it should still slide along the wall by its band.

### 24.8 The review of F3, and what was done (23 Nov 2026)

Two reviewers read F3a and F3b (`a8c8b2a`, `cff09e5`) before anything shipped. This is ONE commit over F3b on
`port63-f3`: what they found, the verdict on each, and the fix — or the decision not to change it. `:app` is compiled
only by CI; **nothing has been seen on a phone.** Nothing on the wire changes. No text was added, re-worded or deleted.
`Features.HELP_TOURS`, `SITE_PROGRESS`, `CHAINS` and `TAPES` stay false. Line numbers are this commit's.

#### The findings, the verdicts and the fixes

**1. "The magnifier still shows a Tape's ticks, its `500` figures and `F-T1 1234 mm`" — NOT REPRODUCED; the rule
behind it was wrong all the same, and is fixed.** The reviewer read `tape()`: the painter said
`val quiet = o.mode == "main"`, the magnifier draws with mode `"loupe"`, so in it `ticksOf(len, screen = false)` and
`tapeTag` would run. They would — but **the magnifier draws no Line, Tape or chain at all**: `drawMarks` calls
`drawMeas` behind `if (o.mode != "loupe")` (`SPD:791`, since v52 slice 9: the magnifier shows the photo under the
finger, and a tape's band would hide what is being aimed at). So no length reached the phone, and dragging a Tape's
end or a mark beside one shows the bare photo at 3×, as it did. What WAS wrong: "which painter is the screen's" was
answered as "the editing photo's main view", which called the magnifier a saved picture — one deleted condition from
the photo's length at three times the size. **Fixed as a rule:** `SurveyMeas.onScreen(mode)` — every mode but a saved
picture's (`SurveyMeas.SAVED_MODE`, `"sheet"`), so a mode nobody has named yet is the screen's and fails towards no
photo figure — asked at `SPD:899` (`val quiet = SurveyMeas.onScreen(o.mode)`). The magnifier still draws no Tape; a
saved picture keeps its ticks and its tag exactly as before (slice M3's). **The 360 has no magnifier**, its Tape asks
`ticksOf(len, screen = true)` and `tapeSays`, and no other path there writes a Tape's length. Pinned (`FeaturesTest`,
`MeasureScreenTest`): the rule for `main`, `loupe`, `sheet` and an unnamed mode; the painter's one line; the
magnifier's gate, read as written; that only the saved pictures' writer hands `"sheet"`.

**2. Dead code that gave a second answer — CONFIRMED, deleted.** F3b made the grip a control over the photo and left
F3a's other design in `:pano`, tested and uncalled:
- `SurveyPrepTouch.hit`'s `grip: Box?` parameter and its two `onGrip` branches — the grip's place in the photo's
  press order. The photo's gesture never sees a press on the grip; `hit`'s body is what it was before F3.
- `PanelGrip.hit` — `Place.touch.contains` under a second name.
- `PanelGrip.open` — `Pick.options` under a second name; the live path is `Pick.tap(…, Hit.Grip)`.
- the `avoid` boxes of `PanelGrip.at` and `PanelGrip.onPhoto` — the screen hands none: the chip keeps off the grip,
  not the reverse.

**Kept:** `SurveyPrepTouch.Hit.Grip` and its case in every exhaustive `when` (`Pick.tap`, `pressId`, `markGrab`,
`CodeChipTest`'s helper) — it is what the grip hands `onTap`. The KDoc that still described the deleted design is
rewritten (`SurveyPrepTouch.hit`, `Hit.Grip`, the `PanelGrip` header, `Place`, `at`, `CLEAR_DP`).

**3. A press on the grip was judged in a frame that moves — CONFIRMED, fixed.** `SpPanelGrip` added where the grip
STOOD AT THE PRESS to the finger's place inside the control AS IT STANDS NOW. The grip is re-placed under a resting
finger whenever a note line or the snackbar comes or goes, so a still finger read as a moving one: a note arriving
lifted the grip and the tap was lost; a note leaving dropped it and the panel opened with no pull. **Fixed:** the rule
is handed no place on the pane. `PanelGrip.press(downX, downY, dx, dy, lifted, second, dp)` takes where the finger
went down IN THE BOX and HOW FAR IT HAS MOVED SINCE; the control sums the finger's own moves — each event's place less
its place before, both as the control stands at that event, which is the finger's move and nothing else
(`SPS:3763`). A pull is 12 dp of rise from where the finger went down; a tap is a lift on the box as it stood then.
The control is no longer handed its `Place` at all.
*With it, decided by Claude:* **the grip takes only a press that went down ON its box** (`PanelGrip.onBox`,
`SPS:3752`, asked before the finger is consumed). The system hands a control this low the presses that land in the
8 dp over it (its minimum touch target is 48 dp, and the box is 32). `at` keeps the BOX 16 dp from every handle and
the painter keeps the chip and the plates off the BOX — so a grip that took those 8 dp would have had a handle a
tab's reach above it lose half that reach, and a tap on bare photo there do nothing. Such a press is left untouched
and is the photo's. *That the system hands the control those presses is read from the toolkit's rule, not seen on a
phone; if it hands none, the line never fires.*

**4. A second finger while one holds the grip — CONFIRMED, and worse than reported; fixed.** F3b's pinch flag was set
by the photo's gesture, which never starts while the first finger is the grip's (§24.7, decision 7, corrected
there). So the grip stayed and its finger could rise 12 dp and open the panel mid-"pinch". The fix asked for — "a
second pressed pointer in the grip's event ends the press" — is not enough alone: **a control is told only of the
fingers that went down on it**, so the grip never sees a second finger that lands elsewhere on the photo. **Fixed
with ONE counter on the photo's box** (`SPS:3174-3181`), which sees every finger on the photo, the grip's among them
(the grip is its child), and looks on the way DOWN to the children, so the grip reads the answer of the very event
the second finger lands in: `pinching = PanelGrip.twoDown(pinching, <fingers pressed>)` — two or more: yes; none: no;
one: what it was. While it is yes the grip is not shown (`dragging`, as before) and a press already on it is
`Press.LOST` (`press`'s `second`, read through `SpPanelGrip`'s new `second: () -> Boolean`). F3b's two assignments
are gone: **the photo's gesture is byte for byte what it was before F3**, and `MeasureScreenTest` holds that it
names neither `pinching` nor the grip.

**5. The grip kept clear of handles that are not drawn — CONFIRMED, fixed.** `PanelGrip.handles` listed the picked
item's tabs, corners and ends held or not. After Survey, for a locked mark and for a mark the walk reached, none is
drawn and none takes a press, yet near the foot the grip stepped aside or went. **Fixed:** it is handed the pick and
answers what the screen DRAWS — `Pick.handles` (held, and the picked item), which is what the screen hands the
painter as `tabs` and `ends` and the press as `Pick.handleId`, and for a mark `!locked`, the condition the painter
hands `Quad.handles`. A held item: as before. Not held: an EMPTY list — the grip is there, centred. (Null still means
no grip: nothing picked, or an item of another face.) No `:app` line changed for it: `onPhoto` is handed the pick
already. The painter's two lines and the screen's two are pinned beside it (`MeasureScreenTest`); if one moves, the
rule moves.

**Decided, and NOT changed** — the touch box's size, no chip where the grip stands on its only place, and the code
chip's own tap: §24.7, "Decided at the review".

#### What changed in each file

`:app` — `SurveyPrepScreen.kt` (SPS):
- `70` — `import androidx.compose.ui.input.pointer.PointerEventPass`.
- `2717-2721` — `pinching`'s comment (who writes it).
- `3174-3181` — the counter: a second `pointerInput(Unit)` on the photo's box, before the gesture's.
- the photo's gesture — F3b's `pinching = true` and `pinching = false` REMOVED; nothing added.
- `3712` — the call: `SpPanelGrip(PanelGrip.said(tx, prep, pick), { pinching }, Modifier.offset { … }) { onTap(SurveyPrepTouch.Hit.Grip, null) }`.
- `3741-3770` — `SpPanelGrip(said, second, modifier, onOpen)`: no `Place`; `PanelGrip.onBox` before the consume;
  `var moved = Offset.Zero`, `moved += ch.position - ch.previousPosition`; `PanelGrip.press(…, lifted, secondS(), pxPerDp)`.
- comments at `pressId`, `gripAt` and the control's KDoc.

`:app` — `SurveyPrepDraw.kt` (SPD): `899` — `val quiet = SurveyMeas.onScreen(o.mode)`. One code line.

`:pano`: `PanelGrip.kt` (`press`, `onBox`, `twoDown`, `handles`, `at`, `onPhoto`; `hit` and `open` gone);
`SurveyPrepTouch.kt` (`hit` without `grip`); `SurveyMeas.kt` (`SAVED_MODE`, `onScreen`).

| Rule | Signature |
|---|---|
| `PanelGrip.press` | `press(downX: Double, downY: Double, dx: Double, dy: Double, lifted: Boolean, second: Boolean, dp: Double): Press` |
| `PanelGrip.onBox` | `onBox(x: Double, y: Double, dp: Double): Boolean` |
| `PanelGrip.twoDown` | `twoDown(was: Boolean, pressed: Int): Boolean` |
| `PanelGrip.handles` | `handles(p: SurveyPrep.Prep, s: String, pick: Pick.State, free: (SurveyPrep.Mark) -> Boolean, toPx: (Double, Double) -> DoubleArray): List<DoubleArray>?` |
| `PanelGrip.at` | `at(w: Double, h: Double, dp: Double, handles: List<DoubleArray> = emptyList(), foot: Double = 0.0): Place?` |
| `PanelGrip.onPhoto` | as F3b's, without `avoid` |
| `SurveyMeas.onScreen` | `onScreen(mode: String): Boolean` |

#### Tests

**`:pano`: 113 test classes, 1,622 tests, 0 failures, 0 errors, 0 skipped** (from the XML; F3b: 113 and 1,620).
`PanelGripTest` is 21 tests (19): two new — **the press is judged by how far the finger moved, never by where the
grip stands**; **a second finger on the photo hides the grip and loses a press on it, whichever finger went down
first**.

**Retired or re-pointed with the deleted rules, each with its reason written where it stood — no test of a live rule
is loosened:**
- *"it beats a figure, a body and an empty tap inside its box"* — RETIRED: it handed `hit` a `grip`. In its place:
  `hit` never answers `Hit.Grip` over 40,000 presses, and the sources no longer hold the four dead rules.
- *"it keeps 16 dp from the code chip and from Fine move's pad — boxes it is told of"* — RE-POINTED from `avoid` to
  the live rule: the chip, handed the grip's box, keeps off the grip; and where its only place is on the grip, no chip.
- *"as the rule places it no press in its box is within a handle's reach"* — RE-POINTED: asked of the photo's own
  order (no `grip` argument), every px of the box; and centred on a door's bottom tab it would not hold.
- `PanelGrip.hit(null, …)` and `PanelGrip.open(…)`: the lines that asked them are gone, each with a note.

**Moved with the rule that moved, each with its reason:** `PanelGripTest`'s press test (every case said in the new
terms), its handles test (the held half as it was, the not-held half new), "the one question" (a door not held:
centred; an area along the foot: no grip held, one not held) and the `at` signature pin; `MeasureScreenTest`'s pins
of `SpPanelGrip`, of what it feeds `press`, and of who writes `pinching`; `FeaturesTest`'s and `MeasureScreenTest`'s
pin of the painter's `quiet`.

**Proved by taking each rule out** (12 one-line changes to `:pano`, the whole suite run for each; every one turns
tests red): the second finger in `press`; a pull down opening; the lift ignoring the move; `twoDown` not kept, and
never cleared; a locked mark, a mark not held, a Line not held and a chain not held keeping their handles; `onScreen`
as "the main view" and as "everything".

**Texts.** None. The ratchet lowered nothing and rose nowhere; `unkeyed.tsv` and `mr-pending.tsv` are unchanged.

**Type-checked here, and what that cannot prove.** kotlinc 2.0.21, this commit's real `:pano` classes and the
stand-ins (`scratchpad/f3fix-tc/`): NO error on a line of this commit — the 192 left are F3b's, message for message,
in the same four files. The stand-ins did not have `PointerEventPass`, `awaitPointerEventScope`,
`awaitPointerEvent(pass)` or `PointerInputChange.previousPosition`; against the old ones the compiler reported exactly
those names and nothing else of this commit, and they were then written into a copy as the toolkit declares them
(`AwaitPointerEventScope` marked `@RestrictsSuspension`, as it is). Seven faults planted on this commit's own lines
were each reported. **Not proven — and these are the lines to doubt:** that the toolkit hands the grip only the
fingers that went down on it and the photo's box all of them (finding 4 rests on it); that a finger's place and its
place before are both given as the control stands at that event (finding 3 rests on it — it is what makes a box
dragged under a finger follow it without feeding on its own move); that a low control is handed presses from over
its box; anything the Compose compiler plugin or lint adds; and everything about a phone.

#### Where to look first if CI's `:app` compile is red

1. `SPS:3174-3181` — the counter: `awaitPointerEventScope { while (true) { val ev = awaitPointerEvent(PointerEventPass.Initial); … } }`, and the import at `SPS:70`.
2. `SPS:3763` — `moved += ch.position - ch.previousPosition` (`Offset` plus and minus).
3. `SPS:3752` — `if (!PanelGrip.onBox(…)) return@awaitEachGesture`.
4. `SPS:3765` — `PanelGrip.press(…)`: seven arguments, two Booleans before the density.
5. `SPS:3712` and `3741-3742` — the control's new parameters, `{ pinching }` and `secondS`.
6. `SPD:899` — `SurveyMeas.onScreen(o.mode)`.

#### Found while fixing, not changed

- **A Line in the magnifier would have shown its tag too** (`F-M1 1234 mm`, the photo's length) by the same
  `quiet` — and does not, by the same gate. `onScreen` now covers it as it covers the Tape.
- **A chain's `quiet` is still `o.mode == "main"`** (two lines, `drawChains`). Chains are drawn behind the same
  gate and their tool is off; left as it is, pinned as it was.
- **The Line's tool chip still says a photo length while a Line is pulled** (§24.5). Not this build's.

#### Three things for Amit to try first

1. **Tap a window, then rest a thumb on the dark tab at the bottom of the photo and pull it up.** The options should
   rise under the thumb. Then do it again right after placing a mark, while the grey message line is still at the
   bottom: resting on the tab while that line goes away must NOT open the options by itself, and a plain tap on the
   tab must still open them.
2. **Hold the tab with one thumb and put a second finger on the photo.** Nothing should open, and the tab should go
   until both fingers are up.
3. **After the survey stage, or on a locked mark that stands on the floor in the middle of the photo, tap the mark.**
   The tab should stand in the MIDDLE, on the mark's foot — it no longer steps aside for handles that are not there.
   Tap a door that CAN be moved: its handles come back and the tab steps to one side of them.

## 25. M3 as built — the saved pictures carry measured figures only, and ✓ Save needs one surface (30 Nov 2026)

Amit, 16 Nov 2026: "Measured figures only"; "No foto estimation at all. It confuses user"; "Yes, from one surface".
Built on branch `port63-pics` from `batch-next` at `0f40569` (0.3.358), by his choice of 27 Nov ("build the 1").

**What a saved picture prints.** `PhotoFigures.saved` (`pano/PhotoFigures.kt:158`) is the screen's own `layout` over
the room as the picture's audience is given it (`SheetMarks.prep`), with nothing picked (`SAVED_PICK`, :135), nothing
asked (`ask = false`) and the Tape's length off (`tapes = false`). So every READ figure of every mark is printed, the
number alone, along its line; an unread figure is left off; a four-corner mark prints each READ side
(`<code>.bottom/.right/.top/.left`, and `.diag` where `Quad` asks it), its position lines ending on the corner they are
measured to (`MarkDims`, `Quad.touch`), as on the screen. A Line prints its reading, an area its perimeter reading (never
m²), a chain its read segments, a Tape its code only — a plain band, no ticks, whatever `Features.TAPES` says
(`SurveyMeas.ticksOf(len, screen = SurveyMeas.onScreen(o.mode))`, `SurveyMeas.kt:276`, `:289`). Held by
`PhotoFiguresSavedTest`.

**Where `:app` asks it.** `SurveyPrepDraw.figures` (`:1144`) takes the audience and, in the saved mode
(`SurveyMeas.SAVED_MODE`), calls `PhotoFigures.saved` (`:1151`); the marks pass go through it in every mode but the
magnifier's (`PhotoFigures.laysOut`, `:790`), and the Line/area/chain painters are quiet in EVERY mode, the magnifier
included (`PhotoFigures.quiet`, `pano/PhotoFigures.kt:152`; `:901`, `:1056`, `:1058`): the review of M3 found that
`laysOut` alone is false in the magnifier, so a Line's tag could have shown its photo length there.
The old saved-picture painter (`Marks.show`, `dims`, `sgn`, `vtag`) is deleted with its last caller.

**The reference square on a picture.** A saved picture never prints `Ref ? × ?`: with either side untyped it prints
the plain `Reference ▭` (`SurveyRef.label(tx, r, mode)`, `pano/SurveyRef.kt:107`, asked by `SurveyPrepDraw.drawRefSq`,
`:197`); with both typed, `Ref <w> × <h>` as before. The editing photo is unchanged (`Ref ? × ?` there still asks for
the size). No new text: `sp.reference` is the existing key. Held by `PhotoFiguresSavedTest`.

**✓ Save.** `SaveStay.may(bounded)` is `bounded >= 1` (`pano/SaveStay.kt:40`; it was `== 6`), and the button's
colour, its `clickable` and its text colour ask it (`SurveyPrepScreen.kt:1704-1708`; they were `done == 6`). The hint
under it is a new key, `sp.x_of_6_bounded_save_one` ("{done} of 6 surfaces bounded. Save needs one; marks and readings
never block it.", English first, `mr-pending.tsv`); the old `sp.x_6_surfaces_bounded` is kept, with no reader.
`FaceWriter.writeSurvey` (`:358-363`) writes the elevation and the survey picture only for a bounded surface with a
frame, and DELETES both files of any other surface, so a surface un-bounded since the last Save leaves no stale picture.

**What reaches S5.** Nothing new on the wire. The room record already names all six surfaces, each with `image` true
only when it is bounded and kept (`AsIsUpload.kt:438-444`); S5's record PUT asks only that `prep` and `surfaces` be
objects and `L`, `W`, `H` be set (`mcft-interior-estimate` `functions/_lib/asis.js:1842-1848`), and `/projects` shows
"No photo uploaded for this surface" for the rest (`app/src/asis_view.js:919`, `projects.js:295`).

**Decided by the writer** (each Amit's to turn round): a Tape never shows a length on a picture; no `?` and no gold on
a picture; an area's m² never; codes without `✓`; the gross-guard `!` stays; an unset surface's old pictures are
deleted at Save; the hint is a new key and the old one stays as an orphan; meas and chains are drawn for every
audience; the diagonal is printed only where `Quad` asks it; a reference square with ONE side typed prints the plain
`Reference ▭` on a picture, not the typed side alone (that would need a new text).

**Caution — a surface un-set after its upload (found in review, not tried on stage; an S5 slice of its own).** A surface
that was set and uploaded and is LATER un-set goes up with `image: false`, and its pictures are deleted on the phone.
But S5's `/projects` decides from the R2 listing (`imagesOf`, `mcft-interior-estimate` `functions/_lib/asis.js:571`),
not from `surfaces[s].image`, and S5 has no route that deletes one image. So the old photo keeps showing there until S5
gains an image delete or its page honours `surfaces[s].image`.

**Build note for Amit:** bound ONE wall, ✓ Save — it saves; open the gallery: only that wall's pictures. Laser two
sides of a four-corner window: the saved picture prints those two and nothing for the others. A Tape on a picture is
its code on a plain band.

## 26. The one toolbar on the Mark screen (2 Dec 2026)

Amit, 1 Dec 2026, on 0.3.364: "Use exact ui like image meter app"; on the static pictures, 22:35 IST: "Yes, this
layout"; and "Delete in the bar". One Play build. The placement and the behaviour are that editor's; the icons, the
colours and the name are MCFT's, and the mark types are the ones the phone already has. **Colour is the next build**,
after his phone test of this one; then the room export.

**What the build changes.**
- **The top bar** ends in the green ✓ Save where the `⋮` stood. It saves and stays. What the `⋮` held is under `More`.
  Where the toolbar does not stand — 1 · Lines, the Plan tab, and while the keypad is up — `↶` and `⋮` are in the top
  bar as before, so neither is ever off the screen and neither is on it twice.
- **One toolbar under the photo** replaces the + row (§14, I3): Add (`+`) | the type used last · Undo · Redo · a
  divider · Delete · More — six cells of 56 dp on the 360 dp phone, each a glyph or a small Canvas drawing with ONE
  word under it that never wraps. While a figure waits unread, `▸` (the next one) stands after Redo, and the seven
  cells are 48 dp: no cell is ever under 48 dp (`ToolBar.cellDp`). In landscape `▸` is not drawn.
- **A handle on the toolbar's top edge** pulls up a SECOND ROW: Lock · Duplicate · Fine move · Four corners (or
  Rectangle) · Lock all · Details. A tap on the handle does the same as the pull (`ToolBar.pulled`). A cell is lit
  exactly when the picked item has that act — the same rule the slide-up panel's row of acts had (`ToolBar.second`
  reads `MarkSheet.acts`) — and a grey cell answers a tap with ONE line saying why (`ToolBar.refusal`).
- **Undo and Redo** are one pair of stacks (`UndoRedo` in `:pano`): a new step empties Redo; Undo of a step puts it on
  Redo; neither is lit with nothing to take.
- **Delete** is grey with nothing picked and red with an item picked: one tap, ONE undo step, the screen says what
  went, no confirm tap.
- **Replaced, and deleted with their tests:** the grip on the photo's bottom edge (`PanelGrip`, `SpPanelGrip`), the +
  row (`SpPlusRow`), the panel's row of acts and its fold (`MsActs`, `MarkSheet.actStep` and what served only them).
  A tap on a code chip and a long press still open the panel, which is now Details alone.

**Decided by the writer** (each Amit's to turn round):
- **Delete on a mark the model will not delete** — a mark past Existing, whose way out is Drop and Restore in its
  State — stays GREY, and a tap says so in one line (`sp_bar_delete_past`); a locked item and a phase that forbids the
  edit answer with the words they already had. The guard itself is untouched: `SurveyPrep.Prep.deleteMark` and the
  screen's `deleteMark` refuse as before (`ToolBar.delete`, `DeleteGuard`).
- **Details** is the Mark sheet as it was — head, Done, State, Trades, the note, the move — WITHOUT a row of action
  buttons: every act it had is a cell of the toolbar now, so nothing is offered twice.
- **More** opens the menu the `⋮` opened, the same rows in the same order, standing at More (over the toolbar's right
  end; beside the column in landscape); nothing was added or dropped.
- **Landscape:** the toolbar is a COLUMN at the far right, its handle on its LEFT edge, and the second row is a second
  column to its left. The photo keeps the full height.
- **The handle is DRAWN as a thin strip and TAKES THE FINGER 48 dp deep:** the strip is the full width of the toolbar
  and 18 dp high in portrait (`ToolBar.HANDLE_STRIP_DP`), 16 dp wide and the full height in landscape
  (`LAND_HANDLE_DP`) — as small as on the approved picture, so the photo keeps its height. Its touch area is a box that
  draws nothing (`SpBarHandleReach`): `ToolBar.HIT_DP` (48 dp) deep — the strip and `ToolBar.handleReachDp` past it —
  and `HANDLE_HIT_ALONG_DP` (64 dp) along the bar, centred on the pill. In portrait it reaches 30 dp up: the 6 dp under
  the photo and about 24 dp of the photo's foot, 64 dp wide at the centre; a tap there opens the second row, so a mark
  lying there is picked and moved from the rest of its body, and a mark WHOLLY inside that 64 × 24 dp patch is reached
  by panning or zooming the photo first. In landscape it reaches 32 dp left, over the empty gap under the tabs (64 dp
  of its height), not over the photo. A tap opens the second row and so does a drag; beside the box the strip acts
  as before. The box stands down while the second row is up (it would lie over that row's cells — the row is closed
  by the strip, by a drag on it, by Back, Add or More) and while the passing line that can carry Undo stands at the
  photo's foot, so that line is never tapped through it. Every CELL is 48 dp or more.
- **✓ Save takes the finger 48 dp high in landscape too:** the top bar stays 32 dp there, and two boxes that draw
  nothing (`SpTapReach`) add what is short — the 6 dp over the bar and, under it, the top 10 dp of the tab row for
  Save's own width (`ToolBar.reachBelowDp`). A tap on either is Save's tap, and does nothing while Save is grey; the
  tab under it is reached from the rest of its height and width.
- **The toolbar stands in every phase**, not only in Survey — on a wall, the floor or the ceiling, in 2 · Mark and
  3 · 360, with the keypad down: at Estimation and at Client approved the photo keeps the
  same height, Undo, Redo and More work, Add and the last type are grey (`ToolBar.lit` with `canAdd` false) and the
  second row offers only what that phase lets be done. One layout to learn; no row that comes and goes.
- **The shape acts from the second row are their own step:** `Four corners` takes no undo step (nothing is stored
  until a corner moves); `Rectangle` takes one (`MarkSheet.shapeStep`, unchanged).
- **The picked mark** was already gold over a dark casing with the rest of the photo dimmed (§20, `SurveyPrepDraw`),
  and `?` already stands only on the picked mark's unread figures (§18); neither needed a change.
- **English first:** the new words are keyed with English as their Marathi value and listed in `mr-pending.tsv`. The
  help tours stay off (`Features.HELP_TOURS`), the site-progress flag is untouched, and no `≈` is drawn.

**Build note for Amit:** open a room at 2 · Mark. The row under the photo is the toolbar; ✓ Save is at the top right.
Tap `+` and pick a type; draw it; tap it — Delete turns red, and the handle above the toolbar brings up Lock,
Duplicate, Fine move, Four corners, Lock all and Details. Undo, then Redo. Delete says what went; Undo brings it back.

## 27. The + strip and the Tools cell (3 Dec 2026)

Amit tested the one toolbar (0.3.367) on 2 Dec 2026: `+` did not show "a nice toolbar of mark types", and the handle
was "not easy to pull". His answers the same day: "+ toolbar first", "Icon strip above bar", "▲ button in the bar";
the static pictures (`mcft-workspace` `docs/s2-proposals/2026-12-02/`) on 3 Dec 2026: "Yes, build this". This section
supersedes what §26 says of the `+` panel, the handle and the place of More; the rest of §26 stands.

- **`+` opens an icon strip standing on the bar** (`SpPlusStrip`, rules in `PlusBar`). Two rows of tiles, 52 x 54 dp —
  the type's own icon in its own colour over its short name — 134 dp tall in all. No title, no trade names, no scrim:
  the photo and its figures stay in sight. The trades survive only as ORDER, a 7 dp gap and a hairline between groups.
  Both rows ride ONE sideways scroll; dots and a fade at the right edge stand only while there is more to see.
- **Where the rows break is a rule, not a layout** (`PlusBar.split`): on a trade boundary, the last one at which the
  first row holds no more than half the tiles. Wall 10 + 12, floor 6 + 6, ceiling 6 + 8. The Line leads the first
  group; the Chain and the Tape get no tile while their flags are off.
- **Only the type used last is outlined.** A tile tap is `pickTool`, as before: it arms the type, closes the strip and
  is remembered as the bar's last-type cell. `+` is lit while the strip is open; `+` again, or a finger on the photo,
  closes it — the photo's own gesture goes on, since nothing is drawn over it.
- **The handle is gone, with its touch area and its drag** — no second way in is kept. A normal cell, ▲ "Tools" (▼ and
  lit when open), toggles the second row with one tap and closes the strip and the menu when it opens.
- **The bar:** `+` | last type · Undo · Redo · (`Next ▸` while a figure is unread) · Tools · divider · Delete. Delete
  is last and alone. Cells are 56 dp, 48 dp with `Next ▸`. The bar is `ToolBar.ROW_DP` = 52 dp, 16 dp lower than with
  the handle, and the photo gains them (518 dp on the 360 x 780 dp phone).
- **More is the LAST cell of the second row:** Lock · Duplicate · Fine move · Four corners · Lock all · Details | More —
  seven equal cells, 60 dp tall, labels on two lines where needed. More is live with nothing picked; it puts the row
  away and opens the menu. In landscape the second column's cells are 46 dp so that seven fit the 324 dp height.
- **Removed, one path only:** the trade-grouped sheet (`SpMoreSheet`, `SpMoreRow`, `SurveyPrepPalette.moreColumns`), the
  handle (`SpBarHandle`, `SpBarHandleReach`, `ToolBar.pulled` and its constants) and the text `sp.plus.add_to_x`.
- **English first:** the one new text, `sp.bar.tools`, is keyed with English as its Marathi value and listed in
  `mr-pending.tsv`. Lines, the Plan and the keypad-up screen are untouched; ✓ Save stays in the top bar.

**Build note for Amit:** open a room at 2 · Mark. Tap `+`: the mark types stand in two rows just above the bar; swipe
sideways for the rest, tap one to arm it. Tap ▲ Tools for Lock, Duplicate, Fine move, Four corners, Lock all, Details
and More; tap it again to put the row away. Delete stands alone at the right end.

### 27.1 The review of the strip, and what was done (3 Dec 2026)

- **The strip stands on the bar and goes with it.** `Next ▸` closes the strip and the second row before it moves on, the
  strip is drawn only while the bar is up (`barUp`), and when the keypad takes the bar's place the strip is CLOSED, not
  hidden (`LaunchedEffect(barUp)`): it never stands over the keypad and never comes back by itself.
- **The touch that closes the strip is spent.** With the strip open, a finger on the photo or on the 360 closes it and
  that whole gesture, from its press until every finger is up, does nothing else — no place, no pick, no move, no pan,
  no zoom, and no tap kept for a double tap (`stripTouch`, asked at the press through `swallow` in both gestures). The
  next touch is an ordinary one. Nothing is drawn over the photo to catch it. Before this, the photo's own gesture went
  on after closing the strip, and a finger on the 360 did not close it at all.
- **A face or a step pressed** puts the second row away with the strip (`showTab`, `setMode`).
- **Turning the phone** rebuilds the screen (the manifest keeps no `configChanges`), so the strip and the second row are
  closed afterwards; neither state is saved across it.
- Tested in `:pano`: no Chain and no Tape tile on any surface and every other type there (wall 22, floor 12, ceiling
  14, the Line included); a trade is never cut in two by the break, also when one trade is more than half the tiles.

## 28. AIM, FIRE and the inch toggle (4 Dec 2026)

Amit, 4 Dec 2026, after testing the + strip (0.3.370: "It works, go on"): "only laser meter own button is used
currently to record measurements. I want D2 fire laser meter as well to record measurements on selected mark line. can
we have a button named AIM so that when i click it, laser beam will continue to come out of meter so that easy to focus
and then fire button will record the measurement. default measurements are mm. need a simple toggle button which will
show measurements in plain inches and by 1/8 accuracy instead of mm. no need to show mm as unit on line as its
understood. only inches unit should be shown like " when toggled". His two answers: the buttons are "Floating on the
photo"; the inch toggle reaches "Photo labels only". This section supersedes §4.1 ("No control in 2 · Mark fires
it"), question A5's "Never: the meter's own button only" (§15) and risk 5 (§16); what §4 says of the link, the chip and
where a reading lands stands, and so does §18 — no photo estimate, in either unit.

- **AIM and FIRE float on the photo, lower right** (`SpAimFire`, rules in `AimFire`): AIM, 56 dp, then FIRE, 64 dp and
  gold, 12 dp apart and 12 dp from the photo's right edge, lifted 96 dp from its foot so that the note line and the
  undo line stay clear. They are above the toolbar and not in it: Undo and Delete are the toolbar's, a row below.
- **They stand only where a reading would land** (`AimFire.shown`): the meter connected (`LaserChip.ready`), a figure
  gold to take it (`Landing.target`, the same rule `Landing.route` lands by — 2 · Mark, at Survey), the keypad down,
  and nothing open over the photo's foot. Under the toolbar's second row, the `+` strip, the panel, the ⋮ menu or Fine
  move's pad they are HIDDEN, not moved: the simpler rule, and none of those is a moment for firing.
- **FIRE records as the meter's own button does.** It sends the meter its measure command; the reading comes back
  through `disto.onReading` and lands by `Landing.route` / `Landing.after` — there is no second landing path, and the
  gold walks on to the next unread figure as before. With the keypad up the buttons are gone, because a reading then
  shuts the keypad and drops the typed digits (`Pick.Pad.SHUT_DROP`).
- **AIM keeps the beam on, and is never left lit** (`AimFire.on`). A tap turns the beam on and lights the button; a
  second tap turns it off. FIRE puts AIM out at once (the shot ends the beam); a reading that arrives — from either
  button — a reading refused and a link that drops put it out and send nothing; the buttons going away, or 60 s
  without a shot (`AimFire.BEAM_MS`), put it out and turn the beam off.
- **One FIRE, one reading, and AIM waits for it** (`AimFire.State.FIRING`; the review of 4 Dec 2026). From a FIRE tap
  until its reading is back — or it is refused, the link drops, the buttons go, or 4 s pass (`AimFire.FIRE_MS`) —
  FIRE is drawn dimmed and a tap on either button sends nothing: a second measure command would land its reading on
  the NEXT figure, and an AIM lit then would be put out by the reading over a beam still shining.
- **Left with AIM lit, the beam is put out before the link is let go** (`AimFire.beamOn`, `DistoClient.stop(beamOff)`):
  the laser-off is written first and the disconnect follows 200 ms later on the main handler (`LEAVE_MS`), nothing
  blocked — the one laser command that does not leave through `aimDo`. The other screens' `stop()` is unchanged.
- **No figure is laid under the buttons**: their place is handed to the photo's figure layout as a keep-out, beside the
  fit column (`keepOut` into `figKeep`).
- **The unit switch is a pill in the top bar** (`SpUnitPill`, rules in `PhotoUnit`), beside the laser chip and as wide
  as it, in 2 · Mark and 3 · 360: it reads the unit the photo's figures are in now, `mm` or `in`, ringed gold while it
  is inches. One tap flips it; it is remembered across app starts (`photo_inch` in the `capture` preferences). It is
  beside no control that fires anything.
- **mm is the number alone; inches are plain inches to the nearest eighth with `"`** (`PhotoUnit.inches`): the stored
  mm / 25.4, rounded to the nearest eighth, the fraction reduced, no feet — `47 3/8"`, `47 1/2"`, `47"`, `3/8"`, `0"`.
  It is made from the stored mm at the moment a figure is drawn, and nothing reads it back.
- **Photo labels only.** Every READ figure on the photo follows the switch: a mark's width, height, sill and its
  four-corner sides, a Line's and an area's reading, a chain's parts and total, in 2 · Mark and on the 360. What stays
  mm: the keypad and the digits being typed, the saved pictures and exports (`PhotoFigures.saved` has no such switch),
  the reference box's `Ref W × H`, and — untouched in every way — what is stored in the room's record and sent to S5.
  An unread figure is blank, or `?` on the picked mark, in either unit: never an estimate, never `≈`.
- **English first:** the four new texts — `sp.laser.aim`, `sp.laser.fire`, `sp.unit.aria.mm`, `sp.unit.aria.inches` —
  are keyed with English as their Marathi value and listed in `mr-pending.tsv`. `mm`, `in` and `"` are unit symbols.
- Tested in `:pano`: the inch text at every eighth and its rounding boundaries, that mm text is unchanged with the
  switch off and that a saved picture never asks it (`PhotoUnitTest`); where the buttons stand against every step and
  stage, that their target is the landing rule's, and the buttons' state on every event — a double FIRE sends one
  measure, AIM in flight sends nothing, and what ends a flight (`AimFireTest`); the screen's one `aimDo` path, its
  two clocks and the beam-off on leaving are pinned from the source (`MeasureScreenTest`).

**Build note for Amit:** connect the D2 (the chip in the top bar), open a room at 2 · Mark and tap a figure so it is
gold. AIM and FIRE appear at the lower right of the photo. Tap AIM: the beam stays on; point it; tap FIRE: the reading
lands on the gold figure and the gold moves to the next one. The meter's own button still works. Tap `mm` in the top
bar: the figures on the photo read in inches, `47 3/8"`; tap `in` to go back.

## 29. The Colour of a mark type; the heading QUOTE JOURNEY is hidden (13 Dec 2026)

Written 13 Dec 2026 (IST) with the slice it describes. **Phone side only; `:app` not yet compiled** (CI compiles it).
Amit, 1 Dec 2026, among his points on 0.3.360: "changing a color of mark type is also so easy"; on the static
pictures of the one toolbar: "One build, colour next". On 13 Dec 2026, on the static pictures of the Colour button
(`mcft-workspace` `docs/s2-proposals/2026-12-13-colour/`): "s good" — read as his yes; he named neither place, so
the recommended one stands — then "1: Every mark of that type (Recommended)", "1: On this phone only (Recommended)"
and "1: Yes, build it (Recommended)": ONE Play build that also hides the heading "QUOTE JOURNEY", for which he had
chosen "1: Hide it (Recommended)" on 9 Dec 2026; and of everything site progress hides, on 15 Nov 2026: "Do not
delete any site progress code but toggle it as feature flag". This section is the "Colour is the next build" of §26.
It supersedes §27's count of the second row — eight cells, not seven — and what DESIGN-layers §11 left as "Amit's to
rule" on the filing name `Quote journey`; the rest of §26–§28 stands.

- **`Colour` is a cell of the second row, after Details and before More** (`ToolBar.COLOUR` in `ToolBar.ROW2`): Lock ·
  Duplicate · Fine move · Four corners · Lock all · Details · Colour | More — eight equal cells, 45 dp on the 360 dp
  phone (`ToolBar.row2CellDp`), the row 60 dp tall as before. The first row is untouched. The cell is a swatch in
  the colour in force of the picked mark's type over the word `Colour` (`drawSwatch`). With nothing picked, and for
  an item that has no type — a Line, an area, a kept Tape, a kept chain, the reference rectangle — it is the bar's
  dim outline and a tap does nothing (`ToolBar.colourType`).
- **A tap puts the second row away and opens the colour sheet** (`SpColourSheet`), 6 dp above the bar on the + strip's
  own surface, the photo not dimmed: the title "Window colour" with a ✕, the line "Every Window mark takes this
  colour.", the twelve swatches of `MarkColours.SWATCHES` in two rows of six — a white ring and a tick on the one in
  force, none when the colour in force is not one of the twelve — and "Back to the usual colour". A swatch applies
  at once and closes the sheet; "Back to the usual colour" takes the choice away and closes it; ✕, Back or a tap
  anywhere outside closes it and changes nothing. There is no OK button. In 2 · Mark the photo lifts under the sheet
  as under the panel: the sheet reports its top edge into the panel's own `panelTop`, and `PhotoLift` decides. The
  same cell and sheet stand in 3 · 360, where nothing lifts.
- **Every mark of that type, on every wall, floor and ceiling.** A type's colour is asked in ONE place,
  `SurveyPrep.MarkType.colour`, which answers `MarkColours.inForce(name, usual)`. The choice is kept under the type's
  NAME, so a type listed once per kind of surface — the Column, the Beam, the Opening, the points, the Fan, Other —
  changes on all of them together. Whatever shows a type's colour takes it: the photo and the 360, the + strip's
  tiles, the last-type cell, the tool chip, the kinds list, the room Plan with its SVG and PDF, and pictures saved
  afterwards. With nothing chosen every colour is exactly as before. Not touched: the layers' colours, the mark-state
  colours, the trade dots, the selection gold, Lines and Tapes; a Wish-list or Vendor mark keeps its layer's colour on
  its outline, as today.
- **On this phone only.** The choices are one text, `mark_colours`, beside `photo_inch` in the `capture` preferences
  (`MarkColours.stored` and `read`: `name=rrggbb;…`), for every project on the phone and across app starts. A text,
  or a part of one, that cannot be read is skipped, never a failure. The app reads it once at its start
  (`SitePhotosApp`) into a map the screens observe, so a tap repaints at once; the tap also moves the screen's `rev`,
  which rebuilds the Plan. Nothing of a colour is in the room's record, the survey file or what is sent to S5: a mark
  is still `id, t, code, x0, x1, y0, y1`, and the AS-IS photo that is uploaded draws no marks at all.
- **Not an Undo step:** `colourPick` takes no snapshot, so Undo and Redo never move a colour.
- **Landscape has no Colour cell.** The second column holds seven cells of 46 dp, 322 dp of its 324; eight would
  need 368 dp, and a cell is not made lower to fit. `ToolBar.LAND_ROW2` is the row without `COLOUR`, and the row is
  drawn through `ToolBar.drawn`. More's menu there is two fixed halves already cut to the screen's height, not a list
  of entries, so `Colour` is not put into it either. A colour chosen upright shows in landscape too; turning the
  phone closes the sheet.
- **The heading "QUOTE JOURNEY" is hidden while site progress is** (`Album.filingNamed`, `Album.dated`; the switch,
  `Features.SITE_PROGRESS`, is the default of their last parameter): over a room's photos the heading with its count
  and its filter chip are not drawn, and a photo's title and a tile's read-out are the date alone. Nothing stands in
  their place. The filing's photos stand first, so that photos with no heading never read as the work's above them.
  A work's name and `not filed to a work` keep theirs. The code is kept; all of it is back with site progress.
- **English first:** the four new texts — `sp.bar.colour`, `sp.bar.colour_of_x`, `sp.bar.colour_every_x`,
  `sp.bar.colour_back` — are keyed with English as their Marathi value and listed in `mr-pending.tsv`; the type's
  name in the title and the line is its own keyed name. `literal-counts.tsv` carries the ratchet's whole rewrite:
  `MarkColours.kt` and seven files of the builds of 4–7 Dec that had no row, each at 0; no count moved.

Claude's choices here (his to turn round):

1. The place: the second row, before More (picture 1, the recommended one). Eight cells are 45 dp wide on his phone,
   3 dp under the first row's 48 dp, as in the picture he approved; the row is 60 dp tall.
2. A colour change is not an Undo step.
3. Pictures saved afterwards and the Plan's SVG and PDF take the colour in force; pictures already saved keep theirs.
4. Landscape: `Colour` is left out rather than put first in More — the reason is above.
5. The twelve are type colours the app already has, in the picture's order: Window, Fan, Plumbing point, Niche,
   Opening, Grill, Electric point, Door, Defect, Switch plate, Column, Low-voltage point. The selection gold is not
   offered; a Beam, whose usual colour is that gold, shows no tick until a colour is chosen for it.
6. Types change together by NAME, never by token: `S` is a Switch plate on a wall and a Step on the floor.
7. `Colour` is lit for any picked mark but a Note — locked, frozen, a wish, a vendor answer, at every phase: it is a
   setting of the phone, not a change of the mark — and it is the bar's dim outline for a Note, whose pin is drawn in
   fixed colours (`NotePin`), so a colour chosen for its type would not show on the pin (`ToolBar.colourType`).
8. A tap outside the sheet closes it and does nothing else, on the photo or on the bar. The sheet also closes when
   the bar goes down (the keypad, 1 · Lines, the Plan) and when the phone is turned. AIM and FIRE are not drawn while
   it is open; a reading from the meter's own button still lands. A reading that lands while it is open is written,
   and the gold waits until the sheet closes, as it waits under the panel and the + strip (`sheetOrFinger`).
9. The photo lifts under the sheet (picture 3) by the panel's own rule; nothing lifts in 3 · 360, as under the panel.
10. A swatch is read out by its place, "Colour 1" to "Colour 12" — the colours have no names — and the one in force
    as selected.
11. On the Plan a point mark stays a white disc, so a chosen colour shows there on box marks only.
12. A name no type has, found in the stored text, is kept and colours nothing.
13. Only the Quote journey's NAME is hidden, and its photos stand first. With its chip gone they cannot be filtered
    to alone in a room that has other filings too; `All` and the other chips stay.
14. The unused `PhaseTools` import of `MainActivity.kt` is removed.

Looked for elsewhere, and left as it is: the sheet "Which work?" (`TreeShell.kt`, `WorkSheet`) lists the sixteen works
and never offers the Quote journey. The stored filing, the album's rules and what goes to S5 are untouched: hiding
the heading changes the screen only.

Not in this slice: his two asks of 13 Dec 2026 — a switch that shows or hides the photo, and the laser for the
room's measurements — and the room export; each is shown to him as static pictures first.

Tested in `:pano`: every type's usual colour with nothing chosen, all twenty-three; a chosen colour on every surface,
a second choice, and back; types that share a name change together, types that share only a token do not; the stored
text and what cannot be read in it; the twelve; the survey file is the same text whatever is chosen, and nothing that
files, saves or sends names the choice; the app's one read at its start and the screen's one write, pinned from the
source (`MarkColoursTest`); the row's eight cells and their widths, the cell's lit state for every kind of picked
item, its swatch following the choice, and landscape's seven (`ToolBarTest`); the sheet's place, what closes it and
the lift, pinned from the source (`MeasureScreenTest`); the heading, the chip and the words after the date, with the
switch stated either way (`FeaturesTest`, `CaptureFilingTest`). `:pano`: 1,888 tests, 19 of them new.

**Build note for Amit:** hold the phone upright, open a room at 2 · Mark and tap a Window mark. Tap ▲ Tools, then
`Colour`: the sheet "Window colour" stands above the bar. Tap a swatch: every Window mark of the room takes that
colour at once, on every wall, and so does the Window tile under `+`; a Door keeps its own. `Colour` again and "Back
to the usual colour" brings the old colour back. The colour stays after the app is closed, on this phone only. In a
room's photos the heading QUOTE JOURNEY, its chip and the words after a photo's date are gone.

## 30. The photo switch; the laser for the room's size (13 Dec 2026)

Written 13 Dec 2026 (IST) with the slice it describes. **Phone side only; `:app` not yet compiled** (CI compiles it).
Amit, 13 Dec 2026: "need a feature which will show or hide actual foto so that annotation are more readable.
imagemeter uses layer for it but you suggest  more suitable approach as we are already having layers in place for
survey wishlist and so on. room measurements can be keyed in only manually . i need laser  meter for it as well". On
the static pictures of both (`mcft-workspace` `docs/s2-proposals/2026-12-13-photo-and-laser/`, sent about 16:45 IST)
he answered, about 22:15 IST, "4: Photo + laser, one build": ONE Play build, each as its recommended design and as
drawn in the recommended pictures. He did not answer the eight questions, four for each; each takes its recommended
answer as Claude's choice, his to turn round. This section is §29's "Not in this slice" but for the room export, which
still waits.

- **One chip under fit and grid: `photo` → `dim` → `hidden`, and round again** (`PhotoShow`). In 2 · Mark and
  3 · 360 the column at the photo's top right gets a third chip under grid, above the zoom read-out, in grid's own
  look. It names the setting in force and is lit in grid's cyan while the photo is dimmed or hidden; a screen reader
  hears "Photo: shown, dim or hidden", and "selected" while it is lit. A tap first closes the kinds list, as grid's
  does.
- **`dim` is a black wash of 60 % over the photo** (`PhotoShow.DIM_WASH`), **`hidden` a black ground.** The wash is
  drawn over the photo and under everything else, so the marks, their figures and codes, the grid, the wall's dashed
  edge in Mark and the coloured edge lines of the 360's wire frame are drawn exactly as before. The magnifier still
  shows the real photo.
- **Not in 1 · Lines** (`PhotoShow.shown`): its four lines are set against the photo, so Lines always shows it and has
  no chip.
- **Held as grid is, not a layer.** One setting for the room's survey screen, the same on every surface, until the
  screen closes; it opens on `photo`. Nothing of it is kept or sent: the saved pictures, the plan export and what goes
  to S5 carry the photo as always, and the layers' switch — Survey, Wish list, Vendor review — is untouched.
- **The Capture 360 sheet** (`TreeShell.kt`, `CaptureSheet`). At the end of the line ROOM SIZE (MM) stands a D2 chip,
  survey prep's own (`SpLaserChip`), in every link state: grey, a tap connects and asks for the Bluetooth permission
  if it is not held; gold, ready. The sheet holds its own link to the D2 while it is open and lets it go as it closes.
  While the link is ready the first BLANK box in the sheet's order — Height, Length, Width — is gold over a dark
  casing (`RoomLaser.gold`), and a press of the meter's own button puts the reading there through the same setter a
  typed figure goes through; the gold moves on to the next blank box. With no blank box nothing is gold, so a stray
  press changes no figure unseen. A tap on a box makes it the gold one and brings the keyboard: typed, or read again,
  a reading replaces what it holds. Under the boxes, only while the link is ready, stand a gold dot in a dark ring and
  "D2 connected · press the meter's own button to read"; what the link says — a refusal, no meter found — stands in
  its place for 2.6 s. With no link nothing is gold and the sheet works as before.
- **Survey prep's "Room size · mm"** (`SpSizeSheet`, opened from the L · W · H row of the ⋮ menu). The D2 chip stands
  at the end of its title while the project's stage allows readings (`LaserChip.shown`); the top bar's chip is under
  the sheet's dim layer. Its boxes are never blank, so it opens with L ringed in gold; each reading replaces the ringed
  box and the ring moves on to W, then H, then rests (`RoomLaser.next`). A reading goes only there — never to the photo
  behind, whose gold figure neither takes it nor moves. A tap on a box rings it. While the link is ready the keyboard
  is not brought up as the sheet opens, and it goes down when a reading moves the ring off the box being typed in.
  Nothing changes in the room until Apply, as before; no hint line is added.
- **A reading is whole mm, every digit** (`RoomLaser.text`), never cut to the five digits a typed "Room size · mm" box
  takes. One outside a box's range lands and is shown as wrong, as a typed one is (`RoomLaser.wrong`), and the sheet
  holds it back as it holds back a typed one. The hand feels it as a reading on the photo (`RoomLaser.felt`): the tick
  of a landed figure, the double tick of one that fails its check, the long buzz of a reading with no box to go to,
  which is thrown away.
- **The Capture 360 boxes open with the room's own sizes** (question 3's recommended answer, built with "Photo +
  laser, one build"). Opened from the Capture 360 button for another project or room than last time, the three boxes
  take the sizes of this room's last 360 in this project — blank while it has none, so a new room opens blank with
  Height gold — and no longer what was last typed on this phone, for whatever room. Reopened for the same room, they
  keep what was typed or read there.
- **Nothing stored or sent changes.** The boxes stay mm; a capture's room size is written, kept and sent as before; the
  `room_*_mm` preferences are still written as the boxes change, and survey prep still falls back to them. The
  readings go through neither Landing nor Pick: those belong to the marks of a photo.
- **English first:** the four new texts — `sp.photo.photo`, `sp.photo.dim`, `sp.photo.hidden`, `sp.photo.aria` — are
  keyed with English as their Marathi value and listed in `mr-pending.tsv`; the D2 line is the keyed `sp.laser.ready`.
  `literal-counts.tsv` gains `PhotoShow.kt` and `RoomLaser.kt`, each at 0; no count moved.

Claude's choices here (his to turn round):

1. The eight questions take their recommended answers. The photo: a chip under fit and grid; three settings; kept
   until the room's survey screen closes, for every surface; Mark and 360, with Lines always showing the photo. The
   laser: both sheets in one build; the meter's own button only, with a D2 chip on the sheet showing the link; blank
   for a room that has no 360 yet, that room's own sizes once it has one; each sheet kept as it is, the gold box
   showing which figure is next.
2. `dim` is 60 % black, as drawn on the pictures — to be settled on the phone.
3. The chip names the setting in force, not the next one, and is lit in grid's cyan.
4. The magnifier keeps the real photo, bright, in `dim` and `hidden` alike.
5. The Capture sheet's link to the D2 lives inside the sheet, not in the app's main screen as the laser notes
   suggested: the sheet takes no new parameter, and a reading goes through the three setters a typed figure goes
   through, which write the preferences as before. Going to "Which work?" and back makes a new link.
6. The Capture sheet knows no project stage, so its chip follows LaserChip at Survey's rules and always stands.
7. As the Capture sheet opens, its link starts by itself, silently, only if the Bluetooth permission is already held;
   the permission is asked only on a tap of the chip.
8. The chip stands in every link state on both sheets — on "Room size · mm" only while the stage allows readings.
9. On the Capture sheet a reading lets go of a tapped box and puts the keyboard down; the gold goes back to the first
   blank box.
10. A reading is checked as the box checks a typed figure: on the Capture sheet Height 1829–6096 mm, and Length and
    Width any figure above 0; on "Room size · mm" 300–30000 mm. A failed check is the double tick; with no gold box,
    the long buzz, and the reading is dropped.
11. What the link says stands in the D2 line's place for 2.6 s; the gold dot shows only while the link is ready; the
    line wraps and is drawn in the sheet's text colour.
12. The gold band takes the place of a box's outline, gold even over an error, as on the photo. On the Capture sheet
    it starts 8 dp below the field's top, where the outline starts, and a strip of the sheet's colour behind the label
    stops it there, on the gold box only.
13. On the Capture sheet the chip ends 20 dp in from the edge: 18 dp of padding and the chip's own 2 dp.
14. "Room size · mm": the ring is drawn only while the link is ready; it is on L as the sheet opens.
15. "Room size · mm": while the link is ready no keyboard comes up as the sheet opens, and a reading that moves the
    ring off the box being typed in puts it down; if the link drops, the keyboard is not brought back — a tap brings
    it.
16. A tap on a box moves the ring there; the gold wins over the red of a wrong figure.
17. "Room size · mm": once the ring rests, a reading is thrown away with the long buzz; it never goes to the photo.
18. "Room size · mm": what its chip says goes to survey prep's status line, as the top bar's does.
19. The room's own sizes are filled only from the Capture 360 button: the room's last 360 in this project, by time; a
    size of 0 is a blank box. A reopen for the same project and room keeps the figures while that last 360 and its
    three sizes are unchanged; once a 360 is filed or deleted, or survey prep saves a size onto it, the boxes are filled
    again from it (the review of this build).
20. The preferences no longer decide what the Capture sheet opens with; they are still written, and survey prep still
    falls back to them.
21. Which room the boxes were filled for is not kept when the app's screen is rebuilt; the next open fills them again
    from the room's last 360.
22. A size saved in survey prep (✓ Save or ←) after the Capture sheet was opened for that room is taken up at the
    sheet's next open, over what was typed or read there. The split reads the sizes once, when the shot is handed
    over, so a reopen or a reading meanwhile does not change the 360 being split.
23. A room whose 360s were all deleted opens blank.
24. A new room cannot be shot until its three sizes are typed or read; before, the boxes held the last room's figures.

Not tried on a phone, and to watch for: the photo chip is small and stands 4 dp under grid, so a wrong tap turns the
grid on; dark mark colours may be hard to see on black; `hidden` may not fit once it is in Marathi; in `dim` with a
mark picked, the two washes stack to about 74 %; in 3 · 360 nothing keeps figures from under the column, which grows
by one chip; landscape was not checked (NOTES-photo §7). The grey chip on the light Capture sheet has little contrast
(#9AA096, about 2.4 : 1); the gold band's start, 8 dp below the field's top, is the outline's place as assumed, not
measured; the meter's link and the X3 camera's side by side are untried; so is the keyboard on both sheets.

Not in this slice: the eye at the start of the layer row (picture b4, the place not recommended); AIM and FIRE on the
sheets, and a D2 button on each box; the sheets' readings through Landing or Pick; one link to the D2 for the whole
app; and the room export, which still waits.

Tested in `:pano`: the photo opens shown and three taps go round; the 60 % wash and black in Mark and 360; Lines
always shows the photo and has no chip; the chip lit only while dimmed or hidden; its words and what it is read out
as (`PhotoShowTest`); the gold going Height, Length, Width; a filled box skipped, and none gold with all three filled;
a tap making a box gold and a reading replacing it; no link, no gold; the ring going L, W, H and resting; whole mm,
every digit; a reading out of range landing, shown wrong and refused by Apply; the tick, the double tick and the long
buzz (`RoomLaserTest`); the photo chip's tap closing the kinds list as grid's does, pinned from the source of both
screens — in each, `kindOpen.value = false` now 4 times and the writes to it 5, moved from 3 and 4 (`PaletteTest`);
the laser chip made `internal` for the Capture sheet, its pinned head moved with it (`MeasureScreenTest`). `:pano`:
1,901 tests, 13 of them new.

**Build note for Amit:** open a room that has no 360 yet and tap the Capture 360 button: Height, Length and Width
are blank. Switch the meter on and tap the D2 chip at the end of ROOM SIZE (MM): the chip turns gold, Height is gold
and the line under the boxes says to press the meter's own button. Each press fills the gold box — Height, then
Length, then Width. In survey prep, the L · W · H row of the ⋮ menu opens "Room size · mm" with L ringed in gold while
the D2 is connected; each press fills L, W, then H, and Apply sets them. In 2 · Mark or 3 · 360 the chip under grid
reads `photo`: a tap makes it `dim`, the next `hidden` — the marks and their figures on black — and the next brings
the photo back.

## 31. The keyboard never hides the box being typed into (14 Dec 2026)

Written 14 Dec 2026 (IST) with the slice it describes. **Phone side only; `:app` not yet compiled** (CI compiles it).
Amit, 14 Dec 2026, his phone test of 0.3.380: "any input measurement using keyboard should not hide the box its
inputting the measurements into . keyboad is hiding the text box where measurement is going on." He sent no screenshot
and named no screen; §30 had left the keyboard on both its sheets untried. Every place a measurement is typed with the
keyboard was looked at: two are changed — the Capture 360 sheet hid its boxes, and "Room size · mm" opened low from
the toolbar's More (found by the slice's review, the same day); in the others Android itself slides the box above the
keys, and they are unchanged. Nothing stored or sent changes, and no text is added.

- **The Capture 360 sheet** (`TreeShell.kt`, `CaptureSheet`: Height, Length, Width) **now opens whole and has no half
  rest** (`rememberModalBottomSheetState(skipPartiallyExpanded = true)`): §23's finding 1 again, on this sheet. Read
  in material3 1.3.1 (`ModalBottomSheet.kt` at JetBrains' `compose-multiplatform-core` tag `v1.7.3`): the sheet's
  box is `fillMaxSize().imePadding()` (line 169), so the keys shorten it; a sheet taller than half the box has a half
  anchor (240–242) and opens on it (`show()`, 194, as `rememberModalBottomSheetState`'s KDoc says, 390–392); and
  each time the box or the sheet changes height, an open sheet's new target is the half anchor whenever there is one
  (248–260). Its window takes no pan from Android 11 on (`ModalBottomSheet.android.kt`, `SOFT_INPUT_ADJUST_NOTHING`,
  596–602). So, by the source, as the keys came up the sheet's top went to the middle of the room left above them,
  and the row of Length and Width went under the keys.
- **With no half rest the sheet stands on the keys**, no taller than the room above them. Its title stays; its list
  (`verticalScroll`) is shortened, and a box that was in view is scrolled back into view as it shortens
  (`ContentInViewNode.onRemeasured`, foundation 1.7.6). No `imePadding` of our own is added: the library's already
  takes the keys' height, and a second takes nothing more (`WindowInsetsPadding.kt` leaves out what is consumed). The
  D2 chip, the gold box, a reading landing in it and clearing the focus, and the sizes kept for the room are
  untouched.
- **Survey prep's "Room size · mm"** (`SpSizeSheet`) **now stands high while one of its boxes has the focus.** It
  opens under the L · W · H row of the menu, and the menu stands in one of two places. From ⋮ in the top bar (1 ·
  Lines, the Plan, and 2 · Mark or 3 · 360 with the keypad up) it hangs under the top bar: the row is high, and the
  boxes were above the keys already. From More, the last cell of the toolbar's second row (2 · Mark and 3 · 360), it
  stands over the toolbar: the sheet opened near the foot of the screen, its boxes where the keys come up, and only
  Android's pan (next point) stood between them. Now, while L, W or H has the focus, the sheet's top is where ⋮'s menu
  hangs from the top bar (68 dp in portrait, 40 dp in landscape), whichever menu opened it, still kept on the screen;
  when no box has the focus it goes back under the row. The caller reads the focus on the sheet's modifier
  (`onFocusChanged`, `hasFocus`); `SpSizeSheet` takes no new parameter. Read at the tag `v1.7.3`, not run: a box taking
  the focus makes the nearest focus target above it — the sheet's own `clickable`, which holds one (`Clickable.kt`,
  974–981) — `ActiveParent` (`FocusTransactions.kt`, `performRequestFocus`, `requestFocusForChild`); that target then
  tells the focus watchers above it (`FocusEventModifierNode.kt`, `refreshFocusEventNodes`), which read its state
  (`getFocusState`), and `hasFocus` is true for `ActiveParent` (`FocusState.kt`, 84–88). With the D2 not ready, L
  takes the focus as the sheet opens, so the keys come up and the sheet rises at once; with the D2 ready nothing takes
  the focus, and the sheet stays under the row until a box is tapped. A reading that moves the gold ring lets go of the
  focus, as before, and the sheet comes back down. Done on the keys applies, as before.
- **The reference's W and H in 1 · Lines** (`SpRefField`): **no change; read, not run.** Survey prep is its own
  full-screen Compose `Dialog` (`DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)`),
  `decorFitsSystemWindows` left on, and the app's manifest sets no `windowSoftInputMode`. Below Android 12 Compose
  leaves the dialog's window the soft-input mode of its theme (`AndroidDialog.android.kt`, `updateParameters`), and
  Android's dialog theme asks for a pan (`ThemeOverlay.Material.BaseDialog`: `stateUnspecified|adjustPan`). Each time
  the keys come or go, Android 11 lays the window out again (`ViewRootImpl`: `notifyInsetsChanged` asks for a layout,
  1584–1589; `performLayout` sets `mScrollMayChange`, 3456), and its next draw (3984) slides the window up just far
  enough that the box with the focus sits above the keys, or back down (`scrollToRectOrFocus`, 4361). The box is the
  rectangle Compose reports for the focus (`getFocusedRect`, 4414; `AndroidComposeView.getFocusedRect` →
  `focusOwner.getFocusRect()`); Compose's focus code names this very case, a window panned by `ADJUST_PAN`
  (`Focusable.kt`, 208–217). The reference's boxes are in the panel under the photo: the screen slides up while one is
  typed into, and comes back as Done commits it and lets go of the focus. Not seen on the phone: it is the one to
  watch.
- **Face prep's "Room box, mm" and "Reference grid"** (its ⋮ menu's "Room size…" and "Grid settings…") **and
  "{title} · laser sizes"** (`MainActivity.kt`, `SurveyDimsDialog`): **no change.** Each is a material3 `AlertDialog`,
  a Compose `Dialog` with the same pan.
- **Not measurements, and not touched:** the sign-in and server boxes, names, addresses, notes, reasons, dates and the
  search. The annotate screen's dimension dialog is dormant (`ANNOTATION_ENABLED = false`).
- **The keypad of 2 · Mark and 3 · 360 is not the same fault, and is unchanged** (`SpMeasurePad`). It is not the
  keyboard: its four rows stand in the column in the tool row's place (`StepRoute.underMark`, `Under.KEYPAD`), the
  photo giving up the height and the face refitted into what is left, so the gold plate being keyed stays in view.

Claude's choices here (his to turn round):

1. The Capture 360 sheet always opens whole; before, it opened at half whenever it was taller than half the screen.
2. One Back, or one swipe down, closes it; before, from whole, the first went to half. With the keys up the first Back
   puts them down, as before, and what was typed stays the room's.
3. The reference's W and H in 1 · Lines and the three dialogs are left to Android's pan, with no code: while a box low
   on the screen is typed into, the top of the screen, or of the dialog, is out of sight.
4. No `imePadding` of our own on the Capture sheet; the album's sheets and the mark's sheet stay as they are.
5. The keypad of Mark and 360 is unchanged.
6. "{title} · laser sizes" keeps its full keyboard; it still takes digits only.
7. "Room size · mm" rises under the top bar while one of its boxes has the focus, whichever menu opened it. From ⋮,
   where its boxes were above the keys already, it rises too, over the menu's heading, status and size line; keeping
   it still there would be one condition more. It comes back under the row when the focus goes: Done with a bad
   figure keeps the focus, and the sheet stays up.

Not tried on a phone, and to watch for: on the Capture sheet, each of Height, Length and Width above the keys as it is
typed into — the list scrolling back to the box was read in the library, not seen; with the keys up the Shoot button
is further down the list, reached by scrolling or by putting the keys down; in landscape little of the list is left
above the keys. On "Room size · mm", from More and from ⋮: the sheet rising as a box takes the focus and coming back
down after a reading; that the screen does not slide as well — the sheet is expected to have risen, a frame after the
tap, before the keys are up, so that the pan finds its box in view; with the D2 not ready, that it is drawn low for a
frame before it rises; in landscape its boxes are expected above the keys, its Cancel and Apply perhaps not. On the
reference's W and H: the pan above, read, not seen. Elsewhere the pan lifts the box, not what is under it: a dialog's
buttons can stay under the keys. The tall "Reference grid" may lose its top while a lower box is typed into. How
far a screen slides depends on the keyboard's height, not measured on the Mi A3; "{title} · laser sizes" brings the
full keyboard, which is taller. With a photo zoomed in, that the keypad leaves the gold plate in view was not checked.
Only Android 11, the Mi A3's, was read; a phone on Android 12 or later was not looked at.

Read, and assumed: compose-bom 2024.12.01 is taken to be Compose 1.7.6 and material3 1.3.1, as the tag `v1.7.3`
names them (`libraryversions.toml`), and that tag's files to be Google's: Google's BOM and Maven could not be fetched
here. Android 11 was read from AOSP's `android11-release`: `ViewRootImpl` (for the pan: `notifyInsetsChanged`,
`performLayout`, `draw`, `scrollToRectOrFocus`), `PhoneWindow`, `Window`, `themes_material.xml`. The same tag was
read for the focus: `AndroidComposeView.android.kt` (`getFocusedRect`, `onFetchFocusRect`), `FocusTransactions.kt`,
`FocusEventModifierNode.kt`, `DelegatableNode.kt` (`visitSelfAndAncestors`, `visitSelfAndChildren`), `FocusState.kt`,
`Clickable.kt`, `Focusable.kt` and `TextFieldGestureModifiers.kt`. That a box brings itself into view as it takes the
focus is read now, no longer assumed: a text field's focus is a `focusable` (`textFieldFocusModifier`, 28–36), and a
`focusable` asks to be scrolled into view as it takes the focus (`FocusableNode.onFocusEvent`, `scrollIntoView`,
222–229). This narrows §23 finding 1's "not verified here": material3 1.3.1 does give an open sheet its half anchor
as the new target whenever it has one; that the BOM is 1.3.1 still rests on the tag. Assumed, not read: that `show()`
opens a tall sheet on its half anchor, as the KDoc says, and that the sheet then moves to the new target it is given
(the bodies of `SheetState` and of the anchored drag were not read); that Android's `Dialog` takes
`?android:dialogTheme` when given no theme (Compose's own `FloatingDialogWindowTheme` changes that attribute to change
its dialogs, which works only if it does); that the phone's Android 11 and its keyboard behave as AOSP's do here; that
the keys' insets reach the window after the sheet of "Room size · mm" has risen; that a small dialog slides inside its
own window, its top cut, rather than moving up whole.

Not in this slice: no change to the album's sheets or the mark's sheet, which already stand on the keys; no number
keys for "{title} · laser sizes"; nothing for the app's own window, where no measurement is typed; and the room
export, which still waits.

Tested in `:pano`: the Capture sheet's call, read from `TreeShell.kt`, has no half rest; "Room size · mm", read from
`SurveyPrepScreen.kt`, keeps its focus flag inside the open sheet and nowhere else, sets it from `hasFocus`, stands at
the menu's height under the top bar while it is set and under the size line when not, still clamped on the screen
(both in `CaptureFilingTest`). That `hasFocus` sees a box's focus, and Android's pan, have no test here. `:pano`:
1,903 tests, 2 of them new.

**Build note for Amit:** four places to test. (1) Tap the Capture 360 button: the sheet opens whole. Tap Length: the
keys come up and the sheet stands on them with Length in view; the same for Width and Height. (2) In 2 · Mark, tap ▲
Tools, then More at the end of the second row, then the L · W · H row: "Room size · mm" opens. With the D2 not
connected the keys come up at once, in L; otherwise tap a box. The sheet rises under the top bar with its three boxes
above the keys, and Done on the keys applies. Do the same from ⋮ in 1 · Lines: the sheet rises the same way. (3) In
1 · Lines, tap the reference's W or H under the photo: the screen slides up until the box is just above the keys, and
comes back down after Done. (4) In face prep, open "Room size…" and then "Grid settings…" from its ⋮ menu and tap
each box: the dialog slides up, and the box being typed into stays above the keys.

## 32. The room export (14 Dec 2026)

Written 14 Dec 2026 (IST) with the slice it describes. **Phone side only; `:app` not yet compiled** (CI compiles it).
Amit, 1 Dec 2026: "Export is very important" — mark / client wish list / vendor review / estimate. He was shown
static pictures (`mcft-workspace`, `docs/s2-proposals/2026-12-14-room-export/`; Claude's 44 choices are its `NOTES.md`
§4) and answered at 19:39 IST, 14 Dec 2026. His four answers, as they are read here:

- **"1: Yes, build this"** — two handles open ONE sheet (what, which revision, which surfaces, PDF or pictures), then
  a preview; a file is written only by `Save to Downloads` or `Share`.
- **On the client's file, "1,2,3"** — each wish is NUMBERED on the photo and named in plain words, WITH its mark code
  and the vendor's ANSWER (Agree / Change / Cannot, or "No answer yet") and that answer's note as typed. His words are
  followed, not picture `b2`, which showed neither a code nor an answer. Still never a vendor's name, a size, an R
  number or an office note: the E number alone.
  **(NARROWED 15 Dec 2026, §33.3: the client's file carries a wish's wished size; still no measured size.)**
- **On a wish's size** — his answer was the wish TYPES ("wish list should be a separate mark type like a bed a
  wardrobe a study table a new window …"), which is a later build with pictures of its own. So here a wish goes out AS
  DRAWN: no size for a wish or a vendor-added mark in any file, and each file of the wish round says "A wish has no
  measured size." No wish type and no typed size is built in this slice.
  **(SUPERSEDED 15 Dec 2026, §33: a wish has its own size, typed or lasered, and the files carry it as Wished size;
  wish types still wait.)**
- **On the Estimate, "1 is correct"** — the frozen scope of Estimate E n for the room, surface by surface, with NO
  AMOUNTS.

### 32.1 Who a file is for: the two audiences of the wish round

The files of the wish round are the first documents that carry a wish OUT of the office. Until now a document for
anyone else showed the room as surveyed and nothing more (`SheetMarks.Audience.OTHERS`), so no rule had ever said
what of a wish may leave. That rule is the only thing between an office note and a client, so it is written once, as
pure code beside the two that were there, and tested as hard as they are (`SheetMarks.kt`, `SheetMarksTest`):

- **`SheetMarks.Audience` has four values**: `OFFICE`, `OTHERS`, and the new `VENDOR` (the vendor-review file, and
  the frozen scope of an estimate, which lists the same items) and `CLIENT` (the client's wish list). The Mark file is
  `OTHERS`: the room as surveyed, as a saved picture is.
- **`born` is read EXACTLY.** An item is in a file of the wish round only when its `born` is the word this build
  writes for a wish (`wish`) or, in the vendor's file alone, for a mark a vendor added (`vadd`). The room as surveyed
  (no `born`, or `exist`), every Note, and a `born` a later build writes are in neither file. This is stricter than
  `Layers.of`, which reads any unknown `born` as a wish for the office's screen: on the office's screen a mark that is
  wrongly shown does no harm, in a client's file it does.
- **What an item keeps is an allow-list**, each key only as the text it should be: for the vendor `born`, `sub`,
  `cat` (the trade) and `quad`; for the client `born`, `sub`, `quad` and `tied`. Never its state (`life…`), its act,
  its why, its lock, its audience (`vis`), nor any key this build does not know.
- **A note travels only where the file prints it, and only when it is for everyone**: it has NO `vis` key at all (a
  note for everyone is stored without one). An office-only note, and a `vis` a later build writes, stay in the office.
  The client's file prints a wish's own note; the vendor's prints the note of a mark the vendor added.
- **The vendor's answers** travel as a surface keeps them, in their own order, each reduced to `id`, `on`, `ans` and
  `note`, and only those that are `on` a wish kept in that file — so the FIRST answer on a wish is still the one read,
  as S5 reads it (`Layers.answerOn`). An answer on something surveyed, or on a vendor's own mark, stays behind.
- **A Line, an area, a Tape or a chain** is in such a file only when it is itself a wish (or, for the vendor, vendor-
  added), with its `born` and, for the vendor, its trade, and never its note.
- **No reading travels at all.** The prep such a file is made from has an EMPTY map of readings, none of the room's
  top-level keys, and of a surface's own keys only the answers — so neither the reference rectangle nor a lock goes
  with it. `PhotoFigures.saved`, which the painter calls for the figures on a saved picture, therefore gives a file of
  the wish round no figure at all: a wish has no measured size, and the room's figures are the Mark file's.
  **(NARROWED 15 Dec 2026, §33.5 g1: a wish's own size keys travel, and nothing else of the readings; still no
  figure stands on the photo.)**
- **The prep handed over is always a NEW prep**, and the room's own is never changed. Each rule answers itself: the
  painter and `PhotoFigures.saved` both apply it again to what it gave, and a second pass changes nothing.

Claude's choices here (his to turn round):

1. A mark a vendor added (`V+`) is NOT in the client's file — not on the photo, not in the list. The client's file is
   her own wishes with the vendor's answers to them.
2. The vendor's answer AND its note, as typed, are in the client's file (his "1,2,3"). A vendor's note is written by
   the vendor for the office to read; nothing here checks its words. A note that names a firm or a price would be
   printed as typed.
3. A wish's own note is NOT in the vendor-review file (the file prints the vendor's answer and its note under each
   wish, as the picture draws it); it is in the client's.
4. What a wish is tied to (`tied`) is kept for the client's file, where the thing is named in plain words, and not for
   the vendor's.
   **(NARROWED 15 Dec 2026, §33.3 r1: a vendor's copy still keeps no `tied`; a vendor's review and the scope name the
   tie and its measured size, read from the office's record.)**
5. A surveyed mark that an older build marked as wished (`life` = wish, no `born`) is the room as surveyed: it is in
   the Mark file and in neither file of the wish round.
6. A Note is in no file, whoever it is for and whatever layer it was born in.

Changed with it, and why: `PhotoUnitTest` asked every audience for the three mm figures of a saved picture; for the
two new audiences it now asks for NO figure at all, which is the rule above.

### 32.2 The four files, word by word (`RoomExport.kt`)

Every WORD of a file is placed by pure code, `RoomExport` in `:pano`, and tested there (`RoomExportTest`): the phone
only paints what it is handed. `RoomExport.file(doc, prep, room, surfaces, trade, textW)` gives the file's NAME and
its PAGES; a page is its words (each with its place, size, weight and colour), its ruled lines and — on a surface's
first page — the SLOT the photo with its marks is painted into. A page is A4 portrait in points (595 × 842) in large
print: 16 pt head, 12 pt rows, 10 pt for what stands under a name. The caller measures the text (`textW`), so a line
is wrapped for the font the phone really draws with, and the same rule is tested here with a made-up width.

- **Who a file is for** is `RoomExport.audience(doc)`: Mark → `OTHERS`, the client's wish list → `CLIENT`, the vendor
  review and the scope of an estimate → `VENDOR`. No document is `OFFICE`, and an unknown document throws. The photo is
  drawn as its layer is seen (`RoomExport.look`): the Wish-list layer for the client, the Vendor-review layer for the
  other two, and as a saved picture for Mark.
- **Names** (choice 18): `CA_BED_f4b_mark`, `CA_BED_f4b_wish-list_E3`, `CA_BED_f4b_vendor-review_R2`,
  `CA_BED_f4b_estimate-scope_E3`; one trade picked joins the vendor review's name (`…_vendor-review_carpentry_R2`).
  The stem is built from the parts a drawing's name is built from (`SurveyExport.safePart`, `roomToken`), so a name
  never holds a path; `SurveyExport.exportName` itself still throws for anything but the six drawings. `E n` and `R n`
  are in a name only while the room is frozen. A picture is the file's name and its page: `…_mark_front`,
  `…_wish-list_E3_front-2`.
- **One surface order**: front / right / left / back / floor / ceiling, whatever order the surfaces were ticked in. A
  surface whose four lines are not set has no page (`RoomExport.leftOut` names them for the preview's line).
- **Mark** — "Mark · Bedroom", the surface and its measured size ("Front wall · 2678 × 2677 mm"), the day of the
  capture. Under the photo: `Code · What · W · H · From floor`. A figure is printed only when it was READ; a figure
  the mark asks for and nobody read is a BLANK; one the mark's type does not ask for is "–" (what a mark asks for is
  `MarkDims.of`, the rule that draws its dimension lines). Then the Lines and areas that have a reading:
  `Code · What · Reading`. Foot: "Sizes in mm, as measured on site. Blank = not measured. – = does not apply."
  **(SUPERSEDED 15 Dec 2026, §33.2: the `Mark` tables; every Line and area that takes a reading is listed, read or
  not, m4.)**
- **Vendor review** — "Vendor review · Bedroom", the trade ("All trades" or the one picked), "R2" and the day it was
  frozen in India, or where the room stands in words while it is open. Under the photo:
  `Code · What · trade · Vendor's answer`: each wish with the answer's word and, under it, the answer's note as typed,
  or "No answer yet"; each mark the vendor added with `V+` after its code, "added by the vendor", and its own note.
  Foot: "Wall size in mm, as measured. A wish has no measured size."
  **(SUPERSEDED 15 Dec 2026, §33.3: a vendor's table and its foot.)**
- **Client wish list** — "Wish list · Bedroom", "For the client", the surface's name with NO size, "Estimate E3" and
  its day, or "Not frozen". Under the photo: `No. · What · Code · Vendor's answer`. A wish is named in plain words —
  its type and its kind ("Carpentry unit · Kitchen base"), the wish's own note as typed, and "on the Door" when it is about
  something already in the room, named and never coded (choice 29). The numbers run through the file's surfaces in the
  one order, and the photo shows them: `RoomExport.photoPrep` hands the painter a COPY in which each wish's code is
  its number and nothing else of the wish is left but its layer, its kind and its shape. Each page says where the
  other wishes are: "Wishes 1 to 5 are on the Front wall, page 1."
  **(SUPERSEDED 15 Dec 2026, §33.3: the client's table and its foot.)**
- **Estimate** — the scope page first, with no photo: "Scope for Estimate E3 · Bedroom", "For the office · R2 is in
  Estimate E3.", then all SIX surfaces in the one order, each with the rows of the vendor review (every trade); a
  surface with nothing says so, one whose four lines are not set says that, and its rows are still listed — the scope
  is the room's, only its photo page is missing. Then the tally, "Wishes 6 · vendor answered 3 of 6 · Vendor marks
  4", and in a box: "No amounts in this file. It is the frozen scope the priced estimate is made from, in S5 QUOTE."
  The photo pages follow, as the vendor review's. No amount, rate or total is read anywhere in `RoomExport`.
  **(NARROWED 15 Dec 2026, §33.3: the scope's rows take a vendor's new table, "–" under Wished size for a mark the
  vendor added, and the scope's foot changes; still no amount.)**
- **A list too long for its page** (choice 40) runs on to a page with the same head, the column heads again and no
  photo (`front-2`, `front-3` …); a note longer than a page is cut line by line. Every page says "page n of m".

Claude's choices in it (his to turn round), numbered on from §32.1:

7. The words ON a file are English, as a drawing's and a saved picture's are (`RoomExport.kt` may name only `Tx.EN`;
   `I18nLiteralTest` now pins it with `FaceWriter.kt` and `SurveyExport.kt`). The phone's own screen — the sheet and
   the preview — is keyed in `android/i18n/`.
8. A face squared from a REFERENCE prints no size in its head: that size is worked out from the photo and the
   reference's typed size, and nobody measured the wall.
9. "From floor" is the sill height where the mark asks for one, else the height of a point mark's centre.
    **(SUPERSEDED 15 Dec 2026, §33.2: the column is From floor / ceiling, each figure of that role under it by name.)**
10. A four-corner mark has "–" under W and H: its four sides have their own figures, and those are on the photo.
    **(SUPERSEDED 15 Dec 2026, §33.2 m1: a four-corner mark's sides stand under Width and Height, each named.)**
11. A Tape and a chain are on the Mark photo and not in its list (a Tape carries no number; a chain's figures are
    many). A Line or an area of the wish round is in neither: the Mark file is the room as surveyed.
12. The client's file of a room that is not frozen says "Not frozen" and carries no number at all.
13. The trade in a file's name is its id (`carpentry`), as the app stores it, not its name in words.
14. The type-and-kind name is the client's row alone; the vendor's and the scope's rows use the name the app's own
    lists use, with the trade under it.
    **(NARROWED 15 Dec 2026, §33.3: in a vendor's review and the scope the trade has a column of its own.)**
15. The scope of an estimate is offered only while the room IS frozen under an estimate number: these four files are
    made from what the phone holds, the room as it stands, and that is the frozen scope only while it is frozen.
16. The Estimate's rows are for the same audience as the vendor review's (`VENDOR`), though its head says "For the
    office": an office note is in no file at all.

Read, and assumed: the Mark photo's prep still shares the room's own surface keys with the painter (as a saved
picture's does), the vendor's answers among them; the painter prints none of them for that audience.

### 32.3 No `≈` on the Plan or the six drawings (`SurveyPlan.kt`, `SurveyExport.kt`)

§18 left this open: "The Plan tab and the six drawings (`SurveyPlan.figure`) still print `≈`; they are not M3's and
are left for their own slice." This build is that slice (choice 41 of the pictures' `NOTES.md`): the room export
stands beside the PLAN tab's own export, now `Export drawing`, and no file a person reads may print a figure nobody
measured (§18 rule 1). So §18 rule 2 — "nothing at all for an unread side. A wall nobody has measured is outlines and
codes" — now holds on the Plan tab and on the six drawings too.

- **A dimension that is not READ is left off the drawing whole**: no line, no arrow heads, no figure, and no entry in
  `Drawing.dims` (`Kit.dim` returns before it draws). The mark keeps its outline and its code. Every dimension a
  drawing carries is therefore a read one, in ink; there is no grey figure left to explain.
- **Elevations.** A row under the floor line keeps its READ parts only (the offset from the corner, the width); a row
  left with none is not drawn, has no witness lines and takes no lane, so the rows close up and the wall's name, the
  scale bar and the drawing's box rise with them. Up the wall, a sill, a height or a point's height is drawn once
  read; a window's head (its sill plus its height) only when BOTH are read, as before — where it used to fall back to
  `≈`, it is now absent. A four-corner mark has a figure along each side that is read and nothing along the others.
- **Floor plan.** An opening's label is its code alone, in grey, until its width is read ("FD1", then "FD1 900" in
  ink); a four-corner opening's figure is still its level side that spans its box, and one with no such side has the
  code alone whatever is read. "905 from left corner" is written once that offset is read.
- **Ceiling plan.** A mark's two offsets to its nearer walls are drawn once read, each on its own.
- **The room's own W, L and H** are on every drawing as before: they are the room's size from the Capture 360 sheet,
  not a figure taken off a photo.
- **The sheet's second footnote** was the key to the sign: "≈ = from the photo, not yet measured · MCFT S2". It now
  reads "Only measured sizes are shown · MCFT S2" (`SurveyExport.FOOT_MEASURED`, which was `FOOT_ESTIMATE`).

Claude's choices in it (his to turn round), numbered on:

17. An unread dimension goes WITH its line, not as a line with a blank where the number would be: a dimension line
    with no number reads as a mistake on a drawing, and §18 rule 2 says "nothing at all".
18. An opening's label on the floor plan is its code alone while its width is unread: no blank and no `?` after it.
19. "at the left corner" / "at the right corner" stay on the floor plan whether or not anything is read. They are
    words about where the mark was drawn, they hold no figure, and an offset of nothing is never asked for on site
    (`SurveyPrep.measures`), so there would be no reading to wait for.
20. The second footnote's new words, above. The line is kept, rather than dropped, so that a reader of a sheet with
    few figures on it is told why.
21. **`SurveyPlan.figure` itself is not changed**, though the pictures' note names it as the place. It still answers
    `≈` and the photo's size for an unread key, and nothing on the Plan or the six drawings uses that answer any
    more: an unread figure is dropped before its text is looked at. The function is also what `MarkDims.value` takes
    its text from (`DimLayout`, the dimension-line rules of port 63), and `MarkDimsTest` and `RectanglePinTest` pin
    that the two say the same. Changing its text would have moved those rules and their pins for no gain on any
    drawing, so the change was made where the drawings are drawn.

`RectanglePinTest` pins the six Plan drawings of its room by line count and digest, and its room has unread marks, so
all six pins moved and were taken again by the file's own procedure, after every changed line of the old and the new
dump had been accounted for: each line that went is a line, an arrow head, a figure or a `dim` row of an unread
dimension, a witness line of a row left empty, or an unread width or offset on the floor plan's labels; each line
that moved is a row that closed up, or the wall's name, scale bar or box that rose with it. No read figure changed
its text or its ink, and the file's other fifteen sections kept their digests.

Read, and assumed: a mark drawn within 1 mm of a corner whose offset IS read and whose width is NOT still takes a
row under the floor with its two witness lines and no figure (the offset's own line is shorter than 1 mm and is never
drawn; that a row starts at the corner is the prototype's behaviour and is pinned). It needs a reading of an offset
nobody is asked for, so it was left. The two table texts that explain the sign (`export.photo_not_yet_measured`,
`sp.photo_not_yet_measured`) are called by nothing, as before this slice — the footnote was always a constant of
`SurveyExport` — and were left in `android/i18n/`; `port61c/DESIGN-port61c.md` still names `FOOT_ESTIMATE` as
history. Nothing in `:app` named `FOOT_ESTIMATE`, `Drawing.dims` or `SurveyPlan.figure`, so this part changes no file
of `:app`.

Tested in `:pano`: `SurveyPlanTest` now measures its rooms before it asks where a dimension stands (`measured`: every
line a mark asks for, read at the mm it was drawn at) and says, for each drawing it already tested, both halves —
absent while unread, in ink and without `≈` once read; one new test walks all six drawings of three unread rooms for
a sign, a `?`, a dimension line or a number beside a code. `SvgExportTest` and `SurveyDrawMarathiTest` follow
(the footnote word for word; no `≈` in any sheet's SVG; the Marathi offset words with a READ offset).

### 32.4 The sheet, the preview and the two handles (`:app`)

Everything a person touches in the export is `:app`'s, and none of it decides what a file holds: the sheet picks among
what `RoomExport` answers, the preview paints the pages `RoomExport.file` hands it, and a file is those pages again.

- **The handle in survey prep.** An `Export` cell stands in the free fourth place of the second tab row, after PLAN
  (`SurveyPrepScreen.kt`). It is no tab of the room: it opens the sheet over whichever tab is open, and it fires
  nothing.
- **The handle on the room's own screen.** An `Export` chip stands in a row of its own under the crumb rail, above the
  filing chips, while the room has a 360 (`MainActivity.kt`). It fires nothing either: it opens survey prep on the
  room's newest 360 with the sheet already up (choice 22).
- **The PLAN tab's own button** now reads `Export drawing`. What it does is unchanged: the six drawings, as before.
- **The sheet** (`SpExportSheet`, `LayerViews.kt`). `Export <room>`, and under it the room's state in the words the
  app already has for it (`RoomFreeze.state`, `RoomFreeze.estimate`). Four radio rows in the pictures' order — `Mark`,
  `Client wish list`, `Vendor review`, `Estimate` — and the sheet opens on `Mark`; a document that cannot be made is
  grey and says why under its name. `Trade`, for the vendor review only: `All trades`, then each trade that has a wish
  or a vendor-added mark in the room. `Surfaces`: six cells in the one order, two rows of three, each with the picked
  document's count; a tap leaves a surface out or takes it back in, and a surface whose four lines are not set reads
  `not set`, takes no press and is named in the Left-out line. `File`: `PDF`, `Pictures`. `Cancel` and `Preview`.
  The sheet is at most 600 dp high and scrolls past that.
- **The preview** (`SpRoomExportPreview`, `SurveyPlanScreen.kt`). A bar with the file's name and ✕, the page,
  `◀ Page 2 of 5 ▶`, and `Save to Downloads` and `Share` under it. It covers the sheet, which stays beneath with its
  choices, so ✕ comes back to them; the phone's Back closes the preview first, then the sheet. Nothing is written
  until one of the two buttons is pressed.
- **Painting** (`RoomExportWriter.kt`, new). It measures the words with the phone's own font for `RoomExport.file`,
  squares a surface's photo as the saved pictures do, and paints the marks on it with the app's ONE painter, for the
  audience `RoomExport.audience(doc)` names and from the marks `RoomExport.photoPrep` kept. One function paints a
  page, and the PDF, a picture and the preview all go through it. It holds no word of its own, picks nothing a reader
  is shown and writes no file: the bytes leave through `PlanExport`, which gained the JPEG kind and a share of several
  files (`shareMany`).
- **Nothing is sent.** The export calls neither S5 nor ERP. `LayerSync` is unchanged, no mark, surface or capture
  gained a key, and the pictures ✓ Save saves are untouched.
- **The texts.** Nine new keys, English first, each listed in `mr-pending.tsv` with its English as its Marathi:
  `Export {room}`, `Estimate`, `File`, `Pictures`, `Preview`, `Export drawing`, "Saved {n} pictures of {name} to
  Downloads", "The room is open now — freeze it to export the scope of its estimate" and "No file is made of this
  photo until S5's frozen marks are taken back". Every other word of the sheet and the preview is a key the app
  already had. `PDF` is a format's name, written the same in every language.

Claude's choices in it (his to turn round), numbered on:

22. **The sheet and the preview are hosted in survey prep alone** — a departure from the pictures' note in where the
    sheet lives, not in what a person sees: both handles still open the one sheet. The room screen's chip opens
    survey prep with the sheet up, and there `Cancel`, a tap outside the sheet and the phone's Back LEAVE survey prep
    by its own ←, which keeps what ← always keeps, so the person is back on the room's screen. Only survey prep holds
    the room's marks as they stand, its sizes, its freeze state as S5 last answered and the 360; a second holder on
    the room's screen would be a second place for what the audience rule reads to go stale. The cost: the room's 360
    is loaded before the sheet shows, as for any opening of survey prep.
23. **The chip's row is written in `MainActivity.kt`, not in `CaptureScreens.kt`** where the pictures' note placed it:
    `CaptureFilingTest` pins `CapturesScreen`'s parameters, and the row needs nothing of that screen. It has the
    filing chips' own padding and stands above them. The chip takes the room's ordinary way into survey prep
    (`openSurveyFor`), so a 360 whose file is gone shows the usual warning, and a room with no sizes is asked for them
    before the sheet opens.
24. **Which capture, and no date on the sheet** (a departure from choice 38 of the pictures' note). From survey prep
    it is the capture that is open; from the room's screen, the room's newest 360. The sheet does not name the
    capture's date under its title: the file's own header carries it, and the preview shows that page before anything
    is written.
25. **ONE Left-out line** names every surface that is not set, joined with commas, in a text the app already had
    (`export.left_out_x_x`).
26. **The file is the room as survey prep holds it at the press of `Preview`**, saved by ✓ Save or not. The pages are
    made from a copy taken at that press (`Prep.copy()`), off the main thread, so a reading that lands meanwhile
    cannot change a page half made, and the file is exactly the preview.
27. **The surfaces start as those that are set AND have a row of the picked document** (`RoomExport.byDefault`), and a
    changed document or trade starts from its own surfaces again. A cell's count is the document's own
    (`RoomExport.counts`): for `Mark`, the surveyed marks with the Lines and areas that are read; for the client's
    list, the wishes; for a vendor's review and the scope, the wishes and the vendor-added marks — of the picked
    trade, in a vendor's review.
    **(CORRECTED 15 Dec 2026, §33.2 m4: the `Mark` count, as its file, holds every Line and area that takes a
    reading, read or not.)**
28. **`Preview` takes a press** while nothing is being made, the photo is not refused (choice 30) and at least one
    surface is picked — or the document is `Estimate`, whose scope page stands whatever the surfaces. A preview that
    would have no page says "Nothing to export — no marks match" and opens nothing.
29. **`Estimate` is grey for one of three reasons**, each said under its name: never frozen — "No revision yet — the
    room has never been frozen"; open again — "The room is open now — freeze it to export the scope of its estimate";
    frozen with no estimate number read — "S5 could not be read — check the network and try again". The number a file
    carries is the larger of the project's and the room's own.
30. **All four documents wait while S5 has refused this photo's own locked edit** — `Mark` too, though the pictures'
    note asks it only of what would leave under R n. The sheet shows the refusal's own words and "No file is made of
    this photo until S5's frozen marks are taken back", offers `Take S5's frozen marks`, and `Preview` takes no press
    until they are taken.
31. **Photo sizes.** In the preview a surface's photo has its longer side at 640 px and is made from the lighter 360
    survey prep already holds (2,048 px wide), one page at a time. In a file it is made from the full 360, loaded
    once, with its longer side at 1,000 px — about 138 px to the inch across the photo's place on the page. A picture
    is one JPEG per page, 1,240 px wide (A4 at 150 px to the inch), quality 88.
    **(NARROWED 15 Dec 2026, §33.1 z2–z4: once zoomed, a preview's photo is made at 1,000 px from the lighter 360.)**
32. **The painter's scale is the saved pictures'** (its unit is the photo's width over 960), so a label is as large
    against its photo as on a saved picture. The photo's place on the page is 523 × 340 pt: a surface taller than that
    shape is fitted by its height, and its figures print smaller.
33. **The preview paints a page with the PDF's own function**, scaled to the screen, so what is seen is what is
    written. While a page or a file is being made its line stands in the bar in the name's place; pages do not turn,
    the two buttons take no press, and neither the preview nor the sheet can be closed. There is no zoom.
    **(SUPERSEDED 15 Dec 2026, §33.1: the preview zooms, and the zoom does not wait while a file is made, z8.)**
34. **A laser reading that lands while the sheet is up is written, and the gold waits for the sheet to go** (`expOpen`
    in `sheetOrFinger()`), as under the Colour sheet. `MeasureScreenTest` pins that line and was followed.
35. **The `Export` cell reuses the tab's cell** (`SpTab`) for its look and its size, so a screen reader announces it
    as a tab that is not selected.
36. **Every picture of a set is made before the first is written.** `Share` writes the app's private copies only
    (`PlanExport.keepOnly`), never Downloads, and a set of pictures is shared in one go (`PlanExport.shareMany`).
    `Save to Downloads` then names the one file, or says "Saved {n} pictures of {name} to Downloads".
37. **A message over the export is drawn at the top**, over the sheet and the preview alike, because the screen's own
    place for it is under them. Over the preview it covers the bar for its few seconds.
38. **A capture not yet filed makes its file from the lighter 360** (2,048 px wide): the new-capture opening of survey
    prep was left as it is and hands the export no file path.
39. **`RoomExport.offered` became `RoomExport.canMake`.** `FeaturesTest` allows no `:app` source to hold the text
    `offered(`, and the sheet has to ask. The pin was followed, not loosened.

Not tried on a phone: all of it. `:app` is compiled by CI, not here, and nothing of this part has run: the chip row's
look on the room's screen; the sheet's height on 360 × 780 dp and in landscape; the preview's words — an A4 page is
about 344 dp wide on that screen, so a 12 pt row is about 7 dp tall: worked out, not seen; the time and the memory a
six-surface PDF takes, and its size; a saved file opened in another app; the size of a label on a tall surface; the
share sheet with several pictures.

Read, and assumed: `PdfDocument` keeps what a page drew until `writeTo`, so the writer keeps every page's photo until
then and recycles them after it; a photo is stored whole in the PDF, so six pages are ESTIMATED at about 9–10 MB, not
measured; MediaStore's Downloads takes `image/jpeg` as it takes the drawings' PDF; the share of several files grants
its reads through the intent's `ClipData`, one item per file, as the one-file share does with one. For a file the full
360 is loaded as ✓ Save loads it — at most 6,500 px wide, about 85 MB — and up to six 1,000 px photos, about 4 MB
each, are held until the PDF is written. A failure while a set of pictures is being WRITTEN can leave some of them in
Downloads. The app's private copies of an export stay beside the drawings' copies. `Intent.ACTION_SEND_MULTIPLE`,
`putParcelableArrayListExtra` and `ClipData.Item` are new to the app. The `:app` code was read against the signatures
it calls, not compiled.

Not in this slice: `Which revision` — an older revision as it was frozen, and `Changes since R n`. The four documents
are made of the room as it stands, from what the phone holds, so the export reads nothing from S5 and the plain lines
for no network, a 503 and a revision S5 did not keep have no place yet. An older revision needs S5's frozen marks read
back and pages without photos (choice 39 of the pictures' note); it is a slice of its own. Also not here: wish types
and a typed size (his answer of 14 Dec, which waits for its own pictures), and Face prep's two exports, left as they
are (choice 42 of the pictures' note).
**(NARROWED 15 Dec 2026, §33.4: a wish's own size, typed or lasered, is built; wish types still wait for their own
pictures.)**

Tested in `:pano`: nothing of `:app` runs here. What the sheet asks is `RoomExport`'s and is tested there
(`RoomExportTest`: the four audiences, never the office's; the scope of an estimate only while the room is frozen
under an estimate number; which surfaces are set, what each holds and which trades are in the room). Four source pins
read the new `:app` code and were followed, none loosened: `SheetMarksTest` (the painter's third caller names no
audience of its own and asks `RoomExport.audience(doc)`; `Audience.OFFICE` stays in the screen alone),
`I18nLiteralTest` with `literal-counts.tsv` (`RoomExportWriter.kt` holds no literal a person reads),
`MeasureScreenTest` (`sheetOrFinger()`) and `FeaturesTest` (`offered(`). `:pano`: 1,933 tests, 30 of them new in this
slice.

**Build note for Amit:** seven places to test. (1) A room's screen: the `Export` chip under the crumb rail opens the
sheet, and `Cancel` comes back to the room. (2) Survey prep: `Export` after PLAN opens the same sheet over any tab.
(3) Each of the four documents in the preview: `Mark` with every read figure; `Client wish list` with each wish
numbered, named, with its code and the vendor's answer, and no vendor, size or R number; `Vendor review`, for all
trades and for one; `Estimate`, grey until the room is frozen under an estimate number, then the scope with no
amounts. (4) `PDF` and `Pictures`, each by `Save to Downloads` and by `Share`. (5) The PLAN tab: its button reads
`Export drawing`, and no `≈` stands on the Plan or the six drawings. Two more since the review (§32.5). (6) With
the Wish list shown, draw a Line (a drag) and an area (taps with the Line tool), then open the preview: in `Client
wish list` each is named on the photo by its number, the one its row has; in `Vendor review` — and in `Estimate`
once the room is frozen — by its code; nowhere with a size. In a room that still has a chain, one moved to the Wish
list is named the same way, once, with no `Σ`. (7) Only where S5 has refused this photo's edit and the sheet offers
`Take S5's frozen marks`: a press shows "Reading S5's frozen marks…" in the sheet, the sheet's buttons wait, and how
it ended is said at the top, over the sheet. Not to be tried by hand: a set of pictures that fails partway leaves
none of them in Downloads, and a wish Dropped before 0.3.374 is in neither file.
**(NARROWED 15 Dec 2026, §33.3: the client's file now carries a wish's wished size, never a measured one; (6)'s
"nowhere with a size" still holds for a Line and an area.)**

### 32.5 The review of the room export, and what was done (15 Dec 2026)

The slice (§32.1–§32.4) was reviewed by reading and by a probe that calls the real `:pano` rules; nothing was run on
a phone. The verdict: **FIX FIRST** — two findings marked MUST, both on the photo of a file of the wish round; two
SHOULD; one caution for Amit; seven NITs; five mentions. Five findings were fixed, phone-only: nothing new is sent
to S5, no new key, no new text.

- **Findings 1 and 2 (MUST): a file of the wish round names every item on its photo and carries no figure.** The
  vendor's and the client's copy hold no reading (`SheetMarks.wishRound`), so a wished Line or area had no label at
  all on the photo, and a wished chain printed what `SurveyChain.vals` works out from the surface's own size: an
  old wall-to-wall chain moved to the Wish list put `Σ` and the wall's width on the client's photo. Now
  `PhotoFigures.saved` asks `layout` and `items` to NAME (`named`: on for `Audience.VENDOR` and `Audience.CLIENT`,
  off for every other caller). A Line carries its name along it, an area level at its middle, a chain once at its
  last point, with no segment figure and no `Σ`. The name is the wish's number for the client
  (`RoomExport.numbered` numbers Lines, areas, Tapes and chains alike) and the code for `Vendor review` and
  `Estimate`. The editing photo, the `Mark` file, the saved pictures and the Plan tab are laid out as before.
  **(NARROWED 15 Dec 2026, §33.5: the vendor's and the client's copy now hold a wish's own size keys; the photo
  still carries no figure, and the tables carry the size.)**
- **Finding 7 (NIT): a wish whose stored state is Dropped is in neither file.** `SheetMarks.leaves` read only where
  a mark was born, so a record from before 0.3.374 could list and draw a Dropped wish as a live one. It now also
  asks `MarkLife.lifeOf(e) != MarkLife.DROP`, as the rest of `:pano` does.
- **Finding 3 (SHOULD): the take of S5's frozen marks is said in the export sheet.** The sheet's button runs the
  existing `takeFrozen()`, whose line of progress (`layerBusy`) the sheet was not handed and whose three endings
  went to the note line under the sheet. The sheet is now handed `expBusy ?: layerBusy`, and the export's host
  draws the note line as well, under the snackbar's place — as the Plan tab's own overlay (`planOver`) draws
  both over itself.
- **Finding 4 (SHOULD): a set of pictures is saved whole or not at all.** A set that failed partway left its first
  pictures in Downloads under "Not saved". `PlanExport.Saved` now carries the Downloads entry its save made, and
  `expFile` hands the entries of a failed press to `PlanExport.unsave` — the `delete` a half-written save already
  does on itself. A PDF and a drawing are one file each and are saved as before.
- **Left, as the review read them.** Finding 5 is a caution Claude gives Amit, no defect in the code: a vendor's
  answer note and a wish's own note reach the client as typed. Findings 6 and 8 are choices written above (29, the
  estimate number a file carries; 7, the files' words are not keyed), his to turn round. Findings 9 to 12 are
  harmless or out of reach as read: turning the phone while a file is made loses the preview and its message, as
  the Plan tab's export does; the ticked surfaces are remembered by document and trade only; a frozen room whose
  estimate number reads 0 says "Not frozen" in the client's file; `Preview` does not ask again whether its document
  can still be made. The mentions asked for nothing: a preview photo that will not render is absent without a word;
  the room's chip exports its newest 360; the private copies are never cleared; the memory the full 360 takes; and,
  outside this slice, a wall-to-wall chain's `Σ` on a face squared by the reference rectangle.
  **(NARROWED 15 Dec 2026, §33.1 z9: a turn of the phone closes the preview at any time, its zoom with it.)**
- **What no longer holds above.** §32.4's "A failure while a set of pictures is being WRITTEN can leave some of
  them in Downloads": it leaves none. §32.1's "no figure at all" and §32.2's "the photo shows them" hold for every
  wish only since this fix. The place of choice 37, at the top, carries the note line too.
- Tested in `:pano`: one `RoomExportTest` case lays out the client's, the vendor's and the estimate's photo by the
  writer's own path — a surface with no reading, holding a wished Line, area and Tape, a chain from wall to wall
  and one from floor to ceiling — and pins the labels exactly: the numbers 1 to 5, the five codes, no `Σ`, no `≈`,
  no wall's size; the same room laid out for `Audience.OTHERS` equals the layout without `named`. One
  `SheetMarksTest` case pins the Dropped wish. Each was seen to fail with its fix switched off. Three source pins
  read the two changed calls and were MOVED to the new exact text, count still one, none loosened: `FeaturesTest`
  twice, `PhotoUnitTest` once. `:pano`: 1,935 tests, two of them new.
- Not tried on a phone, and `:app` was read against the signatures it calls, not compiled: the look of a name on
  the photo; the note under the snackbar's place; whether Downloads lets the app remove a finished entry it wrote
  itself — if it does not, the failure is said as before and the pictures stay.

Claude's choices in it (his to turn round), numbered on from 39 — this section's own, not the pictures' note's:

40. **A name on the photo looks as a Tape's code does**: grey on half-black inside a dashed grey outline, not bold,
    the look of a figure not read. Where the photo has no room for it, it shrinks to a dot as any such label does;
    the rows under the photo still name every item.
41. **A mark a vendor added and has since Dropped is refused too**, as a Dropped wish is. Nothing changes for the
    `Mark` file, the saved pictures, the Plan tab or the screen: they never ask `leaves`.
42. **Only a note that goes by itself is drawn over the export**; one that stays until the next touch stays under
    it, as before. So every passing note said while the sheet or the preview is up shows there for its few seconds:
    the take's three endings, and the line a laser reading says.
43. **While the take reads, the sheet's `Cancel`, `Preview` and take button wait; a tap outside the sheet and Back
    still close it**, as before the fix.
44. **A failed set takes back only the entries that press wrote**, whatever made it fail. The app's private copies
    stay, as after any save; an entry Downloads will not give up is passed over, and "Not saved" is said all the
    same. `Share` writes nothing to Downloads, so it has nothing to take back.

---

## 33. The export's zoom, the wider tables and a wish's own size (15–16 Dec 2026)

Written 15–16 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). One phone-only Play build after 0.3.385 (`917d701`), in six commits on `batch-next`; nothing new is asked of S5.

Amit's words of 15 Dec 2026 — his phone test of 0.3.385, 10:25 IST: "Export preview is not zoomable. Data table
bellow pictures can have more columns as there is space to show  survey client wish list etc what measurement it is
like window width or any relevant info"; then "A wish should have its own size and also to what survey mark its tied
to. Because surveyed wall could be bigger and client may wish a smaller wardrobe or cabinet on it", and "2: In the
same build". The pictures are `mcft-workspace` `docs/s2-proposals/2026-12-15-export-table/` and
`docs/s2-proposals/2026-12-15-wish-size/`, each with its `NOTES.md`. He took option 1 of all seven questions, read
here as:

- `Export zoom + tables`, "1: Yes, build this": the zoom of pictures `z1`–`z3`, and the tables of `t1a` (`Mark`),
  `t2a` (the client's), `t3` (a vendor's review) and `t4` (the estimate's scope).
- `Tied sizes`, "Vendor's and estimate's only": the client's file names what a wish is tied to and gives no size of
  it; a vendor's review and the scope give its measured size, as `t3` and `t4` show. His wish-size answer "1: Wished
  size, tie by name" says the same of the client's file, and is read here as standing for that question too.
- `Mark notes`, his "1.": every note not marked Office only goes in the `Mark` file.
- `Wish size`, "1: Typed or lasered"; `Wish figures`, "1: Its size only"; `Client's file`, "1: Wished size, tie by
  name" (picture `b1`: `t2a` with a Wished size column); `Wall as tie`, "1: No".

Claude's choices in both notes' §4 stand as written; below they are "export choice n" (1–41) and "wish-size choice
n" (1–20). Where the two notes differ the wish-size note wins: its §3 column sets, shares and three foot texts
replace the export note's §3.3 and §3.4, and the export note's "a size of a wish" (choice 40) and "a wish has no
size" (§2.2) go. S5 QUOTE is unchanged: its slice `13d62bd`, on stage since 20:56 IST, 15 Dec 2026, already keeps a
wish's figures and its tie and shows them to staff, view-only, reading `w`, `h` and `p` and never a drop.

**What the phone SENDS differently** — the reviewer's first look. (1) A Client wish's own size goes to S5 as its
readings `<code>.w`, `<code>.h` and `<code>.p`, by the path every reading takes (`ReadingsSync`: every key is sent
alike). (2) A mark moved into or out of the Wish list loses its readings in that step (`Layers.moveTo`), so the next
sync sends a delete of each `<code>.*` it had. No new key and no new route; the tie (`tied`) is sent as before.

Claude's choices beyond the two notes are numbered by part — `z` the zoom, `m` the `Mark` file, `r` the round's
tables, `w` a wish on the phone, `g` what the rounds carry — his to turn round. **FLAG** marks those to weigh first.

### 33.1 The preview zooms (`z1`–`z3`)

The page in the preview pinches from whole to 6×, drags within its edges, and a double-tap goes whole ↔ readable.
While it is whole a pill reads "Pinch to zoom  ·  double-tap to magnify"; zoomed, a chip at the top right reads
"fit · 250%", and a tap on it brings the whole page back. Pages turn only with ◀ ▶, and a turn keeps the zoom and
the place. Save, Share, ✕ and Back behave as before at any zoom, and a file is always the whole document. Both words
are texts the app already had (export choice 12). `SurveyPlanScreen.kt` (`SpRoomExportPreview`) reuses the photo
viewer's `Viewport` (1× to 6×) and its two gestures; `SurveyPrepScreen.kt` (`expZoom`) makes the shown page's photo
again at the file's size.

z1. **The readable size is worked out, not fixed**: the zoom at which a 12 pt row stands as tall as 16 sp, to the
    nearest half, within 1× and 6× — 2.5× upright on the Mi A3 and about 5× turned (worked out, not seen), not the
    6× turned of export choice 5. A double-tap and the pill go there.
z2. **A zoomed page's photo is made from the lighter 360** survey prep already holds (2,048 px wide), at the file's
    size, 1,000 px — not from the full 360 a file is made from (up to 6,500 px wide, about 85 MB, loaded only for a
    file). The marks and figures are drawn sharp at any zoom; the photo's grain is softer than the file's. About
    4 MB more is held at most. This narrows export choice 15.
z3. **The 640 px photo stays on the page until the 1,000 px one is made**, so a zoom never shows an empty photo
    place. Where the 1,000 px one cannot be made, the 640 px one is made in its place — also on a page turned to
    after a zoom (z4), and after a zoom that came before the page's first photo had landed — so the place is empty
    only while a photo is being made, or where it can be made at neither size (review `zoom-1`, 16 Dec 2026).
z4. **Once a preview has been zoomed, every later page of it is made at 1,000 px**, zoomed or not, until the next
    preview opens at 640 px.
z5. **The pill is 13 sp on the chips' dark ink**, at the bottom centre — at the bottom right when the page leaves
    more room at its sides than under it, as turned (export choice 16) — and stands only while the page is whole.
z6. **A tap on the pill zooms to the readable size at the page's left edge and the top of its list**, under the
    photo where the page has one (export choice 10), the view kept inside the page.
z7. **The gestures are on the page alone**, so the pill, the chip, ◀ ▶, the two buttons and ✕ keep their own taps.
    A page box of a new size opens whole, as a new preview does (export choice 1).
z8. **FLAG — the zoom does not wait while a file is being made**; ◀ ▶ and the two buttons still do (§32 choice 33).
    A first zoom then makes the shown page's photo at 1,000 px beside the file's own photos and the full 360: more
    memory at that moment, worked out, not measured.
z9. **A turn of the phone closes the preview, its zoom with it**: the screen is built again and the preview is not
    kept (§32.5 finding 9 read this for a file being made; it holds at any time). This narrows export choice 8's
    "when the phone is turned". Keeping the preview across a turn is left out.

Supersedes §32 choice 33's "There is no zoom"; narrows §32 choice 31 (z2–z4) and §32.5 finding 9 (z9). Corrects the
message of commit `c13452e`: a turn of the phone does not open the page whole, it closes the preview (z9); the
readable size turned is about 5×, not about 5.5×; and z8 is not in it.

### 33.2 The `Mark` file's tables (`t1a`)

A wall's table: `Code · What · Width · Height · From corner · From floor / ceiling · Depth` (shares .12 .19 .10 .10
.17 .18 .14). The floor's and the ceiling's: `Code · What · Width · Depth · From side wall · From front / back ·
Height / drop` (export choice 27). Each figure stands in the column of its role with its name small under it ("sill"
under From floor / ceiling); an unread figure leaves its reading blank and its name under it; "–" where the mark has
no figure of that column. What holds the mark's name, its trade small under it and its note — never a note marked
Office only (his "1."). The Lines and areas: `Code · What · Measurement · Reading · Trade · Note` (.12 .19 .14 .11
.18 .26). The foot is unchanged.

m1. **The column follows the figure's role** (`RoomExport.column`): a four-corner mark's bottom and top stand under
    Width and its right and left under Height, each with its own name; a figure of no other column's role goes
    under the last (a diagonal under Depth, or under Height / drop on the floor and the ceiling).
m2. **A name is left out under its figure only where it says what the head says**, case aside: "width" under Width.
m3. **The trade and the note are read from the office's record of the mark by its id**, as the client's file
    already read the tie (export note §6, item 6); the photo's painter is handed nothing more.
m4. **Every Line and area that takes a reading is listed, its Reading blank where nobody read it** — as 0.3.385
    already did. Export choice 29 and the export note's §3.2, §32.2's "the Lines and areas that have a reading" and
    §32 choice 27's "the Lines and areas that are read" said otherwise and are corrected here; the count says so in
    its comment (`RoomExport.counts`).
m5. **A cell's text is cut after the last dash that fits** (`wrap`), and an empty part keeps one empty line
    (`Flow.row`, export note §6, item 3), so an unread figure keeps its name under its blank.

Supersedes §32 choices 9 and 10 and §32.2's `Mark` bullet; corrects §32.2's and §32 choice 27's Lines and areas (m4).

### 33.3 The tables of the wish round (`t2a` with `b1`, `t3` with `b2`, `t4` with `b3`)

The heads and shares are the wish-size note's §3:

| File | Heads | Shares |
|---|---|---|
| `Client wish list` | No. · Wish · Wished size · Note · Tied to · Code · Vendor's answer | .05 .19 .15 .17 .11 .10 .23 |
| `Vendor review`, `Estimate` | Code · What · Layer · Trade · Wished size · Tied to · Vendor's answer | .10 .15 .11 .14 .15 .14 .21 |

Wished size: one line per figure given, its name first ("width 1500"), in mm; blank where none was given; "–" for a
mark the vendor added in the scope alone, blank in a vendor's review (r3). Tied to: the surveyed mark's name in plain
words ("Window", export choice 31) — and in a vendor's review and the scope its READ width and height under it, each
named, an unread one left out (export choice 32); never a wall (his "1: No"). Layer: Wish list or Vendor review, in
the place of ` V+` and "added by the vendor" (export choice 34). Each head is one line (export choice 37).

The four feet, before → now:

- `Mark`, unchanged: "Sizes in mm, as measured on site. Blank = not measured. – = does not apply."
- `Client wish list`: "Each wish is shown where it was marked on the photo." → "Each wish is shown where it was
  marked on the photo. A wished size is the size asked for on site, in mm: it was not measured. Blank: no size
  given."
- `Vendor review`: "Wall size in mm, as measured. A wish has no measured size." → "Wall size in mm, as measured.
  Wished size: given on site for the wish, not measured; blank: not given. A size under Tied to is the surveyed
  thing's own."
- `Estimate`: "A wish has no measured size. Wall sizes are on the photo pages." → "Wall sizes are on the photo
  pages. Wished size: given on site, not measured; blank: not given; –: does not apply (a mark the vendor added)."

r1. **`VENDOR_KEPT` does not gain `tied`** (wish-size note §7.4) — the record the PRECEDENCE asks for. All three
    tables read the tie, and a vendor's review and the scope its measured size, from the office's record of the room
    (`Layers.tiedTo`), as the client's file already did; a vendor's copy holds no more than before. Of the two ways,
    this is the least new code that prints exactly what `t3` and `t4` show, and it keeps the export note's §3.4
    "read from the office's record". (Also g2.)
r2. **A foot too long for its one line wraps onto a second at the same 9 pt, never set smaller and never cut**, as
    the approved `b1`–`b3` set it (9 px type on 12 px lines): its lines stand 12 pt apart, the last at 806 as before,
    so the client's, the vendor's and the scope's feet stand at 794 and 806, the hairline over them at 780 and the
    page's words at or above 772 (`Flow.open` lowers the file's bottom by the foot's extra lines; `stamp`). A foot
    that fits its line — the `Mark` file's — stands at 806 under the hairline at 792, as before. The lines are
    broken by the phone's own measure of its type, as every cell's are. Fixed by the review (16 Dec 2026), in place
    of the foot set smaller a quarter point at a time, which put the client's at about 7 pt; pins moved, lines as at
    `ac8d0e7`: `RoomExportTest` 618 (`245521e`) — every word at 806 or at or above 784 → the same, and where the foot
    takes two lines its first at 794 at 9 pt and every other word at or above 772; 631–639 (`e8e21b3`), one test
    replaced — the foot one line at 806, set smaller to the quarter point, the `Mark` file's at 9 pt and the
    client's under it → every foot line at 9 pt, at the left edge, inside its 523 pt and never cut, the `Mark`
    file's at 806 alone and every other at 794 and 806, the hairline at 792 or 780, and the client's, the vendor's
    (in its own file and on the estimate's photo pages) and the scope's foot word for word. Kept: 625 and 626
    (`245521e`: every rule at or above 792; one foot line at 806). The helper at 119 (`245521e`) reads a foot's lines
    joined by a space, so the four pins of a whole foot read it word for word as before.
r3. **A mark the vendor added has no wished size: "–" in the scope alone**, whose foot says what it means; blank in
    a vendor's review, as the approved `b2` has it (wish-size note §3 and choice 18), and on the estimate's photo
    pages, which carry the vendor's foot (`RoomExport.wished`; `scopePage` alone sets `vendorRow`'s `scope`). Fixed
    by the review (16 Dec 2026); pins moved, lines as before the fix: `RoomExportTest` 355, 356 and 359 (`e8e21b3`) —
    FE9's, FE8's and the vendor-added Line's Wished size "–" → blank; 563 (`245521e`) — the vendor's row equal to the
    scope's for FX1, FCRP1, FE9 and FW7 → the same for three, and FE9's two rows equal in every cell but Wished
    size, blank in the vendor's and "–" in the scope's, both asserted; and one new test, that the scope alone shows
    "–" for each mark the vendor added.
r4. **The tie's size is the read figures the `Mark` file puts under Width and Height** (Width and Depth on the floor
    and the ceiling; a four-corner tie's sides too). Only a mark is a tie; a wished Line or area leaves Wished size
    blank (w2).
r5. **A wish's own note goes in the client's Note column alone**; a vendor's review prints no note of a wish (export
    choice 35); a mark the vendor added carries its own note, small, in the Vendor's answer column.
r6. **Each foot keeps its sentence that is still true**, drops "A wish has no measured size." and adds the wish-size
    note's §3 text; the vendor's foot also takes export choice 33's sentence on the size under Tied to. The scope's
    foot, as the export note's §3.4 left it, does not say whose size stands under Tied to — a point for the review.

The Layer column is export choices 19 and 34; the Trade column narrows §32 choice 14 (the trade small under the
name). Supersedes §32.2's `Vendor review` and `Client wish list` bullets and narrows its `Estimate` bullet; narrows
§32.1 choice 4 (r1), §32.4's build note (3) and the client's "no size" of the answers that open §32. Corrects the
message of commit `e8e21b3`: the three feet are not the wish-size note's §3 word for word — each keeps its old
sentence that still holds (r6).

### 33.4 A wish's own size on the phone

A Client wish — a mark born in the Wish list — is asked its own size: its type's width, height and depth where the
type has them, never a place (wish-size choice 19). A figure is typed on the keypad or read by the D2, by the
meter's own button or by AIM and FIRE (wish-size choice 15). The figure being given is gold; a given one is a teal
plate inside the wish's outline with no dimension line (wish-size choice 11); `?` stands only on the picked wish
(wish-size choice 14), and an unpicked wish with no size shows nothing (wish-size choice 9). The item sheet's tie
chips read `LN1 · Niche` and carry no figure (wish-size choices 10 and 17). A changed size loses the vendor's answer
(wish-size choice 2); a move into or out of the Wish list drops the mark's figures in one undo step (wish-size
choice 3). A mark the vendor added stays as it was: not in the room, and no figure.

w1. **A wish's keys are `SurveyPrep.wishMeasures`**: of its type's measures as a rectangle, width, height and depth —
    a curtain track width alone, no depth on a ceiling; a four-corner wish the same three of its box (w20).
w2. **Only a mark born exactly a Client wish is asked** (`MarkDims.wished`), never a Note; a wished Line, area or
    chain goes as drawn and is asked nothing. The survey's own question (`MarkDims.asked`) is unchanged.
w3. **No figure of a wish is checked**: no `!`, whatever it reads.
w4. **No saved picture and no file's photo carries a wished figure** (`PhotoFigures.saved`); the files' tables do.
    The default box of a type (a wardrobe 1200 × 2100) stays a drawing size, never a figure (wish-size note §8).
w5. **A wish is in no walk and no count**: the walk, its stops and the counts are unchanged (wish-size choice 4).
w6. **The inks**: a figure not given is `?` in pale teal (#8fe0d6) on half-black inside a dashed outline; a given
    figure is white and bold on the Wish list's teal (#0F766E).
w7. **The height plate stands up the right side, turned**, inset from the outline; the width above the bottom edge;
    the depth in the middle.
w8. **A given figure with no free place inside steps two to five plate heights off, on a leader** (`FAR_STEPS` 4);
    with none free it takes its first place. Only a `?` that is not gold may shrink to a dot, and a dot has no
    leader.
w9. **Wish-size choice 16 needed no code of its own**: the layout already slides another mark's plate clear.
w10. **After the picked wish's last figure the gold clears**; the wish stays picked and not held, with no note and
     no walk on to another mark (`Pick.wishWalk`; rows 18 and 21).
w11. **A tap on the body of a wish golds its first figure not given** (row 1).
w12. **A wish's figure is refused wherever a reading is** (`heldKey`): in a frozen room (wish-size choice 7) and in
     the Vendor view.
w13. **AIM, FIRE and the meter's own button reach a wish by the one path every reading takes** (`Landing.target`,
     then `MeasureFlow.takes`); a wish has no laser code of its own.
w14. **The move drops a MARK's readings only**: a Line, an area and a mark moved between Survey and Vendor review
     keep theirs (`Layers.moveTo`); the deletes reach S5 by `ReadingsSync`.
w15. **The tie chip names the type in the phone's language** (`SurveyPrep.typeName`), the code as it is.
w16. **The figure being given is gold over its dark casing**, as every gold figure is.
w17. **Wish-size choice 2 needed no code of its own**: `Layers.signature` already counts a mark's readings.
w18. **FLAG — the move and Undo / Redo ask the layer (`Layers.of`); the asking asks the birth
     (`MarkDims.wished`).** They differ only for a Note and for an old `born` value other than the three, which the
     layer reads as the Wish list. Undo and Redo put back only the figures a mark had then, where it crossed into or
     out of the Wish list between the two (`SurveyPrepEdit.undoTo`).
w19. **A reading a wish already holds is read as its size**, as S5 reads it. The wish-size note's §8 risk — a mark
     moved from Survey to the Wish list before this build keeps its measured readings — was read on S5 stage on
     15 Dec: three Client-wish marks, none with a reading. Rooms on a phone not yet synced were not read.
w20. **A four-corner wish is asked its box's size — width, height and depth — never a side or the diagonal**: the
     three a rectangle of its type is asked (w1), of the box its corners stand in, which the record keeps as the
     bounding box; a side is no size. It is in no walk and no count (w5). Its plates stand by its corners as drawn:
     the width level, from the middle of its bottom side, and the height turned up its right side, each moved in
     along that side's normal until the whole plate stands as far inside the side as a rectangle's does (`GAP_U`, or
     the tabs' clearance while it shows tabs); the depth at the middle of the shape (`DimLayout.markShown`). For a
     rectangle that is the place its plates had. A side read while it was surveyed is kept, not shown, and travels in
     no round (g1). Why: S5 stage `13d62bd` lists a wish's figures from its box for any wish (`asis_view.js` 918,
     `measuresBox`); §18 rule 6 is superseded for a Client wish (below); Amit's "a wish should have its own size" has
     no four-corner exception. Claude's choice, Amit's to turn round. Fixed by the review (16 Dec 2026), in place of
     the FLAG "a four-corner wish is asked no size; it goes as drawn"; pins moved, lines as at `ba8663f`:
     `MeasureWalkTest` 273 (`198c9a2`) — the wished unit FCRP1 shows no figure, picked or not → it is asked FCRP1.w,
     .h and .p on the front wall and takes no side and no diagonal; not picked with nothing given, no figure; picked,
     `?` on its width and height and `⊥ ?` on its depth; a width given shows its figure, picked or not, and a side
     read before it was wished shows none (the comment at 264–268, `81c6b37`, rewritten); `QuadScreenTest` 297
     (`198c9a2`) — FW1 wished, picked and held, has no plate → the three `?` plates; not picked, none; its width
     given, that plate alone; each teal with no line (the comment at 294–295, `81c6b37`, rewritten); `RoomExportTest`
     354 (`e8e21b3`) — FCRP1's Wished size in a vendor's review blank → "width 1133"; 440 (`e8e21b3`) — the same in
     the client's file; 706 (`e6cc618`) — 1133 in no file → in no `Mark` file, with a new pin that it is in each
     other file; 736 (`e6cc618`) — the readings the vendor's and the scope's photo pages are laid out from are FX1's
     width alone → FX1's and FCRP1's, still on no photo (718); `SheetMarksTest` 551 (`e6cc618`) — the round carries
     FX1's width alone → FX1's and FCRP1's; 657–658 (`e6cc618`) — a file of the round carries FX1's and RX1's →
     FCRP1's width and depth too, never its side (the test's name at 652 says so). One pin added: in
     `QuadScreenTest`'s test of the diagonal and the held corners, the shape wished and held has its three plates
     wholly inside it, none on a corner handle, its height read up its side. Kept: `MeasureWalkTest` 263 (`f451363`:
     a four-corner mark not wished walks its four sides, then its diagonal), 271–272 (`f451363`: a wished one is in
     no walk) and 276 (`f451363`: its sides as drawn, `≈`, in the model no screen asks).
w21. **With Layers on, a wish's size, as every reading, is taken whatever the project's stored stage**
     (`Features.LAYERS`): the screen hands every rule a gate in place of the stage (`Layers.gate`), a number no
     phase has, so `PhaseTools.phaseOf` answers null, `PhaseTools.can` is true and `MeasureFlow.canRead` never
     refuses. Only a frozen room and the Vendor view hold a wish's figure (w12).

No code was needed for wish-size choices 1, 2, 7, 12, 16 and 17.

Supersedes, for a Client wish only — a mark the vendor added keeps each: §18 rule 6, §10's bullet on a mark not in
the room, §19.3 item 10, the pick table's rows 1, 6, 18 and 21 and §3's Tap row; §32's lines that say a wish has no
size; and DESIGN-quad §3.5's line on a wished four-corner unit (w20). Corrects the message of commit `81c6b37`: a
wish's far place has a leader as any figure's does, and only a dot has none (w8); w9, w13, w15, w16, w17 and w21 are
not in it.

### 33.5 What the rounds carry

g1. **A vendor's and the client's copy carry a wish's own size keys and nothing else of the room's readings**
    (`SheetMarks.wishRound`: the readings of each key a wished mark is asked, `Prep.keysOf`). `VENDOR_KEPT` and
    `CLIENT_KEPT` are unchanged.
g2. **The tie is read from the office's record**, as r1.
g3. **The client's photo is laid out from a prep with no reading** (`RoomExport.numbered`), so it still names each
    wish by its number and carries no figure; the table carries the size.
g4. **No wished Line's, area's or chain's reading travels**: they are asked none (w2).

Narrows §32.1's "No reading travels at all" and §32.5's findings 1 and 2 (g1).

`:app`, compiled by CI only — five files: `SurveyPlanScreen.kt` (the zoom), `SurveyPrepScreen.kt` (`expSide` and
`expZoom`), `RoomExportWriter.kt` (a comment), `SurveyPrepDraw.kt` (the teal plates, `MarkDims.plate(state, gold,
wish)`) and `LayerViews.kt` (the tie chip's words).

Not tried on a phone: all of it. The feel of the pinch and the drag; the readable size, worked out, not seen; the
1,000 px photo at 6×; the memory a zoom takes while a file is made (z8); the pill and the chip turned; the tables and
the feet's two lines on an A4 page in the phone's own type; the teal plates beside a niche's green
(#20c997, wish-size note §8); a wish's figures by the meter's button, AIM and FIRE; the tie chip on a small screen.

Read, and assumed: a gesture on the page's canvas leaves the taps of what is drawn over it to them; a 1,000 px face
is about 4 MB; S5's `13d62bd` keeps a wish's readings as it keeps every reading, and takes the phone's deletes; the
`:app` code was read against the signatures it calls, not compiled.

Not in this build: `Which revision` and `Changes since R n` (a slice of their own); wish types (his answer of 14 Dec;
pictures first, after a pass of the export); picking the tie by tapping the surveyed mark on the photo (not drawn
in the wish-size note); Face prep's two exports, as they were; keeping the preview across a turn of the phone (z9);
whether a vendor's or a client's S5 login sees a wish's size — S5 keeps it office-only today (`seenReadings`,
`SEEN_MARK`; wish-size note §6), his decision.

Tested in `:pano`: 1,948 tests, 13 of them new — two for the `Mark` tables, two for the round's tables, eight in
`WishSizeTest`, one for the rounds — and 0 failed; 1,935 at the start. No i18n key, `literal-counts.tsv` or
`mr-pending.tsv` changed. Pins moved, none loosened, each named in its commit (lines as before that commit):

- `3377037`: `RoomExportTest` 264, 265 and 267 (the `Mark` heads and rows) and the fixture's notes.
- `e8e21b3`: `RoomExportTest` 302, 314–327, 337, 378–388, 394, 498, 499, 504 and 529. 337 (one trade: "FE9 V+" →
  "FE9") is outside the export note's list of pins: the Layer column takes ` V+`'s place. 394: "no size of any kind"
  → "no measured size".
- `81c6b37`: `MeasureScreenTest` 610; `PickTest` 43, 142, 219–220 and 224, where the refusal `sp.measure.not_in_room`
  moves from a wish to a mark the vendor added; `PhotoFiguresTest` 221–227 and 492–494, protected, MOVED with the same
  assertions onto a mark the vendor added, because a wish now shows its size; `MeasureFlowTest` 38–39, 76–96, 119 and
  159–170; comments only in `MeasureWalkTest` 264–266 and `QuadScreenTest` 294. `MarkDimsTest` 400–421,
  `PhotoFiguresTest` 108, `RectanglePinTest` and `DimLayoutTest` did not move.
- `e6cc618`: `SheetMarksTest` 545 and 633, 551, 645 and 599 (the wish-size note's §7.5 moves 599 on purpose), with one
  new pin on `wished`; `RoomExportTest` 39, 317, 383, 597 and 620, and a comment at 437.
- The review's fixes (16 Dec 2026), each listed where its choice is: r2 — one test replaced; r3 — one test added;
  w20 — pins moved in four test files, one added in a test that stands. With them, 1,949 tests and 0 failed.

**Build note for Amit:** eight places to test. (1) The export's preview: pinch, drag and double-tap; the pill while
the page is whole, the `fit · 250%` chip when zoomed; ◀ ▶ keeps the zoom; Save and Share at any zoom write the whole
document. (2) `Mark`: each figure under its own head with its name under it, the trade and the note under the name
(never an Office only note), every Line and area listed with a blank where not read. (3) `Vendor review` and
`Estimate`: the Layer, Trade, Wished size and Tied to columns, the tie named with its measured width and height.
(4) `Client wish list`: the Wished size column, the tie named with no size, no vendor and no R number. (5) With the
Wish list shown, pick a wish: type its width on the keypad, read its height by the meter's own button and its depth
by AIM and FIRE; the figures turn to teal plates inside the outline, and after the last the gold clears with the wish
still picked. (6) Move a measured mark into the Wish list and back: its figures go, and Undo and Redo bring back
only what it had then. (7) Freeze the room: a wish's figure is refused, as in the Vendor view; unfrozen, a size
changed after a vendor's answer clears that answer. (8) The `mm` / `in` pill: a wish's plates read inches too; the
files stay in mm.

## 34. The seven points of 0.3.387: the tie, the four-corner box, Delete's reason, All, the keypad's line, the vendor's answer (16 Dec 2026)

Written 16 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). Six commits on `batch-next` after `e25c53f` — `d1062ea`, `790db99`, `520bf2a`, `3cb8fa1`, `75e4771`, `c0a62c5`
— for the one Play build after 0.3.387 (`ac8d0e7`). No pictures were drawn first: his answer was "1: Build directly".

Amit's words of 16 Dec 2026 — his phone test of 0.3.387, seven points: (1) "export - tied to is blank"; (2) "when
windows four corners is not rectangle , edges does not show any inputable text box which will accept measurements";
(3) "its confusing when i can delete and when can not"; (4) "why all layers are not exportable in one go?"; (5) the
tie "should work like a cabinet to be tied to a wall or window tied to a opening or door tied to a wall or opening
tied to a wall"; (6) "when i am keying in measurements using keyboard, it was not showing real time numbers";
(7) "I am not sure how vendor is answering to wish list ?". His answers the same day: the fixes, "1: Build directly";
all layers, "1: One tap, separate files"; the vendor's answer, "1: Staff on phone, clear button"; the order, "2: All
in one build". Everything beyond those words is Claude's choice, numbered below.

**What the phone SENDS differently** — the reviewer's first look. Two things, and no new route:

- **`tied: "@surface"`** in a wish mark's own record, where `tied` has held a surveyed mark's id since 0.3.374
  (`Layers.TIE_SURFACE`). It says the wish is tied to the wall, floor or ceiling it is drawn on; the surface is the
  mark's own, so nothing else names it.
- **A four-corner wish's four sides, as readings** `<code>.bottom`, `<code>.right`, `<code>.top`, `<code>.left` — mm,
  the keys a surveyed four-corner mark's sides already use (`Quad.SIDES`), by the path every reading takes
  (`ReadingsSync`) — with `<code>.p` where its type has a depth. `<code>.w` and `<code>.h` are no longer asked of a
  wish while it has four corners; what 0.3.387 already sent of them stays on S5.

Points 3, 4, 6 and 7 send nothing new: the vendor's answer goes as 0.3.374 sends it, and an export is written on the
phone.

**What S5 QUOTE does with them today** (read on 16 Dec 2026 in `mcft-interior-estimate`, nothing changed there):
`functions/_lib/asis.js` stores `tied` as sent, neither checking nor rewriting it, so `@surface` is kept; its
`SEEN_MARK` names neither `tied` nor `born`, so the tie stays office-only. The four side keys pass its `KEY_RE` and
are stored. **Owed by S5 QUOTE, or `/projects` shows less than the phone holds:** its page (`app/src/asis_view.js`)
lists a wish's figures by `measuresBox` and its `wishSize` matches `w`, `h` and `p` only, so it will NOT SHOW a
four-corner wish's sides — and for a wish made four-corner after 0.3.387 it still shows the old `w` and `h` — until
it lists the sides (its own `QUAD_SIDES`) for a wish that has `quad`; and where it shows the tie it must print the
surface's name for `@surface`, which is no mark's id.

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.**

*The four-corner box (point 2; `d1062ea`)*

1. Every unread SIDE of a PICKED four-corner mark is an empty box, and its unread DIAGONAL too — one more than his
   word "edges". A mark that is not picked shows no box: an unread figure stays blank there (16 Nov).
2. The box is a plate with NOTHING written in it, as wide as a four-digit figure, with a SOLID outline — white, a
   wish's the light teal `#8fe0d6` — on black at alpha `0xcc`. It never shrinks to a dot, however small the mark is
   drawn. The figure being measured stays the gold `▶?` plate.
3. ONE TAP on an empty box turns it gold and opens the keypad at once; what was being typed for the gold figure
   before it is stored first. A side already read, and every other figure, keeps its two taps.
4. A four-corner WISH is asked its FOUR SIDES in place of its box's width and height, and its depth where its type
   has one — never the diagonal, never a place. A Curtain-track wish with four corners is asked its four sides too.
5. A wish's side boxes and figures stand INSIDE its outline with no dimension line, as §33 has a wish's plates.
6. A width or height given under 0.3.387 stays in the record and is asked, shown and printed nowhere while the wish
   has four corners; it is back when the wish is made a Rectangle.
7. A wished side is a figure somebody gave while the mark was a wish: a mark moved into or out of the Wish list
   still drops every figure in that step (§33). A record written before 0.3.387, where the move kept them, shows
   what it holds.
8. In a file a four-corner wish's size reads by each side's own words ("bottom side 1133"), a side not given left
   out; in the client's narrower column the cell wraps.

*The tie to the surface, and "Not tied" (points 5 and 1; `790db99`)*

9. The surface is offered for every wish MARK and is the FIRST row of the Tie sheet; the surveyed marks of that
   surface follow as before. A wished Line, area or chain has no tie, as before.
10. ONE tie: tying to the surface replaces a tie to a mark, and the other way round.
11. The tie to a surface is kept by `prune` (a surface cannot be deleted); it goes when the wish leaves the Wish
    list, as every tie does. Tying is no change of the wish: a vendor's answer stays.
12. On the phone the tie is said by the surface's name in the phone's language — the mark's tag reads `→Front wall`.
13. In a file the tie reads the surface's name in English, as the file is ("Front wall"), with NO SIZE in any file —
    also in a vendor's review and the scope of an estimate, which give a tied MARK's measured size.
14. A wish mark with no tie reads **"Not tied"** in every file (sentence case), also when its tie points at a mark
    that is no longer a surveyed mark. The cell stays BLANK for a vendor-added mark and for a wished Line, area or
    chain, which can have no tie.

*The named cells (points 1 and 7; `520bf2a`)*

15. A picked wish mark has two named cells in the layer row, `Tie to` and `Vendor's answer`, in place of its
    `code ▸` cell; the four view segments scroll in the width that is left. Both open a sheet and fire nothing, so
    they may stand in a row pressed often.
16. `Tie to` opens the tie first, with the layer (Move to) under it and no answer; its head reads "Tie FW2 to".
    `Vendor's answer` opens the answer alone — Agree / Change / Cannot and the note, unchanged.
17. A wished Line, area or chain gets `Vendor's answer` only. Every other picked item keeps `code ▸` and the whole
    sheet.
18. In the Vendor view the tie is held, as every edit of a wish is, and the answer is not; a frozen room holds both.
19. "No answer yet" LEADS to the answer: picking a wish that has no answer, in the Vendor view of an open room,
    opens `Vendor's answer` at once (`Layers.answerWaits`) — also when the pick arrives by `Next ▸`. Closing the
    sheet does not open it again; switching to the Vendor view with a wish already picked does not open it; an
    answered wish is picked as ever.
20. Staff key the answer on the phone (his answer): no vendor's login is added to the phone.

*Delete's reason in view (point 3; `3cb8fa1`)*

21. ONE standing line, "Delete is off: " and the guard's own reason — the existing reason texts, quoted unchanged
    (`ToolBar.deleteLine`) — whenever the bar is up and the picked item cannot be deleted.
22. It is the lowest line over the foot of the photo, just above the bar and not in it, so no cell moves; in
    landscape it is raised 30 dp, clear of the layer row.
23. The grey Delete's tap still says its reason. There is no line with nothing picked, while Delete is ready, or
    where the bar is not up (Lines, the Plan, the keypad up).
24. AIM / FIRE and the Fine-move pad are drawn over that foot and may cover the line.

*The keypad's display line (point 6; `75e4771`)*

25. ONE line inside the keypad, over its keys. On its left the figure's NAME ("FW1 width", "FD2 bottom side"; a
    Line, a Tape or an area by its own label, a chain by its; the code alone where a key has no drawing; nothing
    where nothing owns the key), white, 13 sp, cut with an ellipsis.
26. On its right a gold-bordered box, 132 dp wide, with what is being typed — the STORED reading in grey until the
    first key replaces it, then the digits as they are keyed, white bold monospace, 17 sp (15 sp in landscape) — and
    the unit `mm` in gold. Always mm, whatever the `mm` / `in` pill says; never an estimate.
27. The line is 30 dp tall in portrait and 26 dp in landscape, so the keypad is 212 dp and 176 dp (was 182 and 150)
    and the photo is 358 dp tall with the keypad up on his phone (was 388). The gold plate on the photo stays.
28. This turns round §5's "the keypad has NO DISPLAY LINE" on his own word, and stands beside the rule that a figure
    is on its annotation and nowhere else: the line shows only the figure being typed, while it is typed.

*`All` in the export sheet (point 4; `c0a62c5`)*

29. `All` is a FIFTH ROW after the four and NOT a fifth document (`RoomExport.ALL` is outside `DOCS`; `name`, `file`,
    `counts` and `audience` refuse it).
30. It writes every document that can be made AND has something in it, in the documents' order, each on the
    surfaces its own choice starts with and of EVERY trade (`RoomExport.allOf`). Under `All` the sheet offers no
    surface chip and no trade: it lists each file as "name · surfaces".
31. Left out, and NAMED under the row without a press ("Left out: Client wish list, Estimate"), are both a document
    that cannot be made — the scope of an estimate for an open room, or with no estimate number — and a document
    with nothing in it: a room with no wish has no Client wish list and no Vendor review. The row is grey when
    nothing at all can be made.
32. ONE preview for the set: it turns through the pages of all the files in order, its bar names the FILE THE PAGE
    SHOWN BELONGS TO, the page counter counts the whole set, and ◀ ▶ keep the zoom across files.
33. ONE Save to Downloads or ONE Share writes one file a document, each exactly what its single choice writes. PDF or
    pictures applies to all of them alike; with pictures, every page of every document is its own picture.
34. THE PRESS IS SAVED WHOLE OR NOT AT ALL: when a later file will not be made or written, every file that press has
    already put in Downloads is taken out again (§32 choice 44, widened from one set of pictures to the whole
    press). Share writes private copies only, and shares them in one go.
35. The set goes by the ROOM'S NAME, as the sheet's head has it: "Making Bedroom…", the share title, the
    could-not-share line and "Saved 4 files of Bedroom to Downloads" (the number is of files written). When only
    ONE document can be made, `All` is exactly that document's own choice — its file name, its own Saved line.
36. §32 choice 30 holds: while S5 has refused this photo's locked edit, `All` waits as every document does.

**Superseded by this note.** §5's "the keypad has NO DISPLAY LINE" (choices 25–28). §33's `Wall as tie`, "1: No",
by his own words of 16 Dec (choices 9–13). §33's blank `Tied to` cell for a wish mark with no tie (choice 14). §32
choice 44's reach (choice 34). `DESIGN-layers.md` §7 choice 6, for a picked wish (choices 15–17) — noted there.

**Tests and pins.** 1,949 tests before the slice, 1,956 after, 0 failed (`:pano:cleanTest :pano:test`, 132 suites).
Seven new tests: `PickTest` (the one tap on an empty box), `LayersTest` (the tie to the surface; `answerWaits`),
`RoomExportTest` ("Not tied" and the surface's name; `All`), `ToolBarTest` (`deleteLine`) and `MeasurePadTest`
(the figure's name); and assertions added to tests that stand in `QuadScreenTest` and `DimLayoutTest`. Pins MOVED
WITH THE RULE HE TURNED ROUND, none loosened: the keypad's height and the photo's in `MeasureScreenTest`,
`OneStepTest` and `StepRouteTest`; the four-corner wish's figures in `MeasureWalkTest`, `QuadScreenTest` and
`SheetMarksTest`; the blank `Tied to` cells in `RoomExportTest`; a comment in `PhotoFiguresTest`. `DeleteGuardTest`'s
count of `ToolBar.delete(` call sites was followed, not changed.

**Not tried on a phone, and not compiled here.** Every `:app` change of the six commits — the empty boxes' drawing
and their one tap, the two named cells and their sheets, the line over the bar (and what AIM / FIRE or the Fine-move
pad cover of it), the keypad's line and the lower photo, the `All` row, its preview and its files. `Which revision`
and `Changes since R n` are still not built (§32): `All` writes each document as it stands now.

**Build note for Amit:** eight places to test. (1) Pick a four-corner window: every side and the diagonal is an
empty box; one tap on a box opens the keypad. (2) Make a wish four-corner: it asks its four sides, typed or by the
laser. (3) Pick a wish: `Tie to` in the row; the wall is the first choice; the tag reads `→Front wall`. (4) Export
the Client wish list: `Tied to` reads the wall's name, or "Not tied". (5) Pick the reference rectangle, a mark in a
frozen room, or a wish in the Vendor view: "Delete is off: …" stands over the bar. (6) Type a figure: its name and
the digits stand over the keys, in mm. (7) In the Vendor view tap a wish with "No answer yet": the answer opens;
`Vendor's answer` opens it from any view. (8) Export → `All` → Preview → Save: one file a document in Downloads, the
ones left out named under the row.

## 35. A single photo marked like one face; the 24 wish types (16–17 Dec 2026)

Written 17 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). Five commits on `batch-next` after `72b3119` — `9a53269`, `45a7482`, `55b89ec` (the single photo) and
`051e27c`, `2bd9c45` (the wish types) — for the same one Play build after 0.3.387 as §34's seven fixes ("2: All in
one build"), on the S5 QUOTE slice `ae20360`, on stage since 22:10 IST, 16 Dec 2026.

Amit's words of 16 Dec 2026 — a single captured photo "should be no different  than the face fotos from 360. no
need of static pictures"; its room size: "it should not be mandatory"; built "along with 2", read by Claude as
together with the wish types. His four answers on the wish-type pictures (`mcft-workspace`
`docs/s2-proposals/2026-12-16-wish-types/`): "2: Eighteen plus six"; "1: Wish types, with switch (Recommended)";
"2: Today's code + name"; "1: Wall or floor (Recommended)". Everything beyond those words is Claude's choice,
numbered below.

**What the phone SENDS differently** — the reviewer's first look. Two things, and no new route:

- **A single photo, as an as-is record under a room name of its own**: `<room> · photo <the last six characters of
  its capture id>`, at most 140 units — the room's part is cut, the tail never (`AsIsPath.roomOf`) — at EVERY S5
  address of the capture (the record, its picture, its readings, the layer reads, a work re-file) and as the
  record's own `room` (`CaptureStore.Capture.webRoom`). Its `prep.w` and its `surfaces` name ONE surface, `photo`,
  with the frame `a` × `b` its lines and marks are placed in; `L`, `W` and `H` go null when no room size was given;
  its picture goes to `…/img/photo` after the record. The phone's marker (`SurveyPrep.KEY_PHOTO`) and the five
  surfaces a photo never has stay on the phone. No build before this one sent a single photo to S5 as an as-is
  record.
- **`wishName`** in the keys of a mark born a Client wish and placed from a wish tile: one of the 24 names, in
  English, letter for letter. Only `SurveyPrepFile.encode` writes it, and only when `WishTypes.nameOf` reads a born
  wish with one of the 24, so S5's 400 is not met. A wish without a name — every wish placed before this build, and
  one placed from `Survey types` — carries NO key.

**What S5 QUOTE does with them today** (read on 17 Dec 2026 in `mcft-interior-estimate` `docs/layers-revisions.md`,
the slice `ae20360`; nothing changed there): one room name holds one kind — a record of the other kind than the
room's current capture is refused, 409, "This room's current capture is of its six surfaces: a single photo is saved
under a room name of its own; nothing saved", which the photo's own room name never meets; the room's summary
carries `photo: true` with `L`, `W`, `H` null; a single photo's figures are keyed as a wall's. On `/projects` its one
card is named `Photo`, the room's card says `Single photo` and counts `n/1 photo`, a tie to `@surface` reads "Tied
to the surface in the photo.", and its Tapes and chains are not shown — the phone makes none now (`Features.TAPES`,
`Features.CHAINS` off). A `wishName` that is not one of the 24, or on a mark not born a wish, makes the whole record
400 with nothing written; a good one is shown as `FCRP1 · Wardrobe` to staff, a vendor and a client.

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.**

*The single photo (`9a53269`, `45a7482`, `55b89ec`)*

1. A single photo is ONE FACE, A WALL: the phone keeps it as `front` (`SurveyPrep.PHOTO_SURFACE`) and S5 names it
   `photo` (`AsIsPath.ownSurface` turns S5's name back); it offers a wall's mark types, and its figures are a wall's.
2. ITS FRAME IS NO MEASURE until a reference squares it. Its four lines start 10 % inside the picture, none set
   (`SurveyPrep.freshPhoto`); the frame is a place, its longer side 3000 (`photoSize`). While it is only that
   (`photoNominal`) no reading is held against the frame, the export prints no frame size and a saved picture has
   no scale bar. A measured reference squares it — in `SinglePhotoTest` a 1200 × 900 reference makes the frame
   4000 × 2250 — and the check of a reading against the frame is back.
3. NO ROOM SIZE IS ASKED: no `3 · 360`, no Plan, no room-size row. The phone keeps three NaN, the prep file leaves
   them out and the record sends them null. Its reference line reads "Measured W 4000 × H 2250": no tick, no amber,
   no laser half.
4. EACH SINGLE PHOTO IS A ROOM OF ITS OWN ON S5: two photos of one bedroom are two rooms there, each `Bedroom ·
   photo` and the end of its own capture id. ERP and the phone's tree keep the room's name.
5. WHAT OPENS IT: a photo not filed to a work, whose file is on the phone — from its room tile, and from its own
   screen's picture and `Survey prep` row. A photo whose file an older build deleted after its upload cannot be
   marked.
6. ITS SCREEN: one tab, `Photo`, with no "of 6" and only its own view cut; Start over keeps the locked lines
   (`SurveyPrepEdit.startOverPhoto`). Its row reads "Not done yet · tap to set its four lines and mark it", then
   "{marks} marks · {read} read · tap to open".
7. IT IS NAMED "Photo" wherever a surface is named — the Tie sheet and the tie's tag (`→Photo`), the export sheet's
   one surface — and its files never list five surfaces as left out.
8. ITS FILE STAYS ON THE PHONE after its upload (before this build it was deleted once ERP had it), so it can be
   marked again; `Remove local copy` stays a 360's. A photo with no survey prep gets the `noPrep` note a 360 gets;
   the old `notPhoto` note is cleared.
9. Its two row texts are English first (`mr-pending.tsv`).
10. Freeze, revisions, the vendor's answer, a wish's own size and its tie work on it as on a face.

*The 24 wish types (`051e27c`, `2bd9c45`)*

11. THE MAP (`WishTypes`): each wish is placed as one of today's types, so its code is today's. Wardrobe, Bed,
    Study table, TV unit, Kitchen cabinets, Kitchen trolleys, Shoe rack, Vanity → `CRP` of the kind wardrobe, bed,
    study, tv, kwall, kbase, shoe, vanity; Dressing table, Mirror, Indian swing → `CRP` › other; Kitchen platform →
    `CRP` › platform, else kbase; Window grill, Balcony cover, Staircase railing → `GRL` › window, balcony, railing;
    New window and UPVC window → `W`; Door → `D`; Loft → `L`; Curtains → `CTR`; Air conditioner → `AC`; Ceiling
    drop → `CDP`; Photo frame and Other wish → `X`.
12. WHERE THE SURFACE HAS NO SUCH TYPE the wish is placed as Other, `X` — a Ceiling drop on a wall, a Window on the
    floor, a Bed or an Indian swing on the ceiling; where the type has none of the wish's kinds there, as its
    `other`, else the kind the tool remembers (`WishTypes.subOn`). No wish tile is refused anywhere: "Wall or floor"
    is read as where a bed or a swing goes, not as a refusal elsewhere.
13. A WISH'S SIZE IS ASKED AS ITS PLACED TYPE'S BOX asks (`SurveyPrep.wishMeasures`): width always, height but for
    Curtains, depth where the box has one and not on the ceiling — so Curtains are asked their width alone, a Mirror
    or an Indian swing its depth too; on the floor in a plan's words ("width left–right", "depth front–back").
14. THE TILES are the Wish list layer's teal, `#8FE0D6` on `#1E4E46`, each with the icon of the type the wish is
    placed as on this surface and its short name — 14 of the 24 have a shorter one: Study, Dressing, Cabinets,
    Trolleys, Frame, AC, Window, UPVC, Grill, Balcony, Railing, Swing, Platform, Drop.
15. THE STRIP OPENS ON THE WISH TYPES only while a new mark would be born a Client wish (`WishTypes.shown`); in the
    Survey and the Vendor review layers it is as before.
16. THE SWITCH, `Wish types` / `Survey types` (picture w1a): two tabs, 48 × 54 dp, at the strip's left, a rule after
    them; `Survey types` brings back today's tiles, which place a wish with no name, as before this build.
17. EACH OPENING STARTS ON THE WISH TYPES again, and either set of tiles starts at its first page.
18. TWO ROWS OF 12 (`WishTypes.rows`): Wardrobe, Bed, Study table, Dressing table, TV unit, Kitchen cabinets,
    Kitchen trolleys, Mirror, Photo frame, Door, Loft, Shoe rack; then Curtains, Air conditioner, New window, UPVC
    window, Window grill, Balcony cover, Staircase railing, Indian swing, Vanity, Kitchen platform, Ceiling drop,
    Other wish. Every tile is 52 dp wide; a name too long is cut with an ellipsis.
19. A TAP ARMS THE WISH and closes the strip; a tap on the armed tile is Select; the armed tile is the one outlined.
20. A WISH IS NOT THE TOOLBAR'S LAST TYPE (`PlusBar.remember` is not told), and any other tool, or Select, disarms
    it.
21. THE CHIP of an armed wish reads "Placing Wardrobe · tap the photo …", with no kind button.
22. ONE WISH PER ARM: once it is placed the tool goes off, as every type's does.
23. IN THE 360 it lands as its type for the face tapped.
24. A NAME IS NEVER CHANGED ON THE PHONE: another type is a delete and a new wish. A record without a name loads as
    it was.
25. THE NAME on the wire is English, and on screen it goes through `Masters.wish`; the 40 new texts (24 names, 14
    short names, the switch's two words) are English first.
26. LEAVING THE WISH LIST drops the name with the tie (`Layers.stamp`); a copy of a named wish keeps its name and its
    kind, not its tie (`Layers.stampLike`); the vendor's and the client's sheets keep the key (`SheetMarks`).
27. OTHER WISH ASKS FOR NO NAME: S5 takes only the 24, and no free text.
28. THE CODE WITH THE NAME, "FCRP1 · Wardrobe" (`WishTypes.codeOf`), stands on the mark's box, on the picked chip,
    on the 360's labels (✓ once all is read), and on every exported picture a wish is drawn on, in English. The
    client's file draws the number alone and names the wish in its table; a saved survey picture carries no wish,
    as before.
29. THE MARK SHEET'S HEAD and the export tables give the wish's name (`MarkTypes.displayName`); a named wish's sheet
    has no KIND block.
30. THE LAYER SHEETS keep the code alone in their headings and lines.
31. THE 360's LABEL is still kept in by a code's width: a long name can run past the photo's right edge.
32. NO TIE IS MADE FOR A WISH: it reads "Not tied" until `Tie to`.
33. ITS CODE IS IN ITS TYPE'S COLOUR, its outline the layer's teal; `Colour` recolours the whole type.
34. A WISH PLACED BEFORE THIS BUILD stays as it is, unnamed: nothing converts it.

**Superseded by this note.** A single photo had no survey prep, was never an as-is record on S5, and its file left
the phone after its upload (choices 1–10). Of the wish-type pictures' `NOTES.md` §4: 3 (Other wish's 62 dp tile:
every tile is 52 dp, choice 18), 5 (a wish's code in the layer's teal: choice 33), 9 (Other wish asked its name:
choice 27), 10 and 11 (§2's sizes and the floor's "length": choice 13), 12 (a tie made as drawn: choice 32) and 22
(icons of their own: choice 14) are not built as drawn; 16 (codes of their own) was set aside by his "2: Today's
code + name", and 19's change of type cannot happen (choice 24).

**Tests and pins.** 1,956 tests before the slice, 1,988 after, 0 failed (`:pano:cleanTest :pano:test`, 132 suites
then, 134 now). New: `SinglePhotoTest` (14) and `WishTypesTest` (15); three more in `AsIsPathTest`; `SheetMarksTest`
pins the kept keys. Pins MOVED WITH THE RULE, none loosened: `CaptureFilingTest` (every S5 address is
`c.webRoom`), `PhaseToolsTest` and `PaletteTest` (a place's kind is a wish's first; the chip is told the wish),
`FeaturesTest` (`toolSet = ` in 11 places now, `pickWish` the new one).

**Not tried on a phone, and not compiled here.** Every `:app` change of the five commits — the photo's ways in and
its screen, the kept file, the strip's switch and its 24 tiles, a wish placed in Mark and in the 360, the names on
the photo, the chip and the 360's labels. `:app:compileDebugKotlin` cannot run here (no Android SDK); CI's
`android-app.yml` builds it.

**The review's exif-1, fixed (17 Dec 2026).** A single photo is turned upright by its EXIF once, as it is taken in
(`FaceWriter.single`, by `AlbumShot.turnOf`): a turned photo's kept file is rewritten upright, a JPEG at 92 with no
EXIF left, so Lines, Mark, the export, the capture list, the gallery copy, ERP's file and S5's `…/img/photo` all read
it the right way up; a photo with no turn is still kept byte for byte, and one taken in before this build stays as
it was. Not compiled here either; to test: a portrait photo opens upright in Lines.

**Build note for Amit:** seven places to test. (1) Open a single photo not filed to a work: set its four lines and
mark it — no room size is asked. (2) Save it: on S5 stage's `/projects` it is a room of its own, "<room> · photo …",
its card `Single photo`. (3) In the Wish list layer, **+** opens the 24 wish types, `Wish types` / `Survey types` at
its left. (4) Place a Wardrobe on the front wall: it reads `FCRP1 · Wardrobe`. (5) Place a Ceiling drop on a wall:
it lands as an Other mark, with its name. (6) Export the Vendor review: its table names each wish. (7) Export the
Client wish list: numbers on the photo, the names in its table.

## 36. One layer chip; ids for faces, survey marks and wishes; the export by ids; a tap redraws at once (17 Dec 2026)

Written 17 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). Six commits on `batch-next` after `e57a44c` (Play 0.3.394) — `ac2f228` (the ids), `7a66d81` (the export by
ids), `ef71345` (a tap redraws), `d4bd7c3` (the layer chip), `9bb3fc2` (the room's code) and `533e137` (every wish
tied) — for ONE phone-only Play build, with no S5 QUOTE slice.

Amit's words of 17 Dec 2026, his phone test of 0.3.394: "layers are clutterd up on top bar. fix it. the data table
should make sense when exported like survey is basic what we survey then wishlist is what client wish for. vendor
reviews  wishlist  and give his approval comments etc. so export should clearly show in meaningful way  what is
surveyed. then client mention his wishlist on surveyed items and then vendor reviews only wishlist . get me the plan
first"; and, of the same build: "many places its observed that click of button does not change the UI like Vendors
answer to wish list, even if i click Agree, change, cannot, nothing moves on UI. its a bug fix it." His answers on
the plan (`mcft-workspace` `docs/history/s2-phone.md` § Phone test of 0.3.394 and the plan for the top bar, the ids
and the export, 17 Dec): "One layer chip (Recommended)"; "Wish list is most important which is reviewed or
unreviewed by vendor. All 6 faces having survey on it is also important as separate item which gives clear view of
each wall or face to understand different dimensions like master bedroom have front wall which will be called as
MB-FR-1 its back wall is MB-BK-2 so that each wall or face have unique id per project on which door is DOOR-MB-FR-1.
So survey mark type will have a unique id. Wish list will aslo have unique ids which must tie to some survey mark .
Top level survey mark would be face of a room"; "Sizes of survey or wishlist should be mentioned in separate columns
when they appear on export so unique id of that mark type can be mentioned clearly in readable column"; "Client
note; added marks last (Recommended)"; "Initials, staff can change (Recommended)"; "MB-FR-1 … DOOR-1-MB-FR-1
(Recommended)"; "WARDROBE-1-MB-FR-1, tie required (Recommended)"; "Export + picked mark, phone only (Recommended)".
Everything beyond those words is Claude's choice, numbered below.

**What the phone SENDS differently** — the reviewer's first look: NOTHING. No key is new or changed and no upload
is new: the ids, the room's code and the groups are worked out on the phone each time they are shown and never put
in a record. A typed code is kept in this phone's prefs, `capture`, under
`room_code:<project title, lower case>|<room>`, and never sent. A wish tied to nothing stays so in its record and
only COUNTS as tied to its face; the Tie sheet writes what 0.3.394 wrote (`tied` = `@surface` or a surveyed mark's
id), and Untie removes the key. The files are written only by Save to Downloads or Share, as before.

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.**

*The ids (`ac2f228`, `MarkIds`)*

1. HIS "MB-BK-2" AND "DOOR-MB-FR-1" read as the option he chose: the back wall is `MB-BK-4`, a door `DOOR-1-MB-FR-1`.
2. ONE COUNT PER WORD PER FACE: Survey first, then the Wish list, then the vendor's, each in its stored order.
3. SO A WISH NEVER MOVES A SURVEY ID; deleting a survey mark renumbers the later ones of its word on that face.
4. IDS ARE NEVER STORED, only worked out: a room code typed anew renames every id of that room.
5. THE WORD is the type's English name in capitals, its words hyphen-joined (`ELECTRIC-POINT`), in Marathi too.
6. A NAMED WISH counts by its name (`WARDROBE-1-…`); a wish placed from `Survey types`, by its type's word.
7. A WISH SHARES ITS WORD'S COUNT with the face's survey marks: a wished door by two surveyed doors is `DOOR-3-…`.
8. NO ID for a Note, nor for a surveyed Line, area, Tape or chain: the Mark file's Lines table keeps their codes.
9. A WISHED OR VENDOR-ADDED Line, area, Tape or chain is `LINE-n-…`, `AREA-n-…`, `TAPE-n-…` or `CHAIN-n-…`.
10. A MARK THE VENDOR ADDED has an id too, counted after the wishes.
11. IDS ARE WORKED OUT ON THE OFFICE'S WHOLE RECORD, so the screen and all four files give a mark the same id.
12. THE INITIALS are `RoomToken`'s (`Master bedroom` → `MB`, `Bedroom 2` → `B2`); ONE WORD gives three letters, `KIT`.
13. A NAME WITH NO LETTER A–Z OR DIGIT (a Marathi name) is `RM`; a code is capitals and digits, at most six.
14. ROOMS ARE ORDERED by first capture on this phone, a room not captured yet last; the later of a clash takes 2, 3 ….
15. A SINGLE PHOTO is `PH` with its number among the room's photos not filed to a work, by when taken; else `PH-1`.

*The room's code (`9bb3fc2`)*

16. THE `Code MB` CHIP stands always in the room screen's row, after `Export`; a tap opens one box, as often as wanted.
17. AN EMPTY BOX gives back the code the room has untyped (grey in the box); the line under it shows the ids it gives.
18. A CLASH IS REFUSED: the box red, "MB is another room's code in this project" under it, Save off.
19. A TYPED CODE IS KEPT FIRST: a room that reads the same initials takes the digit instead.
20. THE CODE IS THIS PHONE'S ALONE: another phone, or this one after a reinstall, reads the initials again.
21. SURVEY PREP'S TITLE is the room's label alone, `MB · Master bedroom`; a typed or digit code is in the ids and chip.

*The export (`7a66d81`)*

22. THE ID STANDS FIRST, small and bold; in the client's file small, after the bold No.; a group's heading is bold.
23. A FLOOR OR A CEILING takes the plan's heads: Width · Depth · Height / drop · From side wall · From front / back.
24. A FOUR-CORNER MARK: bottom and top under Width, left and right in the second size column, the diagonal the third.
25. A FIGURE'S OWN NAME stands small under it where it says more than the head ("bottom side" under Width).
26. IN THE MARK FILE a figure asked and not read is blank; "–" where the mark asks nothing in that column.
27. THE FACE'S GROUP COMES FIRST: wishes tied to it, to nothing or to a mark gone, and each wished Line, area or chain.
28. THEN each surveyed mark that has a wish, in the order marked; a mark with no wish has no heading.
29. THE CLIENT'S NUMBERS follow the grouped order, on the photo as in the table.
30. A PAGE'S HEAD reads `MB-FR-1 · Front wall · 3319 × 2677 mm`, the size only where measured; the client's, no size.
31. A VENDOR OR SCOPE HEADING has its measured size once: a wall W × H, a floor W × D, a mark the figures read.
32. THE CLIENT'S NOTE shown to the vendor is the one the client's file shows, never one kept Office only.
33. A MARK THE VENDOR ADDED: "–" in the scope's size cells, blank in the vendor's; its own note in the last column.
34. A SURFACE WITH ADDED MARKS ONLY shows "Added by the vendor" alone.
35. THE ESTIMATE'S PHOTO PAGES carry the face's id and size, no table; a surface not set is listed in the scope too.

*The screen (`d4bd7c3`, `533e137`)*

36. THE DOT is the view's colour (All: gold); the picker lists the four with their counts, the one shown bold, ticked.
37. ONE ROW serves Mark and the 360, portrait and landscape; the item's cells stand right, by the divider.
38. A PICKED WISH'S ID is a small line under `Vendor's answer`; another item reads `DOOR-1-MB-FR-1 ▸`; no id, its code.
39. A LONG ID ends in "…" rather than push the room's cell off the row.
40. THE TIE SHEET LIGHTS THE FACE for a wish tied to no mark; a lit chip takes no tap; Untie is for a mark's tie only.
41. A WISH TIED TO ITS SURFACE stays so in its record; the phone shows it as any wish on its face, with no Untie.
42. THE ITEM'S SHEET and the layer sheets keep the codes; an untied wish's tag on the photo has no "→", as before.
43. `sp_x_survey_prep` is kept, unused; `Layers.segment` is gone; the row works the ids out at each redraw.

**A tap that moved nothing (`ef71345`) — the cause, once.** Survey prep edits ONE `SurveyPrep.Prep` IN PLACE and
counts its edits in `rev`. The app's Compose compiler (Kotlin 2.0.21, no `composeCompiler {}` block) skips by
default — strong skipping — a composable whose arguments are all as they were, and the same Prep, the same ids and
remembered lambdas are just that: a sheet that showed the Prep was not drawn again after a tap that changed it. It
reached THREE: `SpItemSheet` — Agree / Change / Cannot and Clear lit nothing, nor did the Tie chips, the face's
chip, Untie or Move to; `SpLayerRow` — its counts after Undo, Redo or Delete with nothing picked; `SpExportSheet` —
its counts and its left-out line while it is open. THE FIX, ONCE: each is handed `rev` and reads it, as `SpPhoto`,
`SpPlanPane` and `Sp360` already did. CHECKED AND NOT BROKEN: Freeze / Unfreeze (a new Freeze each time), the
wish-type switch (a state of its own), Colour and Delete (`rev` moves and the canvases read it), the layer views (a
state), the new layer chip (on the row that reads `rev`) and the room's `Code` chip (worked out where its box's
close redraws it). `InPlaceRedrawTest` pins it: every composable handed the Prep is handed `rev: Int` and reads it,
and a tap's edit leaves the very same Prep, so only `rev` can tell.

**Superseded by this note.** §32.1's item 3 (no wish's note in the vendor's file: the client's note now, as the
client's file has it) and §32's scope printed twice (now once, its photo pages under the head alone); §33.2's heads
of a wall and of a floor (the id first now, each size in its own column); §33.3's heads (`Wished size`, `Tied to`,
`Code` and `Layer` give way to the id, the three sizes and the groups); §33's r5 (the vendor's file printed no
wish's note); §34's choice 13 (a surface tie with no size: the vendor's and the scope's headings carry the face's
measured size), 14 ("Not tied" in every file: every wish stands under its face or its mark) and 15 (the four
segments: one chip); §35's choice 32 ("Not tied" until `Tie to`: still no tie is made, but the wish counts as tied
to its face).

**Tests and pins.** 1,988 tests before, 1,995 after, 0 failed, 0 skipped (`:pano:cleanTest :pano:test`, 134 suites
then, 136 now). New: `MarkIdsTest` (5) and `InPlaceRedrawTest` (2). Pins MOVED WITH THE RULE, none loosened:
`RoomExportTest` (the heads, the id column, the groups, the client's note to the vendor, added marks last, the scope
once) and `LayersTest` (the four views' names; `Layers.segment` gone).

**Not tried on a phone, and not compiled here.** Every `:app` change — the chip and its picker, the item's cells
and its id, the `Code` chip and its box, the Tie sheet's lit face, the redraw. `:app:compileDebugKotlin` cannot run
here (no Android SDK); CI's `android-app.yml` builds it.

**Build note for Amit:** seven places to test. (1) The chip `● All 12 ▾` opens the four views with their counts.
(2) Pick a wish: `● 3 ▾`, `Tie to`, `Vendor's answer` with the wish's id under it and the room's cell stand in one
row; a picked door reads `DOOR-1-MB-FR-1 ▸`. (3) Agree, Change, Cannot and Clear each light at once. (4) `Tie to` on
a wish not tied: its wall is lit; tie it to a window, then Untie. (5) The room's screen: `Code MB` beside `Export`;
retype it — another room's code is refused. (6) Export the four files and `All`: the Id column, Width · Height ·
Depth, the wishes under what they are tied to, the scope printed once. (7) The title has no " · survey prep".

## 37. Mark types by trade; ✓ Save waits for every figure; the gold box; Delete until Freeze; suggestions (18–19 Dec 2026)

Written 19 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). Two commits on `batch-next` after `e24a9b9` (Play 0.3.396) — `b1fe1df` (the build) and `7a5eec2` (the Plan
shows the layer the chip shows) — and this note's, for ONE Play build on the S5 QUOTE slice `5ea8ff7`, on stage
since 02:10 IST, 19 Dec 2026, which keeps a vendor's suggestion as it keeps a wish.

Amit's words of 18 Dec 2026, from the phone test of 0.3.396: "if a mark type is added it must have relevant
dimensions added otherwise that mark type must be deleted or user should not be allowed to save"; "why wish list
export does not have trade filter?"; "do not show any id on picture when a measurement is selected on screen.  rule
is if any operation needs to be done agains a mark type id, user should use top golden box of id being displayed and
can use it to do any further operations."; "When filtered using survey, why wish list mark type is also shown? why
vendor review answer is visible when filtred by wish list? if vendor is not agree, he must comment with his notes
there"; "when grey delete is clicked for any mark type,  it says delete is off, change its state under details .
but when details is clicked, no option to change its state."; "client wish list is very dim on export. it should
be visible."; "the mark type is mark type, which layer it belongs should make it whether it was mark at the time of
survey or whether client wished it or while reviewing vendor also can suggest"; "so mark type should be classified
by trade and not by layer. but it should be available to user to draw on foto very user friendly without hindering
foto space." Amit's answers that followed: "Block Save, list them (Recommended)"; "Any mark until Freeze
(Recommended)"; "Trade tabs on + strip (Recommended)"; "One build after pictures"; and on the pictures
(`mcft-workspace` `docs/s2-proposals/2026-12-18-trades/`): "Yes, build this (Recommended)"; "Every figure, every
layer (Recommended)"; vendor suggestions in the client's file, "Yes, after the wishes (Recommended)"; the other
marks' codes while one is picked, "Kept, dimmed (Recommended)" (`mcft-workspace` `docs/history/s2-phone.md` § Phone
test of 0.3.396 and mark types by trade, 18 Dec; § Answers on the trade pictures, 18 Dec; § The S5 QUOTE
vendor-suggestion slice on stage, 19 Dec). Everything beyond those words is Claude's choice, numbered below.

**What the phone SENDS differently** — the reviewer's first look; matched to `5ea8ff7` (`mcft-interior-estimate`
`docs/layers-revisions.md` § A vendor's suggestion (18 Dec 2026)); no route, key or upload is new:

- A VENDOR'S SUGGESTION GOES UP AS A WISH DOES. A mark born `vadd` in `prep.w.<surface>.els[]` carries `tied`,
  `wishName` where it is one of the 24, and `quad` for four corners, as in
  `{"id":"v1","t":"GRL","code":"FGRL2",…,"born":"vadd","wishName":"Window grill","tied":"@surface"}`. Its size goes
  by the readings PATCH in mm, `{"set":{"FGRL2.w":1200,"FGRL2.h":1500,"FGRL2.p":100}}`, four-corner sides as
  `.bottom` `.right` `.top` `.left`. Its figures are `SurveyPrep.wishMeasures`' — a wish's, save that a suggested
  point or a suggested wall Switch asks none (choice 7). In 0.3.396 a suggestion had no name and no tie
  (`Layers.stamp` kept them for the Wish list), and its figures were a surveyed mark's (`MarkDims.wished` read a
  born wish only).
- `wishName` ONLY ON A MARK BORN `wish` OR `vadd`, as the FULL name (`Window grill`, never the tile's `Grill`), and
  no key where there is no name: else S5 refuses the whole room upload with a 400. `SurveyPrepFile.encode` writes it
  only where `WishTypes.nameOf` reads one (born `wish` or `vadd`, one of the 24); a Move into the Survey drops the
  name and the tie (`Layers.stamp`); a wish tile used in the Survey places today's type unnamed
  (`WishTypes.stampName`); the seven of the 24 that ARE today's types take a name only in the Wish list or Vendor
  review (`PlusBar.wishFor`) — a Window placed there goes up as `New window`, in the Survey with none. Pinned:
  `WishTypesTest` "the upload never carries a wish name on a mark that is neither a wish nor a suggestion, nor an
  empty or short one".
- A CHANGE OR A CANNOT IS NOT KEPT WITHOUT A NOTE (`Layers.setAnswer` by `Layers.needsNote`; the vendor's sheet
  only PICKS it until a note is typed, choice 15). S5 does not refuse an empty note, so the phone is the only guard.
  An answer kept before this build goes up as it was — S5: "A phone that has sent such an answer re-sends it with
  every record". An older Change or Cannot with an empty note, read from an older record or pulled from S5, is
  re-sent unchanged: that is not new in this build, and S5 accepts it.
- A MOVE BETWEEN THE WISH LIST AND VENDOR REVIEW KEEPS THE TIE AND THE NAME; a Move into or out of either drops a
  mark's figures — a Line, an area and a chain keep theirs (`Layers.moveTo`). In 0.3.396 only the Wish list dropped
  them, and a Move into Vendor review dropped the tie and the name. Leaving the Wish list drops the answer, as before.
- NOTHING ELSE IS NEW ON THE WIRE: the trades, the icons, the line styles, the gold box, the views, the trade filter
  and the strong file are the phone's alone. A held ✓ Save or Freeze sends nothing of itself, yet the room still goes
  up by other paths (finding A).

**What S5 QUOTE does with them today** (read 19 Dec 2026 in that note; nothing was changed there): a vendor's or a
client's login gets a typed, non-Note, non-Dropped suggestion as a Client wish, `born` included, with its size only
— its state, `note` and `sub` stay in the office; a Line, Tape, area or chain born `vadd` is left out; `/projects`
lists the suggestions LAST under `Suggested on review` for every login, no vendor named, with the pill
`Vendor added`, a dotted outline and `FGRL2 · Window grill`; a frozen room answers 409 to a changed name or tie and
to a size PATCH; every vendor sees every suggestion whatever its trade.

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.** 1–21 follow the trade
pictures' `NOTES.md` §4 in its own numbers, each with what the build did beyond or short of it (the code cites the
pictures t1–t12); 22 on are the build's own.

*The one list by trade (`b1fe1df`; `PlusBar`, `SpPlusStrip`)*

1. ONE STRIP IN EVERY LAYER; the layer, not the type, says survey, client wish or vendor suggestion. §35's strip
   that opened on the wish types and its `Wish types` / `Survey types` switch are gone.
2. TRADE TABS over two rows of tiles that swipe together, a divider between two trades: a tab brings its block in
   24 dp short of the left edge (`PlusBar.PEEK_DP`), so the block before it shows; a swipe moves the lit tab
   (`PlusBar.tabAt`); the strip opens on the last type's block, whose tile alone is tinted and outlined; a tap arms
   the type and closes the strip.
3. GENERAL FIRST — on a wall the Line, Note, Other and Photo frame — then the trades in today's order, each with the
   types its surface takes: a wall 39 tiles in 11 trades, a floor 25 in 6, a ceiling 16 in 8. No Tiling tab, no
   Chain, no Tape. A wish's tile stands only where its type goes: a Ceiling drop on a ceiling, a Wardrobe on a wall
   or the floor.
4. AN ICON PER TYPE, by the wish's name where it has one (`drawMarkIcon(tile.wish ?: tile.type.name, …)`,
   `drawNewIcon`), as placeholders. The Carpentry wishes share CRP's brown `0xa0522d`; Loft keeps its orange
   `0xff922b`.

*The photo*

5. THE TYPE'S COLOUR, THE LAYER'S LINE (`Layers.stroke`, in Mark's `lifeOutline`): survey solid, wish dashed,
   suggestion dotted, every line solid in a frozen room (the ❄ says the rest). Until this build every wish was teal
   and every suggestion violet. A mark with an old life past Existing keeps its old outline; the Colour cell stays;
   the 360 keeps solid lines in the type's colour.
6. THE PLATES: a measured figure on black, a wished one teal (`Figure.wish`), a suggested one violet
   (`Figure.vendor`).
7. A VENDOR'S SUGGESTION is any type placed in Vendor review: tagged `V+` with its tie after the code
   (`Layers.tag`), its own size typed or lasered, and a tie as a wish's (`Layers.tieable`). In the pictures' words,
   "a suggested point (electric, light, switch, LV, plumbing) asks no figure" — nor does a suggested wall Switch,
   drawn as a box (`SurveyPrep.wishMeasures`).
8. THE FULL NAME, `FGRL2 · Window grill` (`WishTypes.codeOf`), where the pictures drew `FGRL2 · Grill`; a survey
   mark and an unnamed mark keep the code alone.
9. THE PICKED MARK IS BARE in Mark — no chip, code, tag or id on the photo (`bare`); the others keep their codes,
   dimmed by the dim that was there ("Kept, dimmed"). The 360 keeps the picked mark's code.

*The gold box and its one sheet (`LayerViews`)*

10. GOLD ON BLACK with a 1.5 dp edge, in the middle of the row: the id and `▸` over `code · name`, or the code and
    `▸` where there is no id; the chip shrinks to `● 3 ▾`. It replaces §34's `Tie to` and `Vendor's answer`, opens
    the sheet and fires nothing.
11. ONE SHEET: the id and the layer, and what holds the mark, in amber; `code · type · trade` (→ Details where
    `MarkSheet.opens`); Move to; the `Wished size` / `Suggested size` / `Measured` chips with `?` — in Mark a tap
    closes the sheet with that figure gold and the keypad up ("Typed or lasered; a tap on a figure changes it.");
    the tie, the surface first and then each surveyed mark, and Untie; the note and who sees it; with All shown, a
    wish's answer. In the Wish list a wish says "The vendor's answer is shown in Vendor review."; in Vendor review
    the sheet is the vendor's: "Wished {size} · tied to {to}", the client's note and the answer — and a pick of a
    wish with no answer there opens it at once (`Layers.answerWaits`). DETAILS LEAVES ROW 2 under Layers — seven
    cells, six in landscape; an old stage keeps its eight; Colour and More stay. No type change from the sheet.
12. NO STATE (`MarkSheet`: "NO STATE BLOCK AT ALL"): under Layers the old life is not shown; its key stays in the
    record, unseen.

*Delete*

13. DELETE UNTIL FREEZE, for every login: any mark — a survey mark, or a wish in the Vendor view — while its room is
    not frozen (`PhaseTools.delOk` asks FROZEN only); one undo step, no confirm. Grey with nothing picked, on the
    survey reference, on a LOCKED mark (unlock it first; `ToolBar.delete`) and on a frozen room's wishes and
    suggestions; "Delete is off: …" stands over the bar, as in §34. An old life greys it only with Layers off. A
    frozen room's survey mark is still deleted (finding C).

*Views (`7a5eec2`)*

14. Survey shows survey marks only; the Wish list shows no answer pill; Vendor review shows the wishes with their
    pills and the suggestions; then All. The Plan follows the chip, as the photo does; Lines draws no mark
    (finding H).

*The answer*

15. AGREE IS KEPT AT ITS TAP. A Change or a Cannot with no note is only picked — the box red-edged and the amber line
    "{answer} needs a note. Close keeps “{kept}”." — until a note is typed; the note's Done, Close, Back or a tap
    outside the sheet sends it with that note (`Layers.answerSends`; the review of this build, 19 Dec 2026); left
    with no note, the answer that was stays. Clear clears.

*✓ Save*

16. AMBER ✓ SAVE while a mark has a figure missing, with the top bar's line "Not saved · on this phone". A tap
    opens the list: "{n} marks have figures missing" ("One mark has figures missing" for one) over "✓ Save waits
    until every mark has the figures its type asks for.", face by face in the one order, each with `Measure ▸` or
    `Size ▸`, "{what}: the wished size" or "{what}: the suggested size", "Not asked: a Note, a Tape, a vendor's
    suggested point.", "The room stays on this phone; …", Close and the gold `Measure <first code>`. A row
    (`goMissing`) switches the layer, opens Mark and picks the mark with its first unread figure gold. Freeze is
    held the same way. It holds the PRESS only (finding A).
17. NEVER ASKED: a Note, a Tape, a suggested point or wall Switch, a chain, and a frozen room's wishes and
    suggestions (`MeasureWalk.missing` skips FROZEN).

*The export*

18. A TRADE ROW for every document and `All`, offering only the trades marked in the room for the document picked
    ("trades marked in this room"): the trade goes in the file's name and its lead line, and "none" stands under a
    surface without it; `All` writes each file of that trade (supersedes §34.30). A Tape and a chain have no trade
    and stay off a file of one trade. The pictures' "1 of 3 wishes" is NOT built.
19. THE STRONG CLIENT FILE: a wish's line solid and a suggestion's in round dots, over a dark casing, a fill of
    about a fifth, a numbered disc where the code stood, and the trade small under each name in the table. The
    table's No. is bold text, not a disc; Lines and areas are not made strong.
20. "SUGGESTED ON REVIEW" after the wishes, numbered on, the answer cell "Suggested", no vendor named; a
    suggestion's note prints unless Office only (finding D).

*Ids (`MarkIds` unchanged)*

21. §36's rule, unchanged: a named wish or suggestion counts by its FULL name. So a wished Grill is
    `WINDOW-GRILL-1-MB-FR-1` (the pictures drew `GRILL-2-MB-FR-1`), and a wished Window, AC unit or Other is
    `NEW-WINDOW-1-…`, `AIR-CONDITIONER-1-…` or `OTHER-WISH-1-…`, each counted apart from the surveyed ones; a wished
    Door, Loft or Ceiling drop shares its word's count, as before. Nothing of it goes to S5.

*The build's own*

22. THE TILES are 52 × 48 dp, six whole across the phone and a seventh in part; the strip stays 134 dp high.
23. THE SEVEN of the 24 that ARE today's types stand once, as today's tile (`PlusBar.MERGED`), named only in the
    Wish list and Vendor review; seventeen tiles of their own make the 24. The Curtains tile stands beside CTR. A
    wish's tile used in the Survey places its type unnamed.
24. GONE: `PlusBar.split`, `WishTypes.rows` and `WishTypes.shown`, and the two texts `sp.plus.wish_types` and
    `sp.plus.survey_types`.
25. THE LAST-TYPE CELL may hold a wish type (supersedes §35.20), kept per kind of surface for the app's run
    (`spLastTool`) and lit by `PlusBar.keyOf`.
26. THE SCOPE'S AND THE VENDOR FILE'S FOOT is `T_FOOT_VENDOR` ("… A wish's or a suggestion's size was given on site,
    not measured; blank: not given."); §36.33's "–" is gone, and a suggestion's size prints in both files.

**A figure under 300 mm prints (`RoomExport.read`).** Any figure over 0 prints now; under 0.3.396 a figure under
300 mm — a reveal of 150, a projection of 100 — printed blank.

**Found while building, left as they are — each Amit's to turn round.**

- A. ✓ SAVE AND FREEZE HOLD THE PRESS ONLY. The record still goes up by paths that never asked ✓ Save: the
  conversion when the room opens, the readings' pull, ← (`SaveStay.leave`), Unfreeze
  (`LayerSync.requeueFrozenRefused`), `takeFrozen` and the sync worker (`SyncWorker`). So "The room stays on this
  phone; …" (`sp.save.kept_phone`) is not strictly true; it is left as written.
- B. + AND THE LAST-TYPE CELL STAY LIT IN A FROZEN ROOM: `canAdd` reads the old stage only
  (`PhaseTools.can(PhaseTools.Tool.PALETTE, quoteStage)`).
- C. A SURVEY MARK STAYS DELETABLE AND EDITABLE IN A FROZEN ROOM ("SURVEY IS NEVER HELD"), as before this build.
- D. THE CLIENT'S FILE PRINTS A SUGGESTION'S NOTE (the option chosen read "with size and note"), where S5 keeps a
  suggestion's note in the office.
- E. THE CLIENT'S FILE'S LINE FOR WISHES ON ANOTHER PAGE says "Wish" / "Wishes" for counts that take in suggestions
  (`RoomExport.elsewhere`).
- F. THE BROWN of the Carpentry tiles and lines is not tried in daylight against the photo.
- G. "KEPT, DIMMED" IS MET BY THE DIM THAT WAS THERE: nothing new dims the other codes.
- H. THE PLAN WAS THE ONLY VIEW THAT DID NOT FOLLOW THE CHIP (`7a5eec2`); Lines draws no mark, so has nothing to hide.
- I. A MOVE BETWEEN THE WISH LIST AND VENDOR REVIEW drops the size but keeps the tie and the name.
- J. AN ARMED WISH TILE CAN LAND AS OTHER on another face of the 360 where its type does not go (the fallback of
  `WishTypes.typeOn`).

**Superseded by this note.** §34's choices 11 (in part: a Move into Vendor review keeps the tie), 15 (the two
named cells), 16, 17, 19 (in part: such a pick opens the one sheet, the vendor's) and 30 (`All` of every trade),
and its build notes (3), (5) in part (a wish in the Vendor view is deleted) and (7); §35's SENDS bullet 2 (a born
wish only, and `Survey types`), choices 12 (in part: the strip offers a wish only where its type goes), 14 (the
teal tiles and the placed type's icon; the short names stay), 15–18, 20, 25 (in part: the switch's two words are
gone), 26 (in part: a Move into Vendor review keeps the name and the tie), 28 (in part: the picked mark is bare,
the chip is the gold box) and 33 (the outline is now in the type's colour, dashed), and its build notes (3) and
(5) (a Ceiling drop's tile stands on a ceiling only); §36's choices 6 (the `Survey types` half), 7 (in part: a
wished Window, AC unit, Grill or Other placed from today's tile is named now, so it counts apart), 33 (the "–"),
37 (the cells stand right: the gold box stands in the middle), 38 (the id under `Vendor's answer`) and 42 (in part:
the picked tag is off the photo), and its build notes (2) and (4); §27's `PlusBar.split`; §29's "eight cells"; and
the trade pictures' `GRILL-…` ids and `· Grill`. `DESIGN-port63.md`'s "Progress never gates ✓ Save." (its line
384) gives way for a mark's own figures; that file is left as written.

**Tests and pins.** 1,995 tests before, 2,015 after, 0 failed, 0 skipped (`:pano:cleanTest :pano:test`, 136 suites,
no new test file); the literal ratchet holds. New: `MeasureWalkTest` (5), `PlusBarTest` (6), `LayersTest` (3),
`RoomExportTest` (2), `ToolBarTest` (2), `WishSizeTest` (1) and `WishTypesTest` (1, the wire pin). Pins MOVED WITH
THE RULE across 18 test files; none loosened or removed.

**Not tried on a phone, and not compiled here.** Every `:app` change — `SpPlusStrip`, the gold box, `SpItemSheet`
and `LvAnswer`, `SpMissingSheet`, the amber ✓ Save and the held Freeze, the bare picked mark, the strong file's
lines and discs, the export's Trade row, the Plan, row 2's cells. `:app:compileDebugKotlin` cannot run here (no
Android SDK); CI's `android-app.yml` builds it.

**Build note for Amit:** eleven places to test. (1) + opens the trade tabs; a tab and a swipe move together.
(2) A wish's tile in each layer: named in the Wish list and Vendor review, unnamed in the Survey. (3) Pick a mark:
it is bare, the others' codes dimmed. (4) The gold box opens the one sheet; a figure's chip goes gold with the
keypad. (5) In Vendor review, Change with no note: red edge, amber line, Close keeps the old answer; with a note
typed, Back or a tap outside keeps Change with it. (6) ✓ Save
amber, its list and its jump to the first missing figure. (7) Delete a survey mark and a wish in the Vendor view;
Freeze, and Delete greys on a wish. (8) A suggestion: `V+`, dotted, a violet size, a tie. (9) Export with a trade
picked, and the client's file strong with "Suggested on review". (10) A figure under 300 mm prints. (11) The Plan
under the Survey chip shows survey marks only.

## 38. A single photo works exactly as one face of a 360: the room's Export chip, its tile's line, its files' names (20 Dec 2026)

Written 20 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). One commit on `batch-next` after `20bed7f` (the stage sign-in slice), for the next phone-only Play build, with
no S5 QUOTE slice. It is the priority build; the points of Amit's 0.3.398 phone test (no move in the 360 view, no
jump to another face, "Scope of estimate", the wishes' shapes) are NOT in it — they are the build after, on Fable.

Amit's words of 20 Dec 2026: "Make sure single foto works exactly as each face lf 360 split. Its priority build.
Develop and test and deploy apk."; and of 16 Dec 2026 (§35): "single picture markable should be no different  than
the face fotos from 360. no need of static pictures. make it same as face fotos of 360 split." Everything beyond
those words is Claude's choice, numbered below.

**What the phone SENDS differently** — the reviewer's first look: NOTHING. No key, route or upload is new or changed,
and no text is new: the two row texts §35 wrote (`app.photo_not_done_yet_tap`, `app.photo_x_marks_x_read`) are used
once more, on the room's tile. The audit found a single photo's wire already whole (§35: ONE surface, `photo`, under
`<room> · photo <the last six characters of its capture id>`, no room size, the figures keyed as a wall's). A file's
name is local: a file is written only by Save to Downloads or Share, as before.

**The audit.** Every place in `:app` and `:pano` that asks whether a capture is a 360 or a photo (`kind == "360"`,
`AsIsPath.KIND_PHOTO`, `SurveyPrep.isPhoto`, `photoNominal`, `PHOTO_SURFACE`, `photoMarks`) was read against the way
a 360's face goes through the same code: the Mark screen and its toolbar, the plus strip and the wish types, the layer
chip, the ids, the figures on the photo, the measuring walk and the Save list, the saved pictures, the sync, the
export's sheet and its four files, Freeze and the vendor's answer. They read the SURFACE (a photo's is `front`, a
wall), not the capture's kind, and needed nothing; `SinglePhotoParityTest` pins each (4–7 below). Three places did.

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.**

*The three differences closed*

1. THE ROOM'S `Export` CHIP stood only for a room with a 360 (`exportOf` read `kind == "360"`), so a room of photos
   alone had no way to the room's export; a photo's own export, in its survey prep, was always there. It stands now
   for a MARKED photo too — `photoMarks`, §35 choice 5: not filed to a work, its file on the phone — through the same
   rule the room's tiles use for a filing. With a 360 in the room the 360 is the one it opens, and among captures of
   one kind the newest.
2. A MARKED PHOTO'S TILE SAYS HOW FAR IT GOT (`surveyLine`), in §35's two texts — "Not done yet · tap to set its four
   lines and mark it", then "{marks} marks · {read} read · tap to open" — under its name, as a 360's tile says its
   own; and "tap to say what this wall needs", which asks for a tag and not for marking, no longer stands under a
   photo with that line (`CaptureTile`; a tile with neither a line nor a tag keeps it). A photo filed to a work, or
   whose file the phone no longer holds, has no line, as before. The two texts' `where` notes in `strings-en.json`
   still name the photo's own screen alone; left as written, a note being no text.
3. A PHOTO'S FILES ARE NAMED FOR THE PHOTO (`RoomExport.name`): `photo-N` follows the project, N being its number
   among the room's photos (`MainActivity.photoNo`) and the same N as in every id of the file (`MB-PH-N`) —
   `CA_BED_f4b_photo-1_mark`, `…_photo-1_wish-list_E3`, `…_photo-1_vendor-review_R2`, `…_photo-1_estimate-scope_E3`.
   Before, a photo's four files had the room's own names, so a second photo's, or the 360's, met a name already in
   Downloads and was left to the system to tell apart. A 360's names are as they were (`photo` is 0: the part is left
   out).

*What is the same — the audit's finding, each pinned in `SinglePhotoParityTest`*

4. THE WALL'S GATES (`isFace`, `!isPlan`, `showStrip`), the plus strip, the More rows, the mark types and the 24 wish
   types of a wall.
5. THE IDS: `MB-PH-1`, `DOOR-1-MB-PH-1`, `WARDROBE-1-MB-PH-1`; a photo's marks are numbered as a face's are.
6. THE FIGURES ON THE PHOTO, picked or not, gold or not, in mm and in inches, the same texts as a face's; the layer
   chip's counts and views; the measuring walk and the Save list.
7. THE EXPORT: the sheet offers the photo's one surface for every file, and the MARK, CLIENT WISH LIST, VENDOR REVIEW
   and SCOPE OF ESTIMATE pages are a face's pages with `-FR-` read `-PH-` — the same runs, but for the two size cells
   that item 8 leaves blank.

*What stays different, on purpose (§35), and what this build does not close*

8. ITS FRAME IS NO MEASURE until a measured reference squares it (§35 choice 2): no scale bar on a saved picture, no
   "a × b mm" in a head (`MB-PH-1 · Photo`), the two size cells of a vendor's or the scope's face heading blank — the
   rule a reference-squared face has — and no `!` from the check; no file prints a figure nobody read.
9. NO `3 · 360` STEP OR TAB, no room-size row, no room laser readings, no `n/6`; the scope page lists the one
   surface, "Photo", where a room lists six. The capture screen's face tiles, `Remove local copy` and the Capture 360
   button's room-size lookup stay a 360's.
10. NOT CLOSED — a room with a 360 AND photos exports only the 360 from the room's chip; a photo's export is the one
    in its own survey prep. Export by project, room and trade is the "Scope of estimate" build.
11. NOT CLOSED — the `All` export's set name, in its preview and snackbar, is the room's (`SurveyPlan.roomName`), not
    `photo-N`; each file inside it is named by `RoomExport.name`, so none of them is wrong.

**Tests and pins.** 2,033 tests before, 2,045 after, 0 failed, 0 skipped (`:pano:cleanTest :pano:test`, 137 suites
then, 138 now). New: `SinglePhotoParityTest` (12) — the `:pano` runs of 3–7 and the `:app` source pins of 1–2. No
existing pin moved or loosened (`RoomExportTest`'s name pins hold: a 360's names are as before); the literal ratchet
holds.

**Not tried on a phone, and not compiled here.** Every `:app` change — `exportOf`, the tile's line and its hint, the
`photoMarks` rule for a queue row. `:app:compileDebugKotlin` cannot run here (no Android SDK); CI's `android-app.yml`
builds it.

**Build note for Amit:** five places to test. (1) A room with one single photo and no 360: set the photo's four
lines, mark it, go back to the room — the `Export` chip stands under the crumb rail and opens that photo's export.
(2) Its tile says "{marks} marks · {read} read · tap to open", and not "tap to say what this wall needs". (3) Export
two photos of one room: the files read `…_photo-1_…` and `…_photo-2_…`. (4) A room with a 360 is as before: its chip
opens the 360. (5) A photo filed to a work keeps its viewer and has no line.

## 39. A single-photo upload beside the 360's: several photos from the gallery at once, filed into the room one after another (20 Dec 2026)

Written 20 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). One commit on `batch-next` after `7a759e1` (the single-photo parity build, §38), for the next phone-only Play
build, with no S5 QUOTE slice.

The request reached this build through the coordinating chat, which recorded it as "Need a single foto upload
facility as well for single foto like upload 360 foto", with two selector answers: where — "Beside 360 upload in
survey prep (Recommended)"; how many — "Several at once (Recommended)". Those are that chat's record, not words
checked against Amit's own message. Everything beyond them is Claude's choice, numbered below.

**What was there.** The Capture 360 sheet already held a gallery pick of ONE flat photograph — `Gallery`, under "A
SINGLE PHOTO", beside Camera — filed through `ingest(kind = "Photo")`; the 360's pick, `Pick a 360 from the
gallery`, stood alone above it, full width. The new upload is that same path: `ingest` is the one function and its
Photo branch the one body.

**What the phone SENDS differently** — the reviewer's first look: NOTHING. N photos picked together are N captures,
each exactly what one picked alone is (§35, §38): its own device id, ONE surface `photo`, no room size, its own room
name on S5 (`<room> · photo <the last six characters of its capture id>`), its ids `MB-PH-n` and, after the client's
approval, for a project S5 lists, signed in, its own album op. No key, route or upload is new. Two phone texts are
new (choice 9).

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.**

*Where it stands*

1. "Survey prep's 360 upload" is read as the Capture 360 sheet's `Pick a 360 from the gallery` — the only 360 upload
   there is; survey prep's own screens (Room size, the Plan, face prep) have no picker.
2. THE NEW BUTTON, `Pick photos from the gallery`, stands in the SAME ROW, beside the 360's: two equal buttons, the
   row as tall as the taller one (`IntrinsicSize.Min`), 8 dp of padding on each side and a centred label, so that at
   360 dp (156 dp a button) both labels wrap to two lines — a reading of the layout, not a render. Its gate is
   `!busy && !noWork`: no room size is needed (§35), where the 360's stays on `sizesOk`.
3. THE OLD ONE-PHOTO `Gallery` BUTTON under "A SINGLE PHOTO" IS GONE — one gallery path for photographs, not two that
   differ only in how many they take; `Camera` stays there, full width. Its key `common.gallery` stays in the tables,
   unused for now (a later clean-up). To give Amit the old button back as well, it is one `Button(onClick =
   onPickPhoto …) { Text(tx.common_gallery) }` beside Camera.

*What a pick does*

4. SEVERAL AT ONCE: the system's photo picker with more than one pick (`PickMultipleVisualMedia`, the same
   images-only request). No cap of Claude's: the picker's own. One photo picked behaves as before.
5. FILED ONE AFTER ANOTHER, IN THE ORDER THE PICKER HANDS THEM OVER, in ONE coroutine — never together. The room's
   photo-1, photo-2 … (`photoNo` counts by `createdAt`, taken after each photo's own decode) follow that order; two
   decodes never hold a small phone's memory at once; one "Filing the photo…" and one banner serve the whole batch.
   Nothing guards two photos taking the same millisecond (a decode takes far longer than one), and whether the
   system's picker hands them over in the order they were tapped is the platform's: not tried.
6. EACH PHOTO IS FILED EXACTLY AS ONE PICKED ALONE IS: the old body of `ingest`'s Photo branch, run once per photo.
   `ingest` gained one defaulted parameter (`rest`, the other photos); the camera's call and X3's call are untouched,
   and the 360's branch is too, but for its device id being minted inside that branch now.
7. THE BANNER: one photo says "Photo filed in {v}" as ever; two or more say "{n} photos filed in {v}", n in digits
   and v the room's folder. Digits and no plural noun, so that Marathi has no English noun to inherit.
8. A FAILURE STOPS THE BATCH AT THAT PHOTO. The photos before it stay filed (their rows are stored, and the hourly
   sync (`SyncWorker`), or an album photo's own sync, carries them); the banner is the existing "Could not split: …"
   with the reason; the photos after it are not tried; nothing is rolled back.

*Texts*

9. ENGLISH FIRST: two new texts, `app.pick_photos_gallery` ("Pick photos from the gallery") and
   `app.msg.photos_filed_x` ("{n} photos filed in {v}"), keyed in `android/i18n/` with English as their Marathi value
   and listed in `mr-pending.tsv` (318 rows now). No Marathi is composed; none that stood is touched.

*What this build does not close*

10. NOT CLOSED — no progress while a batch is filed (a batch of twenty shows one "Filing the photo…", no count) and
    no way to cancel it.
11. NOT CLOSED — nothing ties the photos of one pick together afterwards: they are the room's photos like any other,
    each with its own number and id. No batch id is kept.

**Tests and pins.** 2,045 tests before, 2,048 after, 0 failed, 0 skipped (`:pano:cleanTest :pano:test`, 138 suites
both times). New: three in `SinglePhotoParityTest` (12 → 15) — the sheet's two buttons side by side with their gates,
the photo pick on `PickMultipleVisualMedia` and the 360's on the single pick, the batch's order and its per-photo
body, the banner's two texts. One existing pin moved: `AlbumPageTest`'s K5 pin on the single photo's album op, whose
text now sits one level deeper (the batch's `map`), four spaces more; its intent — the op is queued only after
approval, for a project S5 lists, signed in — is unchanged. The literal ratchet holds.

**Not tried on a phone, and not compiled here.** Every `:app` change — the sheet's row, the picker's contract,
`ingest`'s batch and its banner. `:app:compileDebugKotlin` cannot run here (no Android SDK); CI's `android-app.yml`
builds it. If the two-up row looks wrong on the phone, the fallback is the new button full width, directly under the
360's.

**Build note for Amit:** five places to test. (1) The Capture 360 sheet: two buttons side by side, `Pick a 360 from
the gallery` and `Pick photos from the gallery`, both readable; the photos button works before any room size is
typed, the 360's still waits for it. (2) Pick three photos in one go: the banner says "3 photos filed in …" and the
room holds photo-1, photo-2 and photo-3. (3) Pick one: "Photo filed in …", as before. (4) Under "A SINGLE PHOTO" only
`Camera` is left. (5) After the client's approval, signed in to S5: each of the three photos reaches S5, as one
picked alone does.

## 40. The room pack: a room's photos with blank, locked marks in one file, filled in by the client and sent back (20 Dec 2026)

Written 20 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). One commit on `batch-next` after `c29f099` (the several-photos build, §39), for the next phone-only Play
build — which carries §39's several-photos upload with it, as the coordinating chat recorded Amit asking ("in one
build") — with no S5 QUOTE slice.

The request reached this build through the coordinating chat, which recorded it as "I want to give client a option to
import my custom format image on which i can give images with blank annotations and user will import those fotos and
only fills annotations", with these answers: ONE pack file holding the photos and their empty marks; the client MAY
ALSO ADD MARKS while the pack's own stay locked; the file travels out and back by share (WhatsApp, email), with no
server and no sign-in; staff make it on the phone from a room; the client opens it by tapping the file in WhatsApp or
email, or with an `Import pack` button, and sends back the FILLED PACK, the same file type, which Amit imports into the
same room; "Build now and deploy", with no static pictures first ("I will test directly on fone"); and, with §39's
upload, "Club single foto upload and import export functionality in one build and deploy. I will test it in one go".
Those are that chat's record, not words checked against Amit's own message. Everything beyond them is Claude's choice,
numbered below.

**What was there.** The room's own `Export` handle (§32) writes a room as pictures and tables — a file to read, not one
to fill in — and shares it or saves it to Downloads. A single photo is a capture of its own, with ONE surface `photo`
(§35, §38, §39). Survey prep's padlock (v52) already refuses to move, resize, re-type or delete a locked mark while its
figures and its note can still change, and Clear / Start over keep a locked mark (`MarkLife.spared`). Nothing took a
room out of the phone as something to fill in, and nothing brought one in from a file.

**What the phone SENDS differently** — the reviewer's first look: nothing of this build's own. A pack leaves the phone
only through the Android share sheet, when someone taps `Export pack`; `RoomPackIo` makes no network call, needs no
sign-in, and an import never starts a sync. An imported photo is a single photo like any other (a saved prep, state
LOCAL, no project): on a phone signed in to S5 the hourly sync treats it as it treats any single photo with a saved
prep — read in code, not run — and signed out nothing goes. Two keys are new in a mark's extras, `pack` (`own` or
`client`) and `packFrom`; S5's reading of them was NOT checked (the S5 repository is not in this session).

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.**

*Where it stands*

1. THE FILE is `<room>_<project>_pack.mcftpack`, mime `application/x-mcftpack`: a zip of `pack.json` and one `pN.jpg`
   to a picture. The manifest holds the format name, version 1, a pack id, whether the pack is sent back, the room, the
   customer, the project title and, for each picture, its entry, the capture it came from, its face and its marks. A
   newer version is refused with "This pack was made by a newer version of the app. Update the app, then open it
   again."; a file that is no pack, with "This is not a Mallet Crafts photo pack.". The file is neither encrypted nor
   signed: whoever holds it can read the photos and the marks.
2. THE PICTURE is the face squared the way the room export squares it (`SurveyPrep.Square.elevation`, a border of 0.06
   of the face on every side, `FaceWriter.ELEV_MARGIN`), WITHOUT its marks, at 1,000 px on the long side
   (`RoomExportWriter.FILE_SIDE`), JPEG 88, with one decoded 360 held in memory at a time. A photo that came from a
   pack goes back as the picture it came in. A mark travels as fractions of its face, so the two phones agree whatever
   the pixels; the picture's four lines sit at that border (`RoomPack.MARGIN_INSET`, 0.06 / 1.12) — read in code.
3. WHAT GOES IN: the walls of the newest 360 (front, right, left, back) whose four lines are set, then the room's
   single photos, oldest first, that this phone holds and that are not filed to a work — at most 40 pictures in all.
   Floor and ceiling are not packed. A photo with no mark is packed too; a single photo whose lines were never saved
   gets the default 10 % lines; a 360 with no saved prep is left out.
4. WHICH MARKS: those of the survey layer in their first life (Existing), each BLANK — no figure and no note, for the
   client to fill. Wish marks, vendor marks, marks moved on to Scope or beyond, and Notes stay home on the way out
   (Notes come back, item 14); a first pack carries no note at all, so nothing office-only leaves the phone in it. At
   most 400 marks to a picture. A mark keeps its code, its sub kind, its trade and its four corners.
5. THE PACK'S OWN MARKS COME IN LOCKED, and so do the four lines of each picture. The client cannot move, resize,
   re-type or delete one, and cannot unlock it: the single Unlock says "{code} came in the pack and stays locked", and
   Clear / Start over keep it as they keep any locked mark. Figures and a note CAN be filled in, which is the point of
   the pack; they reach a locked mark through the keypad or the laser, which check no lock (read in code, not tried).
6. THE CLIENT'S OWN MARKS are ordinary marks: no pack key, unlocked, free to move, resize, re-type and delete. They
   are the one thing a pack brings back that Amit did not send; on Amit's phone each is tagged `pack` = `client`, with
   `packFrom` naming the pack and the mark it came as.
7. SHARE ONLY: `Export pack` writes the file to the app's own folder (`PlanExport.keepOnly`, a file of the same name
   replaced) and offers it to the Android share sheet through the FileProvider (`PlanExport.share`). Nothing goes to
   Downloads and no copy lands in the gallery — a pack is not a picture to keep; the private copy stays in the app's
   folder.
8. THE TWO BUTTONS: `Export pack`, a chip beside `Export` on the room's own screen — under the same condition as
   `Export`, and with a project open — in the row that also holds the room-code chip, which scrolls sideways; and
   `Import pack`, the last row of the drawer's Capture group. A reading of the layout, not a render.
9. THE PICKER LISTS EVERY FILE (`RoomPackIo.pickTypes`): a messenger may hand an unregistered extension over as
   `application/octet-stream`, so a narrower filter could hide the pack. The filter's slash is written `\u002F`: the
   comment-stripper in `AlbumPageTest` reads `"*/*"` as the start of a comment and swallows the next 1,900 lines of
   `MainActivity`, and no existing pin was edited to make room for it.
10. TAPPING THE FILE: three intent filters on the main activity, the DEFAULT category only (no BROWSABLE, no `file`
    scheme) — VIEW by a content URI of type `application/x-mcftpack`, `application/octet-stream` or `application/zip`;
    VIEW by a content URI whose path ends `.mcftpack`; and SEND of the same three types. The cost: the app is offered
    for any zip or untyped file shared to it. The launch mode is unchanged. A tapped file waits in `PackInbox` while a
    survey screen, face prep or a survey load is open, is taken once when none is, and a launch from the history is
    ignored.

*What a pick does*

11. A PACK COMES FROM OUTSIDE, so it is read as untrusted. The limits: 64 entries; 6 MiB to a picture, 48 MiB in all
    and 2 MiB for the manifest, counted while reading and not taken from the zip's own header; 40 photos; 400 marks to
    a picture; 40 figures to a mark; nesting 12 deep; names of 120 characters. A picture must start with a JPEG's first
    bytes; a folder, a `..`, an unsafe name or a repeated one (case ignored) is refused, and so is ANY entry besides
    `pack.json` and the pictures. A refusal imports nothing and says "This pack could not be opened safely, so nothing
    was imported."; faults of the manifest itself (no photo, more than 40, a malformed picture entry — a bad name,
    source or face, a repeated picture, more than 400 marks — a name that would have to be cut, a picture with no file)
    say "not a pack". A malformed MARK (a bad field, a box under 100 millionths of its face — a spot excepted — more
    than 40 figures, a repeated id or code) is left out alone, and so is a bad FIGURE (a malformed key, zero or less,
    over a million): the rest of the pack opens. A figure for a key the receiving mark does not ask is dropped.
12. A PACK FROM ANOTHER PHONE BECOMES A NEW ROOM, named `<room>` when no room of the same project title has that name,
    else `<room> (pack)`, `<room> (pack) 2`, `3` … (`RoomPack.copyName`, case ignored). The customer and the project
    are added as local ones if the phone has none (`Catalogue.addLocal`). Each picture becomes one capture — a 360's
    wall is a single photo on the client's phone — filed under the Quote journey (`Album.QUOTE_WORK`; no project key,
    no stage, today's date), its four lines set and locked and its marks laid on. The banner: "Pack imported as {room}.
    Photos: {n}."
13. WHERE A ROOM CAME FROM IS KEPT in a small record beside its capture, `<id>.pack.json` — the pack id, the source
    capture, the face, the room, the customer and the title (`SurveyPrepStore.setPackOrigin`). It goes when the capture
    goes and is never part of the prep file; only the marks' own keys (items 5 and 6) travel with the prep.
14. A ROOM THAT CAME FROM A PACK EXPORTS THAT PACK, FILLED IN: `Export pack` on it sends the same pack id with `back`
    set — the pictures as they came in, the pack's own marks flagged own (locked) with the figures and notes now filled,
    the client's own marks flagged client, and the Notes too. The client's own photos in the same room are not in it.
15. A RETURNED PACK MERGES INTO THE ROOM IT CAME FROM, by capture and mark id. The pack's own marks are only FILLED: a
    figure Amit has not read yet, a note that is empty. A figure Amit has read that differs by more than 0.5 mm, or a
    different note, is KEPT as Amit has it and counted, never overwritten. A client's mark is added with a fresh id and
    the room's next free code, tagged client-added, at the same fractions of the face, with its trade, its sub kind and
    its corners; found again by its `packFrom` it is filled, not added twice. The figures and the note of an added mark
    are not counted again. A merged capture that had been queued for upload is queued again, as the survey screen does
    after a save.
16. A SECOND IMPORT IS HARMLESS. A pack from another phone, imported again, finds its pictures already held (the origin
    records) and says "This pack is already on this phone."; a returned pack that fills and adds nothing says "Nothing
    new in this pack." and saves nothing. A merge that finds only figures kept as they were is reported, and not saved.
17. A RETURNED PACK WITH NO SOURCE ON THIS PHONE (the room was deleted, or the pack went to a third phone) lands as a
    new room, like a first pack. To try the whole loop on ONE phone: `Export pack` from a room; `Import pack` of that
    file — it arrives as the copy `<room> (pack)`; fill the copy; `Export pack` from the copy; `Import pack` of that
    file — it merges into the original room.
18. THE BANNER SAYS ONE THING, in this order: what was merged ("Pack merged — figures and notes filled in: {filled},
    marks added: {added}, kept as they were: {kept}"); else the room taken in ("Pack imported as {room}. Photos: {n}.");
    else "This pack is already on this phone."; else "Nothing new in this pack." A pack that both imports a room and
    merges into another shows the merged text only.
19. ONE IMPORT AT A TIME (`@Synchronized`), under "Opening the pack…". The pack is unzipped into a folder of the app's
    cache that is removed afterwards, whatever happens. A pack whose import failed part way and is imported again lands
    its missing photos in a `(pack)` copy room, not in the half-made one.

*Texts*

20. ENGLISH FIRST: 14 new keys — 3 labels, 10 banners and 1 refusal — with English as their Marathi value, all listed
    in `mr-pending.tsv` (318 → 332 rows), no Marathi composed. The Tx tables are regenerated by `:pano:i18nGen`. No
    prose literal is new (`literal-counts.tsv` is unchanged): the pack's own code, `RoomPack` and `RoomPackIo`, holds
    none.

*What this build does not close*

21. NOT CLOSED — a mark's place is a fraction of the face AS IT WAS WHEN THE PACK WAS MADE. If Amit moves a wall's four
    lines after exporting, a client's added mark comes back by the same fractions into the NEW frame and may sit off; a
    wall whose lines have been unset since merges nothing, and says nothing.
22. NOT CLOSED — what a pack does not carry, either way: the reference rectangle (`SurveyRef`); Amit's wish and vendor
    marks; floor and ceiling; the client's own new photos; a client's marks of another layer.
23. NOT CLOSED — `Unlock all` leaves the pack's marks locked without saying so: its banner counts the Scope marks it
    kept, not these (the single Unlock does say it, item 5).
24. NOT CLOSED — no `Import pack` on the first screen, only in the drawer; a client who has not found the drawer taps
    the file instead.
25. NOT CLOSED — the limits are silent on the way OUT: past 40 pictures or 400 marks to a picture the export stops
    without a word (the way in refuses them); one text, "Nothing to pack yet. Set the room size and a wall's four
    lines, then try again.", covers every nothing-to-pack case, a picture that cannot be made too.
26. NOT CLOSED — a client's note arrives as an ordinary note, not an Office-only one; a client's mark merged into
    Amit's room goes out in Amit's NEXT pack as the pack's own (locked, blank), and an added mark takes the room's next
    free code, not the one it had; an own mark Amit deleted after the export is skipped, silently.
27. NOT CLOSED — a single photo whose lines were never saved is packed with the default 10 % lines; a 360 whose file is
    gone is left out; a merge whose save is refused counts as skipped; an unreadable origin record makes its capture
    count as the phone's own, so its room exports a fresh pack and not a returned one.
28. NOT CLOSED — a future pack of version 2 with any entry beyond `pack.json` and the pictures says "unsafe", not
    "newer": the entries are checked before the version is read.
29. NOT CLOSED — a pack id is three `FacePrep.newId()` together, from `kotlin.random`: an id is a name, not a secret,
    and the file is not signed (item 1).
30. NOT CLOSED — a tapped file waits silently while a survey screen is open; the launch mode is unchanged, so a tapped
    file may open a second instance of the app; how WhatsApp and other apps treat the `.mcftpack` extension and its mime
    type was not tried.
31. NOT CLOSED — a signed-in phone queues an imported photo like any single photo (see "What the phone SENDS"). Whether
    a pack from outside should reach S5 at all is Amit's to turn round, and S5's reading of `pack` and `packFrom` is
    not checked.
32. NOT CLOSED — "needs no sign-in" is true of the pack's own code. Whether the rest of the app is usable by a client
    with no sign-in at all was not tried on a phone: the default build opens its S5 sign-in dialog on the first start of
    a phone not signed in (it can be dismissed); the public copy never opens it on its own.

**Tests and pins.** 2,048 tests before, 2,110 after, 0 failed, 0 skipped (`:pano:cleanTest :pano:test`, 138 suites
before, 141 after). New: `RoomPackTest` (16) — what is packed and in what order, what a mark carries, the file written
and opened again, the lock, the merge and what it keeps, the room name, the banner, the origin record;
`RoomPackSafetyTest` (32) — what the way in refuses and what it leaves out alone; `RoomPackAppPinsTest` (14) — the
`:app` side read as source: the three manifest filters, the share-only export, the inbox and the one-at-a-time import,
the two buttons, the single-photo import, the re-queue of a merged room. No existing pin was edited. The literal
ratchet holds.

**Not tried on a phone, and not compiled here.** Every `:app` change — the manifest's three filters, `PackInbox`,
`RoomPackIo`, `MainActivity`'s glue (the picker, the one-at-a-time import, the two buttons), and the small additions to
`PlanExport` and `SurveyPrepStore`. `:app:compileDebugKotlin` cannot run here (no Android SDK); CI's `android-app.yml`
builds it. The pure part — `RoomPack`, in `:pano`: the file, its limits, the merge — runs under the unit tests, not on a
phone. If the chip row crowds the room's header on the phone, the fallback is `Export pack` on a row of its own under
the crumb rail.

**Build note for Amit:** nine places to test, and §39's five stand beside them. (1) A room with a finished 360 or a
single photo: `Export pack` stands beside `Export`, and the share sheet opens with `<room>_<project>_pack.mcftpack`.
(2) On a second phone with no sign-in, tap that file in WhatsApp or email: the app opens and says "Pack imported as …
Photos: n", and the room stands under the Quote journey with its marks locked and blank. (3) The same through `Import
pack` in the drawer's Capture group. (4) On that phone, type or laser a figure and a note into a locked mark; try to
move, resize, re-type, delete and unlock it (all refused, the last with "… came in the pack and stays locked"); add a
mark of its own, which moves and deletes freely. (5) `Export pack` on that room sends the filled pack back. (6) On
Amit's phone, import it: "Pack merged — figures and notes filled in: …, marks added: …, kept as they were: …"; a figure
Amit already had is not overwritten; the same file again says "Nothing new in this pack.". (7) A file that is no pack,
through `Import pack`: "This is not a Mallet Crafts photo pack.". (8) Signed in to S5, an imported photo is synced as
any single photo is. (9) On ONE phone: `Export pack`, `Import pack` of that file (a `(pack)` copy appears), fill the
copy, `Export pack` from the copy, `Import pack` — it merges into the original.

## 41. The project pack and the client pack: every room of a project, or of a client's projects, in one file (20 Dec 2026)

Written 20 Dec 2026 (IST) with the build it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). One commit on `batch-next` after `c36bf40` (the room pack, §40, 0.3.404), for the next phone-only Play build,
with no S5 QUOTE slice.

The request reached this build through the coordinating chat, which recorded it as "i want project level / client level
import / export pack. import export should work locally on android fone. How import will work for an existing client /
project / room / single foto?", with these answers: a project's pack holds ALL THE ROOMS of the project in one pack; a
pack with no match on the phone goes to a NEW PROJECT UNDER THE PACK'S CLIENT NAME; a pack that matches an existing
project or room is MERGED INTO IT, asking only on a conflict; and "Now, before you test", with no static pictures
first. Those are that chat's record, not words checked against Amit's own message. His question — what an import does
for an existing client, project, room and single photo — is answered in item 8; everything beyond the four answers is
Claude's choice, numbered below.

**What was there.** §40's room pack: ONE room in a `.mcftpack` — a zip of `pack.json` and one `pN.jpg` to a picture,
at most 64 entries, 48 MiB, 6 MiB to a picture and a manifest of 2 MiB — made by a room's `Export pack` and taken in by
tapping the file or by the drawer's `Import pack`. To send a whole flat, or all of a client's work, Amit would have had
to share, and the other phone import, one file for each room; and a room pack of a room the phone already had made a
`(pack)` copy room, unless it was a pack that phone had sent out and was now sent back.

**What the phone SENDS differently** — the reviewer's first look: nothing of this build's own. A project or client pack
leaves the phone only through the Android share sheet, when someone taps `Export project pack` or `Export client
pack`; `RoomPackIo` makes no network call for it, needs no sign-in, and reading one in starts no sync. The file is a
plain zip, neither encrypted nor signed (§40 item 1), and holds for each room what that room's pack holds, by §40's own
filters — so a client pack is the whole of a client's survey work in one file, and staff choose who gets it. An imported
photo is an ordinary single photo, as in §40: on a phone signed in to S5 the hourly sync treats it as it treats any
photo with a saved prep (read in code, not run). THIS BUILD THEREFORE CLAIMS NOTHING LIKE "NEVER SENT ANYWHERE"; signed
out, nothing goes. The manifest gains two keys, `scope` and `rooms`; S5 reads neither, and S5's side was not checked
(the S5 repository is not in this session).

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.**

*Where it stands*

1. ONE FILE, A SCOPE AND A LIST OF ROOMS. A project or client pack's manifest is `format`, `v` 1, `scope` (`project` or
   `client`) and `rooms`, a list of what a room pack's manifest holds (`pack`, `back`, `room`, `customer`, `title`,
   `photos`). Every room inside keeps its own pack id, its own "sent back" mark and its own names, so importing the file
   is importing each room as a room pack is imported. The version stays 1. A ROOM PACK IS WRITTEN AS 0.3.404 WROTE IT
   (the same keys in the same order, no `scope`, no `rooms`); a 0.3.404 pack, or one that names `scope` `room`, still
   opens; a file of a LATER version is still "made by a newer version", whatever its scope. A 0.3.404 phone cannot read
   a project or client pack: with no `pack` key at the top it says "This is not a Mallet Crafts photo pack.", and a
   pack past 64 entries or 48 MiB is refused there as unsafe. It takes nothing in either way.
2. THE LIMITS are raised for a file of many rooms, and for nothing else: 120 rooms, 600 pictures (601 entries with
   `pack.json`), 256 MiB in all and a manifest of 8 MiB. A room pack stays at 64 entries, 48 MiB and 2 MiB, and in every
   pack a picture stays at 6 MiB, a room at 40 pictures and a picture at 400 marks. The raise is given only once the
   manifest — which must be the FIRST entry, as the writer always makes it — says `project` or `client` of a version
   this phone reads; a manifest that comes later gets no raise, and a manifest past 2 MiB that is not such a pack is
   refused as unsafe. The numbers are Claude's guess at a large honest client, not measured on one. On the way out,
   `RoomPack.fits` refuses more than 120 rooms or 600 pictures before anything is written, and the writer stops and
   keeps nothing when the manifest passes 8 MiB, a picture 6 MiB or the file 256 MiB: "This is too big for one pack.
   Export a smaller part instead: one project, or one room."
3. THE PICTURES keep §40's zip rules — no directory, no odd entry name, no two names that differ only in case, JPEG
   only, a running total against the limit, an unnamed picture deleted, everything made so far deleted on a refusal —
   and are named `rN_pM.jpg`, N the room's place in the file and M the picture's in its room, so two rooms never meet
   on a name. Two rooms with one pack id, a name two rooms both claim, or a named picture the file lacks make the whole
   file "not a pack".
4. THE FILE is `<name>_project_pack.mcftpack` or `<name>_client_pack.mcftpack`, `<name>` being the project's title or
   the client's name made safe for a file name. It is written straight into the app's private copy, one picture at a
   time (`PlanExport.keepStream`, which `keep` now shares its part-then-rename with), so hundreds of pictures are never
   held in memory at once and a failed write leaves no half file. It goes to the share sheet only, never to Downloads,
   as §40's does.
5. WHICH ROOMS. A project pack holds every room of the project that has a finished 360 or a photo with a mark (the
   rule a room's own `Export pack` uses): the project's captures grouped by room name, each room built as §40 builds
   one, so a room taken in from two packs is two packs sent back. A client pack holds every project of that client in
   the phone's catalogue, in any site (a title counts once; the client is matched by the app's own lower-case key),
   each with its rooms. A room or a project with nothing to pack is left out; a file with no room at all is not made:
   "Nothing to pack yet. Set the room size and a wall's four lines, then try again."

*Where it is*

6. TWO CHIPS on a project's rooms screen, after the site chip and the `rooms shot` count and before the wish list:
   `Export project pack`, and `Export client pack` only when the client has more than one project on the phone (with
   one it would be the same file). Both are visible chips like their neighbours, not a long press, and the rooms
   screen has no Undo or Delete for them to sit beside. No row on the Clients or Sites lists: the tree skips a list of
   one, and a project's own screen is the one place every project reaches. Lightest placement — nothing is added to
   the drawer or the header.

*Importing*

7. NOTHING IS ASKED. His recorded answer is "merge into it, ask only on a conflict". This build keeps a conflict and
   counts it, and never asks: a figure that differs by more than 0.5 mm, or a different note, stays as the phone had it
   and is counted under "kept as they were" on the banner's second line (§40's rule, unchanged), and a figure fills
   only where none was read. A dialog for every conflicting figure of a pack of hundreds of pictures would be a wall of
   questions; if he wants one, the count is where it hangs.
8. HIS QUESTION, ANSWERED. For what a pack names, an import does this.
   - A CLIENT is not a record of its own on the phone; it exists where one of its projects does. A client pack imports
     each of its projects by the project rule; a client name the phone has not got appears with its first new project.
   - A PROJECT is "here" when the catalogue has a row of that client and title in ANY site, or a capture of that client
     and title is on the phone (case and spaces ignored). Here: nothing is made again, and the pack's rooms fill into
     it. Not here: a NEW PROJECT UNDER THE PACK'S CLIENT NAME, in `Main site` (the catalogue's default site), with the
     rooms, made only when at least one photo came in — a pack that brings nothing makes nothing.
   - A ROOM matches by project and room name (case and spaces ignored) and keeps the phone's own spelling. A match
     takes the pack's new pictures into that room, with no `(pack)` copy (only the room pack's own import makes one);
     a pack sent back fills the figures and notes of the captures it was made from, as §40 does. No match makes a new
     room under the project, named as the pack names it.
   - A SINGLE PHOTO is the surface `photo` of a room of its own (§35, §38), so it travels in a pack as any room does and
     comes in as any picture does: one the phone already has — the same capture, or the same source and face taken in
     from an earlier pack — is "already here" and skipped; a new one is added as a single photo of the matching room, or
     of a new room.
9. THE BANNER is one or two lines. Line 1, when anything is new or already here: "Pack imported — new projects: p, new
   rooms: r, photos added: n, already here: s". Line 2, when a merge filled, added or kept anything: "Pack merged —
   figures and notes filled in: f, marks added: a, kept as they were: k". A file that brings nothing says "This pack is
   already on this phone." when something was already here, else "Nothing new in this pack.". The refusals are §40's:
   not a pack, unsafe, newer.
10. ALREADY HERE is a new step of the planner (`RoomPack.planIn`): a picture the room pack's planner would call new,
    whose capture is already on the phone (the same id for the phone's own, the same source and face for one taken in
    earlier, whatever the pack's id), is a skip. The same file twice, or a re-sent pack with a fresh id, adds nothing; a
    pack sent back still merges into its own captures. The room pack's own import is untouched.
11. TEXTS. ENGLISH FIRST: four new keys — `app.pack_export_project`, `app.pack_export_client`,
    `app.msg.pack_many_x_x_x_x`, `app.msg.pack_too_big` — with English as their Marathi value, all listed in
    `mr-pending.tsv` (332 → 336 rows), no Marathi composed; the second line of the banner is §40's own text. The Tx
    tables are regenerated by `:pano:i18nGen`. No prose literal is new (`literal-counts.tsv` is unchanged).

*What this build does not close*

12. NOT CLOSED — a pack of a wall the phone already holds that has MORE marks (the sender added some and sent it again
    as a new pack) adds none of them: its picture is "already here", not merged mark by mark. Only a pack sent back,
    made from the phone's own capture, merges.
13. NOT CLOSED — a project that the phone has only in ERP, with no catalogue row and no capture, is not "here": the
    import looks at no ERP list, so its pack makes a local `Main site` project and counts it as new, and the phone's
    list and ERP's may then show two.
14. NOT CLOSED — the phone files a capture under its project's TITLE alone (the rooms screen and §40's export do the
    same), so a project pack of a title that two clients share holds the rooms of both, where the import's "here" test
    uses the client and the title.
15. NOT CLOSED — the room pack's own import still makes a `(pack)` copy of a room of the same name; only the project
    and client packs merge by name. A one-room pack and a one-room project pack of the same room therefore import
    differently. Which he wants is his to say.
16. NOT CLOSED — a second room pack with a pack id already in the file is left out of the file silently (`assemble`:
    the same pack twice is one pack); a picture that cannot be made while the file is written stops the whole export,
    with "Nothing to pack yet…", and deletes the half file, rather than leaving a room out.
17. NOT CLOSED — a room that holds pictures taken in from a pack AND pictures of the phone's own exports the packs sent
    back and none of its own, as §40's room export does; a project pack inherits that.
18. NOT CLOSED — the import unzips the whole file into the app's private cache before it files anything, so a 256 MiB
    pack needs that much free room, and more while it files its copies (the folder is removed afterwards, as §40's
    is). How a phone with little storage answers was not tried, nor the size limits of WhatsApp and of the share sheet:
    a pack past them has to go another way.
19. NOT CLOSED — for a new project the catalogue row is added AFTER the photos are filed (the room pack's path does it
    before). A pack whose import failed part way leaves what it filed, and imported again it picks up where it
    stopped, because what is filed is "already here"; if the phone is stopped between the photos and the row, a
    second import finds the captures, calls the project "here" and adds no row.
20. NOT CLOSED — a signed-in phone queues an imported photo like any single photo, and a pack sent back can queue an
    upload for a room that is already queued, as in §40; with a client pack that can be many photos at once. Whether a
    pack from outside should reach S5 at all is his to turn round, and S5's reading of `scope` and `rooms` is not
    checked.
21. NOT CLOSED — the client chip stands only on a project's rooms screen and only when the client has more than one
    project; there is no "all my projects" pack, and a client whose projects are on another phone cannot be packed from
    this one.

**Tests and pins.** 2,110 tests before, 2,152 after, 0 failed, 0 skipped (`:pano:cleanTest :pano:test`, 141 suites
before, 143 after). New: `RoomPackManyTest` (35) — a project and a client pack written and opened again, a room
pack's manifest unchanged and a 0.3.404 pack still opening, a newer version, a bad scope, no rooms, a repeated pack id
or picture name, a missing picture and an unnamed one, the zip rules, the limits written down (601 entries, 120 rooms,
600 pictures, a room's 40, the manifest's 8 MiB against a room pack's 2 MiB, 256 MiB against 48), the raise given only
after the manifest and only to a version this phone reads, `TooBig`, `fits`, `assemble`, the planner's already-here
and merge-into-origin steps, the banners, and a conflict kept and counted; `RoomPackManyAppPinsTest` (7) — the `:app`
side read as source: the two chips and their order, `MainActivity.exportMany` (no sync, no server call, no
`MediaStore`), `RoomPackIo.exportMany` and `bringMany`, `PlanExport.keepStream`, `Snapshot.projectsOfClient`. No
existing pin was edited; §40's 32 safety tests and 14 app pins still hold. The literal ratchet holds.

**Not tried on a phone, and not compiled here.** Every `:app` change — `PlanExport.keepStream`,
`RoomPackIo.exportMany` and `bringMany`, `MainActivity.exportMany` and the two chip handles, `RoomsScreen`'s two chips
and `Snapshot.projectsOfClient`. `:app:compileDebugKotlin` cannot run here (no Android SDK); CI's `android-app.yml`
builds it. The pure part — `RoomPack` in `:pano`: the file, its limits, the planner, the banner — runs under the unit
tests, not on a phone. How two more chips sit on a 360 dp phone, and whether a pack of hundreds of pictures is written
and read in reasonable time without running short of memory, was not tried. If the chips crowd the room's screen, the
fallback is a row of their own under the crumb rail.

**Build note for Amit:** ten places to test, and §40's nine stand beside them. (1) Open a project's rooms screen: after
the site chip stand `Export project pack` and, when the client has more than one project, `Export client pack`. (2)
Tap `Export project pack`: "Making the pack…", then the share sheet with `<project>_project_pack.mcftpack`; a project
with nothing finished says "Nothing to pack yet. …". (3) On a second phone with no sign-in, tap that file in WhatsApp
or email, or use `Import pack` in the drawer: "Pack imported — new projects: 1, new rooms: n, photos added: m, already
here: 0", and the project stands under the pack's client name in `Main site` with its rooms, marks locked and blank.
(4) The same file again: "This pack is already on this phone.". (5) Fill a figure and a note on the second phone,
`Export project pack` there, and import it on Amit's phone: a figure he already had is not overwritten, and the banner
counts "Pack merged — figures and notes filled in: …, marks added: …, kept as they were: …"; nothing is asked. (6) A
room that holds a single photo: it travels in the pack, and on a phone that already has it, it is "already here".
(7) `Export client pack` for a client with two projects: both come in, each by the rule of item 8. (8) A project pack of
a project the phone does not have, under a client the phone does not have: the client and the project both appear. (9)
`Import pack` of a ROOM pack, and of a 0.3.404 pack, still behave as §40 says (a `(pack)` copy for a room of the same
name); a project pack on a phone of the older build says it is not a Mallet Crafts photo pack. (10) Signed in to S5: an
imported photo is synced as any single photo is — that is not new, and the build does not hide it.

## 42. Survey prep stands between the system bars on Android 15 and later (21 Dec 2026)

Written 21 Dec 2026 (IST) with the fix it describes. **Phone side only; `:app` not yet compiled** (CI compiles
it). One commit on `batch-next` after `b92d3cb` (the prod copy to Play), for a phone-only Play build of its own, with
no S5 QUOTE slice. Nothing is sent differently, and no text is new.

**The fault.** It reached this fix through the coordinating chat, which recorded it from a tester's newer phone —
Android 15 or 16, on the Play build it names as 0.3.409: in survey prep's 2 · Mark the bottom toolbar (**+**, Undo,
Redo, Tools, Delete) lay under the system navigation bar and could be neither seen nor tapped. That is the chat's
record, not a phone or a screenshot seen here. Amit's Mi A3 (Android 10, 360 × 780 dp) has not shown it in any of his
phone tests.

**The cause, read in source and not run.** Survey prep is the one raw `Dialog` of `:app`, full size
(`usePlatformDefaultWidth = false`). Compose UI 1.7 measures such a dialog's content against `Configuration`'s
`screenWidthDp` × `screenHeightDp` and asks the window for exactly the size the content took. From API 35, for an app
that targets 35 or later (this one targets 36), those two figures count the status bar, the navigation bar and the
cutout IN. The dialog's window is a floating one, and Android 15 and 16 (`PhoneWindow.generateLayout`,
`WindowLayout.computeFrames`) still lay a floating window out BETWEEN the bars and cut one that asks for more down to
that frame, while its content is laid out at the size asked for, from the window's top. So the foot of the screen, as
tall as the two bars together, fell outside the window — and the foot is the 52 dp toolbar. It is NOT a window lying
under the bars that wants an inset padding, which is how the study before this fix read it: this window stands clear
of the bars and is told of no bar insets, so `systemBarsPadding()` inside it would pad by nothing.

**The fix.** `SurveyPrepScreen.kt`: the dialog's root `Surface` takes `inBars` in front of its `fillMaxSize()` — a
`Modifier.sizeIn` that holds the root to the window's bounds less the status bar, the navigation bar and the cutout
(`WindowManager.currentWindowMetrics`), worked out only from API 35. Below that it is the empty `Modifier`, so the
Mi A3 runs the code it ran before. Everything drawn inside the dialog — Lines, Mark, 360, the Plan, Room size, the
export's preview — takes it from the root.

**The sweep.** Four pages are drawn straight in the app's own window with no `Scaffold`, and that window does lie
under the bars from Android 15: the search page (`HomeScreens.kt`), the face viewer (`CaptureScreens.kt`), the album's
viewer (`AlbumScreen.kt`) and the album's camera (`AlbumCamera.kt`, in front of its `imePadding()`). Each gets
`systemBarsPadding()` after its own background, as `FacePrepScreen` and `PublicSigninUi` already have; where the
window is already inside the bars, the Mi A3, it pads by nothing. Left as they are: `FacePrepScreen` and
`PublicSigninUi` (they pad already); every `Scaffold` page (its material3 top and bottom bars take the bars, its
content takes the Scaffold's padding, and no page overrides the Scaffold's insets); the sheets, alert dialogs, menus
and the one popup (the library's own windows, none of them sized by this app to the whole screen); `TourOverlay` (a
scrim over the whole window, and the tours are on hold); and everything inside survey prep's dialog, which takes the
fix from its root.

**Claude's choices — every numbered item below is Claude's choice, and Amit's to turn round.**

1. A SIZE, NOT A PADDING, and only from API 35 — in the one place the cause is. Nothing is measured after the fact,
   and no window is resized by hand.
2. NO NEWER COMPOSE. Whether a later Compose sizes such a dialog right was not read; no library is moved in a fix
   that cannot be compiled here.
3. NO `decorFitsSystemWindows = false` ON THE DIALOG. Compose's own note on it says the dialog's keyboard mode then
   becomes adjust-resize and, on Android 11 and earlier, its window stops being a floating one — the keyboard
   behaviour of §31 on the Mi A3 would change.
4. NOTHING FOR THE KEYBOARD. The keyboard is left out of the sum and no `imePadding()` is added: §31 stands as it is.
5. NO SHARED HELPER. There is one `Dialog`; the four pages use the library's own `systemBarsPadding()`.
6. THE BARS ONLY ON THE FOUR PAGES, NOT THE CUTOUT. `displayCutoutPadding()` and `safeDrawingPadding()` are not used:
   below Android 11 the cutout is not taken off with the bars and would add the notch's height on a Mi A3, and
   `safeDrawing` counts the keyboard too. A cutout at the side in landscape is therefore not kept clear on those
   pages, as on `FacePrepScreen` and `PublicSigninUi` today; the dialog's sum does take the cutout off.
7. THE ALBUM'S TWO PAGES ARE FIXED TOO, though site progress is behind its flag: the code is kept, so it is kept right.
8. WORKED OUT ONCE FOR A CONFIGURATION (`remember(conf, dens)`). A turn of the phone or a change of navigation mode
   makes the activity again; a bar that changed without one would be seen when the screen is next opened.
9. THE PADDING STANDS AFTER THE BACKGROUND, so a page's colour still fills the window under the bars.

**Read, and taken from memory.** Read: Compose UI's `AndroidDialog.android.kt` of the 1.7 line (the multiplatform
fork's tag `v1.7.3`, not the 1.7.6 artifact itself, which is not on this machine), and AOSP's `PhoneWindow.java` and
`WindowLayout.java` at `android15-release` and `android16-release`, `ViewRootImpl.java` at `android15-release`. From
memory, not read again: Android 15's change to `Configuration.screenWidthDp` and `screenHeightDp`; the platform's
Material dialog theme (floating, adjust-pan), which is where §31's "Android's own pan" comes from; material3 1.3.1's
`Scaffold`, bars and sheets; and, below Android 11, `systemBarsPadding()` reading nothing where the decor has taken
the bars while the cutout is still read whole (item 6).

**Tests and pins.** 2,152 tests before, 2,154 after, 0 failed, 0 skipped (`:pano:cleanTest :pano:test`, 143 suites
before and after). New: two source pins in `CaptureFilingTest` — the dialog's clamp and its root (API 35 and no lower,
the bars and the cutout, a size and not a padding, nothing of the keyboard's), and the four pages' padding after their
background. No existing pin was edited. The literal ratchet holds.

**Not tried on a phone, and not compiled here.** Every `:app` change above; `:app:compileDebugKotlin` cannot run here
(no Android SDK), CI's `android-app.yml` builds it. No Android 15 or 16 phone was at hand: three-button and gesture
navigation, landscape, a cutout and split screen are untried, and a maker's own Android may lay a dialog out otherwise
than AOSP does. Should a phone lay the dialog's window under the bars after all, the size still lifts the toolbar
clear of most or all of the navigation bar, the window standing centred. To watch for there: the strips over the bars,
outside the dialog's window, show the dimmed screen behind; the status bar's icons over a light page; and
`MarkSheet`'s half rest still takes its cap from `Configuration`'s height, so the panel rests a little higher on
Android 15 — not the fault reported, not changed.

**Build note for Amit:** five places to test. On a phone with Android 15 or later, the tester's: (1) a room's survey
prep, 2 · Mark — the toolbar with **+** stands above the navigation buttons; (2) the same in 1 · Lines, 3 · 360 and
the Plan; (3) a figure typed in Room size and in the Capture 360 sheet — the box stays in view (§31); (4) the search
page and a face's viewer keep clear of the status bar and the navigation buttons. On the Mi A3: (5) all of it looks as
it did.
