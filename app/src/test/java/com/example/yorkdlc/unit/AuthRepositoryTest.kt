package com.example.yorkdlc.unit

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.yorkdlc.data.db.AppDatabase
import com.example.yorkdlc.data.repository.AuthRepository
import com.example.yorkdlc.data.repository.AuthResult
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AuthRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: AuthRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = context.getSharedPreferences("auth_prefs_test", Context.MODE_PRIVATE)
        repo = AuthRepository(db.userDao(), prefs)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun registerNewUserReturnsSuccess() = runTest {
        val result = repo.register("alice", "Alice A", "password123")
        assertTrue(result is AuthResult.Success)
        assertEquals("alice", (result as AuthResult.Success).user.username)
    }

    @Test
    fun registerSetsCurrentUserId() = runTest {
        repo.register("bob", "Bob B", "password123")
        assertNotEquals(-1L, repo.currentUserId)
    }

    @Test
    fun registerDuplicateUsernameReturnsError() = runTest {
        repo.register("carol", "Carol C", "password123")
        val result = repo.register("carol", "Carol Again", "different")
        assertTrue(result is AuthResult.Error)
        assertEquals("Username already taken", (result as AuthResult.Error).message)
    }

    @Test
    fun loginWithCorrectCredentialsReturnsSuccess() = runTest {
        repo.register("dave", "Dave D", "mypassword")
        repo.logout()
        val result = repo.login("dave", "mypassword")
        assertTrue(result is AuthResult.Success)
        assertEquals("dave", (result as AuthResult.Success).user.username)
    }

    @Test
    fun loginWithWrongPasswordReturnsError() = runTest {
        repo.register("eve", "Eve E", "correctpass")
        repo.logout()
        val result = repo.login("eve", "wrongpass")
        assertTrue(result is AuthResult.Error)
        assertEquals("Incorrect password", (result as AuthResult.Error).message)
    }

    @Test
    fun loginWithUnknownUsernameReturnsError() = runTest {
        val result = repo.login("nobody", "anypass")
        assertTrue(result is AuthResult.Error)
        assertEquals("User not found", (result as AuthResult.Error).message)
    }

    @Test
    fun logoutClearsCurrentUserId() = runTest {
        repo.register("frank", "Frank F", "pass")
        repo.logout()
        assertEquals(-1L, repo.currentUserId)
    }

    @Test
    fun currentUserReturnsNullAfterLogout() = runTest {
        repo.register("grace", "Grace G", "pass")
        repo.logout()
        assertNull(repo.currentUser())
    }
}
