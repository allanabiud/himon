package com.allanabiud.himon.crash

import android.content.Intent
import android.os.Bundle
import androidx.core.view.WindowCompat
import com.allanabiud.himon.presentation.crash.CrashScreen
import com.allanabiud.himon.ui.base.activity.BaseActivity
import com.allanabiud.himon.ui.main.MainActivity
import com.allanabiud.himon.util.view.setComposeContent

class CrashActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        val exception = GlobalExceptionHandler.getThrowableFromIntent(intent)
        setComposeContent {
            CrashScreen(
                exception = exception,
                onRestartClick = {
                    finishAffinity()
                    startActivity(Intent(this@CrashActivity, MainActivity::class.java))
                },
            )
        }
    }
}
