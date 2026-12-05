package szofverfejlesztes.mi2048.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwipeResolverTest {

    private val threshold = 60f

    @Test
    fun testDiagonalSwipeIsRejected() {
        assertNull(SwipeResolver.resolve(dx = 80f, dy = 90f, threshold = threshold))
        assertNull(SwipeResolver.resolve(dx = -70f, dy = 70f, threshold = threshold))
    }

    @Test
    fun testCardinalSwipeResolvesDirection() {
        assertEquals(Direction.RIGHT, SwipeResolver.resolve(dx = 80f, dy = 10f, threshold = threshold))
        assertEquals(Direction.LEFT, SwipeResolver.resolve(dx = -80f, dy = 10f, threshold = threshold))
        assertEquals(Direction.DOWN, SwipeResolver.resolve(dx = 10f, dy = 80f, threshold = threshold))
        assertEquals(Direction.UP, SwipeResolver.resolve(dx = 10f, dy = -80f, threshold = threshold))
    }

    @Test
    fun testLongNearlyHorizontalSwipeIsAccepted() {
        assertEquals(Direction.RIGHT, SwipeResolver.resolve(dx = 200f, dy = 80f, threshold = threshold))
        assertEquals(Direction.LEFT, SwipeResolver.resolve(dx = -200f, dy = 80f, threshold = threshold))
    }

    @Test
    fun testShortSwipeIsRejected() {
        assertNull(SwipeResolver.resolve(dx = 20f, dy = 10f, threshold = threshold))
    }
}
