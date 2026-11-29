package com.kimbo.buddy

enum class Facing { LEFT, RIGHT }

enum class PetActivity { IDLE, WALKING }

/** Everything needed to draw and place the character. No Android types, so it is testable on the JVM. */
data class PetState(
    var x: Float = 0f,
    var facing: Facing = Facing.RIGHT,
    var activity: PetActivity = PetActivity.IDLE,
    /** 0 or 1 while walking, always 0 while idle. */
    var walkFrame: Int = 0,
)
