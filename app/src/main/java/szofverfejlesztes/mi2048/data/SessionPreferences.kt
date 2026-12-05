package szofverfejlesztes.mi2048.data

import android.content.Context
import android.content.SharedPreferences

class SessionPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("session_prefs", Context.MODE_PRIVATE)

    fun userId(): Int? = prefs.getInt(KEY_USER_ID, NO_USER).takeIf { it != NO_USER }

    fun isGuest(): Boolean = prefs.getBoolean(KEY_GUEST, false)

    fun setUser(userId: Int) {
        prefs.edit()
            .putInt(KEY_USER_ID, userId)
            .putBoolean(KEY_GUEST, false)
            .commit()
    }

    fun setGuest() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .putBoolean(KEY_GUEST, true)
            .commit()
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .putBoolean(KEY_GUEST, false)
            .commit()
    }

    private companion object {
        const val KEY_USER_ID = "user_id"
        const val KEY_GUEST = "guest"
        const val NO_USER = -1
    }
}
