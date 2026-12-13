package com.jorgeHernandez.mycloudstock

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore

class CloudStockApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.USE_EMULATORS) {
            Firebase.auth.useEmulator("10.0.2.2", 9099)
            Firebase.firestore.useEmulator("10.0.2.2", 8080)
        }
    }
}
