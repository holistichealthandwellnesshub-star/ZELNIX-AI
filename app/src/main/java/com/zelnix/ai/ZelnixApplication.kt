package com.zelnix.ai

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.zelnix.ai.core.AppContainer

/** Application entry point. Owns the dependency container. */
class ZelnixApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.start()
    }
}

/** Gives ViewModel factories access to the [ZelnixApplication] instance. */
fun CreationExtras.zelnixApplication(): ZelnixApplication =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as? ZelnixApplication)
        ?: error("ZelnixApplication is not available from CreationExtras.")
