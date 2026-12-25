package dev.badalab.airside.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Lucide
import dev.badalab.airside.R
import kotlinx.coroutines.delay

internal val NoonnuBasicGothic = FontFamily(
    Font(R.font.noonnu_basic_gothic, FontWeight.Normal),
)

internal val PretendardJp = FontFamily(
    Font(R.font.pretendard_jp, FontWeight.Normal),
)

internal val PretendardJpBold = FontFamily(
    Font(R.font.pretendard_jp_bold, FontWeight.Bold),
)

private fun buildOobeDelays(
    line1: String,
    line2Prefix: String,
    line2Suffix: String,
    line3: String,
): List<Long> {
    val delays = mutableListOf<Long>()
    // Token 1: ✈️
    delays.add(140L)

    fun appendTextDelays(text: String, initialWait: Long) {
        var nextWait = initialWait
        for (ch in text) {
            if (ch == ' ') {
                nextWait = 155L
            } else {
                delays.add(nextWait)
                nextWait = if (ch.code < 128) 28L else 42L
            }
        }
    }

    appendTextDelays(line1, initialWait = 150L)
    appendTextDelays(line2Prefix, initialWait = 210L)
    // 💬 speech balloon token
    delays.add(80L)
    if (line2Suffix.isNotEmpty()) {
        appendTextDelays(line2Suffix, initialWait = 90L)
    }
    appendTextDelays(line3, initialWait = 210L)
    return delays
}

private fun countNonSpace(text: String): Int = text.count { it != ' ' }

