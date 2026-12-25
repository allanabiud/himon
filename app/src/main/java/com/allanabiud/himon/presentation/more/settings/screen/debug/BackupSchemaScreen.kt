package com.allanabiud.himon.presentation.more.settings.screen.debug

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.core.navigation.BackupSchemaRoute
import com.allanabiud.himon.core.navigation.LocalNavigator
import com.allanabiud.himon.data.backup.models.Backup
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.ContentCopy
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.components.AppBarActions
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.util.system.copyToClipboard
import kotlinx.serialization.protobuf.schema.ProtoBufSchemaGenerator

@Composable
fun BackupSchemaScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    val schema = remember { ProtoBufSchemaGenerator.generateSchemaText(Backup.serializer().descriptor) }

    Scaffold(
        topBar = {
            AppBar(
                title = BackupSchemaRoute.TITLE,
                navigateUp = navigator::pop,
                actions = {
                    AppBarActions(
                        listOf(
                            AppBar.Action(
                                title = stringResource(MR.strings.action_copy_to_clipboard),
                                icon = MaterialSymbols.Rounded.ContentCopy,
                                onClick = {
                                    context.copyToClipboard(BackupSchemaRoute.TITLE, schema)
                                },
                            ),
                        ),
                    )
                },
                scrollBehavior = it,
            )
        },
    ) { contentPadding ->
        Text(
            text = schema,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(16.dp),
            fontFamily = FontFamily.Monospace,
        )
    }
}
