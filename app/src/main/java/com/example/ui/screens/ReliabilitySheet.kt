package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.util.PermissionHelper
import com.example.util.ReliabilityStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliabilitySheet(
    status: ReliabilityStatus,
    onRequestNotifications: () -> Unit,
    onRequestActivity: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.reliability_check_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.reliability_check_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PermissionCheckRow(
                icon = Icons.Filled.NotificationsActive,
                title = stringResource(R.string.perm_notifications_title),
                description = stringResource(R.string.perm_notifications_desc),
                granted = status.notificationsGranted,
                tag = "grant_notifications_button",
                onGrant = onRequestNotifications
            )
            PermissionCheckRow(
                icon = Icons.Filled.AlarmOn,
                title = stringResource(R.string.perm_exact_alarm_title),
                description = stringResource(R.string.perm_exact_alarm_desc),
                granted = status.exactAlarmGranted,
                tag = "grant_exact_alarm_button",
                onGrant = { PermissionHelper.openExactAlarmSettings(context) }
            )
            PermissionCheckRow(
                icon = Icons.Filled.BatteryChargingFull,
                title = stringResource(R.string.perm_battery_title),
                description = stringResource(R.string.perm_battery_desc),
                granted = status.batteryUnrestricted,
                tag = "grant_battery_button",
                onGrant = { PermissionHelper.openIgnoreBatteryOptimization(context) }
            )
            PermissionCheckRow(
                icon = Icons.Filled.Fullscreen,
                title = stringResource(R.string.perm_fullscreen_title),
                description = stringResource(R.string.perm_fullscreen_desc),
                granted = status.fullScreenGranted,
                tag = "grant_fullscreen_button",
                onGrant = { PermissionHelper.openFullScreenIntentSettings(context) }
            )
            PermissionCheckRow(
                icon = Icons.Filled.DirectionsWalk,
                title = stringResource(R.string.perm_activity_title),
                description = stringResource(R.string.perm_activity_desc),
                granted = status.activityGranted,
                tag = "grant_activity_button",
                onGrant = onRequestActivity
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.oem_battery_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { PermissionHelper.openAppDetailsSettings(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_app_info_button")
                ) {
                    Text("App Info")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("close_reliability_sheet_button")
                ) {
                    Text(stringResource(R.string.action_done))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PermissionCheckRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    tag: String,
    onGrant: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (granted) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = stringResource(R.string.status_granted),
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Button(
                    onClick = onGrant,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(tag)
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = " " + stringResource(R.string.action_grant),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
