package com.juus.duty

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 当班秘书舰看挂机状态。
 *
 * 当班的就是 App 里设的秘书舰。只有她的提示词里会带上家里后台给的挂机状态，
 * 别的舰娘被问到时会说去问她。模型只读到一段文字，不能操作游戏。
 */
@Singleton
class DutyShipStatus @Inject constructor(client: OkHttpClient) {

    // 家里电脑没开时，聊天最多等这么久
    private val client = client.newBuilder().callTimeout(6, TimeUnit.SECONDS).build()

    /** 要追加到系统提示词末尾的内容；没填状态地址或没设秘书舰时为空。 */
    suspend fun promptNote(statusUrl: String, secretary: String, vararg names: String): String {
        if (statusUrl.isBlank() || secretary.isBlank()) return ""
        if (!isOnDuty(secretary, *names)) return "\n\n" + notOnDutyNote(secretary)
        return "\n\n" + (fetch(statusUrl) ?: UNREADABLE_NOTE)
    }

    private suspend fun fetch(url: String): String? = withContext(Dispatchers.IO) {
        try {
            client.newCall(Request.Builder().url(url.trim()).build()).execute().use { response ->
                response.body?.string()?.takeIf { response.isSuccessful && it.isNotBlank() }
            }
        } catch (e: java.io.IOException) {
            Log.w(TAG, "Game status unavailable", e)
            null
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Bad game status URL", e)
            null
        }
    }

    companion object {
        private const val TAG = "DutyShipStatus"

        internal const val UNREADABLE_NOTE =
            "【挂机情况】现在读不到碧蓝航线的挂机程序，可能家里电脑没开。被问到就直说读不到，不要编。"

        internal fun notOnDutyNote(secretary: String) =
            "碧蓝航线挂机的情况只有当班秘书舰「$secretary」看得到。被问到就说这事得问她，不要自己编；没问就别提。"

        // 船坞里改造版单独一行，叫「X.改」，和 X 是同一位
        internal fun isOnDuty(secretary: String, vararg names: String): Boolean =
            names.any { it.trim().removeSuffix(".改") == secretary.trim().removeSuffix(".改") }
    }
}
