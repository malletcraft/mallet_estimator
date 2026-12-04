package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.math.abs

/**
 * THE UNIT OF THE FIGURES ON THE PHOTO (Amit, 4 Dec 2026: "default measurements are mm. need a simple toggle button
 * which will show measurements in plain inches and by 1/8 accuracy instead of mm. no need to show mm as unit on line
 * as its understood. only inches unit should be shown like \" when toggled"; DESIGN-imagemeter §28).
 *
 *  - MM IS THE DEFAULT, AND ITS FIGURE IS THE NUMBER ALONE, as it has been since §21 P4: `1203`.
 *  - TOGGLED, a READ figure on the photo is PLAIN INCHES TO THE NEAREST EIGHTH, with the inch mark and no feet:
 *    `47 3/8"`, `47 1/2"`, `47"`, `3/8"`, `0"` ([inches]). The fraction is reduced; a whole inch carries none.
 *  - IT IS HOW A FIGURE IS WRITTEN ON THE PHOTO AND NOTHING ELSE. What a reading is stored as, what is sent to S5,
 *    what the keypad takes and shows, and every saved picture and export stay mm: the inch text is made from the
 *    stored mm at the moment it is drawn, and nothing reads it back. A figure nobody read is not converted -- it stays
 *    blank, or `?` on the picked mark (§18): an inch text is never an estimate.
 *
 * Pure, so the rounding and every boundary are tested here; the screen (compiled only by CI) keeps one remembered
 * switch ([PREF_KEY]) and hands it to the drawing.
 */
object PhotoUnit {

    /** One inch, in mm: exact. */
    const val MM_PER_INCH = 25.4

    /** The inch mark, written straight after the figure. */
    const val INCH_MARK = "\"" // text:value the inch mark, the same in every language

    /** What the switch in the top bar reads: the unit the photo's figures are in now. Unit symbols, as on the tape. */
    const val MM = "mm" // text:value unit
    const val IN = "in" // text:value unit

    /** The switch is remembered across app starts under this key of the phone's `capture` preferences. NOT the old
     *  annotator's `imperial` (feet and inches, on by default): this one is off until he turns it on. */
    const val PREF_KEY = "photo_inch" // text:value a preference's key, never shown

    /** The switch is as wide as the laser chip beside it, dp. */
    const val WIDTH_DP = 44

    /** What the switch reads. */
    fun label(inch: Boolean): String = if (inch) IN else MM

    /** What the switch is read out as: the unit the photo's figures are in. */
    fun said(tx: Tx, inch: Boolean): String = if (inch) tx.sp_unit_aria_inches else tx.sp_unit_aria_mm

    /** [mm] in eighths of an inch, to the nearest. */
    fun eighths(mm: Double): Long = Math.round(abs(mm) / MM_PER_INCH * 8)

    /**
     * [mm] AS PLAIN INCHES TO THE NEAREST EIGHTH: `47 3/8"`, `47 1/2"`, `47"`, `3/8"`, `0"`. No feet, no decimals; the
     * fraction reduced (2/8 is 1/4, 4/8 is 1/2, 6/8 is 3/4); less than an inch is the fraction alone; what rounds to
     * nothing is `0"`. A length is never negative; one that is keeps its sign rather than lose it.
     */
    fun inches(mm: Double): String {
        val e = eighths(mm)
        val whole = e / 8
        val frac = when (val r = (e % 8).toInt()) {
            0 -> ""
            4 -> "1/2" // text:value a fraction of an inch
            2, 6 -> "${r / 2}/4" // text:value a fraction of an inch
            else -> "$r/8" // text:value a fraction of an inch
        }
        val body = when {
            frac.isEmpty() -> whole.toString()
            whole == 0L -> frac
            else -> "$whole $frac" // text:value whole inches and the fraction
        }
        return (if (mm < 0 && e != 0L) "-" else "") + body + INCH_MARK
    }

    /** A READ figure as the photo writes it: [mmText] -- the mm figure exactly as it has always been rounded there --
     *  or, with the switch on, [inches] of the stored [mm]. */
    fun figure(mm: Double, inch: Boolean, mmText: String): String = if (inch) inches(mm) else mmText
}
