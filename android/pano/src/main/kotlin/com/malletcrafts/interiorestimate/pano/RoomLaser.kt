package com.malletcrafts.interiorestimate.pano

/**
 * THE LASER FOR THE ROOM'S SIZE (Amit, 13 Dec 2026: "room measurements can be keyed in only manually . i need
 * laser  meter for it as well"; his answer on the pictures, 13 Dec 2026: "Photo + laser, one build";
 * DESIGN-imagemeter §30).
 *
 * The room's Height, Length and Width are typed in two sheets -- the Capture 360 sheet (Height, Length, Width) and
 * survey prep's "Room size · mm" (L, W, H); each keeps its order. With the D2 linked, the meter's OWN button fills them,
 * one box at a time; nothing on either sheet fires the meter.
 *  - CAPTURE 360: the first BLANK box in the sheet's order is gold ([gold]); a reading goes there and the gold moves on
 *    to the next blank box. With no blank box nothing is gold, so a stray press cannot change a figure unseen. A tap on
 *    a box makes it the gold one: a reading then REPLACES what it holds.
 *  - ROOM SIZE · MM: its boxes are never blank, so it opens with the first box ringed; each reading replaces the ringed
 *    box and the ring moves on ([next]), then rests. Nothing changes in the room until Apply.
 *  - A reading is whole mm, written as it came ([text]) -- never cut to the five digits a typed box takes. One outside a
 *    box's range lands and is shown as wrong, as a typed one is ([wrong]), never changed. The boxes stay mm.
 *  - The hand feels it as a reading on the photo ([felt]): the tick of a landed figure, the double tick of one that
 *    lands and fails its check, the long buzz of a reading with no box to go to.
 *
 * Pure, so the order and the replacing are tested here; the sheets (compiled only by CI) hold the link, the boxes and
 * the focus. Not through Landing and Pick: those belong to the marks of a photo.
 */
object RoomLaser {

    /** A reading as a box's text: the whole mm, every digit. */
    fun text(mm: Int): String = mm.toString()

    /**
     * THE GOLD BOX OF THE CAPTURE 360 SHEET, by its place in the sheet's order (0 Height, 1 Length, 2 Width), or none:
     * none without the link; else the box tapped last, while it holds the focus; else the first blank box.
     */
    fun gold(texts: List<String>, linked: Boolean, tapped: Int?): Int? = when {
        !linked -> null
        tapped != null -> tapped
        else -> texts.indexOfFirst { it.isBlank() }.takeIf { it >= 0 }
    }

    /** WHERE THE RING OF "ROOM SIZE · MM" MOVES after a reading lands in box [box] (0 L, 1 W, 2 H): the next box, and
     *  after the third none -- it rests. */
    fun next(box: Int): Int? = (box + 1).takeIf { it < 3 }

    /** A reading the size sheet shows as wrong: outside the room sizes believed (SurveyPrep.valid, 300 to 30000 mm). */
    fun wrong(mm: Int): Boolean = !SurveyPrep.valid(mm.toDouble())

    /** What the hand feels as a reading arrives: no box to go to, it is thrown away; it landed and [ok], the tick; it
     *  landed and fails the box's check, the double tick. */
    fun felt(box: Int?, ok: Boolean): Landing.Haptic = when {
        box == null -> Landing.Haptic.LONG
        ok -> Landing.Haptic.TICK
        else -> Landing.Haptic.DOUBLE
    }
}
