package com.farm.hisab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class GoogleDriveBackupClientTest {

    private class FakeTransport(
        private val handler: (method: String, url: String, contentType: String?, body: ByteArray?) -> DriveHttpResponse
    ) : DriveHttpTransport {
        val calls = mutableListOf<Triple<String, String, String?>>()

        override fun execute(
            method: String,
            url: String,
            accessToken: String,
            contentType: String?,
            body: ByteArray?
        ): DriveHttpResponse {
            calls.add(Triple(method, url, body?.toString(Charsets.UTF_8)))
            return handler(method, url, contentType, body)
        }
    }

    @Test
    fun uploadBackup_createsNewMultipartFile_whenNoneExists() {
        val transport = FakeTransport { method, url, _, _ ->
            when {
                method == "GET" && url.contains("spaces=appDataFolder") ->
                    DriveHttpResponse(200, """{"files":[]}""")
                method == "POST" && url.contains("uploadType=multipart") ->
                    DriveHttpResponse(200, """{"id":"drive_file_123"}""")
                else -> error("Unexpected call: $method $url")
            }
        }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        val result = client.uploadBackup("valid_token", """{"app":"FarmHisab"}""")

        assertTrue(result is DriveBackupResult.Success)
        assertEquals("drive_file_123", (result as DriveBackupResult.Success).fileId)
        assertEquals(2, transport.calls.size)
        assertEquals("POST", transport.calls[1].first)
        assertTrue(transport.calls[1].third!!.contains("appDataFolder"))
    }

    @Test
    fun uploadBackup_patchesExistingFile_toPreventDuplicates() {
        val transport = FakeTransport { method, url, _, _ ->
            when {
                method == "GET" && url.contains("spaces=appDataFolder") ->
                    DriveHttpResponse(200, """{"files":[{"id":"existing_456"}]}""")
                method == "PATCH" && url.contains("/existing_456?uploadType=media") ->
                    DriveHttpResponse(200, """{"id":"existing_456"}""")
                else -> error("Unexpected call: $method $url")
            }
        }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        val result = client.uploadBackup("valid_token", """{"app":"FarmHisab","workers":[]}""")

        assertTrue(result is DriveBackupResult.Success)
        assertEquals("existing_456", (result as DriveBackupResult.Success).fileId)
        assertEquals("PATCH", transport.calls[1].first)
    }

    @Test
    fun downloadBackup_returnsPayload_whenFileExists() {
        val expectedJson = """{"app":"FarmHisab","version":"3.1"}"""
        val transport = FakeTransport { method, url, _, _ ->
            when {
                method == "GET" && url.contains("spaces=appDataFolder") ->
                    DriveHttpResponse(200, """{"files":[{"id":"file_789"}]}""")
                method == "GET" && url.contains("/file_789?alt=media") ->
                    DriveHttpResponse(200, expectedJson)
                else -> error("Unexpected call: $method $url")
            }
        }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        val result = client.downloadBackup("valid_token")

        assertTrue(result is DriveBackupResult.Success)
        assertEquals(expectedJson, (result as DriveBackupResult.Success).payload)
    }

    @Test
    fun downloadBackup_returns404Error_whenNoBackupExists() {
        val transport = FakeTransport { _, _, _, _ ->
            DriveHttpResponse(200, """{"files":[]}""")
        }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        val result = client.downloadBackup("valid_token")

        assertTrue(result is DriveBackupResult.Error)
        assertEquals(404, (result as DriveBackupResult.Error).statusCode)
    }

    @Test
    fun blankToken_returnsUnauthorized_withoutNetworkCall() {
        val transport = FakeTransport { _, _, _, _ -> error("Should not hit network") }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        assertTrue(client.uploadBackup("   ", "{}") is DriveBackupResult.Unauthorized)
        assertTrue(client.downloadBackup("") is DriveBackupResult.Unauthorized)
        assertEquals(0, transport.calls.size)
    }

    @Test
    fun http401_returnsUnauthorized() {
        val transport = FakeTransport { _, _, _, _ ->
            DriveHttpResponse(401, """{"error":{"code":401}}""")
        }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        val result = client.downloadBackup("expired_token")
        assertTrue(result is DriveBackupResult.Unauthorized)
    }

    @Test
    fun http429_retriesSafeGetOnce_andSucceedsOrReturnsRateLimited() {
        var attempts = 0
        val sleepCalls = mutableListOf<Long>()
        val transport = FakeTransport { _, url, _, _ ->
            attempts++
            if (attempts == 1) {
                DriveHttpResponse(429, """{"error":{"code":429}}""", retryAfterSeconds = 1L)
            } else if (url.contains("spaces=appDataFolder")) {
                DriveHttpResponse(200, """{"files":[{"id":"recovered_id"}]}""")
            } else {
                DriveHttpResponse(200, """{"app":"FarmHisab"}""")
            }
        }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = { sleepCalls.add(it) })

        val result = client.downloadBackup("valid_token")

        assertTrue(result is DriveBackupResult.Success)
        assertEquals(listOf(1_000L), sleepCalls)
    }

    @Test
    fun socketTimeout_returnsGracefulError() {
        val transport = FakeTransport { _, _, _, _ ->
            throw SocketTimeoutException("Read timed out")
        }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        val result = client.uploadBackup("valid_token", """{"app":"FarmHisab"}""")

        assertTrue(result is DriveBackupResult.Error)
        assertTrue((result as DriveBackupResult.Error).message.contains("timed out"))
    }

    @Test
    fun emptyPayload_returnsError_withoutNetworkCall() {
        val transport = FakeTransport { _, _, _, _ -> error("Should not hit network") }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        val result = client.uploadBackup("valid_token", "   ")
        assertTrue(result is DriveBackupResult.Error)
        assertEquals(0, transport.calls.size)
    }

    @Test
    fun http403_distinguishesRateLimitFromPermissionDenied() {
        val rateLimitedClient = GoogleDriveBackupClient(
            transport = FakeTransport { _, _, _, _ ->
                DriveHttpResponse(403, """{"error":{"errors":[{"reason":"rateLimitExceeded"}]}}""")
            },
            sleeper = {}
        )
        assertTrue(rateLimitedClient.downloadBackup("token") is DriveBackupResult.RateLimited)

        val deniedClient = GoogleDriveBackupClient(
            transport = FakeTransport { _, _, _, _ ->
                DriveHttpResponse(403, """{"error":{"errors":[{"reason":"insufficientPermissions"}]}}""")
            },
            sleeper = {}
        )
        assertTrue(deniedClient.downloadBackup("token") is DriveBackupResult.Unauthorized)
    }

    @Test
    fun http500_retriesGetOnce_butNeverRetriesPostCreate() {
        val transport = FakeTransport { method, url, _, _ ->
            when {
                method == "GET" && url.contains("spaces=appDataFolder") ->
                    DriveHttpResponse(200, """{"files":[]}""")
                method == "POST" ->
                    DriveHttpResponse(500, """{"error":{"code":500}}""")
                else -> error("Unexpected call")
            }
        }
        val client = GoogleDriveBackupClient(transport = transport, sleeper = {})

        val result = client.uploadBackup("valid_token", """{"app":"FarmHisab"}""")

        assertTrue(result is DriveBackupResult.Error)
        assertEquals(500, (result as DriveBackupResult.Error).statusCode)
        // 1 GET lookup + 1 POST create (no duplicate POST retry)
        assertEquals(2, transport.calls.size)
        assertEquals("POST", transport.calls[1].first)
    }
}
