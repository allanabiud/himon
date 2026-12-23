package app.himon.crash

import android.content.Intent
import android.os.Bundle
import androidx.core.view.WindowCompat
import app.himon.presentation.crash.CrashScreen
import app.himon.ui.base.activity.BaseActivity
import app.himon.ui.main.MainActivity
import app.himon.util.view.setComposeContent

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
