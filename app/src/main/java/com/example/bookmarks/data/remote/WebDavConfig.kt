package com.example.bookmarks.data.remote

/** WebDAV 连接配置（凭据由 SecurePrefs 单独提供，不放入本数据类） */
data class WebDavConfig(
    val baseUrl: String,
    val port: Int = 0,
    val path: String = "",
    val username: String,
    val password: String,
    val trustSelfSigned: Boolean = false,
) {
    /** 拼接出完整的 bookmarks.json 地址；path 每段做 URL 编码 */
    fun fileUrl(): String {
        var base = baseUrl.trim().trimEnd('/')
        if (port > 0 && !hasExplicitPort(base)) {
            base = insertPort(base, port)
        }
        // URLEncoder 会把空格转成 '+'，但 URL 路径中 '+' 是字面量，应转成 %20
        val encodedPath = path.trim().trim('/').split('/')
            .filter { it.isNotEmpty() }
            .joinToString("/") { segment ->
                java.net.URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
            }
        return if (encodedPath.isEmpty()) "$base/bookmarks.json" else "$base/$encodedPath/bookmarks.json"
    }

    private fun hasExplicitPort(url: String): Boolean {
        val authority = url.substringAfter("://", url).substringBefore('/')
        return authority.contains(':')
    }

    private fun insertPort(url: String, port: Int): String {
        val schemeEnd = url.indexOf("://")
        if (schemeEnd < 0) return url // 无协议的非法地址，交给 OkHttp 报错
        val prefix = url.substring(0, schemeEnd + 3)
        val rest = url.substring(schemeEnd + 3)
        val slash = rest.indexOf('/')
        return if (slash < 0) "$prefix$rest:$port" else "$prefix${rest.substring(0, slash)}:$port${rest.substring(slash)}"
    }

    /** 远端根目录 URL（用于 MKCOL 递归创建） */
    fun directoryUrl(): String = fileUrl().substringBeforeLast('/')

    /** 同步历史目录：与主文件同级，最多保留最近 10 份快照 */
    fun historyDirUrl(): String = "${directoryUrl()}/history"

    fun hasCredentials(): Boolean = username.isNotBlank()
}
