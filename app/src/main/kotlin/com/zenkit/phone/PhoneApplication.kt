package com.zenkit.phone

import android.app.Application
import com.zenkit.phone.data.AppContainer

class PhoneApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
