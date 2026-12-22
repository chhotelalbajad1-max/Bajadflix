package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.firebase.BajadCloudRepository
import com.example.data.local.BajadFlixDatabase
import com.example.data.local.PreferencesStore
import com.example.data.repository.BajadRepository
import com.google.firebase.firestore.FirebaseFirestore

class BajadFlixApp : Application() {
    lateinit var repository: BajadRepository
        private set

    lateinit var cloudRepository: BajadCloudRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = Room.databaseBuilder(
            applicationContext,
            BajadFlixDatabase::class.java,
            "bajad_flix.db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()

        val prefs = PreferencesStore(applicationContext)
        repository = BajadRepository(applicationContext, database, prefs)

        // Bind strictly to the provisioned named Firestore database ID (never default).
        val firestore = FirebaseFirestore.getInstance(
            applicationContext.getString(R.string.firestore_database_id)
        )
        cloudRepository = BajadCloudRepository(firestore)
    }
}
