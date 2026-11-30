package com.misterdownloadmanager.android

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * 桌面图标打开的入口。MainActivity 是 singleTask，桌面图标如果直接指向它，系统会关掉
 * 同一窗口里盖在它上面的浏览器。经过这里：窗口不存在就打开 MDM；已经存在就只带回前台。
 */
class LauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isTaskRoot) startActivity(Intent(this, MainActivity::class.java))
        finish()
        // 这个页面只是路过，不要给它切换动画（会闪一下）。
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
