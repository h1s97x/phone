package com.zenkit.phone.domain.contacts

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * 联系人跨应用深链的纯 Kotlin 构造规则。
 * 自定义 scheme：`zenkitcontact://contact/{lookupKey|id}`，有 lookupKey 时附带 `?id=` 便于目标应用兜底。
 * 目标应用没处理或未安装时，由 [com.zenkit.phone.ui.PhoneIntents] 回退到系统联系人或应用内详情。
 */
object ContactLinks {

    const val SCHEME = "zenkitcontact"
    const val AUTHORITY = "contact"

    fun customUri(contactId: Long, lookupKey: String?): String {
        val key = lookupKey?.trim().orEmpty()
        return if (key.isEmpty()) {
            "$SCHEME://$AUTHORITY/$contactId"
        } else {
            "$SCHEME://$AUTHORITY/${encodeSegment(key)}?id=$contactId"
        }
    }

    private fun encodeSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
