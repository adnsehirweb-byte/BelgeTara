package com.belgetara.app

import android.app.Application
import com.belgetara.app.data.local.AppDatabase
import com.belgetara.app.data.repository.DocumentRepository

class BelgeTaraApp : Application() {
    lateinit var repository: DocumentRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        repository = DocumentRepository(this, db.documentDao())
    }
}
