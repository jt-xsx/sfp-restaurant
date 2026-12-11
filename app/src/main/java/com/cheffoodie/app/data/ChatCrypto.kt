package com.cheffoodie.app.data

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * 聊天加密：一条口令 → 一把聊天密钥 → 所有消息与聊天图。
 *
 * 三层结构，缺一不可：
 * 1. **聊天密钥**（32 字节随机数）真正加密内容，只在本机内存里以明文存在；
 * 2. **KEK** 由口令 + 盐 PBKDF2 派生（12 万次），不落盘；
 * 3. 云端只存「用 KEK 包起来的聊天密钥」和被聊天密钥加密的内容。
 *
 * 为什么绕这一圈，而不是直接拿口令派生消息密钥：
 * 用户随时能改口令。若消息密钥跟着口令走，改一次口令，历史消息就全变成乱码。
 * 用一把独立的聊天密钥 + 可重新包裹的外壳，改口令时只需用旧口令拆封、新口令重封，
 * 历史消息照旧能读 —— 而云端看到的始终只是一团读不懂的字节。
 */
object ChatCrypto {

    private const val ITER = 120_000
    private const val IV_LEN = 12
    private const val SALT_LEN = 16
    private const val TAG_BITS = 128

    /** 中文口令必须 NFKC 归一化：全角/半角、形近字不归一，两台手机会算出两把不同的钥匙 */
    private fun norm(pass: String): String =
        java.text.Normalizer.normalize(pass.trim(), java.text.Normalizer.Form.NFKC)

    fun newKey(): ByteArray = ByteArray(32).also { SecureRandom().nextBytes(it) }

    fun newSalt(): ByteArray = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }

    fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    fun unb64(s: String): ByteArray? = runCatching { Base64.decode(s, Base64.NO_WRAP) }.getOrNull()

    /** 口令 → KEK。120ms 量级，别在主线程调 */
    fun deriveKek(pass: String, salt: ByteArray): ByteArray {
        val alg = runCatching { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256") }
            .map { "PBKDF2WithHmacSHA256" }
            .getOrDefault("PBKDF2WithHmacSHA1")
        val f = SecretKeyFactory.getInstance(alg)
        val spec = PBEKeySpec(norm(pass).toCharArray(), salt, ITER, 256)
        return f.generateSecret(spec).encoded
    }

    /** 把聊天密钥用口令派生的 KEK 包起来，返回 base64(iv|ct)，可安全放云端 */
    fun wrapKey(chatKey: ByteArray, pass: String, salt: ByteArray): String? = runCatching {
        val kek = SecretKeySpec(deriveKek(pass, salt), "AES")
        b64(sealRaw(chatKey, kek, aad = "sfp-chat-key"))
    }.getOrNull()

    /** 拆开密钥包裹。口令不对时 GCM 校验失败，返回 null */
    fun unwrapKey(wrapB64: String, pass: String, saltB64: String): ByteArray? = runCatching {
        val salt = unb64(saltB64) ?: return@runCatching null
        val blob = unb64(wrapB64) ?: return@runCatching null
        val kek = SecretKeySpec(deriveKek(pass, salt), "AES")
        openRaw(blob, kek, aad = "sfp-chat-key")
    }.getOrNull()

    /** 加密一段 JSON 文本，aad 绑定房间码，防止密文被搬到另一间厨房里冒充 */
    fun seal(text: String, chatKey: ByteArray, aad: String): String? = runCatching {
        b64(sealRaw(text.toByteArray(Charsets.UTF_8), SecretKeySpec(chatKey, "AES"), aad))
    }.getOrNull()

    fun open(blobB64: String, chatKey: ByteArray, aad: String): String? = runCatching {
        val blob = unb64(blobB64) ?: return@runCatching null
        val plain = openRaw(blob, SecretKeySpec(chatKey, "AES"), aad) ?: return@runCatching null
        String(plain, Charsets.UTF_8)
    }.getOrNull()

    /** 聊天图片整段加密：云端存的是密文，路径泄露了也只是一串二进制 */
    fun sealBytes(data: ByteArray, chatKey: ByteArray, aad: String): ByteArray? = runCatching {
        sealRaw(data, SecretKeySpec(chatKey, "AES"), aad)
    }.getOrNull()

    fun openBytes(data: ByteArray, chatKey: ByteArray, aad: String): ByteArray? = runCatching {
        openRaw(data, SecretKeySpec(chatKey, "AES"), aad)
    }.getOrNull()

    private fun sealRaw(plain: ByteArray, key: SecretKeySpec, aad: String): ByteArray {
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val ct = cipher.doFinal(plain)
        val out = ByteArrayOutputStream(1 + iv.size + ct.size)
        out.write(iv.size)
        out.write(iv)
        out.write(ct)
        return out.toByteArray()
    }

    private fun openRaw(blob: ByteArray, key: SecretKeySpec, aad: String): ByteArray? = runCatching {
        if (blob.size < 1 + IV_LEN + 16) return@runCatching null
        val ivLen = blob[0].toInt()
        if (ivLen <= 0 || blob.size < 1 + ivLen + 16) return@runCatching null
        val iv = blob.copyOfRange(1, 1 + ivLen)
        val ct = blob.copyOfRange(1 + ivLen, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        cipher.doFinal(ct)
    }.getOrNull()
}
