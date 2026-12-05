package szofverfejlesztes.mi2048.auth

import szofverfejlesztes.mi2048.data.PasswordHasher

sealed class AuthAttempt {
    data class Reject(val message: String) : AuthAttempt()
    data class Accept(val username: String, val passwordHash: String) : AuthAttempt()
}

object AuthRules {
    const val EMPTY_USERNAME = "A felhasználónév nem lehet üres."
    const val EMPTY_PASSWORD = "A jelszó nem lehet üres."
    const val USERNAME_TAKEN = "A felhasználónév már létezik."
    const val BAD_CREDENTIALS = "Hibás felhasználónév vagy jelszó."

    fun decideRegistration(username: String, password: String, usernameTaken: Boolean): AuthAttempt {
        val name = username.trim()
        val pass = password.trim()
        if (name.isEmpty()) return AuthAttempt.Reject(EMPTY_USERNAME)
        if (pass.isEmpty()) return AuthAttempt.Reject(EMPTY_PASSWORD)
        if (usernameTaken) return AuthAttempt.Reject(USERNAME_TAKEN)
        return AuthAttempt.Accept(name, PasswordHasher.hashPassword(pass))
    }

    fun decideLogin(username: String, password: String, storedPasswordHash: String?): AuthAttempt {
        val name = username.trim()
        val pass = password.trim()
        if (name.isEmpty()) return AuthAttempt.Reject(EMPTY_USERNAME)
        if (pass.isEmpty()) return AuthAttempt.Reject(EMPTY_PASSWORD)
        val hash = PasswordHasher.hashPassword(pass)
        if (storedPasswordHash == null || storedPasswordHash != hash) {
            return AuthAttempt.Reject(BAD_CREDENTIALS)
        }
        return AuthAttempt.Accept(name, hash)
    }

    fun applyRegistration(
        users: Map<String, String>,
        username: String,
        password: String
    ): Pair<Map<String, String>, String?> {
        return when (val decision = decideRegistration(username, password, users.containsKey(username.trim()))) {
            is AuthAttempt.Reject -> users to decision.message
            is AuthAttempt.Accept -> (users + (decision.username to decision.passwordHash)) to null
        }
    }

    fun applyLogin(users: Map<String, String>, username: String, password: String): String? {
        return when (val decision = decideLogin(username, password, users[username.trim()])) {
            is AuthAttempt.Reject -> decision.message
            is AuthAttempt.Accept -> null
        }
    }
}
