package com.misterdownloadmanager.android

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class BrowserDownload(
    val url: String,
    val name: String,
    val referer: String,
    val cookies: String,
    val userAgent: String,
)

/** 只在进程内传递：外部应用伪造不出能取到内容的令牌。 */
object BrowserHandoff {
    const val EXTRA = "mdm.browserDownload"
    private val pending = ConcurrentHashMap<String, BrowserDownload>()
    fun put(d: BrowserDownload): String = UUID.randomUUID().toString().also { pending[it] = d }
    fun take(token: String): BrowserDownload? = pending.remove(token)
}

class BrowserDownloadActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("url")
        if (!url.isNullOrBlank()) {
            fun s(key: String) = intent.getStringExtra(key).orEmpty()
            val token = BrowserHandoff.put(
                BrowserDownload(url, s("name"), s("referer"), s("cookies"), s("userAgent")),
            )
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(BrowserHandoff.EXTRA, token),
            )
        }
        finish()
    }
}
