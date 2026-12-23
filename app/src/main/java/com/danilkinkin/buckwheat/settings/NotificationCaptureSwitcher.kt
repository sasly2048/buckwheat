package com.danilkinkin.buckwheat.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.hilt.navigation.compose.hiltViewModel
import com.danilkinkin.buckwheat.R
import com.danilkinkin.buckwheat.autocapture.DEFAULT_PAYMENT_PACKAGES
import com.danilkinkin.buckwheat.autocapture.KNOWN_PAYMENT_APPS
import com.danilkinkin.buckwheat.base.ButtonRow
import com.danilkinkin.buckwheat.base.CheckedRow
import com.danilkinkin.buckwheat.data.AppViewModel

/** Installed apps worth listing: known payment apps, then everything launchable. */
private fun installedApps(context: Context): List<Pair<String, String>> {
    val pm = context.packageManager
    val launchable = pm.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0,
    ).map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        .filter { it.first != context.packageName }
        .distinctBy { it.first }
    val installed = launchable.map { it.first }.toSet()
    return KNOWN_PAYMENT_APPS.toList().filter { it.first in installed } +
            launchable.filter { it.first !in KNOWN_PAYMENT_APPS }.sortedBy { it.second.lowercase() }
}

private fun isListenerGranted(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
    return flat.split(":").any { it.startsWith(context.packageName + "/") }
}

@Composable
fun NotificationCaptureSwitcher(appViewModel: AppViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val enabled by appViewModel.autoCaptureEnabled.observeAsState(false)
    val packages by appViewModel.autoCapturePackages.observeAsState(DEFAULT_PAYMENT_PACKAGES)
    var showAppsDialog by remember { mutableStateOf(false) }
    var accessGranted by remember { mutableStateOf(isListenerGranted(context)) }
    LifecycleResumeEffect(Unit) {
        accessGranted = isListenerGranted(context)
        onPauseOrDispose { }
    }
    val openAccessSettings = {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
    // Our own notifications are optional (they carry Undo), so continue either way.
    val askToNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (!accessGranted) openAccessSettings()
    }

    val apps = remember { installedApps(context) }

    CheckedRow(
        checked = enabled,
        onValueChange = {
            appViewModel.setAutoCaptureEnabled(it)
            if (it && Build.VERSION.SDK_INT >= 33) askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
            else if (it && !accessGranted) openAccessSettings()
        },
        text = stringResource(R.string.auto_capture_label),
        description = stringResource(R.string.auto_capture_description),
    )
    ButtonRow(
        icon = painterResource(R.drawable.ic_settings),
        text = stringResource(R.string.auto_capture_access_label),
        endCaption = stringResource(
            if (accessGranted) R.string.auto_capture_access_granted
            else R.string.auto_capture_access_denied
        ),
        onClick = openAccessSettings,
    )
    ButtonRow(
        icon = painterResource(R.drawable.ic_info),
        text = stringResource(R.string.auto_capture_apps_label),
        endCaption = apps.count { it.first in packages }.toString(),
        onClick = { showAppsDialog = true },
    )

    if (showAppsDialog) {
        var working by remember { mutableStateOf(packages) }
        var query by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAppsDialog = false },
            title = { Text(stringResource(R.string.auto_capture_apps_label)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.auto_capture_search)) },
                    )
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(apps.filter { it.second.contains(query, ignoreCase = true) }, { it.first }) { (pkg, label) ->
                            CheckedRow(
                                checked = pkg in working,
                                onValueChange = { working = if (it) working + pkg else working - pkg },
                                text = label,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    appViewModel.setAutoCapturePackages(working)
                    showAppsDialog = false
                }) { Text(stringResource(R.string.auto_capture_apps_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAppsDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
