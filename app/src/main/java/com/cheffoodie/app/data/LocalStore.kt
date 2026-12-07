package com.cheffoodie.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

/**
 * 本机存储：厨房档案、菜品、订单、头像等。
 * 相册选中的图片会被复制进应用私有目录，避免授权失效后图片丢失。
 */
class LocalStore(private val ctx: Context) {

    private val prefs = ctx.getSharedPreferences("chef_foodie", Context.MODE_PRIVATE)

    var role: Role
        get() = runCatching { Role.valueOf(prefs.getString("role", "NONE")!!) }.getOrDefault(Role.NONE)
        set(v) = prefs.edit().putString("role", v.name).apply()

    var nickName: String
        get() = prefs.getString("nick", "") ?: ""
        set(v) = prefs.edit().putString("nick", v).apply()

    var soundOn: Boolean
        get() = prefs.getBoolean("sound", true)
        set(v) = prefs.edit().putBoolean("sound", v).apply()

    var serverUrl: String
        get() = prefs.getString("server", DEFAULT_SERVER) ?: DEFAULT_SERVER
        set(v) = prefs.edit().putString("server", v).apply()

    var lastCode: String
        get() = prefs.getString("code", "") ?: ""
        set(v) = prefs.edit().putString("code", v).apply()

    /** 开发模式：默认关闭，打开后才露出实验性设置 */
    var devMode: Boolean
        get() = prefs.getBoolean("dev_mode", false)
        set(v) = prefs.edit().putBoolean("dev_mode", v).apply()

    /** 菜品照片上传云端：依赖开发模式，默认关闭 */
    var cloudPhotos: Boolean
        get() = prefs.getBoolean("cloud_photos", false)
        set(v) = prefs.edit().putBoolean("cloud_photos", v).apply()

    /** 已应用到的菜单价格版本，用来做一次性改价迁移 */
    var menuVersion: Int
        get() = prefs.getInt("menu_version", 0)
        set(v) = prefs.edit().putInt("menu_version", v).apply()

    fun savePantry(p: Pantry) = prefs.edit().putString("pantry", p.toJson().toString()).apply()

    fun loadPantry(): Pantry? = prefs.getString("pantry", null)
        ?.let { runCatching { Pantry.from(JSONObject(it)) }.getOrNull() }

    fun saveKitchen(k: Kitchen) = prefs.edit().putString("kitchen", k.toJson().toString()).apply()

    fun loadKitchen(): Kitchen? = prefs.getString("kitchen", null)
        ?.let { runCatching { Kitchen.from(JSONObject(it)) }.getOrNull() }

    fun saveDishes(list: List<Dish>) {
        prefs.edit().putString("dishes", JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()).apply()
    }

    fun loadDishes(): List<Dish> {
        val raw = prefs.getString("dishes", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Dish.from(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    fun saveOrders(list: List<Order>) {
        prefs.edit().putString("orders", JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()).apply()
    }

    fun loadOrders(): List<Order> {
        val raw = prefs.getString("orders", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Order.from(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    /** 把相册选中的图复制到私有目录，返回本地路径 */
    fun importPhoto(uri: Uri): String? = runCatching {
        val dir = File(ctx.filesDir, "dish_photos").apply { mkdirs() }
        val target = File(dir, "dish_${UUID.randomUUID().toString().take(8)}.jpg")
        ctx.contentResolver.openInputStream(uri)!!.use { input ->
            target.outputStream().use { out -> input.copyTo(out) }
        }
        target.absolutePath
    }.getOrNull()

    /**
     * 上传前压缩：长边不超过 [maxSide]，JPEG [quality]。
     * 原图动辄几 MB，直接传会卡住上传也更费流量。
     */
    fun compressForUpload(path: String, maxSide: Int = 900, quality: Int = 82): ByteArray? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return@runCatching null

        val sample = maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / maxSide)
        val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return@runCatching null

        val scale = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        } else bmp

        ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }
    }.getOrNull()

    fun clearAll() {
        prefs.edit().clear().apply()
        File(ctx.filesDir, "dish_photos").deleteRecursively()
    }

    companion object {
        /** 不是编译期常量（来自 BuildConfig），所以用 val 而不是 const val */
        val DEFAULT_SERVER: String get() = CloudClient.DEFAULT_SERVER
    }
}
