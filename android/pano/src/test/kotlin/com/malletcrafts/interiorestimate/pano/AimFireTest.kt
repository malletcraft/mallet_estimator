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
 * meter's own button would land a reading, the keypad down and nothing open over the photo's foot -- and WHAT AIM
 * BECOMES on every event, so it is never left lit. The synthetic room of LandingTest.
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

    // ------------------------------------------------------------------ what AIM becomes

    @Test fun `AIM turns the beam on and shows lit - a second tap turns it off`() {
        assertEquals(Step(true, Send.BEAM_ON), AimFire.on(false, Event.AIM))
        assertEquals(Step(false, Send.BEAM_OFF), AimFire.on(true, Event.AIM))
    }

    @Test fun `FIRE asks the meter to shoot, lit or not, and puts AIM out at once`() {
        assertEquals(Step(false, Send.MEASURE), AimFire.on(true, Event.FIRE))
        assertEquals(Step(false, Send.MEASURE), AimFire.on(false, Event.FIRE))
        // and FIRE is the ONLY event that shoots
        for (lit in listOf(false, true)) for (e in Event.values().filter { it != Event.FIRE }) assertFalse(AimFire.on(lit, e).send == Send.MEASURE, "$e lit=$lit")
    }

    @Test fun `a reading that arrives, a reading refused and a link that drops put AIM out and send nothing`() {
        for (e in listOf(Event.READING, Event.REFUSED, Event.LINK_LOST)) for (lit in listOf(false, true)) assertEquals(Step(false, Send.NONE), AimFire.on(lit, e), "$e lit=$lit")
    }

    @Test fun `the buttons going and the time running out put AIM out - and the beam with it, if it was on`() {
        for (e in listOf(Event.HIDDEN, Event.TIMED_OUT)) {
            assertEquals(Step(false, Send.BEAM_OFF), AimFire.on(true, e), "$e")
            assertEquals(Step(false, Send.NONE), AimFire.on(false, e), "$e: nothing is sent for a beam that was not on")
        }
    }

    @Test fun `AIM is never left lit - only its own tap lights it, and every other event leaves it out`() {
        for (e in Event.values()) for (lit in listOf(false, true)) {
            val st = AimFire.on(lit, e)
            assertEquals(e == Event.AIM && !lit, st.lit, "$e lit=$lit")
            assertEquals(st.lit, st.send == Send.BEAM_ON, "$e lit=$lit: lit and the beam asked on go together")
        }
        // a walk: aim, fire, the reading; aim, the keypad opens; aim, forgotten
        var lit = false; val sent = ArrayList<Send>()
        for (e in listOf(Event.AIM, Event.FIRE, Event.READING, Event.AIM, Event.HIDDEN, Event.AIM, Event.TIMED_OUT, Event.LINK_LOST)) { val st = AimFire.on(lit, e); lit = st.lit; sent += st.send }
        assertFalse(lit)
        assertEquals(listOf(Send.BEAM_ON, Send.MEASURE, Send.NONE, Send.BEAM_ON, Send.BEAM_OFF, Send.BEAM_ON, Send.BEAM_OFF, Send.NONE), sent)
    }

    // ------------------------------------------------------------------ what they are

    @Test fun `they say AIM and FIRE, FIRE the larger, each a finger's target, and they stand apart`() {
        assertEquals("AIM", AimFire.aim(Tx.EN)); assertEquals("FIRE", AimFire.fire(Tx.EN))
        assertEquals("AIM", Tx.EN.sp_laser_aim); assertEquals("FIRE", Tx.EN.sp_laser_fire)
        assertTrue(AimFire.AIM_DP >= 56 && AimFire.FIRE_DP >= 56); assertTrue(AimFire.FIRE_DP > AimFire.AIM_DP)
        assertTrue(AimFire.GAP_DP >= 8 && AimFire.END_DP >= 8)
        assertTrue(AimFire.LIFT_DP >= 92, "clear of the note line and the undo line at the photo's foot")
        assertTrue(AimFire.BEAM_MS in 10_000L..120_000L)
    }
}
