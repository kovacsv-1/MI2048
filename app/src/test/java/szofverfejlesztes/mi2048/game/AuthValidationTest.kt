package szofverfejlesztes.mi2048.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import szofverfejlesztes.mi2048.auth.AuthRules
import szofverfejlesztes.mi2048.data.PasswordHasher

class AuthValidationTest {

    @Test
    fun testPasswordHashingSHA256() {
        val rawPassword = "mySecretPassword123"
        val hash1 = PasswordHasher.hashPassword(rawPassword)
        val hash2 = PasswordHasher.hashPassword(rawPassword)

        assertEquals(hash1, hash2)
        assertNotEquals(rawPassword, hash1)
        assertEquals(64, hash1.length) // SHA-256 hex string is 64 characters
    }

    @Test
    fun testDifferentPasswordsProduceDifferentHashes() {
        val hash1 = PasswordHasher.hashPassword("Password123")
        val hash2 = PasswordHasher.hashPassword("Password124")

        assertNotEquals(hash1, hash2)
    }

    @Test
    fun testEmptyUsernameDoesNotCreateUser() {
        val users = emptyMap<String, String>()

        val (after, error) = AuthRules.applyRegistration(users, "   ", "secret")

        assertEquals(AuthRules.EMPTY_USERNAME, error)
        assertTrue(after.isEmpty())
    }

    @Test
    fun testTakenUsernameDoesNotCreateAnotherUser() {
        val (created, firstError) = AuthRules.applyRegistration(emptyMap(), "anna", "secret")
        assertNull(firstError)
        assertEquals(1, created.size)

        val (after, error) = AuthRules.applyRegistration(created, "anna", "masik-jelszo")

        assertEquals(AuthRules.USERNAME_TAKEN, error)
        assertEquals(created, after)
        assertEquals(1, after.size)
    }

    @Test
    fun testWrongPasswordDoesNotLogIn() {
        val (users, registerError) = AuthRules.applyRegistration(emptyMap(), "anna", "secret")
        assertNull(registerError)

        val error = AuthRules.applyLogin(users, "anna", "wrong")

        assertEquals(AuthRules.BAD_CREDENTIALS, error)
        assertNull(AuthRules.applyLogin(users, "anna", "secret"))
    }

    @Test
    fun testCriterion5RejectsDoNotInsertUser() {
        var inserts = 0
        fun register(users: Map<String, String>, name: String, password: String): Pair<Map<String, String>, String?> {
            val (next, error) = AuthRules.applyRegistration(users, name, password)
            if (error == null) inserts++
            return next to error
        }

        val (afterEmpty, emptyError) = register(emptyMap(), "   ", "secret")
        assertEquals(AuthRules.EMPTY_USERNAME, emptyError)
        assertTrue(afterEmpty.isEmpty())
        assertEquals(0, inserts)

        val (created, createdError) = register(emptyMap(), "anna", "secret")
        assertNull(createdError)
        assertEquals(1, inserts)

        val (afterTaken, takenError) = register(created, "anna", "masik-jelszo")
        assertEquals(AuthRules.USERNAME_TAKEN, takenError)
        assertEquals(created, afterTaken)
        assertEquals(1, inserts)

        assertEquals(AuthRules.BAD_CREDENTIALS, AuthRules.applyLogin(created, "anna", "wrong"))
        assertEquals(1, created.size)
        assertEquals(1, inserts)
    }
}
