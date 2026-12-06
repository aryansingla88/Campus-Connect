package com.example.campusconnect.feature.appupdate.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.campusconnect.BuildConfig
import com.example.campusconnect.core.network.RetrofitClient
import com.example.campusconnect.feature.appupdate.data.remote.AppVersionResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppUpdateGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var updateInfo by remember { mutableStateOf<AppVersionResponse?>(null) }
    var isMandatory by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // The update check is deliberately non-blocking. If the tunnel is offline,
        // the existing app remains usable and the check is retried next launch.
        val response = runCatching {
            withContext(Dispatchers.IO) {
                RetrofitClient.appUpdateApi.getVersion(channel = "BETA")
            }
        }.getOrNull()

        if (response?.isSuccessful == true) {
            val version = response.body()?.takeIf { it.success }?.data
            if (version != null) {
                val installedVersionCode = BuildConfig.VERSION_CODE
                val mandatory = installedVersionCode < version.minimumSupportedVersionCode
                val optional = installedVersionCode < version.latestVersionCode
                if (mandatory || optional) {
                    updateInfo = version
                    isMandatory = mandatory
                }
            }
        }
    }

    content()

    updateInfo?.let { version ->
        val downloadUrl = version.downloadUrl?.trim()?.takeIf { url ->
            val parsed = Uri.parse(url)
            parsed.scheme == "https" || parsed.scheme == "http"
        }

        AlertDialog(
            onDismissRequest = {
                if (!isMandatory) updateInfo = null
            },
            title = {
                Text(if (isMandatory) "Update required" else "CampusConnect update available")
            },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("Version ${version.latestVersionName} is available.")
                    version.releaseNotes?.takeIf(String::isNotBlank)?.let { notes ->
                        androidx.compose.foundation.layout.Spacer(
                            Modifier.height(10.dp)
                        )
                        Text(notes)
                    }
                    if (downloadUrl == null) {
                        androidx.compose.foundation.layout.Spacer(
                            Modifier.height(10.dp)
                        )
                        Text("The update download link is not available yet. Please try again later.")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = downloadUrl != null,
                    onClick = {
                        downloadUrl?.let { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    }
                ) {
                    Text("Update now")
                }
            },
            dismissButton = if (isMandatory) null else {
                {
                    TextButton(onClick = { updateInfo = null }) {
                        Text("Later")
                    }
                }
            }
        )
    }
}
