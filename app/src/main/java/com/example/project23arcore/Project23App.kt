package com.example.project23arcore

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class Project23App : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

