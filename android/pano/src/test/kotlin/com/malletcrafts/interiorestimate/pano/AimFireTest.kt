package com.malletcrafts.interiorestimate.pano

import com.malletcrafts.interiorestimate.pano.AimFire.Event
import com.malletcrafts.interiorestimate.pano.AimFire.Send
import com.malletcrafts.interiorestimate.pano.AimFire.Step
import com.malletcrafts.interiorestimate.pano.Pick.State
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * AIM AND FIRE (Amit, 4 Dec 2026: "I want D2 fire laser meter as well to record measurements on selected mark line.
 * can we have a button named AIM so that when i click it, laser beam will continue to come out of meter so that easy
 * to focus and then fire button will record the measurement"; DESIGN-imagemeter §28).
 *
 * Held here, because the screen is compiled only by CI: WHEN the two buttons stand -- exactly where a press of the
 * meter's own button would land a reading, the keypad down and nothing open over the photo's foot -- and WHAT THE
 * BUTTONS BECOME on every event, so AIM is never left lit, ONE FIRE SENDS ONE SHOT and AIM WAITS FOR ITS READING (the
 * review of 4 Dec 2026: a double tap on FIRE sent two measure commands, the second reading landing on the next figure;
 * AIM tapped between FIRE and its reading left the beam on with AIM unlit). The synthetic room of LandingTest.
 *
 * (Test names are plain ASCII: MeasureWalkTest's header says why.)
 */
class AimFireTest {

    private val W = 2678.0; private val H = 2677.0; private val L = 3319.0
    private fun ab(s: String): DoubleArray = SurveyPrep.size(s, L, W, H)
    private val SURVEY = PhaseTools.SURVEY
    private val D1 = "id-front-D1"
    private val READY = LaserChip.Link.READY

    private fun wall(): SurveyPrep.Prep {
        val p = SurveyPrep.fresh(L, W, H)
        p.surface("front").marks.add(SurveyPrep.Mark(D1, "D", "FD1", 300.0, 1200.0, 0.0, 2100.0, emptyMap()))
        return p
    }
    private fun sc(p: SurveyPrep.Prep, stage: Int? = SURVEY, step: String = StepRoute.MARK) = Pick.Scene(p, stage, step, ::ab)
    private val gold = State(D1, true, "FD1.w")

    // ------------------------------------------------------------------ when they stand

    @Test fun `they stand when the meter is connected and a figure is gold to take the reading - and only then`() {
        val p = wall()
        assertTrue(AimFire.shown(READY, sc(p), gold, keypad = false, covered = false))
        assertTrue(AimFire.shown(READY, sc(p, null), gold, false, false), "a stage not read yet keys readings as Survey does")
        // the meter not connected: off, scanning, connecting
        for (link in LaserChip.Link.values().filter { it != READY }) assertFalse(AimFire.shown(link, sc(p), gold, false, false), "$link")
        // nothing gold: nothing picked, a mark picked with no figure chosen, a figure that is no figure of the room
        for (st in listOf(Pick.NONE, State(D1, true, null), State(D1, false, "FD1.zz"), State(D1, false, "FZ9.w"))) assertFalse(AimFire.shown(READY, sc(p), st, false, false), "$st")
    }

    @Test fun `with the keypad up they are gone - a reading then would drop the typed digits - and so they are under anything open at the photo's foot`() {
        val p = wall()
        assertFalse(AimFire.shown(READY, sc(p), gold, keypad = true, covered = false))
        assertFalse(AimFire.shown(READY, sc(p), gold, keypad = false, covered = true))
        assertFalse(AimFire.shown(READY, sc(p), gold, keypad = true, covered = true))
        // why the keypad hides them: a reading that lands while it is up shuts it and drops what was typed
        assertEquals(Pick.Pad.SHUT_DROP, Landing.after(sc(p), gold, "FD1.w", busy = false).pad)
    }

    @Test fun `they stand nowhere a reading is refused - not on the 360, not in 1 Lines, not after Survey`() {
        val p = wall()
        for (step in StepRoute.ROUTE) for (stage in listOf<Int?>(null, 0, 1, 2, 3, 4, 5)) {
            val lands = Landing.route(null, sc(p, stage, step), gold, 898, 0L) is Landing.Route.Gold
            assertEquals(lands, AimFire.shown(READY, sc(p, stage, step), gold, false, false), "$step at $stage")
            assertEquals(lands, step == StepRoute.MARK && MeasureFlow.canRead(stage), "$step at $stage: 2 Mark, at Survey")
        }
    }

    @Test fun `the figure they would fire onto is the one a press of the meter's own button lands on - one landing rule`() {
        val p = wall()
        for (st in listOf(gold, State(D1, false, "FD1.h"), Pick.NONE, State(D1, true, null), State(D1, false, "FD1.zz")))
            for (step in StepRoute.ROUTE) for (stage in listOf<Int?>(null, SURVEY, 3)) {
                val scene = sc(p, stage, step); val r = Landing.route(null, scene, st, 898, 0L); val t = Landing.target(scene, st)
                if (r is Landing.Route.Gold) assertEquals(r.code, t, "$st $step $stage") else { assertIs<Landing.Route.Refused>(r); assertNull(t, "$st $step $stage") }
            }
        assertEquals("FD1.w", Landing.target(sc(p), gold))
        // our lock holds a mark's position, not its figures: a locked mark's figure still takes a reading, so they stand
        assertEquals(true, SurveyPrepEdit.setLocked(p, D1, true)); assertTrue(AimFire.shown(READY, sc(p), gold, false, false))
    }

    // ------------------------------------------------------------------ what the buttons become

    private val IDLE = AimFire.State.IDLE; private val LIT = AimFire.State.LIT; private val FIRING = AimFire.State.FIRING
    private val ALL = AimFire.State.values().toList()

    /** The buttons walked through [events] from [from]: where they end, and everything sent on the way. */
    private fun walk(from: AimFire.State, vararg events: Event): Pair<AimFire.State, List<Send>> {
        var st = from; val sent = ArrayList<Send>()
        for (e in events) { val step = AimFire.on(st, e); st = step.state; sent += step.send }
        return st to sent
    }

    @Test fun `there are three states and no fourth - AIM cannot be lit while a shot is in flight`() {
        assertEquals(listOf("IDLE", "LIT", "FIRING"), ALL.map { it.name })
        assertEquals(listOf("AIM", "FIRE", "READING", "REFUSED", "LINK_LOST", "HIDDEN", "TIMED_OUT", "FIRE_TIMED_OUT"), Event.values().map { it.name })
        assertEquals(listOf("NONE", "BEAM_ON", "BEAM_OFF", "MEASURE"), Send.values().map { it.name })
    }

    @Test fun `AIM turns the beam on and shows lit - a second tap turns it off`() {
        assertEquals(Step(LIT, Send.BEAM_ON), AimFire.on(IDLE, Event.AIM))
        assertEquals(Step(IDLE, Send.BEAM_OFF), AimFire.on(LIT, Event.AIM))
    }

    @Test fun `FIRE asks the meter to shoot, lit or not, puts AIM out at once and is in flight`() {
        assertEquals(Step(FIRING, Send.MEASURE), AimFire.on(LIT, Event.FIRE))
        assertEquals(Step(FIRING, Send.MEASURE), AimFire.on(IDLE, Event.FIRE))
        // and FIRE is the ONLY event that shoots, and it shoots from nowhere but rest or lit
        for (st in ALL) for (e in Event.values()) assertEquals(e == Event.FIRE && st != FIRING, AimFire.on(st, e).send == Send.MEASURE, "$e at $st")
    }

    @Test fun `a double tap on FIRE sends one MEASURE - while the shot is in flight FIRE sends nothing`() {
        assertEquals(Step(FIRING, Send.NONE), AimFire.on(FIRING, Event.FIRE))
        for (from in listOf(IDLE, LIT)) {
            val (st, sent) = walk(from, Event.FIRE, Event.FIRE, Event.FIRE, Event.FIRE)
            assertEquals(FIRING, st, "$from"); assertEquals(listOf(Send.MEASURE, Send.NONE, Send.NONE, Send.NONE), sent, "$from")
        }
        // the double tap, then its one reading: one shot went, and the buttons are at rest for the next figure
        val (st, sent) = walk(IDLE, Event.FIRE, Event.FIRE, Event.READING)
        assertEquals(IDLE, st); assertEquals(1, sent.count { it == Send.MEASURE })
        // the next figure's own FIRE shoots again: one per figure
        assertEquals(listOf(Send.MEASURE, Send.NONE, Send.NONE, Send.MEASURE, Send.NONE), walk(IDLE, Event.FIRE, Event.FIRE, Event.READING, Event.FIRE, Event.FIRE).second)
    }

    @Test fun `AIM tapped while a shot is in flight sends nothing and changes nothing - the beam is never left on behind an unlit AIM`() {
        assertEquals(Step(FIRING, Send.NONE), AimFire.on(FIRING, Event.AIM))
        // the review's sequence: FIRE, AIM before the reading, the reading. No beam was asked on, so none is left on.
        for (from in listOf(IDLE, LIT)) {
            val (st, sent) = walk(from, Event.FIRE, Event.AIM, Event.READING)
            assertEquals(IDLE, st, "$from"); assertEquals(listOf(Send.MEASURE, Send.NONE, Send.NONE), sent, "$from")
        }
        // any taps at all in flight: nothing but the one MEASURE leaves
        val (st, sent) = walk(IDLE, Event.FIRE, Event.AIM, Event.FIRE, Event.AIM, Event.AIM, Event.FIRE)
        assertEquals(FIRING, st); assertEquals(listOf(Send.MEASURE), sent.filter { it != Send.NONE })
        // once the flight is over AIM answers again
        assertEquals(Step(LIT, Send.BEAM_ON), AimFire.on(walk(IDLE, Event.FIRE, Event.AIM, Event.READING).first, Event.AIM))
    }

    @Test fun `the flight ends on a reading, a refusal, a lost link, the buttons going and its own time-out - and on nothing else`() {
        val ends = listOf(Event.READING, Event.REFUSED, Event.LINK_LOST, Event.HIDDEN, Event.FIRE_TIMED_OUT)
        for (e in Event.values()) {
            val step = AimFire.on(FIRING, e)
            assertEquals(if (e in ends) IDLE else FIRING, step.state, "$e")
            assertEquals(Send.NONE, step.send, "$e: nothing is sent while a shot is in flight, nor when it ends -- no beam of ours is on")
        }
        // after each ending, FIRE shoots again and AIM lights again
        for (e in ends) {
            assertEquals(listOf(Send.MEASURE, Send.NONE, Send.MEASURE), walk(IDLE, Event.FIRE, e, Event.FIRE).second, "$e")
            assertEquals(Step(LIT, Send.BEAM_ON), AimFire.on(walk(IDLE, Event.FIRE, e).first, Event.AIM), "$e")
        }
        // the beam's clock is not the shot's: it never ends a flight; and the shot's clock never puts a beam out
        assertEquals(Step(FIRING, Send.NONE), AimFire.on(FIRING, Event.TIMED_OUT))
        assertEquals(Step(LIT, Send.NONE), AimFire.on(LIT, Event.FIRE_TIMED_OUT))
        assertEquals(Step(IDLE, Send.NONE), AimFire.on(IDLE, Event.FIRE_TIMED_OUT))
    }

    @Test fun `a reading that arrives, a reading refused and a link that drops put AIM out and send nothing`() {
        for (e in listOf(Event.READING, Event.REFUSED, Event.LINK_LOST)) for (st in ALL) assertEquals(Step(IDLE, Send.NONE), AimFire.on(st, e), "$e at $st")
    }

    @Test fun `the buttons going and the time running out put AIM out - and the beam with it, if it was on`() {
        for (e in listOf(Event.HIDDEN, Event.TIMED_OUT)) {
            assertEquals(Step(IDLE, Send.BEAM_OFF), AimFire.on(LIT, e), "$e")
            assertEquals(Step(IDLE, Send.NONE), AimFire.on(IDLE, e), "$e: nothing is sent for a beam that was not on")
        }
        // the beam is put out from LIT and from nowhere else, by AIM's second tap, the buttons going or the beam's clock
        for (st in ALL) for (e in Event.values())
            assertEquals(st == LIT && e in listOf(Event.AIM, Event.HIDDEN, Event.TIMED_OUT), AimFire.on(st, e).send == Send.BEAM_OFF, "$e at $st")
    }

    @Test fun `AIM is never left lit - only its own tap at rest lights it, and every other event leaves it out`() {
        for (e in Event.values()) for (st in ALL) {
            val step = AimFire.on(st, e)
            // lit after an event: AIM's own tap at rest -- or the shot's clock running out beside a lit AIM, which is not its business
            assertEquals((e == Event.AIM && st == IDLE) || (e == Event.FIRE_TIMED_OUT && st == LIT), step.state == LIT, "$e at $st")
            assertEquals(e == Event.AIM && st == IDLE, step.send == Send.BEAM_ON, "$e at $st: the beam is asked on by AIM's tap at rest alone")
            // lit and the beam go together: whenever AIM ends lit, the beam was asked on now or was on already
            if (step.state == LIT) assertTrue(step.send == Send.BEAM_ON || st == LIT, "$e at $st")
            // and whenever a lit AIM goes out, the beam is put out or the meter has done it itself (a shot, a reading, a refusal) or is gone
            if (st == LIT && step.state != LIT) assertTrue(step.send == Send.BEAM_OFF || e in listOf(Event.FIRE, Event.READING, Event.REFUSED, Event.LINK_LOST), "$e")
        }
        // a walk: aim, fire, the reading; aim, the keypad opens; aim, forgotten
        val (st, sent) = walk(IDLE, Event.AIM, Event.FIRE, Event.READING, Event.AIM, Event.HIDDEN, Event.AIM, Event.TIMED_OUT, Event.LINK_LOST)
        assertEquals(IDLE, st)
        assertEquals(listOf(Send.BEAM_ON, Send.MEASURE, Send.NONE, Send.BEAM_ON, Send.BEAM_OFF, Send.BEAM_ON, Send.BEAM_OFF, Send.NONE), sent)
        // every beam asked on in any walk is answered: over all walks of four events from rest, AIM lit at the end is the only way a beam is still on
        val all = Event.values().toList()
        for (a in all) for (b in all) for (c in all) for (d in all) {
            val (end, out) = walk(IDLE, a, b, c, d)
            var beam = false
            for ((i, s) in out.withIndex()) when (s) {
                Send.BEAM_ON -> beam = true
                Send.BEAM_OFF -> beam = false
                Send.MEASURE -> beam = false          // the shot uses the beam up
                Send.NONE -> if (listOf(a, b, c, d)[i] in listOf(Event.READING, Event.REFUSED, Event.LINK_LOST)) beam = false   // the meter shot, or is gone
            }
            assertEquals(end == LIT, beam, "$a $b $c $d")
        }
    }

    @Test fun `leaving the screen puts the beam out only when AIM is lit`() {
        assertTrue(AimFire.beamOn(LIT)); assertFalse(AimFire.beamOn(IDLE)); assertFalse(AimFire.beamOn(FIRING))
    }

    // ------------------------------------------------------------------ what they are

    @Test fun `they say AIM and FIRE, FIRE the larger, each a finger's target, and they stand apart`() {
        assertEquals("AIM", AimFire.aim(Tx.EN)); assertEquals("FIRE", AimFire.fire(Tx.EN))
        assertEquals("AIM", Tx.EN.sp_laser_aim); assertEquals("FIRE", Tx.EN.sp_laser_fire)
        assertTrue(AimFire.AIM_DP >= 56 && AimFire.FIRE_DP >= 56); assertTrue(AimFire.FIRE_DP > AimFire.AIM_DP)
        assertTrue(AimFire.GAP_DP >= 8 && AimFire.END_DP >= 8)
        assertTrue(AimFire.LIFT_DP >= 92, "clear of the note line and the undo line at the photo's foot")
        assertTrue(AimFire.BEAM_MS in 10_000L..120_000L)
        // a shot's reading is waited for longer than the meter takes and far shorter than the beam is kept
        assertTrue(AimFire.FIRE_MS in 2_000L..6_000L); assertTrue(AimFire.FIRE_MS < AimFire.BEAM_MS)
    }
}
