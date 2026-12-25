package com.allanabiud.himon.ui.base.activity

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.ui.base.delegate.SecureActivityDelegate
import com.allanabiud.himon.ui.base.delegate.SecureActivityDelegateImpl
import com.allanabiud.himon.ui.base.delegate.ThemingDelegate
import com.allanabiud.himon.ui.base.delegate.ThemingDelegateImpl
import com.allanabiud.himon.util.system.prepareTabletUiContext

open class BaseActivity :
    AppCompatActivity(),
    SecureActivityDelegate by SecureActivityDelegateImpl(),
    ThemingDelegate by ThemingDelegateImpl() {

    override fun attachBaseContext(newBase: Context) {
        val uiPreferences = newBase.appGraph.uiPreferences
        super.attachBaseContext(newBase.prepareTabletUiContext(uiPreferences))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyAppTheme(this)
        super.onCreate(savedInstanceState)
    }
}
