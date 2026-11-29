package com.jhaiian.clint.downloads

import android.content.Context
import com.jhaiian.clint.R
import com.jhaiian.clint.profiles.ActiveProfile
import org.json.JSONArray
import org.json.JSONObject

/** 浏览器自己的下载列表，给 MDM 主页同步显示（只读）。无痕下载不给。 */
object MdmHomeBridge {

    private const val MAX = 200

    fun json(context: Context): String {
        val profile = ActiveProfile.id(context)
        val out = JSONArray()
        ClintDownloadManager.downloadsFlow.value
            .filter { !it.isIncognito && it.profileId == profile }
            .sortedWith(compareBy<DownloadItem> { it.status == DownloadStatus.COMPLETE }.thenByDescending { it.id })
            .take(MAX)
            .forEach { item ->
                val size = if (item.totalBytes > 0) item.totalBytes else -1L
                out.put(
                    JSONObject()
                        .put("name", item.filename)
                        .put("status", statusText(context, item))
                        .put("complete", item.status == DownloadStatus.COMPLETE)
                        .put("running", item.status in DownloadStatus.ACTIVELY_WORKING)
                        .put("fraction", fraction(item)?.toDouble() ?: JSONObject.NULL)
                        .put("downloaded", item.bytesDownloaded.coerceAtLeast(0L))
                        .put("size", if (size > 0) size else JSONObject.NULL)
                        .put("speed", if (item.status == DownloadStatus.DOWNLOADING) item.speedBytesPerSec.coerceAtLeast(0L) else 0L)
                )
            }
        return out.toString()
    }

    /** 0..1；算不出来是 null。转换、合并等阶段显示该阶段自己的进度。 */
    private fun fraction(item: DownloadItem): Float? {
        val percent: Int? = when (item.status) {
            DownloadStatus.COMPLETE -> 100
            DownloadStatus.CONVERTING -> item.muxProgress.takeIf { it > 0 }
            DownloadStatus.MUXING -> return muxProgressFraction(item)
            DownloadStatus.ALLOCATING -> item.allocationProgress
            DownloadStatus.COPYING_TEMP -> item.copyProgress
            else ->
                if (item.segmentsTotal > 0) (item.segmentsCompleted * 100L / item.segmentsTotal).toInt()
                else item.progressPercent.takeIf { it >= 0 }
        }
        return percent?.let { it.coerceIn(0, 100) / 100f }
    }

    private fun statusText(context: Context, item: DownloadItem): String = when (item.status) {
        DownloadStatus.COMPLETE -> context.getString(R.string.download_status_complete_label)
        DownloadStatus.FAILED -> context.getString(R.string.download_status_failed_label)
        DownloadStatus.PAUSED -> context.getString(R.string.download_paused)
        DownloadStatus.QUEUED -> context.getString(R.string.download_status_queued)
        DownloadStatus.CONNECTING -> context.getString(R.string.download_status_connecting)
        DownloadStatus.RETRYING -> context.getString(R.string.download_status_retrying)
        DownloadStatus.ALLOCATING -> context.getString(R.string.download_status_allocating, item.allocationProgress)
        DownloadStatus.DECRYPTING -> context.getString(R.string.download_status_decrypting)
        DownloadStatus.MUXING -> muxStatusLabel(context, item)
        DownloadStatus.CONVERTING -> context.getString(R.string.download_status_converting, item.muxProgress)
        DownloadStatus.COPYING_TEMP -> context.getString(R.string.download_status_copying_temp, item.copyProgress)
        DownloadStatus.DELETING_TEMP -> context.getString(R.string.download_status_deleting_temp)
        DownloadStatus.DOWNLOADING -> fraction(item)?.let { "${(it * 100).toInt()}%" }.orEmpty()
    }
}
