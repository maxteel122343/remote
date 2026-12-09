package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.network.RemoteJobsApiClient
import com.example.data.repository.RemoteHubRepository

class RemoteHubApplication : Application() {
    val repository: RemoteHubRepository by lazy {
        val db = AppDatabase.getInstance(this)
        val api = RemoteJobsApiClient()
        RemoteHubRepository(this, db, api)
    }
}
