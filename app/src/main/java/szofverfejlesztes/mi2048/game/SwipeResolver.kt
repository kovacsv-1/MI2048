package szofverfejlesztes.mi2048.game

import kotlin.math.abs

object SwipeResolver {
    fun resolve(dx: Float, dy: Float, threshold: Float): Direction? {
        val absX = abs(dx)
        val absY = abs(dy)
        if (absX > threshold && absY > threshold) return null
        if (absX > threshold) return if (dx > 0) Direction.RIGHT else Direction.LEFT
        if (absY > threshold) return if (dy > 0) Direction.DOWN else Direction.UP
        return null
    }
}
