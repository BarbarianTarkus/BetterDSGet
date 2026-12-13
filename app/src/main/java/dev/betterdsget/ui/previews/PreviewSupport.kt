package dev.betterdsget.ui.previews

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.dsm.api.TaskAdditional
import dev.betterdsget.dsm.api.TaskDetail
import dev.betterdsget.dsm.api.TaskFile
import dev.betterdsget.dsm.api.TaskPeer
import dev.betterdsget.dsm.api.TaskTracker
import dev.betterdsget.dsm.api.TaskTransfer
import dev.betterdsget.ui.theme.BetterDSGetTheme
import dev.betterdsget.ui.theme.LocalExtendedColors

/** Light and dark phone preview of one composable. */
@Preview(name = "Light", widthDp = 360, heightDp = 780, showBackground = true)
@Preview(
    name = "Dark",
    widthDp = 360,
    heightDp = 780,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
annotation class PreviewLightDark

/** Hosts a preview in the app theme, on the app background, without dynamic color. */
@Composable
fun PreviewSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BetterDSGetTheme(dynamicColor = false) {
        Surface(modifier = modifier, color = MaterialTheme.colorScheme.background) {
            Column(content = content)
        }
    }
}

/** One task with plausible values for every field the task UI reads. */
internal fun previewTask(
    id: String = "dbid_1",
    title: String = "ubuntu-24.04.1-desktop-amd64.iso",
    status: String = "downloading",
    size: Long = 5_800_000_000,
    downloaded: Long = 2_300_000_000,
    uploaded: Long = 310_000_000,
    downloadSpeed: Long = 11_800_000,
    uploadSpeed: Long = 420_000,
): DsTask = DsTask(
    id = id,
    title = title,
    type = "bt",
    status = status,
    size = size,
    username = "admin",
    additional = TaskAdditional(
        detail = TaskDetail(
            destination = "/volume1/downloads",
            uri = "magnet:?xt=urn:btih:0000000000000000000000000000000000000000",
            priority = "auto",
            create_time = 1_700_000_000,
            error_detail = "Tracker did not respond".takeIf { status == "error" },
            connected_seeders = 12,
            connected_leechers = 3,
            total_peers = 42,
        ),
        transfer = TaskTransfer(
            size_downloaded = downloaded,
            size_uploaded = uploaded,
            speed_download = downloadSpeed,
            speed_upload = uploadSpeed,
        ),
        file = listOf(
            previewFile(index = 0, size = size, downloaded = downloaded),
            previewFile(index = 1, name = "README.txt", size = 2_400, downloaded = 2_400),
        ),
        tracker = listOf(previewTracker()),
        peer = listOf(previewPeer()),
    ),
)

internal fun previewFile(
    index: Int = 0,
    name: String = "ubuntu-24.04.1-desktop-amd64.iso",
    size: Long = 5_800_000_000,
    downloaded: Long = 2_300_000_000,
): TaskFile = TaskFile(
    index = index,
    filename = name,
    size = size,
    size_downloaded = downloaded,
    priority = "high",
)

internal fun previewTracker(): TaskTracker = TaskTracker(
    url = "udp://tracker.opentrackr.org:1337/announce",
    status = "Success",
    seeds = 21,
    peers = 8,
)

internal fun previewPeer(): TaskPeer = TaskPeer(
    address = "203.0.113.7:51413",
    agent = "qBittorrent/5.0",
    progress = 0.62,
    speed_download = 240_000,
    speed_upload = 12_000,
)

/** Every color role the app draws with, so palette changes are reviewable. */
@PreviewLightDark
@Composable
private fun PalettePreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val scheme = MaterialTheme.colorScheme
            PaletteRow("primary", scheme.primary, scheme.onPrimary)
            PaletteRow("primaryContainer", scheme.primaryContainer, scheme.onPrimaryContainer)
            PaletteRow("secondaryContainer", scheme.secondaryContainer, scheme.onSecondaryContainer)
            PaletteRow("tertiaryContainer", scheme.tertiaryContainer, scheme.onTertiaryContainer)
            PaletteRow("error", scheme.error, scheme.onError)
            PaletteRow("surfaceContainerHigh", scheme.surfaceContainerHigh, scheme.onSurface)
            PaletteRow("outline", scheme.outline, scheme.surface)
            val extended = LocalExtendedColors.current
            PaletteRow("success", extended.successContainer, extended.onSuccessContainer)
            PaletteRow("warning", extended.warningContainer, extended.onWarningContainer)
            Text("headlineMediumEmphasized", style = MaterialTheme.typography.headlineMediumEmphasized)
            Text("titleMedium", style = MaterialTheme.typography.titleMedium)
            Text("bodyMedium", style = MaterialTheme.typography.bodyMedium)
            Text("labelSmall", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PaletteRow(name: String, container: Color, content: Color) {
    Surface(shape = MaterialTheme.shapes.small, color = container, contentColor = content) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
