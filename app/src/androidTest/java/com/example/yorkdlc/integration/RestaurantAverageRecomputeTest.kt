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
import com.example.yorkdlc.data.repository.RestaurantRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RestaurantAverageRecomputeTest {

    private lateinit var db: AppDatabase
    private lateinit var mealRepo: MealRepository
    private lateinit var restaurantRepo: RestaurantRepository
    private var userId = 0L
    private val restaurantId = 1L
    private val menuItemId = 1L

    @Before
    fun setUp() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
        mealRepo = MealRepository(db.mealDao(), db.mealItemDao())
        restaurantRepo = RestaurantRepository(db.restaurantDao(), db.menuItemDao(), db.mealItemDao())
        userId = db.userDao().insert(User(username = "user", passwordHash = "h", displayName = "User"))
        db.restaurantDao().insertAll(Restaurant(id = restaurantId, name = "Grill", cuisine = "BBQ", address = "2 St"))
        db.menuItemDao().insertAll(MenuItem(id = menuItemId, restaurantId = restaurantId, name = "Ribs", description = "", price = 12.0))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun averageIsZeroBeforeAnyMeal() = runTest {
        assertEquals(0.0, restaurantRepo.getFlavourAverage(restaurantId, userId), 0.001)
    }

    @Test
    fun averageReflectsFirstMeal() = runTest {
        mealRepo.recordMeal(userId, restaurantId, "", listOf(Triple(menuItemId, 4, 3)))
        assertEquals(4.0, restaurantRepo.getFlavourAverage(restaurantId, userId), 0.001)
    }

    @Test
    fun averageUpdatesAfterSecondMeal() = runTest {
        mealRepo.recordMeal(userId, restaurantId, "", listOf(Triple(menuItemId, 4, 3)))
        mealRepo.recordMeal(userId, restaurantId, "", listOf(Triple(menuItemId, 2, 3)))
        assertEquals(3.0, restaurantRepo.getFlavourAverage(restaurantId, userId), 0.001)
    }

    @Test
    fun averageIsNotAffectedByOtherUsers() = runTest {
        val otherId = db.userDao().insert(User(username = "other", passwordHash = "h", displayName = "Other"))
        mealRepo.recordMeal(userId, restaurantId, "", listOf(Triple(menuItemId, 5, 5)))
        mealRepo.recordMeal(otherId, restaurantId, "", listOf(Triple(menuItemId, 1, 1)))
        assertEquals(5.0, restaurantRepo.getFlavourAverage(restaurantId, userId), 0.001)
    }
}
