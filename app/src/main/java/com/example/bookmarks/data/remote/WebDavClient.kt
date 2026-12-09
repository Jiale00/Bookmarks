package com.example.bookmarks.data.remote

import android.util.Log
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.io.StringReader
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.URLDecoder
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/** WebDAV 操作结果封装，含响应头 ETag */
data class WebDavResponse(val code: Int, val body: String?, val etag: String?, val lastModified: String?)

/** 用户可理解的错误文案映射（URL/密码脱敏，不打印凭据） */
sealed class WebDavException(message: String) : IOException(message) {
    class NetworkUnavailable : WebDavException("当前无网络连接，请检查网络后重试")
    class DnsFailure : WebDavException("无法解析服务器地址（DNS 失败），请检查地址是否正确")
    class Timeout : WebDavException("连接超时，请检查服务器地址或网络")
    class Unauthorized : WebDavException("认证失败（401），请检查用户名和密码")
    class Forbidden : WebDavException("没有访问权限（403）")
    class NotFound : WebDavException("远程文件不存在（404）")
    class PreconditionFailed : WebDavException("远程文件已被其它设备修改（412），将自动重试")
    class Certificate : WebDavException("SSL 证书验证失败，如使用自签名证书请在设置中开启信任")
    class ServerError(code: Int) : WebDavException("服务器错误（$code）")
    class ParseError : WebDavException("远程数据格式错误，已中止同步以保护数据")
    class Unknown(msg: String) : WebDavException("网络请求失败：$msg")
}

@Singleton
class WebDavClient @Inject constructor() {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun get(config: WebDavConfig, ifNoneMatch: String?): WebDavResponse {
        val url = config.fileUrl()
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Authorization", basicAuth(config))
            .apply { etagHeader(ifNoneMatch)?.let { header("If-None-Match", it) } }
            .build()
        return execute(request, config)
    }

    fun put(config: WebDavConfig, json: String, ifMatch: String?): WebDavResponse {
        val request = Request.Builder()
            .url(config.fileUrl())
            .put(json.toRequestBody(jsonMediaType))
            .header("Authorization", basicAuth(config))
            .apply { etagHeader(ifMatch)?.let { header("If-Match", it) } }
            .build()
        return execute(request, config)
    }

    /** PROPFIND 取 ETag / Last-Modified（Depth: 0） */
    fun propfind(config: WebDavConfig): WebDavResponse {
        val request = Request.Builder()
            .url(config.fileUrl())
            .method("PROPFIND", null)
            .header("Authorization", basicAuth(config))
            .header("Depth", "0")
            .build()
        return execute(request, config)
    }

    /** 写入一份历史快照 */
    fun putHistory(config: WebDavConfig, fileName: String, json: String): WebDavResponse {
        val request = Request.Builder()
            .url("${config.historyDirUrl()}/$fileName")
            .put(json.toRequestBody(jsonMediaType))
            .header("Authorization", basicAuth(config))
            .build()
        return execute(request, config)
    }

    /** 读取指定历史快照 */
    fun getHistory(config: WebDavConfig, fileName: String): WebDavResponse {
        val request = Request.Builder()
            .url("${config.historyDirUrl()}/$fileName")
            .get()
            .header("Authorization", basicAuth(config))
            .build()
        return execute(request, config)
    }

    /** 删除指定历史快照 */
    fun deleteHistory(config: WebDavConfig, fileName: String): WebDavResponse {
        val request = Request.Builder()
            .url("${config.historyDirUrl()}/$fileName")
            .delete()
            .header("Authorization", basicAuth(config))
            .build()
        return execute(request, config)
    }

    /** PROPFIND Depth 1 列出历史文件名 */
    fun listHistory(config: WebDavConfig): List<String> {
        val request = Request.Builder()
            .url(config.historyDirUrl())
            .method("PROPFIND", null)
            .header("Authorization", basicAuth(config))
            .header("Depth", "1")
            .build()
        val resp = execute(request, config)
        if (resp.code !in listOf(200, 207)) return emptyList()
        return parseHrefs(resp.body.orEmpty())
            .map { href ->
                runCatching { URLDecoder.decode(href.substringAfterLast('/'), "UTF-8") }
                    .getOrDefault(href.substringAfterLast('/'))
            }
            .filter { it.startsWith("bookmarks-") && it.endsWith(".json") }
            .distinct()
    }