@Composable
fun OobeScreen(onStart: () -> Unit) {
    val line1 = stringResource(R.string.oobe_line1)
    val line2Prefix = stringResource(R.string.oobe_line2_prefix)
    val line2Suffix = stringResource(R.string.oobe_line2_suffix)
    val line3 = stringResource(R.string.oobe_line3)

    val line1Count = remember(line1) { countNonSpace(line1) }
    val line2PrefixCount = remember(line2Prefix) { countNonSpace(line2Prefix) }
    val line2SuffixCount = remember(line2Suffix) { countNonSpace(line2Suffix) }
    val line3Count = remember(line3) { countNonSpace(line3) }

    val speechStep = 1 + line1Count + line2PrefixCount + 1
    val line2SuffixStart = speechStep
    val line3Start = speechStep + line2SuffixCount

    val delays = remember(line1, line2Prefix, line2Suffix, line3) {
        buildOobeDelays(line1, line2Prefix, line2Suffix, line3)
    }

    var typedStep by remember(delays) { mutableIntStateOf(0) }
    var showSubtitle by remember(delays) { mutableStateOf(false) }
    var showButton by remember(delays) { mutableStateOf(false) }
    var showFox by remember(delays) { mutableStateOf(false) }

    LaunchedEffect(delays) {
        for (i in delays.indices) {
            delay(delays[i])
            typedStep = i + 1
        }
        delay(140L)
        showSubtitle = true
        delay(160L)
        showButton = true
        delay(320L)
        showFox = true
    }

    val isLatin = line1.all { it.code < 128 }
    val localeLang = LocalConfiguration.current.locales[0]?.language
    val isJapanese = localeLang == "ja"
    val isKorean = localeLang == "ko"
    val isDark = isSystemInDarkTheme()
    val oobeFont = when {
        isJapanese -> PretendardJpFamily
        isKorean -> NoonnuBasicGothic
        else -> WantedSansFamily
    }
    val headlineStyle = MaterialTheme.typography.displaySmall.copy(
        fontFamily = oobeFont,
        fontSize = when {
            isLatin -> 36.sp
            isJapanese -> 36.sp
            else -> 39.sp
        },
        fontWeight = if (isKorean) FontWeight.Normal else FontWeight.Bold,
        lineHeight = when {
            isLatin -> 46.sp
            isJapanese -> 50.sp
            else -> 52.sp
        },
        letterSpacing = when {
            isLatin -> (-1.1).sp
            isJapanese -> (-1.0).sp
            else -> (-1.3).sp
        },
    )
    val line1Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f)
    val line2Color = MaterialTheme.colorScheme.onSurface
    val line3Color = MaterialTheme.colorScheme.primary
    val pageBg = if (isDark) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surface
    }
    val ctaContainer = if (isDark) Color(0xFFFAFAFA) else Color(0xFF0B0B0C)
    val ctaContent = if (isDark) Color(0xFF0E0E0E) else Color(0xFFFFFFFF)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.weight(1.0f))
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.emoji_airplane_3d),
                    contentDescription = stringResource(R.string.cd_airplane),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(42.dp)
                        .emojiPopIn(typedStep >= 1),
                )
                Text(
                    text = typedAnnotated(
                        fullText = line1,
                        revealedNonSpaceCount = (typedStep - 1).coerceIn(0, line1Count),
                        textColor = line1Color,
                    ),
                    style = headlineStyle,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = typedAnnotated(
                        fullText = line2Prefix,
                        revealedNonSpaceCount = (typedStep - 1 - line1Count).coerceIn(0, line2PrefixCount),
                        textColor = line2Color,
                    ),
                    style = headlineStyle,
                )
                Image(
                    painter = painterResource(R.drawable.emoji_speech_balloon_3d),
                    contentDescription = stringResource(R.string.cd_speech_balloon),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(40.dp)
                        .emojiPopIn(typedStep >= speechStep),
                )
                if (line2Suffix.isNotEmpty()) {
                    Text(
                        text = typedAnnotated(
                            fullText = line2Suffix,
                            revealedNonSpaceCount = (typedStep - line2SuffixStart).coerceIn(0, line2SuffixCount),
                            textColor = line2Color,
                        ),
                        style = headlineStyle,
                    )
                }
            }
            Text(
                text = typedAnnotated(
                    fullText = line3,
                    revealedNonSpaceCount = (typedStep - line3Start).coerceIn(0, line3Count),
                    textColor = line3Color,
                ),
                style = headlineStyle,
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.oobe_subtitle),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = oobeFont,
                fontSize = 17.sp,
                fontWeight = if (isKorean) FontWeight.Normal else FontWeight.Medium,
                lineHeight = 26.sp,
                letterSpacing = (-0.2).sp,
            ),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
            modifier = Modifier.riseIn(showSubtitle),
        )
        Spacer(Modifier.weight(0.75f))
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Bigger 2D fox popping up flush behind the left edge of "Get started" with blinking eyes + attached irregular wagging tail
            OobePeekingFox(
                visible = showFox,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-10).dp),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 104.dp)
                    .height(58.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showButton,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 450, easing = EaseInOut),
                    ) + slideInVertically(
                        animationSpec = tween(durationMillis = 520, easing = EaseInOut),
                        initialOffsetY = { it / 2 },
                    ),
                ) {
                    Button(
                        onClick = onStart,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaContainer,
                            contentColor = ctaContent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.padding(start = 3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.btn_start),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = oobeFont,
                                    fontSize = 17.sp,
                                    fontWeight = if (isKorean) FontWeight.Normal else FontWeight.Bold,
                                    lineHeight = 17.sp,
                                    letterSpacing = (-0.2).sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.Both,
                                    ),
                                ),
                                modifier = Modifier.offset(y = 0.5.dp),
                            )
                            Icon(
                                imageVector = Lucide.ArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OobePeekingFox(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val popProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = 360f,
        ),
        label = "oobeFoxPop",
    )

    val blinkTransition = rememberInfiniteTransition(label = "oobeFoxBlink")
    // Playful double-blink ("깜빡깜빡") loop on an independent 3.7s cycle
    val blinkClose by blinkTransition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3700
                0f at 0
                0f at 420
                1f at 510
                0f at 610
                0f at 740
                1f at 830
                0f at 930
                0f at 3700
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "oobeFoxBlinkClose",
    )

    // Irregular organic tail wag ("살랑살랑 불규칙하게") on a separate 6.8s cycle so it never syncs robotically
    val tailAngle by blinkTransition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6800
                0f at 0 using FastOutSlowInEasing
                0f at 520 using FastOutSlowInEasing
                11f at 740 using FastOutSlowInEasing
                -5f at 960 using FastOutSlowInEasing
                9f at 1180 using FastOutSlowInEasing
                0f at 1420 using FastOutSlowInEasing
                0f at 2900 using FastOutSlowInEasing
                7f at 3220 using FastOutSlowInEasing
                -3f at 3520 using FastOutSlowInEasing
                0f at 3820 using FastOutSlowInEasing
                0f at 4950 using FastOutSlowInEasing
                12f at 5140 using FastOutSlowInEasing
                -6f at 5340 using FastOutSlowInEasing
                8f at 5540 using FastOutSlowInEasing
                -3f at 5740 using FastOutSlowInEasing
                0f at 6020 using FastOutSlowInEasing
                0f at 6800
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "oobeFoxTailWag",
    )

    // Slot spans y = 0..114dp while the button starts at y = 104dp (10dp behind button top -> zero gap, full unclipped ears)
    Box(
        modifier = modifier
            .width(172.dp)
            .height(114.dp)
            .clipToBounds(),
        contentAlignment = Alignment.TopStart,
    ) {
        if (popProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                    .width(172.dp)
                    .height(148.dp)
                    .graphicsLayer {
                        translationY = (1f - popProgress) * 116.dp.toPx()
                        alpha = (popProgress * 2.5f).coerceIn(0f, 1f)
                    },
            ) {
                // Separate wagging fluffy tail layer aligned at its exact anatomical hip root (pivot 64%, 72%)
                Image(
                    painter = painterResource(R.drawable.fox_peek_tail_2d),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(148.dp)
                        .offset(x = (-2).dp, y = 0.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.64f, 0.72f)
                            rotationZ = if (visible) tailAngle else 0f
                        },
                )
                // Main fox head & neck layer (148dp, flush against button)
                Box(modifier = Modifier.size(148.dp)) {
                    Image(
                        painter = painterResource(R.drawable.fox_peek_body_2d),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (visible && blinkClose > 0.05f) {
                            val eyeRx = size.width * 0.0236f
                            val eyeRy = size.height * 0.0283f
                            val leftCenter = Offset(size.width * 0.4209f, size.height * 0.4443f)
                            val rightCenter = Offset(size.width * 0.5723f, size.height * 0.4443f)
                            val foxFur = Color(0xFFF08535)
                            val lashColor = Color(0xFF432D22)
                            val strokeWidth = size.width * 0.0115f

                            listOf(leftCenter, rightCenter).forEach { eyeCenter ->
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
}

private fun typedAnnotated(
    fullText: String,
    revealedNonSpaceCount: Int,
    textColor: Color,
): AnnotatedString = buildAnnotatedString {
    var visibleCount = 0
    for (ch in fullText) {
        val visible = if (ch == ' ') {
            visibleCount < revealedNonSpaceCount
        } else {
            visibleCount++
            visibleCount <= revealedNonSpaceCount
        }
        pushStyle(SpanStyle(color = if (visible) textColor else Color.Transparent))
        append(ch)
        pop()
    }
}

@Composable
private fun Modifier.emojiPopIn(visible: Boolean): Modifier {
    val alphaVal by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "emojiAlpha",
    )
    val scaleVal by animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "emojiScale",
    )
    return alpha(alphaVal).graphicsLayer {
        scaleX = scaleVal
        scaleY = scaleVal
    }
}

@Composable
private fun Modifier.riseIn(visible: Boolean): Modifier {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "riseIn",
    )
    return alpha(progress).graphicsLayer {
        translationY = (1f - progress) * 20.dp.toPx()
    }
}
