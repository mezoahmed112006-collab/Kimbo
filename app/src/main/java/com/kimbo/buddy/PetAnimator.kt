package com.kimbo.buddy

import kotlin.random.Random

/**
 * Decides what the character does next. It owns no timer: the caller runs [tick]
 * and then sleeps for the returned number of milliseconds, so standing still
 * costs a single wake-up instead of a frame loop.
 */
class PetAnimator(
    val state: PetState,
    private val random: Random = Random.Default,
) {
    /** Largest allowed x (screen width minus sprite width), in pixels. */
    var maxX: Float = 0f
        private set

    /** Walking speed in pixels per second. */
    var speed: Float = 100f

    private var remainingMs = 0L
    private var frameClockMs = 0L

    fun setBounds(newMaxX: Float) {
        maxX = newMaxX.coerceAtLeast(0f)
        state.x = state.x.coerceIn(0f, maxX)
    }

    /** Stand still for a random while. Returns how long. */
    fun startIdle(): Long {
        state.activity = PetActivity.IDLE
        state.walkFrame = 0
        remainingMs = random.nextLong(IDLE_MIN_MS, IDLE_MAX_MS)
        return remainingMs
    }

    fun startWalking() {
        state.activity = PetActivity.WALKING
        state.facing = when {
            state.x <= 0f -> Facing.RIGHT
            state.x >= maxX -> Facing.LEFT
            random.nextBoolean() -> Facing.RIGHT
            else -> Facing.LEFT
        }
        state.walkFrame = 0
        frameClockMs = 0
        remainingMs = random.nextLong(WALK_MIN_MS, WALK_MAX_MS)
    }

    /**
     * Advance by [elapsedMs] and return the delay until the next call.
     * While idle, the caller is expected to wait the whole delay.
     */
    fun tick(elapsedMs: Long): Long {
        if (state.activity == PetActivity.IDLE) {
            remainingMs -= elapsedMs
            if (remainingMs > 0) return remainingMs
            startWalking()
            return WALK_TICK_MS
        }

        // Cap the step so a delayed callback cannot teleport the character.
        val step = elapsedMs.coerceIn(0, WALK_TICK_MS * 2)
        val direction = if (state.facing == Facing.RIGHT) 1 else -1
        state.x += direction * speed * step / 1000f

        if (state.x <= 0f) {
            state.x = 0f
            state.facing = Facing.RIGHT
        } else if (state.x >= maxX) {
            state.x = maxX
            state.facing = Facing.LEFT
        }

        frameClockMs += step
        if (frameClockMs >= FRAME_MS) {
            frameClockMs -= FRAME_MS
            state.walkFrame = 1 - state.walkFrame
        }

        remainingMs -= step
        return if (remainingMs <= 0) startIdle() else WALK_TICK_MS
    }

    companion object {
        const val WALK_TICK_MS = 50L
        const val FRAME_MS = 200L
        const val IDLE_MIN_MS = 2_000L
        const val IDLE_MAX_MS = 6_000L
        const val WALK_MIN_MS = 1_500L
        const val WALK_MAX_MS = 5_000L
    }
}
