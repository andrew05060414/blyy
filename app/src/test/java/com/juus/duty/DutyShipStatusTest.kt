package com.juus.duty

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class DutyShipStatusTest {
    private val url = "http://pc.test/game-status"
    private var hits = 0
    private var code = 200
    private var offline = false

    private val status = DutyShipStatus(
        OkHttpClient.Builder().addInterceptor { chain ->
            hits++
            if (offline) throw IOException("offline")
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(code).message("").body("状态：挂机开着".toResponseBody()).build()
        }.build()
    )

    private fun note(statusUrl: String, secretary: String, vararg names: String) =
        runBlocking { status.promptNote(statusUrl, secretary, *names) }

    @Test
    fun `当班秘书舰拿到挂机状态`() {
        assertTrue(note(url, "贝尔法斯特", "贝尔法斯特", "").contains("状态：挂机开着"))
    }

    @Test
    fun `显示名改过时按语音舰娘名认`() {
        assertTrue(note(url, "贝尔法斯特", "女仆长", "贝尔法斯特").contains("状态：挂机开着"))
    }

    @Test
    fun `改造版和原版算同一位`() {
        assertTrue(note(url, "贝尔法斯特.改", "贝尔法斯特").contains("状态：挂机开着"))
    }

    @Test
    fun `不当班的舰娘不去读状态`() {
        assertTrue(note(url, "贝尔法斯特", "标枪", "标枪").contains("只有当班秘书舰「贝尔法斯特」看得到"))
        assertEquals(0, hits)
    }

    @Test
    fun `没填地址或没设秘书舰时提示词不变`() {
        assertEquals("", note("", "贝尔法斯特", "贝尔法斯特"))
        assertEquals("", note(url, "", ""))
    }

    @Test
    fun `读不到时照常聊天并直说读不到`() {
        code = 500
        assertTrue(note(url, "贝尔法斯特", "贝尔法斯特").contains("现在读不到"))
        assertTrue(note("不是网址", "贝尔法斯特", "贝尔法斯特").contains("现在读不到"))
        offline = true
        assertTrue(note(url, "贝尔法斯特", "贝尔法斯特").contains("现在读不到"))
    }
}
