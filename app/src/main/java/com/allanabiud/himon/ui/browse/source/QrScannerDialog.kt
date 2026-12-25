package com.allanabiud.himon.ui.browse.source

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Close
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory

/**
 * Fills the screen with the camera until it sees a QR code. Needs the permission to use it.
 *
 * @param error shown instead of the [hint] after a code that isn't the right one.
 * @param onScan returns whether the text of the code is the right one. Scanning goes on otherwise.
 */
@Composable
internal fun QrScannerDialog(
    title: String,
    hint: String,
    error: String,
    onScan: (String) -> Boolean,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnScan by rememberUpdatedState(onScan)
    var isWrongCode by remember { mutableStateOf(false) }
    val camera = remember {
        BarcodeView(context).apply {
            decoderFactory = DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
            decodeContinuous { result ->
                isWrongCode = !currentOnScan(result.text)
                if (!isWrongCode) stopDecoding()
            }
        }
    }
    LifecycleResumeEffect(camera) {
        camera.resume()
        onPauseOrDispose { camera.pause() }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AndroidView(factory = { camera }, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(260.dp)
                    .border(4.dp, Color.White, RoundedCornerShape(28.dp)),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(16.dp),
            ) {
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.background(BarColor, CircleShape),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.action_cancel),
                        tint = Color.White,
                    )
                }
                ScannerText(title, Modifier.align(Alignment.TopCenter))
                ScannerText(if (isWrongCode) error else hint, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun ScannerText(text: String, modifier: Modifier) {
    Text(
        text = text,
        modifier = modifier
            .background(BarColor, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        color = Color.White,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
}

private val BarColor = Color.Black.copy(alpha = 0.6f)
