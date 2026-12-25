package io.github.anmirror.phone.update

import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/** One downloadable version of the phone app. */
data class UpdateInfo(
    val code: Int,
    val version: String,
    val url: String,
    val sha256: String,
    val size: Long,
    val notes: List<String>,
)

/**
 * The update file on the `updates` branch: a first line `signature=<base64>` (RSA, SHA-256) over
 * everything after it, then `key=value` lines. The same file serves the Mac app (`mac.…` keys).
 */
object UpdateManifest {
    const val HOST = "https://raw.githubusercontent.com/kaynine2213/mac-phone-bridge/"
    const val URL = HOST + "updates/latest.txt"

    /** Pocket's update key (public half). */
    private const val PUBLIC_KEY =
        "MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEA6mSIMFq4JTK7wzJBs7j8raRlOEmaHBwg72xGXelM0SSr9PnPLIq5uRchQvO0r8xK4oobE3XXjtEW45MmCx8VwI31e5Gh6VXqPSLi+32/iQ3KFCipZ0k+CjKxWVn8wB0KSupa1isInJyqX2p0Tq/Nc7CwRaC3gO8/j0XbXZBE3skiTl3uxWayEer8bpiJHIEZXYyKQQdFizT1nt2adVpe2p3RXMWML0NCKefbYtJ3x82Ch9prT8H9Acf8LV270BEfCzPQFR3/hnE8sbcEUaEw65Y4u212xd22Iwem+dqZPTkKeyafS2EQgtDqMDm/F7nmoq90vVrbzx1Y2K1yH7F6/2CLIcKItD1XQFoPsHJ6ZTfLp5upClD+X0Ph6uPR1WDXWpJ+v/DD/wVWBe1HlT1JUcLLK1nMYDrnxBKUesgJXY5xJOy4c6u8mNAcjEjtKQ8PgVE+sEMjc880oepSa0ZkbvmLEnD8VWQMl9g4HKL2yCTqXBwjSgRfN8GZiYRWCkhIfGBTYyFmqub8O3G7h8EXva6ZZaZOaDfYBsEIJlqbbEfyHrhvXQAs1q1tAtr6+KbUU2jatQXqYgDNSElui42A82g66hMi5MviURq3SVWyqMedFiuj5hc4BzkdXwtHNPHEeslld+7R6wtDJbDDbYHDPcgx+IwA6mR9yCbJtZ8gcx8CAwEAAQ=="

    /** The phone's entry, or null when the text is not signed by Pocket's key or makes no sense. */
    fun parse(text: String, publicKey: String = PUBLIC_KEY): UpdateInfo? {
        val end = text.indexOf('\n')
        if (end < 0 || !text.startsWith("signature=")) return null
        val body = text.substring(end + 1)
        if (!signed(body, text.substring("signature=".length, end).trim(), publicKey)) return null
        val lines = body.split("\n").mapNotNull { l -> l.indexOf('=').takeIf { it > 0 }?.let { l.substring(0, it) to l.substring(it + 1).trim() } }
        val values = lines.toMap()
        val info = UpdateInfo(
            code = values["android.build"]?.toIntOrNull() ?: return null,
            version = values["android.version"]?.takeIf { it.isNotEmpty() } ?: return null,
            url = values["android.url"]?.takeIf { it.startsWith(HOST) } ?: return null,
            sha256 = values["android.sha256"]?.lowercase()?.takeIf { it.length == 64 } ?: return null,
            size = values["android.size"]?.toLongOrNull()?.takeIf { it in 1..MAX_SIZE } ?: return null,
            notes = lines.filter { it.first == "note" }.map { it.second }.take(8),
        )
        return info
    }

    private fun signed(body: String, signature: String, publicKey: String): Boolean = try {
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(publicKey)))
        Signature.getInstance("SHA256withRSA").run {
            initVerify(key)
            update(body.toByteArray())
            verify(Base64.getDecoder().decode(signature))
        }
    } catch (_: Exception) {
        false
    }

    private const val MAX_SIZE = 200L * 1024 * 1024
}
