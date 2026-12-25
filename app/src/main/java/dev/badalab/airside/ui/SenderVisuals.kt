package dev.badalab.airside.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.Bird
import com.composables.icons.lucide.Bug
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Cat
import com.composables.icons.lucide.Coffee
import com.composables.icons.lucide.Dog
import com.composables.icons.lucide.Fish
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Luggage
import com.composables.icons.lucide.Origami
import com.composables.icons.lucide.PawPrint
import com.composables.icons.lucide.Plane
import com.composables.icons.lucide.Rabbit
import com.composables.icons.lucide.Rat
import com.composables.icons.lucide.Snail
import com.composables.icons.lucide.Squirrel
import com.composables.icons.lucide.Turtle
import dev.badalab.airside.ChatMessage
import dev.badalab.airside.R

data class AvatarIconOption(
    val id: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val opticalOffsetX: Float = 0f,
    val opticalOffsetY: Float = 0f,
)

data class AvatarSpec(
    val iconId: String,
    val colorIndex: Int,
)

object SenderVisuals {
    const val GROUP_WINDOW_MS = 60_000L
    const val DEFAULT_ICON_ID = "cat"
    const val PALETTE_SIZE = 8

    // Optical offsets (fractions of icon size) calibrated via circular clearance + bounding-box balance
    // so every icon sits at the visual center of circular badges & picker buttons (+Y = downward).
    val IconOptions: List<AvatarIconOption> = listOf(
        // Row 1: Animals (8)
        AvatarIconOption("cat", R.string.icon_cat, Lucide.Cat, 0.000f, 0.045f),
        AvatarIconOption("dog", R.string.icon_dog, Lucide.Dog, -0.005f, 0.032f),
        AvatarIconOption("rabbit", R.string.icon_rabbit, Lucide.Rabbit, -0.025f, 0.030f),
        AvatarIconOption("bird", R.string.icon_bird, Lucide.Bird, -0.020f, 0.012f),
        AvatarIconOption("turtle", R.string.icon_turtle, Lucide.Turtle, 0.020f, 0.010f),
        AvatarIconOption("fish", R.string.icon_fish, Lucide.Fish, 0.022f, 0.005f),
        AvatarIconOption("squirrel", R.string.icon_squirrel, Lucide.Squirrel, 0.030f, 0.012f),
        AvatarIconOption("snail", R.string.icon_snail, Lucide.Snail, 0.005f, 0.008f),
        // Row 2: More animals (4) + Travel/Life (4)
        AvatarIconOption("rat", R.string.icon_rat, Lucide.Rat, 0.005f, 0.015f),
        AvatarIconOption("bug", R.string.icon_bug, Lucide.Bug, 0.000f, 0.028f),
        AvatarIconOption("paw", R.string.icon_paw, Lucide.PawPrint, -0.010f, 0.015f),
        AvatarIconOption("origami", R.string.icon_origami, Lucide.Origami, 0.005f, 0.014f),
        AvatarIconOption("plane", R.string.icon_plane, Lucide.Plane, -0.022f, 0.024f),
        AvatarIconOption("luggage", R.string.icon_luggage, Lucide.Luggage, 0.000f, 0.012f),
        AvatarIconOption("camera", R.string.icon_camera, Lucide.Camera, 0.000f, 0.005f),
        AvatarIconOption("coffee", R.string.icon_coffee, Lucide.Coffee, 0.024f, 0.024f),
    )

    private val ValidIconIds: Set<String> = IconOptions.map { it.id }.toSet()

    // Vivid colors with strong contrast for white icon badges & light-mode sender labels
    val SolidPalette: List<Color> = listOf(
        Color(0xFFD9483B), // 0: Coral Red
        Color(0xFF0D9488), // 1: Teal
        Color(0xFF7C3AED), // 2: Violet
        Color(0xFFD97706), // 3: Amber
        Color(0xFFDB2777), // 4: Rose
        Color(0xFF2563EB), // 5: Royal Blue
        Color(0xFF16A34A), // 6: Emerald
        Color(0xFFEA580C), // 7: Orange
    )

    // Softer high-contrast colors for sender names on dark surfaces
    private val DarkTextPalette: List<Color> = listOf(
        Color(0xFFFF8A80),
        Color(0xFF5EEAD4),
        Color(0xFFC4B5FD),
        Color(0xFFFCD34D),
        Color(0xFFF9A8D4),
        Color(0xFF93C5FD),
        Color(0xFF86EFAC),
        Color(0xFFFDBA74),
    )

    fun encodeAvatar(iconId: String, colorIndex: Int): String {
        val safeIcon = if (iconId in ValidIconIds) iconId else DEFAULT_ICON_ID
        val safeColor = colorIndex.coerceIn(0, PALETTE_SIZE - 1)
        return "$safeIcon:$safeColor"
    }

    fun parseAvatar(encoded: String?): AvatarSpec? {
        if (encoded.isNullOrBlank()) return null
        val sep = encoded.indexOf(':')
        if (sep <= 0 || sep == encoded.lastIndex) return null
        val iconId = encoded.substring(0, sep)
        val colorIdx = encoded.substring(sep + 1).toIntOrNull() ?: return null
        if (iconId !in ValidIconIds || colorIdx !in 0 until PALETTE_SIZE) return null
        return AvatarSpec(iconId, colorIdx)
    }

    fun optionFor(iconId: String): AvatarIconOption? =
        IconOptions.firstOrNull { it.id == iconId }

    fun iconFor(iconId: String): ImageVector? =
        optionFor(iconId)?.icon

    fun colorIndexFor(senderNick: String): Int {
        val trimmed = senderNick.trim()
        if (trimmed.isEmpty()) return 0
        var hash = 0
        for (ch in trimmed) {
            hash = (hash * 31 + ch.code) and 0x7FFFFFFF
        }
        return hash % PALETTE_SIZE
    }

    fun resolveColorIndex(senderNick: String, avatar: String?): Int =
        parseAvatar(avatar)?.colorIndex ?: colorIndexFor(senderNick)

    fun textColorFor(senderNick: String, avatar: String?, isDark: Boolean): Color {
        val idx = resolveColorIndex(senderNick, avatar)
        return if (isDark) DarkTextPalette[idx] else SolidPalette[idx]
    }

    fun badgeColorFor(colorIndex: Int): Color =
        SolidPalette[colorIndex.coerceIn(0, PALETTE_SIZE - 1)]

    fun badgeColorFor(senderNick: String, avatar: String?): Color =
        badgeColorFor(resolveColorIndex(senderNick, avatar))

    fun colorFor(senderNick: String, isDark: Boolean): Color =
        textColorFor(senderNick, null, isDark)

    fun initialFor(senderNick: String): String =
        senderNick.trim().firstOrNull()?.uppercase() ?: "?"

    fun shouldShowSenderHeader(previous: ChatMessage?, current: ChatMessage): Boolean {
        if (current.isSystem || current.isMine) return false
        if (previous == null || previous.isSystem || previous.isMine) return true
        if (previous.senderNick != current.senderNick) return true
        return (current.timestamp - previous.timestamp) > GROUP_WINDOW_MS
    }

    fun needsSenderChangeSpacing(previous: ChatMessage?, current: ChatMessage): Boolean {
        if (previous == null || previous.isSystem || current.isSystem) return false
        return previous.isMine != current.isMine || previous.senderNick != current.senderNick
    }
}
