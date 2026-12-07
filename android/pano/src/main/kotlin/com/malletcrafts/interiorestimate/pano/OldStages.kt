package com.malletcrafts.interiorestimate.pano

/**
 * THE OLD PROJECT STAGES ARE HIDDEN WHILE LAYERS ARE ON (port 63, 7 Dec 2026; Amit, 7 Dec 2026, on 0.3.374, the first
 * build with the layers: "the earlier project stages like survey, whish list till revisions  etc should be
 * discontinued as its of no use and it will confuse users. but layers is what the new thing should be available to
 * end user"). His four answers of the same day: "Both, phone first" -- this is the phone, S5's /projects page is the
 * next slice; "Hide, code kept" -- nothing is deleted and the Layers switch decides; the project's 12-service Wish
 * list: "Hide it too"; Approve the estimate and its scope: "Hide with site progress".
 *
 * WHAT IS NOT DRAWN while [Features.LAYERS] is on, each at its entry in MainActivity:
 *  - the stage at the head of a project row's second line on a site's list of projects -- "Quote · Survey …",
 *    "Quote · not read yet", "Quote · not on S5 yet" ([shown]: the row is handed no line, so it reads the job type
 *    and the dates);
 *  - on a project's Rooms screen the stage line with its six pips and "since … on S5"; the phase strip under it --
 *    the five phases, SURVEY COVERAGE, IN REVISION, Approve the estimate, the move-back question; and, at Client
 *    approved, the quote view with its APPROVED SCOPE row and the scope sheet both open ([shown]). NOTHING STANDS IN
 *    THEIR PLACE: the chips are the first thing under the top bar, and where a room stands is said by the room's own
 *    Freeze ([RoomFreeze]);
 *  - the project's `Wish list N/12` chip, and with it the 12-service Wish list, which nothing else opens
 *    ([wishChip]). That list is NOT the Wish-list layer of a photo ([Layers.WISH]), which is the new thing and stays.
 *
 * AND ONE THING IS ALWAYS DRAWN: the Rooms screen's Capture 360 ([capture]). The phases hid it from Wish list to
 * Revisions ([PhaseTools.Tool.CAPTURE]); with no phase for a project to be in, a room is shot whenever somebody
 * stands in it, and what may be marked on it is the layers' own rule ([Layers.gate]).
 *
 * WHAT IS KEPT, UNSEEN: every screen, rule and text of the stages -- compiled on every build, and back whole with the
 * ONE line [Features.LAYERS] = false; the stage S5 stores, which the phone no longer moves and does not migrate; the
 * phone's read of it (S5's list GET, which carries the site and the client names too); and the Wish list's own sync,
 * so what was typed there stays stored and sent. NOTHING THE PHONE SENDS BY ITSELF CHANGES: a stage move, the Approve
 * and the approved scope were taps on what is no longer drawn.
 *
 * NO SWITCH OF ITS OWN ("Hide, code kept": the Layers switch decides): every rule here takes [Features.LAYERS] as the
 * default of its last parameter, so both sides stay tested whichever way the switch stands, and MainActivity asks
 * them with no answer of its own (OldStagesTest pins every entry, and that nothing else opens what they hide).
 *
 * OWED BY THE BUILD THAT BRINGS SITE PROGRESS BACK: approving is a stage move today, so with the stages unseen nothing
 * on the phone approves an estimate. "Client approved" then needs a trigger that does not rest on a stage -- the
 * frozen estimate (E1, E2 …, [RoomFreeze]) is the candidate -- and a way in of its own.
 */
object OldStages {

    /**
     * Are the old project stages drawn at all -- the stage on a project's row, the stage line and the strip under it,
     * the quote view and the scope sheet? Only with layers off.
     */
    fun shown(layers: Boolean = Features.LAYERS): Boolean = !layers

    /**
     * Is the project's `Wish list N/12` chip drawn, for a project whose stage is [stageIdx] ([WishList.stageIndex];
     * null: not read, or not on S5)? Never with layers on; with them off, wherever the stage shows it
     * ([WishList.chipShown]: everywhere but Survey).
     */
    fun wishChip(stageIdx: Int?, layers: Boolean = Features.LAYERS): Boolean = shown(layers) && WishList.chipShown(stageIdx)

    /**
     * Is the Rooms screen's Capture 360 drawn, for a project whose stage is [stage] ([PhaseTools.stageOf]: Survey for
     * one only on this phone, null while unread)? Always with layers on; with them off, in a phase that captures
     * ([PhaseTools.can]: Survey, unread, and Client approved again).
     */
    fun capture(stage: Int?, layers: Boolean = Features.LAYERS): Boolean = layers || PhaseTools.can(PhaseTools.Tool.CAPTURE, stage)
}
