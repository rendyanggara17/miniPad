package dev.vulcanlauncher.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.widget.LinearLayout
import dev.vulcanlauncher.MainActivity
import dev.vulcanlauncher.R
import dev.vulcanlauncher.SettingsActivity
import dev.vulcanlauncher.panel
import dev.vulcanlauncher.share.ScreenShareService
import dev.vulcanlauncher.ui.listItem
import dev.vulcanlauncher.ui.symbol
import dev.vulcanlauncher.ui.text
import dev.vulcanlauncher.ui.tonalButton
import kotlin.math.roundToInt

/**
 * Settings → Screen share: the only entry point that starts a local screen-share session. Mirrors the tablet's screen
 * to a self-contained web viewer on the same Wi-Fi and exchanges clipboard text manually; stops via the visible
 * foreground notification or the Stop button here.
 */
fun SettingsActivity.screenSharePage(list: LinearLayout) {
    val pad = (32 * dp).roundToInt()
    list.addView(
        text(getString(R.string.share_intro), 14f, m3.onSurfaceVariant).apply {
            setPadding(pad, (8 * dp).roundToInt(), pad, 0)
        },
    )
    val error = ScreenShareService.lastError
    if (error != null && !ScreenShareService.isStarting && ScreenShareService.activeUrls.isEmpty()) {
        list.addView(
            text(error, 14f, m3.error).apply {
                setPadding(pad, (8 * dp).roundToInt(), pad, 0)
            },
        )
    }
    val urls = ScreenShareService.activeUrls
    when {
        ScreenShareService.isStarting -> {
            panel(
                list,
                getString(R.string.share_starting),
                listOf(
                    listItem(
                        symbol("screen", m3.onPrimaryContainer),
                        getString(R.string.share_starting),
                        getString(R.string.share_starting_info),
                        onClick = null,
                    ),
                ),
            )
        }
        urls.isNotEmpty() -> {
            panel(
                list,
                getString(R.string.share_active),
                listOf(
                    listItem(
                        symbol("link", m3.onSurfaceVariant),
                        getString(R.string.share_link_label),
                        urls.joinToString("\n") + "\n" + getString(R.string.share_link_info),
                        trailing =
                            tonalButton(getString(R.string.share_copy_link)) {
                                copyShareLink(urls.first())
                            },
                        summaryLines = 8,
                        onClick = { copyShareLink(urls.first()) },
                    ),
                    listItem(
                        symbol("screen", m3.onSurfaceVariant),
                        getString(R.string.share_tablet_clipboard),
                        getString(R.string.share_tablet_clipboard_info),
                        trailing =
                            tonalButton(getString(R.string.share_send)) {
                                sendClipboardToBrowser()
                            },
                        onClick = null,
                    ),
                    listItem(
                        symbol("link", m3.onSurfaceVariant),
                        getString(R.string.share_browser_clipboard),
                        ScreenShareService.lastBrowserClipboard ?: getString(R.string.share_browser_clipboard_none),
                        summaryLines = 4,
                        onClick = null,
                    ),
                    listItem(
                        symbol("close", m3.onSurfaceVariant),
                        getString(R.string.share_stop),
                        getString(R.string.share_stop_info),
                        trailing =
                            tonalButton(getString(R.string.share_stop)) {
                                ScreenShareService.stop(this)
                                refresh()
                            },
                        onClick = null,
                    ),
                ),
            )
        }
        else -> {
            panel(
                list,
                getString(R.string.screen_share),
                listOf(
                    listItem(
                        symbol("screen", m3.onPrimaryContainer),
                        getString(R.string.share_start),
                        getString(R.string.share_start_info),
                        trailing =
                            tonalButton(getString(R.string.share_start_button)) {
                                startScreenShare()
                            },
                        onClick = null,
                    ),
                ),
            )
        }
    }
    list.addView(
        text(getString(R.string.share_privacy_note), 13f, m3.onSurfaceVariant).apply {
            setPadding(pad, (12 * dp).roundToInt(), pad, (16 * dp).roundToInt())
        },
    )
}

/** Asks for notification permission on Android 13+ (so the active-session notification can be seen), then consent. */
internal fun SettingsActivity.startScreenShare() {
    if (
        Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        pendingShareStart = true
        requestPermissionsSafely(arrayOf(Manifest.permission.POST_NOTIFICATIONS), MainActivity.REQ_SHARE_NOTIFICATIONS)
        return
    }
    launchScreenCaptureConsent()
}

/** Android's own MediaProjection consent prompt; the result starts [ScreenShareService]. */
internal fun SettingsActivity.launchScreenCaptureConsent() {
    val manager = getSystemService(MediaProjectionManager::class.java)
    if (manager == null) {
        toast(R.string.share_failed_start)
        return
    }
    @Suppress("DEPRECATION") startActivityForResult(manager.createScreenCaptureIntent(), MainActivity.REQ_SCREEN_SHARE)
}

private fun SettingsActivity.copyShareLink(url: String) {
    runCatching {
        getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText(getString(R.string.share_link_label), url))
    }
        .onSuccess { toast(R.string.share_link_copied) }
        .onFailure { toast(R.string.share_copy_failed) }
}

private fun SettingsActivity.sendClipboardToBrowser() {
    val clip = runCatching {
        getSystemService(ClipboardManager::class.java)
            ?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
    }
        .getOrNull()
        .orEmpty()
    if (clip.isEmpty()) {
        toast(R.string.share_tablet_clip_empty)
        return
    }
    if (ScreenShareService.sendTabletClipboard(clip)) toast(R.string.share_tablet_clip_sent)
    else toast(R.string.share_tablet_clip_failed)
}
