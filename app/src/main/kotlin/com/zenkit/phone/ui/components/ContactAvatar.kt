package com.zenkit.phone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

/** 联系人头像占位底色：按姓名稳定取色，同一联系人每次进入颜色一致。 */
object PhoneAvatarColors {
    private val COLORS = listOf(
        Color(0xFF4F8EF7),
        Color(0xFF34A853),
        Color(0xFFE8833A),
        Color(0xFF9B59B6),
        Color(0xFFE05B6B),
        Color(0xFF12A5A5),
        Color(0xFFD98C1F),
        Color(0xFF5C6BC0),
        Color(0xFFC2185B),
        Color(0xFF00897B),
    )

    fun forName(name: String): Color {
        var hash = 0
        for (ch in name) hash = 31 * hash + ch.code
        val index = ((hash % COLORS.size) + COLORS.size) % COLORS.size
        return COLORS[index]
    }
}

/** 姓名缩写：取首字符（中文取姓，英文取首字母大写），空名用 `?`。 */
fun contactInitial(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "?"
    return trimmed.substring(0, 1).uppercase()
}

/** 联系人头像占位：彩色圆底 + 姓名首字符。 */
@Composable
fun ContactAvatar(
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(PhoneAvatarColors.forName(name.ifBlank { "?" })),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = contactInitial(name),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.38f).sp,
            maxLines = 1,
        )
    }
}
