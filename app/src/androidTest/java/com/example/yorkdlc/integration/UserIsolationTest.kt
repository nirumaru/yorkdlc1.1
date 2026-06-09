package com.example.yorkdlc.integration

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.yorkdlc.data.db.AppDatabase
import com.example.yorkdlc.data.db.entity.MenuItem
import com.example.yorkdlc.data.db.entity.Restaurant
import com.example.yorkdlc.data.db.entity.User
import com.example.yorkdlc.data.repository.MealRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserIsolationTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: MealRepository
    private var userAId = 0L
    private var userBId = 0L
    private val restaurantId = 1L
    private val menuItemId = 1L

    @Before
    fun setUp() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        repo = MealRepository(db.mealDao(), db.mealItemDao())
        userAId = db.userDao().insert(User(username = "userA", passwordHash = "h", displayName = "A"))
        userBId = db.userDao().insert(User(username = "userB", passwordHash = "h", displayName = "B"))
        db.restaurantDao().insertAll(Restaurant(id = restaurantId, name = "Bistro", cuisine = "French", address = "1 St"))
        db.menuItemDao().insertAll(MenuItem(id = menuItemId, restaurantId = restaurantId, name = "Salad", description = "", price = 6.0))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun userAMealsNotVisibleToUserB() = runTest {
        repo.recordMeal(userAId, restaurantId, "A's meal", listOf(Triple(menuItemId, 4, 3)))
        assertTrue(repo.getMealsForUser(userBId).first().isEmpty())
    }

    @Test
    fun eachUserSeesOnlyTheirOwnMeals() = runTest {
        repo.recordMeal(userAId, restaurantId, "A1", listOf(Triple(menuItemId, 5, 4)))
        repo.recordMeal(userAId, restaurantId, "A2", listOf(Triple(menuItemId, 3, 3)))
        repo.recordMeal(userBId, restaurantId, "B1", listOf(Triple(menuItemId, 2, 2)))
        assertEquals(2, repo.getMealsForUser(userAId).first().size)
        assertEquals(1, repo.getMealsForUser(userBId).first().size)
    }

    @Test
    fun flavourAverageIsComputedPerUser() = runTest {
        repo.recordMeal(userAId, restaurantId, "", listOf(Triple(menuItemId, 5, 5)))
        repo.recordMeal(userBId, restaurantId, "", listOf(Triple(menuItemId, 1, 1)))
        assertEquals(5.0, db.mealItemDao().avgFlavourScore(restaurantId, userAId) ?: 0.0, 0.001)
        assertEquals(1.0, db.mealItemDao().avgFlavourScore(restaurantId, userBId) ?: 0.0, 0.001)
    }
}
