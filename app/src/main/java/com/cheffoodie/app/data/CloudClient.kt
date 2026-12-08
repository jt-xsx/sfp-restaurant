package com.cheffoodie.app.data

import android.net.Uri
import com.cheffoodie.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 云端厨房客户端：HttpURLConnection + org.json，零第三方依赖。
 * 服务端是唯一真相，客户端只做乐观更新，随后由轮询校正。
 */
class CloudClient(server: String) {

    private val host: String
    private val share: String?

    init {
        val trimmed = server.trim()
        val u = runCatching { Uri.parse(trimmed) }.getOrNull()
        val h = u?.host
        val scheme = u?.scheme ?: "https"
        val port = u?.port ?: -1
        host = when {
            h.isNullOrBlank() -> trimmed.trimEnd('/')
            port > 0 -> "$scheme://$h:$port"
            else -> "$scheme://$h"
        }
        share = u?.getQueryParameter("sharecode")
    }

    private fun url(path: String, query: Map<String, String> = emptyMap()): String {
        val sb = StringBuilder(host).append(path)
        val params = mutableListOf<String>()
        if (share != null) params += "sharecode=${URLEncoder.encode(share, "UTF-8")}"
        query.forEach { (k, v) -> params += "$k=${URLEncoder.encode(v, "UTF-8")}" }
        if (params.isNotEmpty()) sb.append("?").append(params.joinToString("&"))
        return sb.toString()
    }

    private suspend fun call(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        query: Map<String, String> = emptyMap()
    ): JSONObject? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(url(path, query)).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            if (body != null) {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
            } ?: ""
            if (code in 200..299) JSONObject(text) else null
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun createKitchen(chefName: String, code: String): String? {
        val res = call(
            "/api/kitchen", "POST",
            JSONObject().put("chefName", chefName).put("code", code)
        ) ?: return null
        return if (res.optBoolean("ok")) res.optString("code").ifBlank { code } else null
    }

    suspend fun pull(code: String, since: Long): KitchenState? {
        val res = call("/api/kitchen/$code", query = mapOf("since" to since.toString())) ?: return null
        if (!res.optBoolean("ok")) return null
        val dishesArr = res.optJSONArray("dishes") ?: JSONArray()
        val ordersArr = res.optJSONArray("orders") ?: JSONArray()
        val eventsArr = res.optJSONArray("events") ?: JSONArray()
        return KitchenState(
            kitchen = Kitchen.from(res.getJSONObject("kitchen")),
            dishes = (0 until dishesArr.length()).map { Dish.from(dishesArr.getJSONObject(it)) },
            orders = (0 until ordersArr.length()).map { Order.from(ordersArr.getJSONObject(it)) },
            pantry = Pantry.from(res.optJSONObject("pantry")),
            rev = res.optLong("rev"),
            events = (0 until eventsArr.length()).map { AppEvent.from(eventsArr.getJSONObject(it)) }
        )
    }

    suspend fun pushDish(code: String, dish: Dish): Boolean =
        call("/api/kitchen/$code/dish", "POST", JSONObject().put("dish", dish.toJson()))
            ?.optBoolean("ok") == true

    suspend fun deleteDish(code: String, dishId: String): Boolean =
        call("/api/kitchen/$code/dish/$dishId/delete", "POST", JSONObject())
            ?.optBoolean("ok") == true

    suspend fun pushOrder(code: String, order: Order): Boolean =
        call("/api/kitchen/$code/order", "POST", JSONObject().put("order", order.toJson()))
            ?.optBoolean("ok") == true

    suspend fun orderAction(code: String, orderId: String, action: String, reason: String = ""): Boolean =
        call(
            "/api/kitchen/$code/order/$orderId/$action", "POST",
            JSONObject().put("reason", reason)
        )?.optBoolean("ok") == true

    suspend fun pushPantry(code: String, pantry: Pantry): Boolean =
        call("/api/kitchen/$code/pantry", "POST", JSONObject().put("pantry", pantry.toJson()))
            ?.optBoolean("ok") == true

    suspend fun pingPantry(code: String, by: String, note: String): Boolean =
        call(
            "/api/kitchen/$code/pantry/ping", "POST",
            JSONObject().put("by", by).put("note", note)
        )?.optBoolean("ok") == true

    /**
     * 开发模式的整包同步：本机的菜单、食材、厨房状态一次覆盖到云端。
     * 逐条推会把 rev 刷成几十次，对端横幅会连环炸，这里走一个接口解决。
     */
    suspend fun syncAll(code: String, kitchen: Kitchen, dishes: List<Dish>, pantry: Pantry): Boolean {
        val body = JSONObject()
            .put("kitchen", kitchen.toJson())
            .put("dishes", JSONArray().apply { dishes.forEach { put(it.toJson()) } })
            .put("pantry", pantry.toJson())
        return call("/api/kitchen/$code/sync", "POST", body)?.optBoolean("ok") == true
    }

    /** 开发模式下删一条订单 */
    suspend fun deleteOrder(code: String, orderId: String): Boolean =
        call("/api/kitchen/$code/order/$orderId/delete", "POST", JSONObject())
            ?.optBoolean("ok") == true

    suspend fun setKitchen(code: String, isOpen: Boolean, chefName: String): Boolean =
        call(
            "/api/kitchen/$code/open", "POST",
            JSONObject().put("isOpen", isOpen).put("chefName", chefName)
        )?.optBoolean("ok") == true

    /** 上传压缩后的菜品照片，返回可公网访问的图片地址 */
    suspend fun uploadPhoto(code: String, base64: String): String? {
        val res = call("/api/kitchen/$code/photo", "POST", JSONObject().put("data", base64)) ?: return null
        if (!res.optBoolean("ok")) return null
        val p = res.optString("path")
        if (p.isBlank()) return null
        // 托管网关对所有路径都校验分享码，图片地址也必须带上
        return url(p)
    }

    suspend fun reviewOrder(code: String, orderId: String, stars: Int, text: String): Boolean =
        call(
            "/api/kitchen/$code/order/$orderId/review", "POST",
            JSONObject().put("stars", stars).put("text", text)
        )?.optBoolean("ok") == true

    companion object {
        /**
         * 默认云端厨房地址由构建注入（local.properties 的 cloud.server）。
         * 地址里带的是自己的部署分享码，属于私有配置，开源仓库里不写死。
         * 留空时安装后到「我的 → 云端厨房地址」里手填自己部署的实例。
         */
        val DEFAULT_SERVER: String = BuildConfig.DEFAULT_SERVER
    }
}
