package com.example.yorkdlc.unit

import com.example.yorkdlc.data.db.entity.Meal
import com.example.yorkdlc.data.db.entity.Restaurant
import com.example.yorkdlc.data.db.relation.MealWithItems
import org.junit.Assert.*
import org.junit.Test

class ZeroVisitsScoreTest {

    private val mwi = MealWithItems(
        meal = Meal(id = 1, userId = 1, restaurantId = 1),
        restaurant = Restaurant(id = 1, name = "Test", cuisine = "Italian", address = "1 High St"),
        items = emptyList()
    )

    @Test
    fun emptyItemsReturnsZeroAverageFlavour() {
        assertEquals(0.0, mwi.averageFlavour, 0.001)
    }

    @Test
    fun emptyItemsReturnsZeroAveragePrice() {
        assertEquals(0.0, mwi.averagePrice, 0.001)
    }

    @Test
    fun emptyItemsReturnsZeroOverallScore() {
        assertEquals(0.0, mwi.averageScore, 0.001)
    }
}
