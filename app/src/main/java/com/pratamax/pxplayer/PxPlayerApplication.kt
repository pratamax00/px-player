package com.pratamax.pxplayer

import android.app.Application
import com.pratamax.pxplayer.core.storage.PxPlayerStore

class PxPlayerApplication : Application() {
    lateinit var store: PxPlayerStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = PxPlayerStore(this)
    }
}
