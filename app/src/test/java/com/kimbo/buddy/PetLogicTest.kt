package com.kimbo.buddy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PetLogicTest {

    private fun animator(maxX: Float = 1000f, seed: Int = 1) =
        PetAnimator(PetState(), Random(seed)).apply { setBounds(maxX) }

    @Test
    fun staysInsideBoundsOverALongRun() {
        for (seed in 0 until 20) {
            val a = animator(maxX = 300f, seed = seed)
            var delay = a.startIdle()
            repeat(5_000) {
                delay = a.tick(delay)
                assertTrue(a.state.x in 0f..300f)
                assertTrue(delay > 0)
            }
        }
    }

    @Test
    fun idleSleepsInOneStep() {
        val a = animator()
        val delay = a.startIdle()
        assertTrue(delay >= PetAnimator.IDLE_MIN_MS)
        a.tick(delay)
        assertEquals(PetActivity.WALKING, a.state.activity)
    }

    @Test
    fun turnsAroundAtTheRightEdge() {
        val a = animator(maxX = 100f)
        a.startWalking()
        a.state.facing = Facing.RIGHT
        a.state.x = 99f
        a.tick(PetAnimator.WALK_TICK_MS)
        assertEquals(100f, a.state.x, 0f)
        assertEquals(Facing.LEFT, a.state.facing)
    }

    @Test
    fun shrinkingTheScreenPullsHimBackIn() {
        val a = animator(maxX = 1000f)
        a.state.x = 900f
        a.setBounds(400f)
        assertEquals(400f, a.state.x, 0f)
        a.setBounds(-5f)
        assertEquals(0f, a.state.x, 0f)
    }

    @Test
    fun lateCallbackDoesNotTeleport() {
        val a = animator()
        a.startWalking()
        a.state.x = 500f
        a.tick(60_000)
        assertTrue(kotlin.math.abs(a.state.x - 500f) <= 10.01f)
    }

    @Test
    fun walkFramesDifferAndLeftIsAMirror() {
        val r = PetRenderer()
        val first = r.render(PetActivity.WALKING, 0, Facing.RIGHT)
        val second = r.render(PetActivity.WALKING, 1, Facing.RIGHT)
        val left = r.render(PetActivity.WALKING, 0, Facing.LEFT)
        assertFalse(first.pixels.contentEquals(second.pixels))
        assertTrue(left.pixels.contentEquals(first.mirrored().pixels))
    }
}
