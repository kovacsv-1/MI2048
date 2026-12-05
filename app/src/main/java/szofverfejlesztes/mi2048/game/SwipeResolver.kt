package szofverfejlesztes.mi2048.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

object SwipeResolver {
    private const val AXIS_LIMIT_RADIANS = PI / 6.0

    fun resolve(dx: Float, dy: Float, threshold: Float): Direction? {
        val absX = abs(dx)
        val absY = abs(dy)
        if (hypot(absX.toDouble(), absY.toDouble()) <= threshold) return null

        val angleFromHorizontal = atan2(absY.toDouble(), absX.toDouble())
        return when {
            angleFromHorizontal < AXIS_LIMIT_RADIANS ->
                if (dx > 0) Direction.RIGHT else Direction.LEFT
            angleFromHorizontal > PI / 2.0 - AXIS_LIMIT_RADIANS ->
                if (dy > 0) Direction.DOWN else Direction.UP
            else -> null
        }
    }
}
