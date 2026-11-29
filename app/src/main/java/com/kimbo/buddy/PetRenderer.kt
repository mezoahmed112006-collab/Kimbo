package com.kimbo.buddy

/** Colours are ARGB ints. Change these to restyle the character. */
data class Appearance(
    val skin: Int = 0xFFC68A5E.toInt(),
    val skinShade: Int = 0xFFA96F47.toInt(),
    val hair: Int = 0xFF1C1719.toInt(),
    val hairShine: Int = 0xFF3D3438.toInt(),
    val brow: Int = 0xFF241A17.toInt(),
    val beard: Int = 0xFF3A2A24.toInt(),
    val eye: Int = 0xFF14100F.toInt(),
    val eyeWhite: Int = 0xFFFFF8F0.toInt(),
    val mouth: Int = 0xFF8E4038.toInt(),
    val shirt: Int = 0xFF2F8F83.toInt(),
    val shirtShade: Int = 0xFF23706A.toInt(),
    val pants: Int = 0xFF3B4A6B.toInt(),
    val shoes: Int = 0xFFE8E4DA.toInt(),
    val outline: Int = 0xFF0D0B10.toInt(),
)

/** A tiny software canvas of chunky pixels. 0 means transparent. */
class PixelGrid(val width: Int, val height: Int) {
    val pixels = IntArray(width * height)

    operator fun get(x: Int, y: Int): Int =
        if (x in 0 until width && y in 0 until height) pixels[y * width + x] else 0

    operator fun set(x: Int, y: Int, color: Int) {
        if (x in 0 until width && y in 0 until height) pixels[y * width + x] = color
    }

    fun rect(x: Int, y: Int, w: Int, h: Int, color: Int) {
        for (row in y until y + h) for (col in x until x + w) this[col, row] = color
    }

    fun mirrored(): PixelGrid {
        val out = PixelGrid(width, height)
        for (y in 0 until height) for (x in 0 until width) out[width - 1 - x, y] = this[x, y]
        return out
    }
}

/**
 * Draws the character into a [PixelGrid]. It is drawn facing right and mirrored
 * for left. Add poses by branching in the part functions; add outfits by
 * replacing [drawTorso] and [drawLegs].
 */
class PetRenderer(private val look: Appearance = Appearance()) {

    fun render(activity: PetActivity, walkFrame: Int, facing: Facing): PixelGrid {
        val grid = PixelGrid(WIDTH, HEIGHT)
        val walking = activity == PetActivity.WALKING
        // The upper body bobs one pixel on the second walking frame.
        val bob = if (walking && walkFrame == 1) 1 else 0

        drawLegs(grid, walking, walkFrame)
        drawTorso(grid, bob)
        drawArms(grid, bob, walking, walkFrame)
        drawHead(grid, bob)
        drawHair(grid, bob)
        drawFace(grid, bob)
        drawBeard(grid, bob)
        drawOutline(grid)

        return if (facing == Facing.LEFT) grid.mirrored() else grid
    }

    private fun drawHead(g: PixelGrid, dy: Int) {
        g.rect(6, 4 + dy, 12, 11, look.skin)
        g.rect(7, 15 + dy, 10, 1, look.skin)
        g.rect(5, 9 + dy, 1, 3, look.skinShade) // ear
    }

    private fun drawHair(g: PixelGrid, dy: Int) {
        g.rect(7, 1 + dy, 11, 1, look.hair)
        g.rect(6, 2 + dy, 13, 3, look.hair)
        g.rect(5, 3 + dy, 2, 6, look.hair)
        g.rect(17, 5 + dy, 2, 1, look.hair) // fringe tip
        g.rect(9, 2 + dy, 4, 1, look.hairShine)
    }

    private fun drawFace(g: PixelGrid, dy: Int) {
        g.rect(8, 7 + dy, 4, 1, look.brow)
        g.rect(14, 7 + dy, 4, 1, look.brow)
        for (left in intArrayOf(9, 15)) {
            g.rect(left, 8 + dy, 2, 2, look.eyeWhite)
            g.rect(left + 1, 8 + dy, 1, 2, look.eye)
        }
        g.rect(13, 10 + dy, 1, 2, look.skinShade) // nose
    }

    private fun drawBeard(g: PixelGrid, dy: Int) {
        g.rect(6, 11 + dy, 1, 3, look.beard) // sideburn into jaw
        g.rect(6, 13 + dy, 12, 2, look.beard)
        g.rect(7, 15 + dy, 10, 1, look.beard)
        g.rect(10, 12 + dy, 7, 1, look.beard) // moustache
        g.rect(12, 13 + dy, 3, 1, look.mouth)
    }

    private fun drawTorso(g: PixelGrid, dy: Int) {
        g.rect(7, 16 + dy, 10, 6, look.shirt)
        g.rect(7, 21 + dy, 10, 1, look.shirtShade)
        g.rect(11, 16 + dy, 3, 1, look.skin) // open collar
    }

    private fun drawArms(g: PixelGrid, dy: Int, walking: Boolean, frame: Int) {
        val swing = if (!walking) 0 else if (frame == 0) 1 else -1
        g.rect(5, 16 + dy, 2, 3, look.shirtShade)
        g.rect(5 - swing, 19 + dy, 2, 2, look.skin)
        g.rect(17, 16 + dy, 2, 3, look.shirtShade)
        g.rect(17 + swing, 19 + dy, 2, 2, look.skin)
    }

    private fun drawLegs(g: PixelGrid, walking: Boolean, frame: Int) {
        if (walking && frame == 0) {
            // Stride: legs apart, both feet down.
            g.rect(7, 22, 4, 3, look.pants)
            g.rect(13, 22, 4, 3, look.pants)
            g.rect(6, 25, 4, 2, look.pants)
            g.rect(14, 25, 4, 2, look.pants)
            g.rect(5, 27, 5, 2, look.shoes)
            g.rect(14, 27, 5, 2, look.shoes)
        } else if (walking) {
            // Passing: legs together, rear foot lifted.
            g.rect(8, 22, 8, 3, look.pants)
            g.rect(8, 25, 3, 1, look.pants)
            g.rect(12, 25, 4, 2, look.pants)
            g.rect(7, 26, 4, 2, look.shoes)
            g.rect(12, 27, 5, 2, look.shoes)
        } else {
            g.rect(8, 22, 8, 2, look.pants)
            g.rect(8, 24, 3, 3, look.pants)
            g.rect(13, 24, 3, 3, look.pants)
            g.rect(7, 27, 4, 2, look.shoes)
            g.rect(13, 27, 4, 2, look.shoes)
        }
    }

    /** One dark pixel around the silhouette keeps him readable on any wallpaper. */
    private fun drawOutline(g: PixelGrid) {
        val source = g.pixels.copyOf()
        fun solid(x: Int, y: Int) =
            x in 0 until g.width && y in 0 until g.height && source[y * g.width + x] != 0
        for (y in 0 until g.height) for (x in 0 until g.width) {
            if (solid(x, y)) continue
            if (solid(x - 1, y) || solid(x + 1, y) || solid(x, y - 1) || solid(x, y + 1)) {
                g[x, y] = look.outline
            }
        }
    }

    companion object {
        const val WIDTH = 24
        const val HEIGHT = 30
    }
}
