package dev.badalab.airside.ui

import android.net.Uri
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.AtSign
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Crown
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.X
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dev.badalab.airside.ChatMessage
import dev.badalab.airside.ChatSession
import dev.badalab.airside.ImageUtils
import dev.badalab.airside.MsgKind
import dev.badalab.airside.R
import dev.badalab.airside.Role
import dev.badalab.airside.RoomInfo
import dev.badalab.airside.Stage
import java.io.File
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    session: ChatSession,
    onRequestPermissions: (onGranted: () -> Unit) -> Unit,
    onOobeStart: (onDone: () -> Unit) -> Unit = { it() },
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        AnimatedContent(
            targetState = session.stage.value,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            transitionSpec = {
                if (stageDepth(targetState) >= stageDepth(initialState)) {
                    (slideInVertically(tween(350)) { it / 5 } + fadeIn(tween(350)))
                        .togetherWith(fadeOut(tween(200)))
                } else {
                    fadeIn(tween(300))
                        .togetherWith(slideOutVertically(tween(350)) { it / 5 } + fadeOut(tween(300)))
                }
            },
            label = "stage",
        ) { stage ->
            Column(Modifier.fillMaxSize()) {
                when (stage) {
                    Stage.OOBE -> OobeScreen { onOobeStart { session.completeOobe() } }
                    Stage.LOBBY -> Lobby(session, onRequestPermissions)
                    Stage.HOST_SETUP -> HostSetup(session, onRequestPermissions)
                    Stage.ROOM_LIST -> RoomList(session)
                    Stage.CHAT -> ChatRoom(session)
                }
            }
        }
    }
}

private fun stageDepth(stage: Stage): Int = when (stage) {
    Stage.OOBE -> 0
    Stage.LOBBY -> 1
    Stage.HOST_SETUP, Stage.ROOM_LIST -> 2
    Stage.CHAT -> 3
}

@Composable
private fun ExpandedTitle(
    title: String,
    subtitle: String? = null,
    minHeight: Dp = 148.dp,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.displaySmall)
        if (subtitle != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 40.dp),
            )
        }
    }
}

@Composable
private fun CollapsedAppBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Lucide.ArrowLeft, contentDescription = stringResource(R.string.btn_back))
            }
        } else {
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        if (action != null) {
            action()
        }
    }
}

@Composable
private fun PillButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun TonalPillButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun RoundedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun StatusLine(session: ChatSession, center: Boolean = false) {
    if (session.status.value.isNotEmpty()) {
        Text(
            text = session.status.value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = if (center) TextAlign.Center else TextAlign.Start,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun CenteredAvatarIcon(
    option: AvatarIconOption,
    size: Dp,
    tint: Color,
    contentDescription: String? = null,
) {
    Icon(
        imageVector = option.icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                translationX = this.size.width * option.opticalOffsetX
                translationY = this.size.height * option.opticalOffsetY
            },
    )
}

@Composable
private fun AvatarBadge(
    iconId: String?,
    fallbackInitial: String,
    badgeColor: Color,
    size: Dp = 34.dp,
    modifier: Modifier = Modifier,
) {
    val iconOption = iconId?.let { SenderVisuals.optionFor(it) }
    if (iconOption != null) {
        Surface(
            shape = CircleShape,
            color = badgeColor,
            modifier = modifier.size(size),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CenteredAvatarIcon(
                    option = iconOption,
                    size = size * 0.54f,
                    tint = Color.White,
                )
            }
        }
    } else {
        Surface(
            shape = CircleShape,
            color = badgeColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
            modifier = modifier.size(size),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = fallbackInitial,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = badgeColor,
                )
            }
        }
    }
}

@Composable
private fun CompactProfileField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    val borderWidth = if (focused) 1.5.dp else 1.dp

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                lineHeight = 14.sp,
            ),
            color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp),
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
                decorationBox = { innerTextField ->
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                    innerTextField()
                },
            )
        }
    }
}

