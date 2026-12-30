package com.example.distlamp

import android.app.Application

class DistLampApp : Application() {
    /** Partagé par l'écran et le service, pour qu'ils voient le même état. */
    val controleur by lazy { LampController(this) }
}
