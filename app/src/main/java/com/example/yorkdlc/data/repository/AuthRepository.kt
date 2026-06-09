package com.example.yorkdlc.data.repository

import android.content.SharedPreferences
import at.favre.lib.crypto.bcrypt.BCrypt
import com.example.yorkdlc.data.db.dao.UserDao
import com.example.yorkdlc.data.db.entity.User
sealed class AuthResult {
    data class Success(val user: User) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(
    private val userDao: UserDao,
    private val prefs: SharedPreferences
) {

    val currentUserId: Long get() = prefs.getLong("userId", -1L)

    suspend fun currentUser(): User? =
        if (currentUserId == -1L) null else userDao.findById(currentUserId)

    suspend fun login(username: String, password: String): AuthResult {
        val user = userDao.findByUsername(username)
            ?: return AuthResult.Error("User not found")
        val verified = BCrypt.verifyer().verify(password.toCharArray(), user.passwordHash).verified
        return if (verified) {
            prefs.edit().putLong("userId", user.id).apply()
            AuthResult.Success(user)
        } else {
            AuthResult.Error("Incorrect password")
        }
    }

    suspend fun register(username: String, displayName: String, password: String): AuthResult {
        if (userDao.findByUsername(username) != null)
            return AuthResult.Error("Username already taken")
        val hash = BCrypt.withDefaults().hashToString(12, password.toCharArray())
        val id = userDao.insert(User(username = username, passwordHash = hash, displayName = displayName))
        val user = userDao.findById(id)!!
        prefs.edit().putLong("userId", user.id).apply()
        return AuthResult.Success(user)
    }

    /** Returns the stored user on biometric success, or null if no user is stored. */
    suspend fun loginBiometric(): AuthResult {
        val user = currentUser()
            ?: return AuthResult.Error("No saved user. Please log in with your password first.")
        return AuthResult.Success(user)
    }

    fun logout() {
        prefs.edit().remove("userId").apply()
    }
}
