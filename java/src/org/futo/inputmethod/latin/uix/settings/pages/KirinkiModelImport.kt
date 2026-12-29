package org.futo.inputmethod.latin.uix.settings.pages

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.futo.inputmethod.latin.R
import org.futo.voiceinput.shared.kirinki.KirinkiBackend
import org.futo.voiceinput.shared.kirinki.KirinkiModelInstaller
import java.io.IOException

@Composable
internal fun KirinkiModelImportSetting() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var installed by remember { mutableStateOf(KirinkiBackend.isReady(appContext)) }
    var error by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            error = false
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val source = appContext.contentResolver.openInputStream(uri)
                            ?: throw IOException("Cannot open selected document")
                        source.use {
                            // Import never fetches from a server; the app stores a verified
                            // copy internally so no persistent URI grant is necessary.
                            KirinkiModelInstaller().install(it, KirinkiBackend.modelDirectory(appContext))
                        }
                    }
                    installed = true
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    error = true
                    installed = KirinkiBackend.isReady(appContext)
                } finally {
                    busy = false
                }
            }
        }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(stringResource(R.string.kirinki_model_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(if (installed) R.string.kirinki_installed else R.string.kirinki_model_missing))
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.kirinki_import_instructions), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { picker.launch(arrayOf("*/*")) },
            enabled = !busy
        ) {
            Text(stringResource(if (installed) R.string.kirinki_replace else R.string.kirinki_import))
        }
        if (busy) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(R.string.kirinki_verifying))
        }
        if (error) {
            Text(
                stringResource(R.string.kirinki_import_error),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
