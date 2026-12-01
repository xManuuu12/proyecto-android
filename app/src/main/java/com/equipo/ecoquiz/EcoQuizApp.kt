package com.equipo.ecoquiz

import android.app.Application
import com.equipo.ecoquiz.core.di.AppContainer

class EcoQuizApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
