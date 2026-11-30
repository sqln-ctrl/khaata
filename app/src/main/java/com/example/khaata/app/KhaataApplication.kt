package com.example.khaata.app

import android.app.Application

class KhaataApplication : Application() {
    val container by lazy { AppContainer(this) }
}