@Composable
private fun ColumnScope.Lobby(
    session: ChatSession,
    onRequestPermissions: (onGranted: () -> Unit) -> Unit,
) {
    val selectedIcon = session.avatarIcon.value
    val selectedColorIdx = session.avatarColorIndex.value
    val selectedColor = SenderVisuals.badgeColorFor(selectedColorIdx)

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        ExpandedTitle(
            title = stringResource(R.string.lobby_title),
            minHeight = 124.dp,
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AvatarBadge(
                        iconId = selectedIcon,
                        fallbackInitial = SenderVisuals.initialFor(session.nickname.value),
                        badgeColor = selectedColor,
                        size = 56.dp,
                    )
                    CompactProfileField(
                        value = session.nickname.value,
                        onValueChange = { session.updateNickname(it) },
                        label = stringResource(R.string.lobby_nickname_label),
                        placeholder = stringResource(R.string.lobby_nickname_placeholder),
                        modifier = Modifier.weight(1f),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.lobby_profile_icon),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SenderVisuals.IconOptions.chunked(8).forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            rowOptions.forEach { option ->
                                val isSelected = option.id == selectedIcon
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) selectedColor.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                        )
                                        .then(
                                            if (isSelected) Modifier.border(1.5.dp, selectedColor, CircleShape)
                                            else Modifier,
                                        )
                                        .clickable { session.selectAvatarIcon(option.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CenteredAvatarIcon(
                                        option = option,
                                        size = 18.dp,
                                        tint = if (isSelected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        contentDescription = stringResource(option.labelRes),
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.lobby_bg_color),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SenderVisuals.SolidPalette.forEachIndexed { idx, color ->
                            val isSelected = idx == selectedColorIdx
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.onSurface,
                                                CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .clickable { session.selectAvatarColor(idx) },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val hasNick = session.nickname.value.isNotBlank()
        PillButton(
            text = stringResource(R.string.lobby_create_room),
            onClick = { session.openHostSetup() },
            enabled = hasNick,
        )
        TonalPillButton(
            text = stringResource(R.string.lobby_join_room),
            onClick = { onRequestPermissions { session.startBrowsing() } },
            enabled = hasNick,
        )
    }
    StatusLine(session, center = true)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ColumnScope.HostSetup(
    session: ChatSession,
    onRequestPermissions: (onGranted: () -> Unit) -> Unit,
) {
    ExpandedTitle(stringResource(R.string.host_setup_title))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundedField(
                value = session.roomNameInput.value,
                onValueChange = { session.roomNameInput.value = it },
                label = stringResource(R.string.host_gate_name_label),
            )
            RoundedField(
                value = session.roomPasswordInput.value,
                onValueChange = { session.roomPasswordInput.value = it },
                label = stringResource(R.string.host_password_label),
                password = true,
            )
        }
    }
    Spacer(Modifier.weight(1f))
    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PillButton(
            text = stringResource(R.string.host_open_room),
            onClick = { onRequestPermissions { session.startHosting() } },
            enabled = session.roomNameInput.value.isNotBlank(),
        )
        TonalPillButton(
            text = stringResource(R.string.btn_back),
            onClick = { session.backToLobby() },
        )
    }
    StatusLine(session, center = true)
    Spacer(Modifier.height(16.dp))
}

private val GateSignBlueTop = Color(0xFF006EC0)
private val GateSignBlueBottom = Color(0xFF00559B)
private val GateSignSeam = Color(0xFF003F75)
private val GateSignYellow = Color(0xFFFFE600)
private val LedBoardBg = Color(0xFF12161B)
private val LedBoardBezel = Color(0xFF070A0E)
private val LedTextPrimary = Color(0xFFFFD84D)
private val LedTextSecondary = Color(0xFFC5B67E)

@Composable
private fun GateBoardCard(
    gateNumber: Int,
    room: RoomInfo,
    onClick: () -> Unit,
) {
    val cardShape = RoundedCornerShape(4.dp)
    val ledShape = RoundedCornerShape(2.dp)
    val isJa = LocalConfiguration.current.locales[0]?.language == "ja"
    val ledFont = if (isJa) PretendardJp else NoonnuBasicGothic

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(GateSignBlueTop, GateSignBlueBottom)))
            .border(1.dp, GateSignSeam, cardShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = 74.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(66.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = gateNumber.toString(),
                    color = GateSignYellow,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        shadow = Shadow(
                            color = Color(0x5500264D),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 3f,
                        ),
                    ),
                    maxLines = 1,
                )
            }

            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(GateSignSeam.copy(alpha = 0.85f)),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(ledShape)
                        .background(LedBoardBg)
                        .border(1.5.dp, LedBoardBezel, ledShape),
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val step = 4.dp.toPx()
                        var y = step
                        while (y < size.height) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.035f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f,
                            )
                            y += step
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = room.roomName,
                                color = LedTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ledFont,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    shadow = Shadow(
                                        color = LedTextPrimary.copy(alpha = 0.45f),
                                        blurRadius = 8f,
                                    ),
                                ),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = room.hostNick,
                                color = LedTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = ledFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                            )
                        }
                        if (room.hasPassword) {
                            Icon(
                                imageVector = Lucide.Lock,
                                contentDescription = stringResource(R.string.cd_locked_room),
                                tint = LedTextPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchingGateCat(
    extraStatus: String? = null,
    modifier: Modifier = Modifier,
) {
    val searchingMessages = stringArrayResource(R.array.gate_searching_messages)
    var messageIndex by remember(searchingMessages.size) { mutableIntStateOf(0) }
    LaunchedEffect(searchingMessages.size) {
        if (searchingMessages.size <= 1) return@LaunchedEffect
        while (true) {
            delay(3200L)
            messageIndex = (messageIndex + 1) % searchingMessages.size
        }
    }

    val transition = rememberInfiniteTransition(label = "searchingFox")

    // Natural calm double-blink ("깜빡깜빡") loop
    val blinkClose by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3400
                0f at 0
                0f at 1280
                1f at 1370
                0f at 1470
                0f at 1590
                1f at 1680
                0f at 1780
                0f at 3400
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "blink",
    )

    // Subtle ear-perk micro-bounce ("쫑긋!") for listening / board / back-view scenes
    val earPerk by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3200
                0f at 0
                0f at 520
                1f at 660 using FastOutSlowInEasing
                0f at 840 using FastOutSlowInEasing
                0f at 2100
                0.7f at 2240 using FastOutSlowInEasing
                0f at 2420 using FastOutSlowInEasing
                0f at 3200
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "earPerk",
    )

    val sceneId = remember(messageIndex) {
        when (messageIndex % 14) {
            1, 11, 13 -> 1 // ticket (3/4 front checking boarding pass / passport)
            2, 8 -> 2      // board (side-profile looking up at departure board)
            4, 7 -> 3      // listen (3/4 front raising paw to listen)
            3, 5, 9 -> 4   // lookaround (3/4 glancing sideways)
            6, 10 -> 5     // window (back view gazing out)
            else -> 0      // idle (front view waiting calmly)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(184.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Grounded contact shadow hugging the 2D fox's sitting base
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseY = size.height * 0.826f
                val outerW = size.width * 0.50f
                val outerH = size.height * 0.084f
                val outerCx = size.width * 0.495f
                drawOval(
                    color = Color.Black.copy(alpha = 0.12f),
                    topLeft = Offset(outerCx - outerW / 2f, baseY - outerH / 2f),
                    size = Size(outerW, outerH),
                )
                val innerW = size.width * 0.36f
                val innerH = size.height * 0.050f
                val innerCx = size.width * 0.495f
                drawOval(
                    color = Color.Black.copy(alpha = 0.16f),
                    topLeft = Offset(innerCx - innerW / 2f, baseY - innerH / 2f),
                    size = Size(innerW, innerH),
                )
            }

            // Smooth crossfade between multi-angle 2D fox scenes matched to each searching caption
            AnimatedContent(
                targetState = sceneId,
                transitionSpec = {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(200))
                },
                label = "searchingFoxScene",
            ) { scene ->
                val drawableRes = when (scene) {
                    1 -> R.drawable.fox_scene_ticket
                    2 -> R.drawable.fox_scene_board
                    3 -> R.drawable.fox_scene_listen
                    4 -> R.drawable.fox_scene_lookaround
                    5 -> R.drawable.fox_scene_window
                    else -> R.drawable.cat_searching_3d
                }
                val hasPerk = scene == 2 || scene == 3 || scene == 5
                val eyeSpecs = when (scene) {
                    0 -> listOf(
                        Triple(0.4209f, 0.4443f, Pair(0.0236f, 0.0283f)),
                        Triple(0.5723f, 0.4443f, Pair(0.0236f, 0.0283f)),
                    )
                    1 -> listOf(
                        Triple(0.3911f, 0.4473f, Pair(0.0236f, 0.0285f)),
                        Triple(0.5342f, 0.4502f, Pair(0.0242f, 0.0290f)),
                    )
                    2 -> listOf(
                        Triple(0.6465f, 0.3672f, Pair(0.0205f, 0.0265f)),
                    )
                    3 -> listOf(
                        Triple(0.4395f, 0.4521f, Pair(0.0230f, 0.0290f)),
                        Triple(0.5879f, 0.4346f, Pair(0.0220f, 0.0285f)),
                    )
                    4 -> listOf(
                        Triple(0.4204f, 0.4375f, Pair(0.0240f, 0.0285f)),
                        Triple(0.5615f, 0.4458f, Pair(0.0270f, 0.0295f)),
                    )
                    else -> emptyList()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (hasPerk) {
                                transformOrigin = TransformOrigin(0.5f, 0.82f)
                                scaleY = 1f + earPerk * 0.028f
                                scaleX = 1f - earPerk * 0.014f
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(drawableRes),
                        contentDescription = stringResource(R.string.cd_searching_cat),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Pinpoint 2D eyelid blink overlay matched to each angle's exact eye positions
                    if (eyeSpecs.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (blinkClose > 0.05f) {
                                val foxFur = Color(0xFFF08535)
                                val lashColor = Color(0xFF432D22)
                                val strokeWidth = size.width * 0.0115f

                                eyeSpecs.forEach { (cxFrac, cyFrac, radii) ->
                                    val eyeCenter = Offset(size.width * cxFrac, size.height * cyFrac)
                                    val eyeRx = size.width * radii.first
                                    val eyeRy = size.height * radii.second
                                    val topY = eyeCenter.y - eyeRy
                                    val lidHeight = eyeRy * 2.08f * blinkClose
                                    val clipOval = Path().apply {
                                        addOval(
                                            Rect(
                                                left = eyeCenter.x - eyeRx * 1.05f,
                                                top = eyeCenter.y - eyeRy * 1.05f,
                                                right = eyeCenter.x + eyeRx * 1.05f,
                                                bottom = eyeCenter.y + eyeRy * 1.05f,
                                            ),
                                        )
                                    }
                                    clipPath(clipOval) {
                                        drawRect(
                                            color = foxFur,
                                            topLeft = Offset(eyeCenter.x - eyeRx * 1.1f, topY - 1f),
                                            size = Size(eyeRx * 2.2f, lidHeight + 1f),
                                        )
                                    }
                                    if (blinkClose > 0.35f) {
                                        val arcY = topY + lidHeight - eyeRy * 0.14f
                                        val arcW = eyeRx * 0.92f
                                        val sag = eyeRy * 0.28f * blinkClose
                                        val arcPath = Path().apply {
                                            moveTo(eyeCenter.x - arcW, arcY - sag * 0.3f)
                                            cubicTo(
                                                eyeCenter.x - arcW * 0.45f,
                                                arcY + sag,
                                                eyeCenter.x + arcW * 0.45f,
                                                arcY + sag,
                                                eyeCenter.x + arcW,
                                                arcY - sag * 0.3f,
                                            )
                                        }
                                        drawPath(
                                            path = arcPath,
                                            color = lashColor,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = searchingMessages[messageIndex.coerceIn(0, searchingMessages.lastIndex)],
                transitionSpec = {
                    (slideInVertically(tween(340)) { it / 2 } + fadeIn(tween(340)))
                        .togetherWith(slideOutVertically(tween(240)) { -it / 2 } + fadeOut(tween(200)))
                },
                label = "searchingMessage",
            ) { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 23.sp,
                        lineBreak = LineBreak.Heading.copy(wordBreak = LineBreak.WordBreak.Phrase),
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (!extraStatus.isNullOrEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = extraStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
    }
}

@Composable
private fun ColumnScope.RoomList(session: ChatSession) {
    var passwordTarget by remember { mutableStateOf<RoomInfo?>(null) }
    val rawStatus = session.status.value.trim()
    val defaultSearchingStatus = stringResource(R.string.status_searching_gates)
    val isDefaultSearchingStatus = rawStatus.isEmpty() || rawStatus == defaultSearchingStatus

    ExpandedTitle(
        title = stringResource(R.string.room_list_title),
        subtitle = if (session.rooms.isNotEmpty() && !isDefaultSearchingStatus) rawStatus else null,
    )

    if (session.rooms.isEmpty()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            SearchingGateCat(
                extraStatus = if (isDefaultSearchingStatus) null else rawStatus,
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(session.rooms, key = { _, room -> room.endpointId }) { index, room ->
                GateBoardCard(
                    gateNumber = index + 1,
                    room = room,
                    onClick = {
                        if (!room.hasPassword) {
                            session.joinRoom(room, "")
                        } else {
                            passwordTarget = room
                        }
                    },
                )
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
    ) {
        TonalPillButton(
            text = stringResource(R.string.btn_back),
            onClick = { session.backToLobby() },
        )
    }

    passwordTarget?.let { room ->
        PasswordDialog(
            roomName = room.roomName,
            onConfirm = { password ->
                passwordTarget = null
                session.joinRoom(room, password)
            },
            onDismiss = { passwordTarget = null },
        )
    }
}

@Composable
private fun PasswordDialog(
    roomName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(roomName, style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.password_label)) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                visualTransformation = PasswordVisualTransformation(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(password) },
                enabled = password.isNotBlank(),
            ) {
                Text(stringResource(R.string.btn_join))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
    )
}

@Composable
private fun ColumnScope.ChatRoom(session: ChatSession) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var unreadBelowCount by remember { mutableIntStateOf(0) }
    var prevCount by remember { mutableIntStateOf(0) }
    var prevLastId by remember { mutableStateOf<String?>(null) }

    val isAtBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index
            ChatScrollPolicy.isAtBottom(lastVisible, layoutInfo.totalItemsCount)
        }
    }

    LaunchedEffect(isAtBottom) {
        if (isAtBottom && unreadBelowCount > 0) {
            unreadBelowCount = 0
        }
    }

    val messageCount = session.messages.size
    val lastMessage = session.messages.lastOrNull()
    val lastMessageId = lastMessage?.id
    val lastMessageImagePath = lastMessage?.imagePath
    LaunchedEffect(messageCount, lastMessageId) {
        val result = ChatScrollPolicy.onMessagesChanged(
            previousCount = prevCount,
            previousLastId = prevLastId,
            currentCount = messageCount,
            currentLastId = lastMessageId,
            currentLastIsMine = lastMessage?.isMine == true,
            isAtBottom = isAtBottom,
            currentUnreadCount = unreadBelowCount,
        )
        prevCount = messageCount
        prevLastId = lastMessageId
        unreadBelowCount = result.nextUnreadCount
        if (messageCount > 0) {
            when (result.behavior) {
                ScrollBehavior.JUMP_TO_BOTTOM -> listState.scrollToItem(messageCount - 1)
                ScrollBehavior.ANIMATE_TO_BOTTOM -> listState.animateScrollToItem(messageCount - 1)
                ScrollBehavior.NONE -> Unit
            }
        }
    }

    LaunchedEffect(listState) {
        var prevViewportHeight = 0
        snapshotFlow { listState.layoutInfo.viewportSize.height }
            .collect { currentHeight ->
                val deltaPx = ChatScrollPolicy.viewportShrinkScrollDelta(prevViewportHeight, currentHeight)
                prevViewportHeight = currentHeight
                if (deltaPx > 0) {
                    listState.scrollBy(deltaPx.toFloat())
                }
            }
    }

    LaunchedEffect(lastMessageId, lastMessageImagePath) {
        if (lastMessageImagePath != null && messageCount > 0 && (isAtBottom || lastMessage?.isMine == true)) {
            listState.animateScrollToItem(messageCount - 1)
        }
    }

    val otherParticipants = session.participants.toList()
    val totalParticipants = (if (session.nickname.value.isNotBlank()) 1 else 0) + otherParticipants.size
    val otherNames = otherParticipants.joinToString(", ")
    val subtitle = session.status.value.ifEmpty {
        if (otherParticipants.isEmpty()) {
            stringResource(R.string.chat_participants_count, totalParticipants)
        } else {
            stringResource(R.string.chat_participants_count_names, totalParticipants, otherNames)
        }
    }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = drawerOpen) {
        drawerOpen = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CollapsedAppBar(
                title = session.currentRoomName.value,
                subtitle = subtitle,
                action = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (session.encryptionFingerprint.value.isNotEmpty()) {
                            IconButton(onClick = { showSecurityDialog = true }) {
                                Icon(
                                    imageVector = Lucide.ShieldCheck,
                                    contentDescription = stringResource(R.string.cd_e2ee_info),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(onClick = { drawerOpen = true }) {
                            Icon(
                                imageVector = Lucide.Menu,
                                contentDescription = stringResource(R.string.btn_menu),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                },
            )

    if (showSecurityDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            shape = MaterialTheme.shapes.large,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Lucide.ShieldCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(stringResource(R.string.e2ee_dialog_title), style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.e2ee_dialog_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = session.encryptionFingerprint.value,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSecurityDialog = false }) {
                    Text(stringResource(R.string.btn_confirm))
                }
            },
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

    val mentionAlert = session.activeMentionAlert.value
    LaunchedEffect(mentionAlert?.messageId) {
        if (mentionAlert != null) {
            delay(4000L)
            if (session.activeMentionAlert.value?.messageId == mentionAlert.messageId) {
                session.dismissMentionAlert()
            }
        }
    }

    val is24Hour = rememberIs24HourFormat()
    var viewerPath by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            state = listState,
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(session.messages, key = { _, msg -> msg.id }) { index, msg ->
                val prev = if (index > 0) session.messages[index - 1] else null
                val isLast = index == session.messages.lastIndex
                MessageRow(
                    message = msg,
                    myNickname = session.nickname.value,
                    knownParticipants = session.participants,
                    is24Hour = is24Hour,
                    showSenderHeader = SenderVisuals.shouldShowSenderHeader(prev, msg),
                    extraTopSpacing = SenderVisuals.needsSenderChangeSpacing(prev, msg),
                    onImageClick = { viewerPath = it },
                    onRetryImage = { session.retryImage(it) },
                    onImageLoaded = {
                        if (isLast && (isAtBottom || msg.isMine)) {
                            coroutineScope.launch {
                                val target = session.messages.lastIndex
                                if (target >= 0) {
                                    listState.animateScrollToItem(target)
                                }
                            }
                        }
                    },
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = mentionAlert != null,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            mentionAlert?.let { alert ->
                val parsed = SenderVisuals.parseAvatar(alert.senderAvatar)
                val badgeColor = SenderVisuals.badgeColorFor(alert.senderNick, alert.senderAvatar)
                Surface(
                    onClick = {
                        session.dismissMentionAlert()
                        val idx = session.messages.indexOfFirst { it.id == alert.messageId }
                        val target = if (idx >= 0) idx else session.messages.lastIndex
                        if (target >= 0) {
                            unreadBelowCount = 0
                            coroutineScope.launch { listState.animateScrollToItem(target) }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AvatarBadge(
                            iconId = parsed?.iconId,
                            fallbackInitial = SenderVisuals.initialFor(alert.senderNick),
                            badgeColor = badgeColor,
                            size = 32.dp,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.mention_alert_title, alert.senderNick),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = alert.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Lucide.AtSign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = unreadBelowCount > 0,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) {
            Surface(
                onClick = {
                    unreadBelowCount = 0
                    val target = session.messages.lastIndex
                    if (target >= 0) {
                        coroutineScope.launch { listState.animateScrollToItem(target) }
                    }
                },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.chat_new_messages, unreadBelowCount),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Icon(
                        imageVector = Lucide.ArrowDown,
                        contentDescription = stringResource(R.string.cd_scroll_to_bottom),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }

    viewerPath?.let { path ->
        val context = LocalContext.current
        var saving by remember(path) { mutableStateOf(false) }
        var saved by remember(path) { mutableStateOf(false) }

        Dialog(
            onDismissRequest = { viewerPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { viewerPath = null },
                    ),
            ) {
                AsyncImage(
                    model = File(path),
                    contentDescription = stringResource(R.string.cd_image_preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 72.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = {
                            if (saving) return@Surface
                            saving = true
                            coroutineScope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    ImageUtils.saveToGallery(context, File(path))
                                }
                                saving = false
                                if (ok) {
                                    saved = true
                                    Toast.makeText(context, context.getString(R.string.toast_image_saved), Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, context.getString(R.string.toast_image_save_failed), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (saved) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.16f)
                        },
                        contentColor = Color.White,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (saved) Lucide.Check else Lucide.Download,
                                contentDescription = stringResource(R.string.cd_image_save),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = when {
                                    saving -> stringResource(R.string.image_saving)
                                    saved -> stringResource(R.string.image_saved)
                                    else -> stringResource(R.string.image_save)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Surface(
                        onClick = { viewerPath = null },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = stringResource(R.string.btn_close),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }

            InputBar(session)
        }

        // Right-side Drawer Scrim
        androidx.compose.animation.AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { drawerOpen = false },
                    ),
            )
        }

        // Right-side Menu Drawer (Participant list + Red Leave button)
        androidx.compose.animation.AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInHorizontally(tween(260)) { it },
            exit = slideOutHorizontally(tween(220)) { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            RoomMenuDrawer(
                session = session,
                onClose = { drawerOpen = false },
                onLeave = {
                    drawerOpen = false
                    session.leave()
                },
            )
        }
    }
}

@Composable
private fun RoomMenuDrawer(
    session: ChatSession,
    onClose: () -> Unit,
    onLeave: () -> Unit,
) {
    val myNick = session.nickname.value.trim()
    val hostNick = session.hostNickname()
    val otherParticipants = session.participants.toList()
    val totalCount = (if (myNick.isNotEmpty()) 1 else 0) + otherParticipants.size

    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(284.dp),
        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = session.currentRoomName.value,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.drawer_participants_count, totalCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Lucide.X,
                        contentDescription = stringResource(R.string.btn_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (myNick.isNotEmpty()) {
                    item(key = "__self__") {
                        ParticipantDrawerRow(
                            nickname = myNick,
                            avatarCode = session.currentAvatarCode(),
                            isMe = true,
                            isHost = hostNick != null && hostNick.equals(myNick, ignoreCase = true),
                        )
                    }
                }
                items(otherParticipants, key = { it }) { nick ->
                    ParticipantDrawerRow(
                        nickname = nick,
                        avatarCode = session.participantAvatars[nick],
                        isMe = false,
                        isHost = hostNick != null && hostNick.equals(nick, ignoreCase = true),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Button(
                    onClick = onLeave,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Lucide.LogOut,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_leave), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ParticipantDrawerRow(
    nickname: String,
    avatarCode: String?,
    isMe: Boolean,
    isHost: Boolean,
) {
    val parsed = SenderVisuals.parseAvatar(avatarCode)
    val badgeColor = SenderVisuals.badgeColorFor(nickname, avatarCode)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AvatarBadge(
            iconId = parsed?.iconId,
            fallbackInitial = SenderVisuals.initialFor(nickname),
            badgeColor = badgeColor,
            size = 36.dp,
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isHost) {
                Icon(
                    imageVector = Lucide.Crown,
                    contentDescription = stringResource(R.string.cd_host),
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(16.dp),
                )
            }
            if (isMe) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = stringResource(R.string.badge_me),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
            Text(
                text = nickname,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isMe) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun InputBar(session: ChatSession) {
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        pickedImageUri = uri
    }

    pickedImageUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pickedImageUri = null },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.image_send_dialog_title), style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    text = stringResource(R.string.image_send_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        session.sendImage(uri, sendOriginal = false)
                        pickedImageUri = null
                    },
                ) {
                    Text(stringResource(R.string.image_send_compressed))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        session.sendImage(uri, sendOriginal = true)
                        pickedImageUri = null
                    },
                ) {
                    Text(stringResource(R.string.image_send_original))
                }
            },
        )
    }

    var input by remember { mutableStateOf(TextFieldValue("")) }
    val activeMention = remember(input) {
        MentionHelper.extractActiveMention(input.text, input.selection.end)
    }
    val mentionCandidates = remember(activeMention, session.participants.toList(), session.nickname.value) {
        if (activeMention != null) {
            MentionHelper.filterCandidates(
                participants = session.participants,
                myNickname = session.nickname.value,
                query = activeMention.query,
            )
        } else {
            emptyList()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        androidx.compose.animation.AnimatedVisibility(
            visible = mentionCandidates.isNotEmpty(),
            enter = fadeIn(tween(140)) + slideInVertically(tween(180)) { it / 3 },
            exit = fadeOut(tween(110)),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                shadowElevation = 4.dp,
            ) {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 184.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(mentionCandidates, key = { it }) { nick ->
                        val avatarCode = session.participantAvatars[nick]
                        val parsed = SenderVisuals.parseAvatar(avatarCode)
                        val badgeColor = SenderVisuals.badgeColorFor(nick, avatarCode)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val active = activeMention ?: return@clickable
                                    val (nextText, nextCursor) = MentionHelper.applyMention(
                                        text = input.text,
                                        active = active,
                                        selectedNickname = nick,
                                    )
                                    input = TextFieldValue(
                                        text = nextText,
                                        selection = TextRange(nextCursor),
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AvatarBadge(
                                iconId = parsed?.iconId,
                                fallbackInitial = SenderVisuals.initialFor(nick),
                                badgeColor = badgeColor,
                                size = 28.dp,
                            )
                            Text(
                                text = "@$nick",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    pickImage.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                enabled = session.peers.isNotEmpty(),
            ) {
                Icon(
                    imageVector = Lucide.Image,
                    contentDescription = stringResource(R.string.cd_attach_photo),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(stringResource(R.string.chat_input_placeholder)) },
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    session.sendText(input.text)
                    input = TextFieldValue("")
                },
                enabled = input.text.isNotBlank() && session.peers.isNotEmpty(),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Lucide.ArrowUp, contentDescription = stringResource(R.string.btn_send))
            }
        }
    }
}

private fun buildMentionAnnotatedText(
    body: String,
    knownNicknames: Collection<String>,
    myNickname: String,
    isMine: Boolean,
    primaryColor: Color,
    onPrimaryColor: Color,
): AnnotatedString {
    val allKnown = buildList {
        addAll(knownNicknames)
        if (myNickname.isNotBlank()) add(myNickname)
    }
    val spans = MentionHelper.findMentionRanges(body, allKnown)
    if (spans.isEmpty()) return AnnotatedString(body)

    return buildAnnotatedString {
        append(body)
        for (span in spans) {
            val isMe = myNickname.isNotBlank() && span.nickname.equals(myNickname.trim(), ignoreCase = true)
            val style = when {
                isMine -> SpanStyle(
                    color = onPrimaryColor,
                    fontWeight = FontWeight.ExtraBold,
                    background = Color.White.copy(alpha = 0.22f),
                )
                isMe -> SpanStyle(
                    color = primaryColor,
                    fontWeight = FontWeight.ExtraBold,
                    background = primaryColor.copy(alpha = 0.16f),
                )
                else -> SpanStyle(
                    color = primaryColor,
                    fontWeight = FontWeight.Bold,
                )
            }
            addStyle(style, span.start, span.end)
        }
    }
}

@Composable
private fun rememberIs24HourFormat(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var is24Hour by remember(context) { mutableStateOf(DateFormat.is24HourFormat(context)) }
    DisposableEffect(context, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                is24Hour = DateFormat.is24HourFormat(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return is24Hour
}

@Composable
private fun MessageRow(
    message: ChatMessage,
    myNickname: String,
    knownParticipants: List<String>,
    is24Hour: Boolean,
    showSenderHeader: Boolean,
    extraTopSpacing: Boolean,
    onImageClick: (String) -> Unit,
    onRetryImage: (String) -> Unit = {},
    onImageLoaded: () -> Unit = {},
) {
    if (message.isSystem) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
        return
    }

    val topPadding = if (extraTopSpacing) 8.dp else 0.dp

    if (message.isMine) {
        val bubbleShape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 4.dp,
            bottomEnd = 18.dp,
            bottomStart = 18.dp,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topPadding),
            horizontalAlignment = Alignment.End,
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                if (message.kind == MsgKind.IMAGE && message.failed) {
                    Surface(
                        onClick = { onRetryImage(message.id) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Lucide.RotateCw,
                                contentDescription = stringResource(R.string.cd_image_retry),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                } else {
                    TimeLabel(message.timestamp, is24Hour)
                    Spacer(Modifier.width(6.dp))
                }
                when (message.kind) {
                    MsgKind.TEXT -> {
                        val formatted = buildMentionAnnotatedText(
                            body = message.body,
                            knownNicknames = knownParticipants,
                            myNickname = myNickname,
                            isMine = true,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            onPrimaryColor = MaterialTheme.colorScheme.onPrimary,
                        )
                        Surface(
                            shape = bubbleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineBreak = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase),
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .widthIn(max = 272.dp)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                    MsgKind.IMAGE -> ImageBubble(message, bubbleShape, onImageClick, onImageLoaded)
                }
            }
        }
        return
    }

    val parsedAvatar = SenderVisuals.parseAvatar(message.senderAvatar)
    val senderTextColor = SenderVisuals.textColorFor(
        message.senderNick,
        message.senderAvatar,
        isSystemInDarkTheme(),
    )
    val senderBadgeColor = SenderVisuals.badgeColorFor(message.senderNick, message.senderAvatar)
    val bubbleShape = if (showSenderHeader) {
        RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
    } else {
        RoundedCornerShape(18.dp)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding),
        verticalAlignment = Alignment.Top,
    ) {
        if (showSenderHeader) {
            AvatarBadge(
                iconId = parsedAvatar?.iconId,
                fallbackInitial = SenderVisuals.initialFor(message.senderNick),
                badgeColor = senderBadgeColor,
                size = 34.dp,
                modifier = Modifier.padding(top = 2.dp),
            )
        } else {
            Spacer(Modifier.width(34.dp))
        }

        Spacer(Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.Start) {
            if (showSenderHeader) {
                Text(
                    text = message.senderNick,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = senderTextColor,
                    modifier = Modifier.padding(start = 2.dp, bottom = 3.dp),
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                when (message.kind) {
                    MsgKind.TEXT -> {
                        val mentionsMe = MentionHelper.mentionsMe(message.body, myNickname)
                        val formatted = buildMentionAnnotatedText(
                            body = message.body,
                            knownNicknames = knownParticipants,
                            myNickname = myNickname,
                            isMine = false,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            onPrimaryColor = MaterialTheme.colorScheme.onPrimary,
                        )
                        Surface(
                            shape = bubbleShape,
                            color = if (mentionsMe) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (mentionsMe) 1.5.dp else 1.dp,
                                color = if (mentionsMe) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                } else {
                                    senderTextColor.copy(alpha = 0.24f)
                                },
                            ),
                        ) {
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineBreak = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase),
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .widthIn(max = 240.dp)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                    MsgKind.IMAGE -> ImageBubble(message, bubbleShape, onImageClick, onImageLoaded)
                }
                Spacer(Modifier.width(6.dp))
                TimeLabel(message.timestamp, is24Hour)
            }
        }
    }
}

@Composable
private fun TimeLabel(timestamp: Long, is24Hour: Boolean) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val label = remember(timestamp, is24Hour, locale) {
        DateFormat.getTimeFormat(context).format(Date(timestamp))
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ImageBubble(
    message: ChatMessage,
    shape: RoundedCornerShape,
    onImageClick: (String) -> Unit,
    onImageLoaded: () -> Unit = {},
) {
    when {
        message.failed && message.imagePath != null -> {
            Box(
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .heightIn(max = 280.dp)
                    .clip(shape),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = File(message.imagePath),
                    contentDescription = stringResource(R.string.cd_image_failed),
                    contentScale = ContentScale.Crop,
                    alpha = 0.45f,
                    modifier = Modifier
                        .widthIn(max = 240.dp)
                        .heightIn(max = 280.dp),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.65f),
                ) {
                    Text(
                        text = stringResource(R.string.image_failed_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
        message.failed -> {
            Text(
                text = stringResource(R.string.image_failed_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        message.imagePath != null -> {
            Column {
                AsyncImage(
                    model = File(message.imagePath),
                    contentDescription = stringResource(R.string.cd_image_message),
                    contentScale = ContentScale.Crop,
                    onSuccess = { onImageLoaded() },
                    modifier = Modifier
                        .widthIn(max = 240.dp)
                        .heightIn(max = 280.dp)
                        .clip(shape)
                        .clickable { onImageClick(message.imagePath) },
                )
                message.progress?.let { ProgressLine(it) }
            }
        }
        message.thumbBase64 != null -> {
            val thumbBytes = remember(message.id, message.thumbBase64) {
                ImageUtils.decodeThumbnailBytes(message.thumbBase64)
            }
            Box(
                modifier = Modifier
                    .width(220.dp)
                    .height(160.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbBytes != null) {
                    AsyncImage(
                        model = thumbBytes,
                        contentDescription = stringResource(R.string.cd_image_preview_loading),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(10.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f)),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.55f),
                    ) {
                        val pct = ((message.progress ?: 0f) * 100f).toInt().coerceIn(0, 100)
                        Text(
                            text = stringResource(R.string.image_receiving_pct, pct),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    ProgressLine(message.progress ?: 0f)
                }
            }
        }
        else -> {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.image_receiving),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProgressLine(message.progress ?: 0f)
                }
            }
        }
    }
}

@Composable
private fun ProgressLine(progress: Float) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = Modifier
            .widthIn(max = 240.dp)
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(50)),
    )
}
