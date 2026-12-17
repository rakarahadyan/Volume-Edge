package com.raka.volumeedge.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.raka.volumeedge.data.EdgeSettings
import com.raka.volumeedge.ui.theme.VolumeEdgeTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    settings: EdgeSettings,
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    onToggleService: (Boolean) -> Unit,
    onTestPanel: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onUpdateSettings: (EdgeSettings) -> Unit,
    onResetSettings: () -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Volume Edge",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Kontrol volume cepat di tepi layar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ServiceStatusCard(
                isEnabled = settings.isEnabled,
                useSystemVolumePanel = settings.useSystemVolumePanel,
                hasOverlayPermission = hasOverlayPermission,
                onToggleService = onToggleService,
                onTestPanel = onTestPanel
            )

            PermissionsCard(
                hasOverlayPermission = hasOverlayPermission,
                hasNotificationPermission = hasNotificationPermission,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onRequestNotificationPermission = onRequestNotificationPermission
            )

            EdgeHandleCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings
            )

            PanelBehaviorCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onResetSettings = onResetSettings
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ServiceStatusCard(
    isEnabled: Boolean,
    useSystemVolumePanel: Boolean,
    hasOverlayPermission: Boolean,
    onToggleService: (Boolean) -> Unit,
    onTestPanel: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isEnabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        label = "statusCardColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isEnabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "statusContentColor"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnabled) "Layanan Aktif" else "Layanan Nonaktif",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isEnabled && useSystemVolumePanel -> "Geser garis tepi ke dalam untuk membuka volume bawaan"
                            isEnabled -> "Geser garis tepi ke dalam untuk membuka panel volume kustom"
                            !hasOverlayPermission -> "Izinkan tampil di atas aplikasi lain terlebih dahulu"
                            else -> "Aktifkan untuk menampilkan garis tepi di layar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.85f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onToggleService(!isEnabled) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(text = if (isEnabled) "Matikan" else "Aktifkan")
                }

                if (isEnabled) {
                    FilledTonalButton(
                        onClick = onTestPanel,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(text = "Uji Panel")
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsCard(
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    SectionCard(
        title = "Izin Aplikasi",
        icon = Icons.Rounded.Visibility
    ) {
        PermissionRow(
            title = "Tampil di Atas Aplikasi",
            subtitle = if (hasOverlayPermission) "Diizinkan" else "Wajib untuk menampilkan panel volume",
            isGranted = hasOverlayPermission,
            actionLabel = "Izinkan",
            onAction = onRequestOverlayPermission
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        PermissionRow(
            title = "Notifikasi Layanan",
            subtitle = if (hasNotificationPermission) "Diizinkan" else "Disarankan agar layanan stabil",
            isGranted = hasNotificationPermission,
            actionLabel = "Izinkan",
            onAction = onRequestNotificationPermission
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (isGranted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            },
            modifier = Modifier.size(22.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!isGranted) {
            OutlinedButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun EdgeHandleCard(
    settings: EdgeSettings,
    onUpdateSettings: (EdgeSettings) -> Unit
) {
    SectionCard(
        title = "Garis Tepi",
        icon = Icons.Rounded.PhoneAndroid
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sisi Layar",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = settings.isLeftSide,
                        onClick = { onUpdateSettings(settings.copy(isLeftSide = true)) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Kiri")
                    }
                    SegmentedButton(
                        selected = !settings.isLeftSide,
                        onClick = { onUpdateSettings(settings.copy(isLeftSide = false)) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Kanan")
                    }
                }
            }

            // Mini phone edge preview
            EdgeHandlePreview(settings = settings)
        }

        Spacer(modifier = Modifier.height(4.dp))

        LabeledSlider(
            label = "Posisi Vertikal",
            valueText = when {
                settings.handleOffsetPercent < -10 -> "Atas (${settings.handleOffsetPercent}%)"
                settings.handleOffsetPercent > 10 -> "Bawah (+${settings.handleOffsetPercent}%)"
                else -> "Tengah"
            },
            value = settings.handleOffsetPercent.toFloat(),
            valueRange = -40f..40f,
            onValueChange = {
                onUpdateSettings(settings.copy(handleOffsetPercent = it.roundToInt()))
            }
        )

        LabeledSlider(
            label = "Tinggi Garis",
            valueText = "${settings.handleHeightDp} dp",
            value = settings.handleHeightDp.toFloat(),
            valueRange = 80f..240f,
            onValueChange = {
                onUpdateSettings(settings.copy(handleHeightDp = it.roundToInt()))
            }
        )

        LabeledSlider(
            label = "Ketebalan",
            valueText = "${settings.handleWidthDp} dp",
            value = settings.handleWidthDp.toFloat(),
            valueRange = 3f..8f,
            steps = 4,
            onValueChange = {
                onUpdateSettings(settings.copy(handleWidthDp = it.roundToInt()))
            }
        )

        LabeledSlider(
            label = "Transparansi",
            valueText = "${settings.handleOpacityPercent}%",
            value = settings.handleOpacityPercent.toFloat(),
            valueRange = 20f..100f,
            onValueChange = {
                onUpdateSettings(settings.copy(handleOpacityPercent = it.roundToInt()))
            }
        )
    }
}

@Composable
private fun EdgeHandlePreview(settings: EdgeSettings) {
    val previewHeight = 104.dp
    val handleFraction = (settings.handleHeightDp / 240f).coerceIn(0.25f, 0.85f)
    val handleHeight = previewHeight * handleFraction
    val offsetY = (settings.handleOffsetPercent / 100f) * 70f

    Box(
        modifier = Modifier
            .width(56.dp)
            .height(previewHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .align(if (settings.isLeftSide) Alignment.CenterStart else Alignment.CenterEnd)
                .offset { IntOffset(0, offsetY.dp.roundToPx()) }
                .padding(horizontal = 2.dp)
                .width(settings.handleWidthDp.dp)
                .height(handleHeight)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.primary.copy(
                        alpha = settings.handleOpacityPercent / 100f
                    )
                )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PanelBehaviorCard(
    settings: EdgeSettings,
    onUpdateSettings: (EdgeSettings) -> Unit,
    onResetSettings: () -> Unit
) {
    SectionCard(
        title = "Perilaku Panel",
        icon = Icons.Rounded.Tune
    ) {
        Text(
            text = "Tipe Panel Volume",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !settings.useSystemVolumePanel,
                onClick = { onUpdateSettings(settings.copy(useSystemVolumePanel = false)) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("Panel Kustom")
            }
            SegmentedButton(
                selected = settings.useSystemVolumePanel,
                onClick = { onUpdateSettings(settings.copy(useSystemVolumePanel = true)) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("Volume Bawaan")
            }
        }

        AnimatedVisibility(visible = !settings.useSystemVolumePanel) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tutup Otomatis",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to "Tidak ada",
                        3 to "3 detik",
                        5 to "5 detik",
                        10 to "10 detik"
                    ).forEach { (seconds, label) ->
                        FilterChip(
                            selected = settings.autoCloseSeconds == seconds,
                            onClick = { onUpdateSettings(settings.copy(autoCloseSeconds = seconds)) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Getar Saat Disentuh",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Umpan balik haptik saat menggeser tepi layar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.hapticFeedback,
                onCheckedChange = { onUpdateSettings(settings.copy(hapticFeedback = it)) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onResetSettings) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Default")
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Preview(name = "Main Screen Light", showSystemUi = true)
@Composable
private fun MainScreenLightPreview() {
    VolumeEdgeTheme(darkTheme = false, dynamicColor = false) {
        MainScreen(
            settings = EdgeSettings(isEnabled = true, isLeftSide = false),
            hasOverlayPermission = true,
            hasNotificationPermission = true,
            onToggleService = {},
            onTestPanel = {},
            onRequestOverlayPermission = {},
            onRequestNotificationPermission = {},
            onUpdateSettings = {},
            onResetSettings = {}
        )
    }
}

@Preview(name = "Main Screen Dark", showSystemUi = true)
@Composable
private fun MainScreenDarkPreview() {
    VolumeEdgeTheme(darkTheme = true, dynamicColor = false) {
        MainScreen(
            settings = EdgeSettings(isEnabled = false, isLeftSide = true, handleOffsetPercent = -20),
            hasOverlayPermission = false,
            hasNotificationPermission = false,
            onToggleService = {},
            onTestPanel = {},
            onRequestOverlayPermission = {},
            onRequestNotificationPermission = {},
            onUpdateSettings = {},
            onResetSettings = {}
        )
    }
}
