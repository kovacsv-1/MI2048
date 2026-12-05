package szofverfejlesztes.mi2048.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import szofverfejlesztes.mi2048.auth.AuthAttempt
import szofverfejlesztes.mi2048.auth.AuthRules
import szofverfejlesztes.mi2048.data.AppDatabase
import szofverfejlesztes.mi2048.data.GameStateEntity
import szofverfejlesztes.mi2048.data.GuestPreferences
import szofverfejlesztes.mi2048.data.LeaderboardEntity
import szofverfejlesztes.mi2048.data.SessionPreferences
import szofverfejlesztes.mi2048.data.UserEntity
import szofverfejlesztes.mi2048.game.Direction
import szofverfejlesztes.mi2048.game.GameEngine
import szofverfejlesztes.mi2048.game.TileData

data class Playfield(
    val tiles: List<TileData> = emptyList(),
    val score: Int = 0,
    val isGameOver: Boolean = false,
    val animating: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val userDao = db.userDao()
    private val gameStateDao = db.gameStateDao()
    private val leaderboardDao = db.leaderboardDao()
    private val guestPrefs = GuestPreferences(application)
    private val sessionPrefs = SessionPreferences(application)

    val gameEngine = GameEngine()

    private val _sessionReady = MutableStateFlow(false)
    val sessionReady: StateFlow<Boolean> = _sessionReady.asStateFlow()

    private val _playfield = MutableStateFlow(Playfield())
    val playfield: StateFlow<Playfield> = _playfield.asStateFlow()

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _isGuest = MutableStateFlow(false)
    val isGuest: StateFlow<Boolean> = _isGuest.asStateFlow()

    private val _board = MutableStateFlow<List<Int>>(List(16) { 0 })
    val board: StateFlow<List<Int>> = _board.asStateFlow()

    private val _activeTiles = MutableStateFlow<List<TileData>>(emptyList())
    val activeTiles: StateFlow<List<TileData>> = _activeTiles.asStateFlow()

    private val _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score.asStateFlow()

    private val _isGameOver = MutableStateFlow(false)
    val isGameOver: StateFlow<Boolean> = _isGameOver.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val topScores: StateFlow<List<LeaderboardEntity>> = leaderboardDao.getTopScores(50)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            restoreSession()
            _sessionReady.value = true
        }
    }

    private suspend fun restoreSession() {
        val userId = sessionPrefs.userId()
        if (userId != null) {
            val user = userDao.getUserById(userId)
            if (user == null) {
                sessionPrefs.clear()
                gameEngine.resetGame()
                publish(animating = false)
            } else {
                _currentUser.value = user
                _isGuest.value = false
                loadSavedUserGame(user.userId)
            }
            return
        }
        if (sessionPrefs.isGuest()) {
            _currentUser.value = null
            _isGuest.value = true
            loadSavedGuestGame()
            return
        }
        gameEngine.resetGame()
        publish(animating = false)
    }

    private fun publish(animating: Boolean) {
        val state = Playfield(
            tiles = gameEngine.activeTiles,
            score = gameEngine.score,
            isGameOver = gameEngine.isGameOver,
            animating = animating
        )
        _playfield.value = state
        _board.value = gameEngine.board
        _activeTiles.value = state.tiles
        _score.value = state.score
        _isGameOver.value = state.isGameOver
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun register(usernameInput: String, passwordInput: String, onSuccess: () -> Unit) {
        val username = usernameInput.trim()
        val password = passwordInput.trim()

        viewModelScope.launch {
            val taken = username.isNotEmpty() && userDao.getUserByUsername(username) != null
            val newUser = when (val decision = AuthRules.decideRegistration(username, password, taken)) {
                is AuthAttempt.Reject -> {
                    _errorMessage.value = decision.message
                    return@launch
                }
                is AuthAttempt.Accept -> UserEntity(
                    username = decision.username,
                    passwordHash = decision.passwordHash
                )
            }
            val userId = userDao.insertUser(newUser).toInt()
            val userWithId = newUser.copy(userId = userId)

            _currentUser.value = userWithId
            _isGuest.value = false
            _errorMessage.value = null
            sessionPrefs.setUser(userId)

            gameEngine.resetGame()
            publish(animating = false)
            saveCurrentGameState()

            onSuccess()
        }
    }

    fun login(usernameInput: String, passwordInput: String, onSuccess: () -> Unit) {
        val username = usernameInput.trim()
        val password = passwordInput.trim()

        viewModelScope.launch {
            val user = if (username.isEmpty()) null else userDao.getUserByUsername(username)
            val decision = AuthRules.decideLogin(username, password, user?.passwordHash)
            if (decision is AuthAttempt.Reject || user == null) {
                _errorMessage.value = if (decision is AuthAttempt.Reject) {
                    decision.message
                } else {
                    AuthRules.BAD_CREDENTIALS
                }
                return@launch
            }

            _currentUser.value = user
            _isGuest.value = false
            _errorMessage.value = null
            sessionPrefs.setUser(user.userId)
            loadSavedUserGame(user.userId)

            onSuccess()
        }
    }

    fun continueAsGuest(onSuccess: () -> Unit) {
        _currentUser.value = null
        _isGuest.value = true
        _errorMessage.value = null
        sessionPrefs.setGuest()
        loadSavedGuestGame()

        onSuccess()
    }

    fun logout() {
        if (_isGuest.value) {
            guestPrefs.clearGuestGameState()
        }
        sessionPrefs.clear()
        _currentUser.value = null
        _isGuest.value = false
        _errorMessage.value = null
        gameEngine.resetGame()
        publish(animating = false)
    }

    fun move(direction: Direction) {
        if (_playfield.value.animating) return
        val moveResult = gameEngine.move(direction)
        publish(animating = moveResult.moved)

        if (moveResult.moved) {
            saveCurrentGameState()

            val user = _currentUser.value
            if (user != null && gameEngine.isGameOver) {
                saveLeaderboardEntry(user.userId, user.username, gameEngine.score)
            }
        }
    }

    fun finishMoveAnimation() {
        if (!_playfield.value.animating) return
        gameEngine.finishMoveAnimation()
        publish(animating = false)
    }

    fun restartGame() {
        gameEngine.resetGame()
        publish(animating = false)
        saveCurrentGameState()
    }

    private suspend fun loadSavedUserGame(userId: Int) {
        val savedState = gameStateDao.getGameState(userId)
        if (savedState != null) {
            val boardList = savedState.boardState.split(",").mapNotNull { it.toIntOrNull() }
            if (boardList.size == 16) {
                gameEngine.loadGame(boardList, savedState.score, savedState.isGameOver)
                publish(animating = false)
                return
            }
        }
        gameEngine.resetGame()
        publish(animating = false)
        saveCurrentGameState()
    }

    private fun loadSavedGuestGame() {
        val guestBoardStr = guestPrefs.getGuestBoard()
        val boardList = guestBoardStr?.split(",")?.mapNotNull { it.toIntOrNull() }
        if (guestPrefs.hasSavedGuestGame() && boardList != null && boardList.size == 16) {
            gameEngine.loadGame(boardList, guestPrefs.getGuestScore(), guestPrefs.getGuestIsGameOver())
            publish(animating = false)
        } else {
            gameEngine.resetGame()
            publish(animating = false)
            saveCurrentGameState()
        }
    }

    private fun saveCurrentGameState() {
        val user = _currentUser.value
        val boardStr = gameEngine.board.joinToString(",")

        if (user != null) {
            viewModelScope.launch {
                val entity = GameStateEntity(
                    userId = user.userId,
                    boardState = boardStr,
                    score = gameEngine.score,
                    isGameOver = gameEngine.isGameOver
                )
                gameStateDao.saveGameState(entity)
            }
        } else if (_isGuest.value) {
            guestPrefs.saveGuestGameState(boardStr, gameEngine.score, gameEngine.isGameOver)
        }
    }

    private fun saveLeaderboardEntry(userId: Int, username: String, score: Int) {
        viewModelScope.launch {
            val entry = LeaderboardEntity(
                userId = userId,
                username = username,
                score = score
            )
            leaderboardDao.insertScore(entry)
        }
    }
}
