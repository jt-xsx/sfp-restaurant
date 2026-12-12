package com.cheffoodie.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * 用 GitHub REST API 发一个 Release 并上传资产。
 *
 * 为什么不走 git：手机上没法 git push，而且 release 资产本来就不在仓库里。
 * 凭证是细粒度 PAT（只要该仓库 Contents 读写），由用户在开发者模式里手填，
 * 用 Keystore 加密后存本机，永远不写进代码、不进日志。
 */
object GithubRelease {

    data class Result(val ok: Boolean, val message: String, val url: String = "")

    private const val API = "https://api.github.com"

    private fun conn(urlStr: String, method: String, token: String): HttpURLConnection =
        (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 60000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "sfp-restaurant-app")
        }

    private fun readAll(c: HttpURLConnection): String {
        val code = c.responseCode
        val s = if (code in 200..299) c.inputStream else c.errorStream
        return s?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() } ?: ""
    }

    /**
     * @param repo 形如 dream-xsx/sfp-restaurant
     * @param tag  v1.2.0
     * @param apk  已经读进内存的安装包（10MB 量级，手机上没问题）
     */
    suspend fun publish(
        token: String,
        repo: String,
        tag: String,
        title: String,
        notes: String,
        fileName: String,
        apk: ByteArray,
        onStage: (String) -> Unit = {}
    ): Result = withContext(Dispatchers.IO) {
        val cleanRepo = repo.trim().removePrefix("https://github.com/").removeSuffix(".git").trim('/')
        if (!cleanRepo.contains("/")) return@withContext Result(false, "仓库名要写成 用户名/仓库名")
        if (token.isBlank()) return@withContext Result(false, "还没有填访问令牌")

        // 1. 建 release
        onStage("正在创建 Release $tag…")
        val createUrl = "$API/repos/$cleanRepo/releases"
        val payload = JSONObject()
            .put("tag_name", tag)
            .put("name", title.ifBlank { tag })
            .put("body", notes)
            .put("draft", false)
            .put("prerelease", false)
            .toString()

        var releaseId = 0L
        var uploadUrl = ""
        var htmlUrl = ""
        var alreadyExists = false

        runCatching {
            val c = conn(createUrl, "POST", token)
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val txt = readAll(c)
            val code = c.responseCode
            c.disconnect()
            if (code in 200..299) {
                val o = JSONObject(txt)
                releaseId = o.optLong("id")
                uploadUrl = o.optString("upload_url").substringBefore("{")
                htmlUrl = o.optString("html_url")
            } else if (code == 422) {
                // 这个 tag 已经发过了：去找现成的
                alreadyExists = true
            } else {
                return@withContext Result(false, "创建 Release 失败（HTTP $code）：${shortErr(txt)}")
            }
        }.onFailure { return@withContext Result(false, "网络错误：${it.message ?: "连不上 GitHub"}") }

        if (alreadyExists) {
            onStage("这个 tag 已存在，改用已有的 Release…")
            runCatching {
                val c = conn("$API/repos/$cleanRepo/releases/tags/$tag", "GET", token)
                val txt = readAll(c)
                c.disconnect()
                val o = JSONObject(txt)
                releaseId = o.optLong("id")
                uploadUrl = o.optString("upload_url").substringBefore("{")
                htmlUrl = o.optString("html_url")
            }.onFailure { return@withContext Result(false, "找不到已有的 Release") }
        }

        if (uploadUrl.isBlank()) return@withContext Result(false, "拿不到上传地址")

        // 2. 上传资产（流式写入，避免把 10MB 再复制一遍）
        onStage("正在上传 $fileName（${apk.size / 1024 / 1024} MB）…")
        val target = "$uploadUrl?name=${java.net.URLEncoder.encode(fileName, "UTF-8")}"
        runCatching {
            val c = conn(target, "POST", token)
            c.doOutput = true
            c.setFixedLengthStreamingMode(apk.size)
            c.setRequestProperty("Content-Type", "application/vnd.android.package-archive")
            c.outputStream.use { it.write(apk) }
            val txt = readAll(c)
            val code = c.responseCode
            c.disconnect()
            if (code !in 200..299) {
                return@withContext Result(false, "上传失败（HTTP $code）：${shortErr(txt)}")
            }
        }.onFailure { return@withContext Result(false, "上传中断：${it.message ?: "网络不稳"}") }

        Result(true, "发布成功", htmlUrl.ifBlank { "https://github.com/$cleanRepo/releases" })
    }

    /** GitHub 的错误体很长，只挑 message 那一句给人看 */
    private fun shortErr(txt: String): String = runCatching {
        JSONObject(txt).optString("message").ifBlank { txt.take(120) }
    }.getOrDefault(txt.take(120))
}
