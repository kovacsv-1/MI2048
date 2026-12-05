package szofverfejlesztes.mi2048.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    private lateinit var gameEngine: GameEngine

    @Before
    fun setUp() {
        // Use seed for predictable random generation in unit tests
        gameEngine = GameEngine(Random(12345))
    }

    // Elfogadási feltétel 1: 4x4 táblán egy érvényes mozgatás után a csempék összevonódnak, a pontszám nő.
    @Test
    fun testNormalMoveAndMerge() {
        val customBoard = listOf(
            2, 2, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0
        )
        gameEngine.loadGame(customBoard, savedScore = 0, savedIsGameOver = false)

        val result = gameEngine.move(Direction.LEFT)

        assertTrue(result.moved)
        assertEquals(4, result.scoreGained)
        assertEquals(4, gameEngine.score)
        assertEquals(4, gameEngine.board[0]) // First tile merged to 4
    }

    // Elfogadási feltétel 2: Érvényes mozgatás után egy új csempe (2 vagy 4) jelenik meg, táblaméret 16.
    @Test
    fun testValidMoveSpawnsNewTile() {
        gameEngine.loadGame(
            listOf(
                0, 0, 2, 0,
                0, 0, 0, 0,
                0, 0, 0, 0,
                0, 0, 0, 0
            ),
            savedScore = 0,
            savedIsGameOver = false
        )
        val before = gameEngine.board.count { it != 0 }

        val result = gameEngine.move(Direction.LEFT)

        assertTrue(result.moved)
        assertTrue(result.newTileSpawned)
        assertEquals(16, gameEngine.board.size)
        assertEquals(before + 1, gameEngine.board.count { it != 0 })
        val spawned = gameEngine.activeTiles.filter { it.isNew }
        assertEquals(1, spawned.size)
        assertTrue(spawned.single().value == 2 || spawned.single().value == 4)
    }

    // Elfogadási feltétel 3: Határeset – Teli táblánál, ha nincs érvényes mozgatás, a játék véget ér.
    @Test
    fun testGameOverWhenBoardFullAndNoMoves() {
        val fullNoMovesBoard = listOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            4, 2, 4, 2
        )
        gameEngine.loadGame(fullNoMovesBoard, savedScore = 100, savedIsGameOver = false)

        assertTrue(gameEngine.checkGameOver())

        val result = gameEngine.move(Direction.UP)
        assertFalse(result.moved)
        assertTrue(gameEngine.isGameOver)
    }

    // Elfogadási feltétel 4: Határeset – Egy lépésben egy csempe csak egyszer vonható össze (2+2+2+2 -> 4+4, nem 8).
    @Test
    fun testSingleMergeRulePerStep() {
        val (mergedLine, scoreGained) = gameEngine.mergeLine(listOf(2, 2, 2, 2))

        assertEquals(listOf(4, 4, 0, 0), mergedLine)
        assertEquals(8, scoreGained)
    }

    // Elfogadási feltétel 6: Hibás bemenet/érvénytelen gesztus – Ha semmi sem tud mozdulni, a tábla és pontszám nem változik.
    @Test
    fun testInvalidSwipeDoesNotChangeBoardOrSpawnTile() {
        val leftAlignedBoard = listOf(
            4, 8, 0, 0,
            2, 4, 0, 0,
            8, 2, 0, 0,
            4, 8, 0, 0
        )
        gameEngine.loadGame(leftAlignedBoard, savedScore = 50, savedIsGameOver = false)

        val result = gameEngine.move(Direction.LEFT)

        assertFalse(result.moved)
        assertFalse(result.newTileSpawned)
        assertEquals(0, result.scoreGained)
        assertEquals(50, gameEngine.score)
        assertEquals(leftAlignedBoard, gameEngine.board)
    }

    @Test
    fun testActiveTilesPositionTrackingOnMove() {
        val board = listOf(
            0, 0, 2, 0,
            0, 0, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0
        )
        gameEngine.loadGame(board, savedScore = 0, savedIsGameOver = false)

        val tileBefore = gameEngine.activeTiles.first { it.value == 2 }
        assertEquals(0, tileBefore.row)
        assertEquals(2, tileBefore.col)

        gameEngine.move(Direction.LEFT)

        val tileAfter = gameEngine.activeTiles.first { it.id == tileBefore.id }
        assertEquals(0, tileAfter.row)
        assertEquals(0, tileAfter.col)
    }

    @Test
    fun testMergeKeepsSourcesUntilAnimationFinishes() {
        gameEngine.loadGame(
            listOf(
                2, 2, 0, 0,
                0, 0, 0, 0,
                0, 0, 0, 0,
                0, 0, 0, 0
            ),
            savedScore = 0,
            savedIsGameOver = false
        )

        val result = gameEngine.move(Direction.LEFT)

        assertTrue(result.moved)
        val atTarget = gameEngine.activeTiles.filter { it.row == 0 && it.col == 0 }
        assertEquals(2, atTarget.count { it.value == 2 && !it.isMerged })
        assertEquals(1, atTarget.count { it.value == 4 && it.isMerged })
        assertTrue(gameEngine.activeTiles.any { it.isNew })
        assertEquals(4, gameEngine.board[0])

        gameEngine.finishMoveAnimation()

        val settled = gameEngine.activeTiles.filter { it.row == 0 && it.col == 0 }
        assertEquals(1, settled.size)
        assertEquals(4, settled[0].value)
        assertFalse(gameEngine.activeTiles.any { it.isNew || it.isMerged })
    }

    @Test
    fun testSingleMergeSurvivesAnimationCommit() {
        gameEngine.loadGame(
            listOf(
                2, 2, 2, 2,
                0, 0, 0, 0,
                0, 0, 0, 0,
                0, 0, 0, 0
            ),
            savedScore = 0,
            savedIsGameOver = false
        )

        gameEngine.move(Direction.LEFT)
        gameEngine.finishMoveAnimation()

        assertEquals(8, gameEngine.score)
        assertEquals(4, gameEngine.board[0])
        assertEquals(4, gameEngine.board[1])
        assertFalse(gameEngine.board.contains(8))
        assertEquals(3, gameEngine.board.count { it != 0 })
    }

    @Test
    fun testSavedStateReloadsInNewEngine() {
        val savedBoard = listOf(
            2, 0, 4, 0,
            0, 8, 0, 0,
            0, 0, 16, 0,
            0, 0, 0, 32
        )
        gameEngine.loadGame(savedBoard, savedScore = 128, savedIsGameOver = false)
        val serialized = gameEngine.board.joinToString(",")

        val restarted = GameEngine()
        restarted.loadGame(
            serialized.split(",").map { it.toInt() },
            gameEngine.score,
            gameEngine.isGameOver
        )

        assertEquals(savedBoard, restarted.board)
        assertEquals(128, restarted.score)
        assertEquals(gameEngine.isGameOver, restarted.isGameOver)
    }

    @Test
    fun testFixedEnginePassesSingleMergeRule() {
        val (fixedResult, scoreGained) = gameEngine.mergeLine(listOf(2, 2, 2, 2))
        assertEquals(listOf(4, 4, 0, 0), fixedResult)
        assertEquals(8, scoreGained)
    }
}
