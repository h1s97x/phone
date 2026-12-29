package com.zenkit.phone.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 联系人头像底色：按姓名稳定取色，同一联系人每次进入颜色一致。 */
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

/** 头像底色提亮：顶部高光用，保持色相不变。 */
private fun lighten(color: Color, amount: Float): Color = Color(
    red = color.red + (1f - color.red) * amount,
    green = color.green + (1f - color.green) * amount,
    blue = color.blue + (1f - color.blue) * amount,
    alpha = 1f,
)

private object ContactPhotoCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }
}

/** 读取联系人缩略图并解码；URI 为空或读取失败时返回 null，回退到首字头像。 */
@Composable
private fun rememberContactPhoto(photoUri: String?): ImageBitmap? {
    val context = LocalContext.current
    val uri = photoUri?.trim().orEmpty()
    val bitmap by produceState<ImageBitmap?>(
        initialValue = if (uri.isEmpty()) null else ContactPhotoCache.get(uri),
        key1 = uri,
    ) {
        if (uri.isEmpty()) {
            value = null
            return@produceState
        }
        ContactPhotoCache.get(uri)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { input ->
                    BitmapFactory.decodeStream(input)?.asImageBitmap()
                }
            }.getOrNull()?.also { ContactPhotoCache.put(uri, it) }
        }
    }
    return bitmap
}

/**
 * 联系人头像：有系统照片时显示圆形裁剪缩略图，
 * 否则显示纵向渐变圆底 + 顶部高光 + 细描边 + 姓名首字符。
 */
@Composable
fun ContactAvatar(
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    photoUri: String? = null,
) {
    val photo = rememberContactPhoto(photoUri)
    val base = PhoneAvatarColors.forName(name.ifBlank { "?" })
    val brush = Brush.verticalGradient(
        colors = listOf(lighten(base, 0.18f), base),
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(
                bitmap = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else {
            Text(
                text = contactInitial(name),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.38f).sp,
                maxLines = 1,
            )
        }
    }
}
