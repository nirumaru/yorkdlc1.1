package com.example.yorkdlc

import android.app.Application
import android.content.Context
import com.example.yorkdlc.data.db.AppDatabase
import com.example.yorkdlc.data.db.entity.MenuItem
import com.example.yorkdlc.data.db.entity.Restaurant
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.yorkdlc.data.repository.AuthRepository
import com.example.yorkdlc.data.repository.MealRepository
import com.example.yorkdlc.data.repository.RestaurantRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Manual dependency container — no DI framework needed. */
class AppContainer(context: Context) {
    val db: AppDatabase by lazy { AppDatabase.create(context) }
    val authRepo: AuthRepository by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        val prefs = EncryptedSharedPreferences.create(
            context, "auth_prefs", masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        AuthRepository(db.userDao(), prefs)
    }
    val restaurantRepo: RestaurantRepository by lazy {
        RestaurantRepository(db.restaurantDao(), db.menuItemDao(), db.mealItemDao())
    }
    val mealRepo: MealRepository by lazy { MealRepository(db.mealDao(), db.mealItemDao()) }
}

class YorkDlcApplication : Application() {

    val container by lazy { AppContainer(this) }

    private val db get() = container.db

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch { seedIfEmpty() }
    }

    private suspend fun seedIfEmpty() {
        if (db.restaurantDao().getAll().first().isNotEmpty()) return

        // imageUrl stores the drawable resource name (e.g. "restaurant_hairy_fig")
        val restaurants = listOf(
            Restaurant(name = "The Hairy Fig", cuisine = "British", address = "1 Gillygate, York",
                imageUrl = "restaurant_hairy_fig"),
            Restaurant(name = "Mannion & Co", cuisine = "Deli / Café", address = "1 Blake Street, York",
                imageUrl = "restaurant_mannion"),
            Restaurant(name = "El Piano", cuisine = "Vegan / Tapas", address = "15-17 Grape Lane, York",
                imageUrl = "restaurant_el_piano"),
            Restaurant(name = "Rustique", cuisine = "French", address = "28 Castlegate, York",
                imageUrl = "restaurant_rustique"),
            Restaurant(name = "Skosh", cuisine = "Modern British", address = "98 Micklegate, York",
                imageUrl = "restaurant_skosh")
        )

        data class MenuSeed(val name: String, val desc: String, val price: Double, val img: String)

        val menus = mapOf(
            "The Hairy Fig" to listOf(
                MenuSeed("Yorkshire Rarebit", "Toasted local sourdough with cheese sauce", 7.50, "food_yorkshire_rarebit"),
                MenuSeed("Pulled Pork Bun", "Slow-cooked pork, slaw, brioche bun", 9.00, "food_pulled_pork_bun"),
                MenuSeed("Seasonal Soup", "Chef's daily soup with crusty bread", 6.50, "food_seasonal_soup")
            ),
            "Mannion & Co" to listOf(
                MenuSeed("Poached Egg on Toast", "Free-range eggs, toasted artisan bread", 7.00, "food_poached_egg"),
                MenuSeed("Smoked Salmon Bagel", "House cream cheese, capers, dill", 10.50, "food_smoked_salmon_bagel"),
                MenuSeed("Cheese & Chutney Toastie", "Mature cheddar, homemade chutney", 8.00, "food_cheese_toastie")
            ),
            "El Piano" to listOf(
                MenuSeed("Mezze Plate", "Hummus, falafel, tabbouleh, flatbread", 11.00, "food_mezze_plate"),
                MenuSeed("Stuffed Peppers", "Rice, herbs, roasted tomato sauce", 9.50, "food_stuffed_peppers"),
                MenuSeed("Pakoras", "Spiced veg fritters with tamarind dip", 6.50, "food_pakoras")
            ),
            "Rustique" to listOf(
                MenuSeed("French Onion Soup", "Gruyère crouton, rich beef broth", 8.50, "food_french_onion_soup"),
                MenuSeed("Croque Monsieur", "Ham, béchamel, Emmental on pain de mie", 9.00, "food_croque_monsieur"),
                MenuSeed("Duck Confit", "Confit duck leg, lentils, red wine jus", 17.50, "food_duck_confit")
            ),
            "Skosh" to listOf(
                MenuSeed("Crispy Squid", "Yuzu mayo, chilli, spring onion", 8.50, "food_crispy_squid"),
                MenuSeed("Pulled Lamb Flatbread", "Harissa, pickled cucumber, mint yoghurt", 13.00, "food_pulled_lamb_flatbread"),
                MenuSeed("Chocolate Delice", "Salted caramel, honeycomb, vanilla ice cream", 8.00, "food_chocolate_delice")
            )
        )

        db.restaurantDao().insertAll(*restaurants.toTypedArray())
        val inserted = db.restaurantDao().getAll().first()
        inserted.forEach { r ->
            menus[r.name]?.forEach { seed ->
                db.menuItemDao().insertAll(
                    MenuItem(restaurantId = r.id, name = seed.name, description = seed.desc,
                        price = seed.price, imageUrl = seed.img)
                )
            }
        }
    }
}
