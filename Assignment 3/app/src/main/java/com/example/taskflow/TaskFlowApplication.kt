package com.example.taskflow

import android.app.Application
import com.example.taskflow.di.AppContainer
import com.example.taskflow.di.DefaultAppContainer

class TaskFlowApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
