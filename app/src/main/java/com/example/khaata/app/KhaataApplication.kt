package com.example.khaata.app

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

class KhaataApplication : Application(), ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
    val container by lazy { AppContainer(this) }
}
