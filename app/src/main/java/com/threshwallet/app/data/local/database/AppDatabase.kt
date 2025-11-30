package com.threshwallet.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.threshwallet.app.data.local.dao.UserDao
import com.threshwallet.app.data.local.entity.UserEntity

/**
 * Main Room database for the application
 *
 * To add entities:
 * 1. Create entity class in data/local/entity/
 * 2. Add entity to @Database entities array
 * 3. Create DAO interface in data/local/dao/
 * 4. Add abstract DAO function below
 * 5. Increment version number when schema changes
 * 6. Provide DAO in DatabaseModule
 */
@Database(
    entities = [
        UserEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao

    companion object {
        const val DATABASE_NAME = "app_database"
    }
}
