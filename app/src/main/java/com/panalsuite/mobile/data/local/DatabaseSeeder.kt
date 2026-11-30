package com.panalsuite.mobile.data.local

class DatabaseSeeder(private val database: PanalSuiteDatabase) {

    suspend fun seedIfEmpty() {
        if (database.userDao().count() > 0) return
        database.userDao().insertAll(SeedData.users())
    }
}