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

    /** 做菜过程小游戏：可选开启，关掉就是原来的两键出餐 */
    var cookGame: Boolean
        get() = prefs.getBoolean("cook_game", true)
        set(v) = prefs.edit().putBoolean("cook_game", v).apply()

    /**
     * 小游戏最高分：{游戏 id: 分数}。
     * 只存本机，不上云 —— 消遣而已，没必要为它同步、也没必要让对方看到你在偷玩。
     */
    fun loadArcade(): Map<String, Int> = runCatching {
        val raw = prefs.getString("arcade_best", null)
        if (raw.isNullOrBlank()) emptyMap() else {
            val o = JSONObject(raw)
            o.keys().asSequence().associateWith { o.optInt(it) }
        }
    }.getOrDefault(emptyMap())

    fun saveArcade(best: Map<String, Int>) {
        val o = JSONObject()
        best.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString("arcade_best", o.toString()).apply()
    }

    // ---------- GitHub 发布凭据 ----------
    // 令牌用 Keystore 加密后存，明文不落盘；仓库名不是秘密，直接存

    var githubRepo: String
        get() = prefs.getString("gh_repo", "") ?: ""
        set(v) = prefs.edit().putString("gh_repo", v).apply()

    fun saveGithubToken(token: String) {
        if (token.isBlank()) {
            prefs.edit().remove("gh_token").apply()
            return
        }
        val enc = runCatching { KeystoreBox.encrypt(token.toByteArray(Charsets.UTF_8)) }.getOrNull() ?: return
        prefs.edit().putString("gh_token", android.util.Base64.encodeToString(enc, android.util.Base64.NO_WRAP)).apply()
    }

    fun loadGithubToken(): String {
        val raw = prefs.getString("gh_token", null) ?: return ""
        return runCatching {
            val bytes = android.util.Base64.decode(raw, android.util.Base64.NO_WRAP)
            String(KeystoreBox.decrypt(bytes) ?: return "", Charsets.UTF_8)
        }.getOrDefault("")
    }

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

    /** 删掉导入的临时图。只允许删 dish_photos 目录里的文件，防止路径写错误删 */
    fun deletePhoto(path: String) {
        runCatching {
            val f = File(path)
            if (f.parentFile?.name == "dish_photos") f.delete()
        }
    }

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
        File(ctx.filesDir, "chat").deleteRecursively()
    }

    // ---------- 聊天：本机留全量 ----------
    // 云端只保留最近 400 条，本机这份才是完整历史，也是备份包的内容来源。

    private fun chatFile(code: String): File =
        File(File(ctx.filesDir, "chat").apply { mkdirs() }, code.uppercase() + ".json")

    fun saveChat(code: String, list: List<ChatMessage>) {
        runCatching {
            chatFile(code).writeText(JSONArray().apply { list.forEach { put(it.toJson()) } }.toString())
        }
    }

    fun loadChat(code: String): List<ChatMessage> = runCatching {
        val f = chatFile(code)
        if (!f.exists()) return@runCatching emptyList()
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { ChatMessage.from(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    // ---------- 口令：Keystore 加密后存 prefs ----------
    // 不存明文。Keystore 里的密钥不可导出，设备被 root 才可能被取走。

    fun savePass(code: String, pass: String) {
        val key = "pass_" + code.uppercase()
        if (pass.isBlank()) {
            prefs.edit().remove(key).apply()
            return
        }
        val enc = runCatching { KeystoreBox.encrypt(pass.toByteArray(Charsets.UTF_8)) }.getOrNull() ?: return
        prefs.edit().putString(key, android.util.Base64.encodeToString(enc, android.util.Base64.NO_WRAP)).apply()
    }

    fun loadPass(code: String): String {
        val key = "pass_" + code.uppercase()
        val raw = prefs.getString(key, null) ?: return ""
        return runCatching {
            val bytes = android.util.Base64.decode(raw, android.util.Base64.NO_WRAP)
            String(KeystoreBox.decrypt(bytes) ?: return "", Charsets.UTF_8)
        }.getOrDefault("")
    }

    // ---------- 加密压缩备份包 ----------

    /** 导出：聊天全量 → JSON → deflate 压缩 → AES-256-GCM 加密 → 写出 */
    fun exportVault(code: String, pass: String, out: java.io.OutputStream): Boolean = runCatching {
        val plain = JSONObject()
            .put("code", code.uppercase())
            .put("exportedAt", System.currentTimeMillis())
            .put("chat", JSONArray().apply { loadChat(code).forEach { put(it.toJson()) } })
            .toString().toByteArray(Charsets.UTF_8)
        out.write(Vault.pack(plain, pass))
        out.flush()
        true
    }.getOrDefault(false)

    /** 恢复：解密 → 解压 → 取出消息列表；口令不对时返回 null（GCM 校验失败） */
    fun importVault(pass: String, input: java.io.InputStream): List<ChatMessage>? = runCatching {
        val plain = Vault.unpack(input.readBytes(), pass) ?: return@runCatching null
        val obj = JSONObject(String(plain, Charsets.UTF_8))
        val arr = obj.optJSONArray("chat") ?: JSONArray()
        (0 until arr.length()).map { ChatMessage.from(arr.getJSONObject(it)) }
    }.getOrNull()

    /** 本机备份包体积估算，给「导出」按钮显示个大致大小 */
    fun vaultBytes(code: String, pass: String): Long = runCatching {
        val plain = JSONObject()
            .put("code", code.uppercase())
            .put("exportedAt", System.currentTimeMillis())
            .put("chat", JSONArray().apply { loadChat(code).forEach { put(it.toJson()) } })
            .toString().toByteArray(Charsets.UTF_8)
        Vault.pack(plain, pass).size.toLong()
    }.getOrDefault(0L)

    companion object {
        /** 不是编译期常量（来自 BuildConfig），所以用 val 而不是 const val */
        val DEFAULT_SERVER: String get() = CloudClient.DEFAULT_SERVER
    }
}

/**
 * Android Keystore 里的一把 AES-256-GCM 密钥，用来加密本机要存的口令。
 * 密钥本身不可导出，只有本应用能调它解密。
 */
private object KeystoreBox {
    private const val ALIAS = "sfp_local_key"

    private fun keyStore() = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun secretKey(): javax.crypto.SecretKey {
        val ks = keyStore()
        (ks.getEntry(ALIAS, null) as? java.security.KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = javax.crypto.KeyGenerator.getInstance(
            android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        )
        gen.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    /** 输出格式：1 字节 IV 长度 + IV + 密文（GCM 的 tag 附在密文尾部） */
    fun encrypt(plain: ByteArray): ByteArray? = runCatching {
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plain)
        ByteArray(1 + iv.size + ct.size).also {
            it[0] = iv.size.toByte()
            iv.copyInto(it, 1)
            ct.copyInto(it, 1 + iv.size)
        }
    }.getOrNull()

    fun decrypt(data: ByteArray): ByteArray? = runCatching {
        if (data.size < 14) return@runCatching null
        val ivLen = data[0].toInt()
        if (ivLen <= 0 || data.size < 1 + ivLen + 16) return@runCatching null
        val iv = data.copyOfRange(1, 1 + ivLen)
        val ct = data.copyOfRange(1 + ivLen, data.size)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, secretKey(), javax.crypto.spec.GCMParameterSpec(128, iv))
        cipher.doFinal(ct)
    }.getOrNull()
}

/**
 * 备份包：先 deflate 压缩，再 AES-256-GCM 加密。
 * 密钥从口令派生（PBKDF2），所以两台手机只要口令一致就能互相恢复，不用传密钥。
 * 文件布局：SFPV1 | 版本 | salt | IV | 密文。
 */
object Vault {
    private val MAGIC = byteArrayOf('S'.code.toByte(), 'F'.code.toByte(), 'P'.code.toByte(),
        'V'.code.toByte(), '1'.code.toByte())
    private const val ITER = 120_000
    private const val SALT_LEN = 16
    private const val IV_LEN = 12

    /**
     * 中文口令必须先做 NFKC 归一化：不同输入法会给出全角/半角、带零宽字符的形近字，
     * 不归一两台手机算出来的密钥就不一样，备份会解不开。
     */
    private fun normalize(pass: String): String =
        java.text.Normalizer.normalize(pass, java.text.Normalizer.Form.NFKC)

    private fun deriveKey(pass: String, salt: ByteArray): javax.crypto.spec.SecretKeySpec {
        // PBKDF2WithHmacSHA256 在 API 26 才有；minSdk 24 要留一条 SHA1 的退路
        val alg = runCatching { javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256") }
            .map { "PBKDF2WithHmacSHA256" }
            .getOrDefault("PBKDF2WithHmacSHA1")
        val f = javax.crypto.SecretKeyFactory.getInstance(alg)
        val spec = javax.crypto.spec.PBEKeySpec(normalize(pass).toCharArray(), salt, ITER, 256)
        return javax.crypto.spec.SecretKeySpec(f.generateSecret(spec).encoded, "AES")
    }

    private fun deflate(data: ByteArray): ByteArray {
        val d = java.util.zip.Deflater(6, true)
        d.setInput(data)
        d.finish()
        val out = ByteArrayOutputStream()
        val tmp = ByteArray(8192)
        while (!d.finished()) {
            val n = d.deflate(tmp)
            if (n > 0) out.write(tmp, 0, n)
        }
        d.end()
        return out.toByteArray()
    }

    private fun inflate(data: ByteArray): ByteArray {
        val inf = java.util.zip.Inflater(true)
        inf.setInput(data)
        val out = ByteArrayOutputStream()
        val tmp = ByteArray(8192)
        while (!inf.finished()) {
            val n = runCatching { inf.inflate(tmp) }.getOrDefault(0)
            if (n == 0) break
            out.write(tmp, 0, n)
        }
        inf.end()
        return out.toByteArray()
    }

    fun pack(plain: ByteArray, pass: String): ByteArray {
        val salt = ByteArray(SALT_LEN).also { java.security.SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { java.security.SecureRandom().nextBytes(it) }
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.ENCRYPT_MODE, deriveKey(pass, salt),
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        val ct = cipher.doFinal(deflate(plain))
        val out = ByteArrayOutputStream()
        out.write(MAGIC)
        out.write(1)          // 版本
        out.write(salt.size); out.write(salt)
        out.write(iv.size); out.write(iv)
        out.write(ct)
        return out.toByteArray()
    }

    /** 口令错或者文件被改过，GCM 校验会失败，这里返回 null */
    fun unpack(data: ByteArray, pass: String): ByteArray? = runCatching {
        if (data.size < 5 + 1 + 1 + SALT_LEN + 1 + IV_LEN + 16) return@runCatching null
        val magic = data.copyOfRange(0, 5)
        if (!magic.contentEquals(MAGIC)) return@runCatching null
        var p = 5
        p += 1 // 版本
        val saltLen = data[p].toInt(); p += 1
        val salt = data.copyOfRange(p, p + saltLen); p += saltLen
        val ivLen = data[p].toInt(); p += 1
        val iv = data.copyOfRange(p, p + ivLen); p += ivLen
        val ct = data.copyOfRange(p, data.size)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.DECRYPT_MODE, deriveKey(pass, salt),
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        inflate(cipher.doFinal(ct))
    }.getOrNull()
}