    /** 创建历史目录（父目录由 ensureDirectory 负责） */
    fun ensureHistoryDirectory(config: WebDavConfig) {
        val request = Request.Builder()
            .url(config.historyDirUrl())
            .method("MKCOL", null)
            .header("Authorization", basicAuth(config))
            .build()
        try {
            buildClient(config).newCall(request).execute().use { response ->
                if (response.code !in listOf(201, 405)) {
                    logSafe("MKCOL history returned ${response.code}")
                }
            }
        } catch (e: IOException) {
            throw mapError(e)
        }
    }

    /** 解析 WebDAV PROPFIND XML 里的 d:href / href */
    private fun parseHrefs(body: String): List<String> {
        val hrefs = mutableListOf<String>()
        try {
            val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
            parser.setInput(StringReader(body))
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name.substringAfter(':') == "href") {
                    hrefs.add(parser.nextText())
                }
                event = parser.next()
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return hrefs
    }

    /** 递归创建多级目录 */
    fun ensureDirectory(config: WebDavConfig) {
        val dirUrl = config.directoryUrl()
        // 从 baseUrl 之后的第一级路径开始逐级 MKCOL
        val base = config.baseUrl.trim().trimEnd('/')
        val rest = dirUrl.removePrefix(base).trim('/')
        if (rest.isEmpty()) return
        var current = base
        val client = buildClient(config)
        rest.split('/').filter { it.isNotBlank() }.forEach { segment ->
            current = "$current/${java.net.URLEncoder.encode(segment, "UTF-8")}"
            val request = Request.Builder()
                .url(current)
                .method("MKCOL", null)
                .header("Authorization", basicAuth(config))
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    when (response.code) {
                        201, 405 -> Unit // 创建成功或已存在
                        401 -> throw WebDavException.Unauthorized()
                        403 -> throw WebDavException.Forbidden()
                        else -> { /* 其它状态忽略，继续尝试下一级，最终 PUT 会暴露真实问题 */ }
                    }
                }
            } catch (e: WebDavException) {
                throw e
            } catch (e: IOException) {
                throw mapError(e)
            }
        }
    }

    /**
     * ETag 在解析响应时被去掉了引号，而 HTTP 规范要求 If-Match / If-None-Match
     * 的值必须是 quoted-string（形如 "xxx"）。裸值会导致部分 WebDAV 服务返回 412。
     */
    private fun etagHeader(value: String?): String? {
        if (value.isNullOrBlank()) return null
        return if (value.startsWith("\"") && value.endsWith("\"")) value else "\"$value\""
    }

    private fun basicAuth(config: WebDavConfig): String =
        Credentials.basic(config.username, config.password)

    private fun execute(request: Request, config: WebDavConfig): WebDavResponse {
        val client = buildClient(config)
        val response: Response = try {
            client.newCall(request).execute()
        } catch (e: IOException) {
            throw mapError(e)
        }
        return response.use { resp ->
            WebDavResponse(
                code = resp.code,
                body = resp.body?.string(),
                etag = resp.header("ETag")?.trim()?.removeSurrounding("\""),
                lastModified = resp.header("Last-Modified"),
            )
        }
    }

    private fun mapError(e: IOException): WebDavException = when (e) {
        is WebDavException -> e
        is UnknownHostException -> WebDavException.DnsFailure()
        is SocketTimeoutException -> WebDavException.Timeout()
        else -> WebDavException.Unknown(e.message ?: e::class.java.simpleName)
    }

    private fun buildClient(config: WebDavConfig): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
        if (config.trustSelfSigned) {
            val trustAll = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val sslContext = SSLContext.getInstance("SSL").apply {
                init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
            }
            builder.sslSocketFactory(sslContext.socketFactory, trustAll)
            builder.hostnameVerifier { _, _ -> true }
        }
        return builder.build()
    }

    private fun logSafe(message: String) {
        // 统一脱敏日志入口：不打印 URL query、用户名、密码
        Log.d("WebDavClient", message.replace(Regex("://[^/@]+@"), "://***@"))
    }
}
