package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.i18n.Tx

/**
 * AIM AND FIRE, THE TWO BUTTONS ON THE PHOTO (Amit, 4 Dec 2026: "only laser meter own button is used currently to
 * record measurements. I want D2 fire laser meter as well to record measurements on selected mark line. can we have a
 * button named AIM so that when i click it, laser beam will continue to come out of meter so that easy to focus and
 * then fire button will record the measurement"; DESIGN-imagemeter §28).
 *
 *  - THEY FLOAT ON THE PHOTO, LOWER RIGHT, lifted above the bottom toolbar and above the note line, away from Undo and
 *    Delete: a control that fires something never sits beside a control pressed often (Amit, 16 Nov 2026: "navigation
 *    button and D2 aer very close where d2 get accidentally fired" -- which is why the on-screen D2 left the bar).
 *  - THEY STAND ONLY WHERE A READING WOULD LAND ([shown]): the meter connected and a figure gold to take it -- the
 *    very rule a press of the meter's own button lands by ([Landing.target]). With the keypad up they are gone (a
 *    reading that lands then shuts the keypad and drops what was typed: [Landing.after]), and so they are while the
 *    toolbar's second row, the + strip, a sheet, the ⋮ menu or Fine move's pad is open: hidden, not moved.
 *  - AIM keeps the beam on and shows LIT while it is; a second tap turns the beam off. FIRE asks the meter to shoot;
 *    the reading comes back the way one from the meter's own button does and lands by [Landing.route] -- FIRE stores
 *    nothing itself.
 *  - AIM IS NEVER LEFT LIT ([on]): FIRE, a reading that arrives (from either button), a reading refused, the link
 *    dropping, the buttons going, and [BEAM_MS] with nothing shot each put it out.
 *
 * Pure: the screen (compiled only by CI) holds one `lit`, hands every event here and does what the [Step] says.
 */
object AimFire {

    /** AIM's side, dp: a finger's target, and the smaller of the two. */
    const val AIM_DP = 56

    /** FIRE's side, dp: the gold one, and the larger. */
    const val FIRE_DP = 64

    /** Between the two, dp: enough that a finger on AIM is not on FIRE. */
    const val GAP_DP = 12

    /** From the photo's right edge, dp. */
    const val END_DP = 12

    /** From the photo's foot, dp: clear of the note line and the undo line that stand there (8 + 48 + 6 + 30), and so a
     *  full row of space above the toolbar's Delete. */
    const val LIFT_DP = 96

    /** How long AIM stays lit with nothing shot, ms: then the beam is put out and AIM with it, so the screen never
     *  says "on" for a beam the meter has let go, and a meter left on a sill is not left shining. */
    const val BEAM_MS = 60_000L

    /** What the two buttons say: AIM, FIRE. */
    fun aim(tx: Tx): String = tx.sp_laser_aim
    fun fire(tx: Tx): String = tx.sp_laser_fire

    /**
     * WHETHER AIM AND FIRE STAND ON THE PHOTO: the meter is connected ([link] READY), a figure is gold to take the
     * reading ([Landing.target] of [sc] and [st] -- 2 · Mark, at Survey), the keypad is down ([keypad] false) and
     * nothing is open over the photo's foot ([covered]: the toolbar's second row, the + strip, a sheet, the ⋮ menu,
     * Fine move's pad).
     */
    fun shown(link: LaserChip.Link, sc: Pick.Scene, st: Pick.State, keypad: Boolean, covered: Boolean): Boolean =
        LaserChip.ready(link) && !keypad && !covered && Landing.target(sc, st) != null

    /** What can happen to AIM. */
    enum class Event {
        /** AIM tapped. */
        AIM,
        /** FIRE tapped. */
        FIRE,
        /** A reading arrived -- from FIRE or from the meter's own button -- wherever it then went. */
        READING,
        /** The meter answered with something that is not a metric length: refused, said, not stored. */
        REFUSED,
        /** The link is no longer ready. */
        LINK_LOST,
        /** The two buttons are no longer on the photo ([shown] turned false). */
        HIDDEN,
        /** [BEAM_MS] passed with AIM lit and nothing shot. */
        TIMED_OUT,
    }

    /** What the screen sends the meter. */
    enum class Send {
        /** Nothing. */
        NONE,
        /** Laser on: DistoClient.laser(true). */
        BEAM_ON,
        /** Laser off: DistoClient.laser(false). */
        BEAM_OFF,
        /** Shoot: DistoClient.measure(). */
        MEASURE,
    }

    /** AIM after an event ([lit]), and what is sent to the meter ([send]). */
    data class Step(val lit: Boolean, val send: Send)

    /**
     * WHAT AN EVENT DOES, with AIM [lit] before it:
     *  - AIM tapped: unlit -> lit, beam on; lit -> unlit, beam off.
     *  - FIRE tapped: the meter is asked to shoot, and AIM goes out AT ONCE -- the shot uses the beam up, and a shot
     *    that brings nothing back must not leave AIM lit.
     *  - a reading arrived, or one was refused: AIM out, nothing sent (the meter put its own beam out when it shot).
     *  - the link dropped: AIM out, nothing sent -- there is nobody to send to.
     *  - the buttons went, or the time ran out: AIM out, and IF IT WAS LIT the beam is put out, so the screen and the
     *    meter agree; unlit, nothing is sent.
     */
    fun on(lit: Boolean, e: Event): Step = when (e) {
        Event.AIM -> if (lit) Step(false, Send.BEAM_OFF) else Step(true, Send.BEAM_ON)
        Event.FIRE -> Step(false, Send.MEASURE)
        Event.READING, Event.REFUSED, Event.LINK_LOST -> Step(false, Send.NONE)
        Event.HIDDEN, Event.TIMED_OUT -> Step(false, if (lit) Send.BEAM_OFF else Send.NONE)
    }
}
