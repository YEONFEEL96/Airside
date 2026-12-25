package dev.badalab.airside.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Bluetooth
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Wifi
import dev.badalab.airside.R

enum class PermissionKind {
    BLUETOOTH,
    NEARBY_WIFI,
    LOCATION,
    NOTIFICATIONS,
}

data class PermissionItem(
    val kind: PermissionKind,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val required: Boolean,
)

object PermissionGuide {
    fun itemsForSdk(sdkInt: Int): List<PermissionItem> = buildList {
        if (sdkInt >= 31) {
            add(
                PermissionItem(
                    kind = PermissionKind.BLUETOOTH,
                    titleRes = R.string.perm_bluetooth_title,
                    descriptionRes = R.string.perm_bluetooth_desc,
                    required = true,
                ),
            )
        }
        if (sdkInt >= 33) {
            add(
                PermissionItem(
                    kind = PermissionKind.NEARBY_WIFI,
                    titleRes = R.string.perm_wifi_title,
                    descriptionRes = R.string.perm_wifi_desc,
                    required = true,
                ),
            )
        }
        if (sdkInt <= 32) {
            add(
                PermissionItem(
                    kind = PermissionKind.LOCATION,
                    titleRes = R.string.perm_location_title,
                    descriptionRes = R.string.perm_location_desc,
                    required = true,
                ),
            )
        }
        if (sdkInt >= 33) {
            add(
                PermissionItem(
                    kind = PermissionKind.NOTIFICATIONS,
                    titleRes = R.string.perm_notifications_title,
                    descriptionRes = R.string.perm_notifications_desc,
                    required = false,
                ),
            )
        }
    }
}

@Composable
fun PermissionGuideScreen(
    deniedHint: String? = null,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val items = PermissionGuide.itemsForSdk(Build.VERSION.SDK_INT)
    val requiredItems = items.filter { it.required }
    val optionalItems = items.filter { !it.required }
    val scrollState = rememberScrollState()
    val pageBg = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surface
    }

    Scaffold(containerColor = pageBg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 36.dp, bottom = 22.dp),
            ) {
                Text(
                    text = stringResource(R.string.perm_headline),
                    fontSize = 23.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (scrollState.value > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(14.dp))

                if (requiredItems.isNotEmpty()) {
                    PermissionSection(
                        title = stringResource(R.string.perm_section_required),
                        items = requiredItems,
                    )
                }

                if (optionalItems.isNotEmpty()) {
                    Spacer(Modifier.height(34.dp))
                    PermissionSection(
                        title = stringResource(R.string.perm_section_optional),
                        items = optionalItems,
                    )
                }

                if (!deniedHint.isNullOrEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = deniedHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                            TextButton(onClick = onOpenSettings) {
                                Text(stringResource(R.string.perm_open_settings))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(stringResource(R.string.btn_confirm), style = MaterialTheme.typography.labelLarge)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Text(stringResource(R.string.btn_later))
                }
            }
        }
    }
}

@Composable
private fun PermissionSection(
    title: String,
    items: List<PermissionItem>,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 18.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            items.forEach { item ->
                PermissionGuideRow(item)
            }
        }
    }
}

@Composable
private fun PermissionGuideRow(item: PermissionItem) {
    val icon: ImageVector = when (item.kind) {
        PermissionKind.BLUETOOTH -> Lucide.Bluetooth
        PermissionKind.NEARBY_WIFI -> Lucide.Wifi
        PermissionKind.LOCATION -> Lucide.MapPin
        PermissionKind.NOTIFICATIONS -> Lucide.Bell
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(item.titleRes),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(item.descriptionRes),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
