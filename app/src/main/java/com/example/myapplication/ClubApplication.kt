package com.example.myapplication

import android.app.Application
import com.example.myapplication.data.ClubDatabase
import com.example.myapplication.data.ClubRepository

class ClubApplication : Application() {
    val database by lazy { ClubDatabase.getDatabase(this) }
    val repository by lazy { ClubRepository(database.clubDao()) }
}
