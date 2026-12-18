package com.example.ui.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.ReleaseInfo
import com.example.data.UpdateCheck
import com.example.data.UpdateManager
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.FaIcon
import com.example.ui.theme.HairlineTitanium
import com.example.ui.theme.MachinedElevated
import com.example.ui.theme.MutedTitanium
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalWhite
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SilverEngraving
import com.example.ui.theme.TelemetryAmber
import kotlinx.coroutines.launch
import java.io.File

private const val TELEGRAM_URL = "https://t.me/hanzdevoffc"
private const val SUPPORT_URL = "https://saweria.co/hanzreally"

private sealed interface UpdateUi {
    data object Idle : UpdateUi
    data object Checking : UpdateUi
    data object UpToDate : UpdateUi
    data object Failed : UpdateUi
    data object DownloadFailed : UpdateUi
    data class Available(val release: ReleaseInfo) : UpdateUi
    data class Downloading(val percent: Int) : UpdateUi
    data class Ready(val file: File) : UpdateUi
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UpdateUi>(UpdateUi.Idle) }
    var lastRelease by remember { mutableStateOf<ReleaseInfo?>(null) }

    BackHandler(onBack = onBack)

    fun check() {
        state = UpdateUi.Checking
        scope.launch {
            state = when (val result = UpdateManager.check()) {
                is UpdateCheck.Available -> {
                    lastRelease = result.release
                    UpdateUi.Available(result.release)
                }
                UpdateCheck.UpToDate -> UpdateUi.UpToDate
                UpdateCheck.Failed -> UpdateUi.Failed
            }
        }
    }

    fun download(release: ReleaseInfo) {
        val url = release.apkUrl
        if (url == null) {
            openUrl(context, release.pageUrl)
            return
        }
        state = UpdateUi.Downloading(0)
        scope.launch {
            val file = UpdateManager.download(context, url) { state = UpdateUi.Downloading(it) }
            state = if (file != null) UpdateUi.Ready(file) else UpdateUi.DownloadFailed
        }
    }

    fun install(file: File) {
        if (!UpdateManager.canInstall(context)) {
            Toast.makeText(context, R.string.update_permission_needed, Toast.LENGTH_LONG).show()
            UpdateManager.openInstallPermission(context)
            return
        }
        UpdateManager.install(context, file)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(FaIcon.ArrowLeft),
                    contentDescription = stringResource(R.string.action_back),
                    tint = OpticalWhite
                )
            }
            Text(
                text = stringResource(R.string.about_title),
                style = MaterialTheme.typography.headlineSmall,
                color = OpticalWhite
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RoundedImage(R.drawable.blick_logo, radius = 24)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = OpticalWhite
                )
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTitanium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.about_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverEngraving
                )
            }

            SectionCard(title = stringResource(R.string.update_section)) {
                UpdateBlock(
                    state = state,
                    onCheck = { check() },
                    onDownload = { download(it) },
                    onInstall = { install(it) },
                    onOpenPage = { openUrl(context, it) },
                    lastRelease = lastRelease
                )
            }

            SectionCard(title = stringResource(R.string.about_developer_section)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RoundedImage(R.drawable.dev_avatar, radius = 48, size = 64)
                    Column {
                        Text(
                            text = stringResource(R.string.about_developer_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = OpticalWhite
                        )
                        Text(
                            text = stringResource(R.string.about_telegram_handle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedTitanium
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                LinkRow(
                    icon = Icons.AutoMirrored.Filled.Send,
                    title = stringResource(R.string.about_telegram),
                    subtitle = stringResource(R.string.about_telegram_handle),
                    onClick = { openUrl(context, TELEGRAM_URL) }
                )
                Spacer(Modifier.height(8.dp))
                LinkRow(
                    icon = Icons.Filled.Coffee,
                    title = stringResource(R.string.about_support),
                    subtitle = stringResource(R.string.about_support_hint),
                    onClick = { openUrl(context, SUPPORT_URL) }
                )
            }
        }
    }
}

@Composable
private fun RoundedImage(res: Int, radius: Int, size: Int = 96) {
    androidx.compose.foundation.Image(
        painter = painterResource(res),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(radius.dp))
            .border(1.dp, HairlineTitanium, RoundedCornerShape(radius.dp))
    )
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AnodizedSurface)
            .border(1.dp, HairlineTitanium, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MutedTitanium
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun LinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MachinedElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OpticalWhite,
            modifier = Modifier.size(22.dp)
        )
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = OpticalWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MutedTitanium)
        }
    }
}

@Composable
private fun ActionButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(if (enabled) OpticalWhite else MachinedElevated)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (enabled) ObsidianBlack else MutedTitanium
        )
    }
}

@Composable
private fun UpdateBlock(
    state: UpdateUi,
    onCheck: () -> Unit,
    onDownload: (ReleaseInfo) -> Unit,
    onInstall: (File) -> Unit,
    onOpenPage: (String) -> Unit,
    lastRelease: ReleaseInfo?
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = SilverEngraving,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = when (state) {
                    UpdateUi.Idle -> stringResource(R.string.about_version, BuildConfig.VERSION_NAME)
                    UpdateUi.Checking -> stringResource(R.string.update_checking)
                    UpdateUi.UpToDate -> stringResource(R.string.update_up_to_date)
                    UpdateUi.Failed -> stringResource(R.string.update_failed)
                    UpdateUi.DownloadFailed -> stringResource(R.string.update_download_failed)
                    is UpdateUi.Available -> stringResource(R.string.update_available, state.release.version)
                    is UpdateUi.Downloading -> stringResource(R.string.update_downloading, state.percent)
                    is UpdateUi.Ready -> stringResource(R.string.update_ready)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = when (state) {
                    UpdateUi.UpToDate -> SignalGreen
                    is UpdateUi.Available -> TelemetryAmber
                    else -> OpticalWhite
                }
            )
        }

        when (state) {
            UpdateUi.Checking -> CircularProgressIndicator(
                color = OpticalWhite,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp)
            )
            is UpdateUi.Downloading -> LinearProgressIndicator(
                progress = { state.percent / 100f },
                color = OpticalWhite,
                trackColor = MachinedElevated,
                modifier = Modifier.fillMaxWidth()
            )
            is UpdateUi.Available -> {
                if (state.release.notes.isNotBlank()) {
                    Text(
                        text = state.release.notes.take(600),
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverEngraving
                    )
                }
                ActionButton(
                    label = stringResource(
                        if (state.release.apkUrl != null) R.string.update_download else R.string.update_open_page
                    ),
                    onClick = { onDownload(state.release) }
                )
            }
            is UpdateUi.Ready -> ActionButton(
                label = stringResource(R.string.update_install),
                onClick = { onInstall(state.file) }
            )
            UpdateUi.DownloadFailed -> ActionButton(
                label = stringResource(R.string.update_download),
                onClick = { lastRelease?.let(onDownload) ?: onCheck() }
            )
            else -> Unit
        }

        if (state == UpdateUi.Idle || state == UpdateUi.UpToDate || state == UpdateUi.Failed) {
            ActionButton(label = stringResource(R.string.update_check), onClick = onCheck)
        }
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: ActivityNotFoundException) {
    }
}
