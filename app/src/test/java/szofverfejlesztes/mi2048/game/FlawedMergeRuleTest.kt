package szofverfejlesztes.mi2048.game

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Szándékosan hibás összevonás. Ugyanazt a szabályt várja el, mint a javított motor:
 * [2, 2, 2, 2] egy lépésben [4, 4, 0, 0], nem [8, 0, 0, 0].
 *
 * A teszt a hibás kódon elbukik. A napi `testDebugUnitTest` futásból ki van hagyva,
 * hogy a javított kód tesztjei zöldek maradjanak. A bukás reprodukálása:
 * ./gradlew :app:testDebugUnitTest -PrunFlawed --tests szofverfejlesztes.mi2048.game.FlawedMergeRuleTest
 */
class FlawedMergeRuleTest {

    @Test
    fun testFlawedEngineFailsSingleMergeRule() {
        val flawedResult = FlawedGameEngine().mergeLineFlawed(listOf(2, 2, 2, 2))

        assertEquals(listOf(4, 4, 0, 0), flawedResult)
    }

    /**
     * Láncolt összevonást végez egyetlen lépésben: [2, 2, 2, 2] -> [8, 0, 0, 0].
     * Szándékos ellenpélda, nem a játék motorja.
     */
    private class FlawedGameEngine {
        fun mergeLineFlawed(line: List<Int>): List<Int> {
            val nonZero = line.filter { it != 0 }.toMutableList()
            var changed = true
            while (changed) {
                changed = false
                var i = 0
                while (i < nonZero.size - 1) {
                    if (nonZero[i] == nonZero[i + 1]) {
                        nonZero[i] = nonZero[i] * 2
                        nonZero.removeAt(i + 1)
                        changed = true
                        break
                    }
                    i++
                }
            }
            val result = nonZero.toMutableList()
            while (result.size < 4) result.add(0)
            return result
        }
    }
}
