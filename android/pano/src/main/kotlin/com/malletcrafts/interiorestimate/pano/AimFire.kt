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
 *  - ONE READING PER FIRE, AND AIM WAITS FOR IT ([State.FIRING]; the review of 4 Dec 2026): from a FIRE tap until its
 *    reading comes back the buttons still stand, and a second FIRE tap must not shoot again -- its reading would land
 *    on the NEXT figure -- nor may an AIM tap turn the beam on, for the reading that then arrives would put AIM out
 *    over a beam still shining. So while a shot is in flight neither tap sends anything. The flight ends with the
 *    reading, a refusal, the link dropping, the buttons going, or [FIRE_MS] with nothing back.
 *  - LEAVING THE SCREEN WITH AIM LIT puts the beam out ([beamOn]): the one laser command that does not leave through
 *    [on], because the screen is gone before an event could be handed here (DistoClient.stop(beamOff)).
 *
 * Pure: the screen (compiled only by CI) holds one [State], hands every event here and does what the [Step] says.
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

    /** How long a FIRE waits for its reading, ms: the meter answers a shot within a second or two, a hard target a
     *  little later; after this the shot is taken as lost and FIRE and AIM answer a tap again, so a reading that never
     *  comes -- the meter asleep, the command dropped -- does not leave the two buttons dead. */
    const val FIRE_MS = 4_000L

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

    /** Where the two buttons are: the ONE value the screen holds. There is no fourth state -- AIM cannot be lit while
     *  a shot is in flight, because FIRE puts it out and an AIM tap in flight is ignored. */
    enum class State {
        /** AIM unlit, nothing asked of the meter that has not been answered. */
        IDLE,
        /** AIM lit: the beam was asked on, and nothing has shot since. */
        LIT,
        /** FIRE was tapped and its reading has not come back: AIM is out, FIRE is drawn dimmed, and a tap on either
         *  sends nothing. */
        FIRING,
    }

    /** What can happen to the two buttons. */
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
        /** [FIRE_MS] passed with a shot in flight and nothing back. */
        FIRE_TIMED_OUT,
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

    /** The buttons after an event ([state]), and what is sent to the meter ([send]). */
    data class Step(val state: State, val send: Send)

    /**
     * WHAT AN EVENT DOES, with the buttons at [st] before it:
     *  - AIM tapped: unlit -> lit, beam on; lit -> unlit, beam off. WITH A SHOT IN FLIGHT: nothing -- nothing sent,
     *    nothing changed. (Lit then, the reading on its way would put AIM out and leave the beam on.)
     *  - FIRE tapped: the meter is asked to shoot, AIM goes out AT ONCE -- the shot uses the beam up, and a shot that
     *    brings nothing back must not leave AIM lit -- and the shot is IN FLIGHT. WITH A SHOT IN FLIGHT: nothing --
     *    one FIRE, one reading; a second command's reading would land on the next figure.
     *  - a reading arrived, or one was refused: AIM out and the flight over, nothing sent (the meter put its own beam
     *    out when it shot).
     *  - the link dropped: AIM out and the flight over, nothing sent -- there is nobody to send to.
     *  - the buttons went: AIM out and the flight over, and IF AIM WAS LIT the beam is put out, so the screen and the
     *    meter agree; otherwise nothing is sent.
     *  - [BEAM_MS] ran out: lit, AIM out and the beam put out; otherwise nothing -- it is the beam's clock, and never
     *    ends a flight.
     *  - [FIRE_MS] ran out: in flight, the flight is over, nothing sent; otherwise nothing -- it is the shot's clock,
     *    and never puts a beam out.
     */
    fun on(st: State, e: Event): Step = when (e) {
        Event.AIM -> when (st) {
            State.IDLE -> Step(State.LIT, Send.BEAM_ON)
            State.LIT -> Step(State.IDLE, Send.BEAM_OFF)
            State.FIRING -> Step(State.FIRING, Send.NONE)
        }
        Event.FIRE -> if (st == State.FIRING) Step(State.FIRING, Send.NONE) else Step(State.FIRING, Send.MEASURE)
        Event.READING, Event.REFUSED, Event.LINK_LOST -> Step(State.IDLE, Send.NONE)
        Event.HIDDEN -> Step(State.IDLE, if (st == State.LIT) Send.BEAM_OFF else Send.NONE)
        Event.TIMED_OUT -> if (st == State.LIT) Step(State.IDLE, Send.BEAM_OFF) else Step(st, Send.NONE)
        Event.FIRE_TIMED_OUT -> if (st == State.FIRING) Step(State.IDLE, Send.NONE) else Step(st, Send.NONE)
    }

    /** Whether the meter's beam is on BY OUR ASKING at [st]: AIM lit, and only then (a shot in flight has used the
     *  beam up). Asked when the screen is left: true, the beam is put out before the link is let go. */
    fun beamOn(st: State): Boolean = st == State.LIT
}
