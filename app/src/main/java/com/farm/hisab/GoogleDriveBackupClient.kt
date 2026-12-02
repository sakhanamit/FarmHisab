package com.farm.hisab

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class DriveHttpResponse(
    val statusCode: Int,
    val body: String,
    val retryAfterSeconds: Long? = null
)

interface DriveHttpTransport {
    fun execute(
        method: String,
        url: String,
        accessToken: String,
        contentType: String? = null,
        body: ByteArray? = null
    ): DriveHttpResponse
}

sealed class DriveBackupResult {
    data class Success(val fileId: String, val payload: String? = null) : DriveBackupResult()
    data class Unauthorized(val message: String) : DriveBackupResult()
    data class RateLimited(val retryAfterSeconds: Long, val message: String) : DriveBackupResult()
    data class Error(val message: String, val statusCode: Int? = null) : DriveBackupResult()
}

/**
 * Production HTTP transport backed by [HttpURLConnection] with strict HTTPS,
 * bounded timeouts, and no credential logging.
 */
object HttpUrlConnectionDriveTransport : DriveHttpTransport {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000

    override fun execute(
        method: String,
        url: String,
        accessToken: String,
        contentType: String?,
        body: ByteArray?
    ): DriveHttpResponse {
        require(url.startsWith("https://")) { "Only HTTPS endpoints are permitted" }
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") {
                setRequestProperty("X-HTTP-Method-Override", "PATCH")
            }
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
            if (contentType != null) {
                setRequestProperty("Content-Type", contentType)
            }
            if (body != null) {
                doOutput = true
                setFixedLengthStreamingMode(body.size)
            }
        }
        return try {
            if (body != null) {
                conn.outputStream.use { it.write(body) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val retryAfter = conn.getHeaderField("Retry-After")?.trim()?.toLongOrNull()
            DriveHttpResponse(statusCode = code, body = text, retryAfterSeconds = retryAfter)
        } finally {
            conn.disconnect()
        }
    }
}

/**
 * Google Drive REST API v3 client scoped strictly to `appDataFolder` (`drive.appdata`).
 * Prevents duplicate backup files by updating an existing `FarmHisab_Backup.json` via PATCH
 * and only retries idempotent GET requests on transient 5xx/429 responses.
 */
class GoogleDriveBackupClient(
    private val transport: DriveHttpTransport = HttpUrlConnectionDriveTransport,
    private val sleeper: (Long) -> Unit = { ms -> Thread.sleep(ms) }
) {
    companion object {
        const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        const val BACKUP_FILE_NAME = "FarmHisab_Backup.json"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val MAX_GET_ATTEMPTS = 2
        private const val DEFAULT_RETRY_AFTER_SEC = 2L
        private val FILE_ID_REGEX = Regex(""""id"\s*:\s*"([^"]+)"""")
    }

    fun uploadBackup(accessToken: String, jsonPayload: String): DriveBackupResult {
        if (accessToken.isBlank()) {
            return DriveBackupResult.Unauthorized("Missing Google Drive access token")
        }
        if (jsonPayload.isBlank()) {
            return DriveBackupResult.Error("Backup payload is empty")
        }

        val existing = findBackupFileId(accessToken)
        return when (existing) {
            is DriveBackupResult.Unauthorized,
            is DriveBackupResult.RateLimited -> existing
            is DriveBackupResult.Error -> {
                if (existing.statusCode != 404) existing else createBackupFile(accessToken, jsonPayload)
            }
            is DriveBackupResult.Success -> {
                if (existing.fileId.isNotBlank()) {
                    updateBackupFile(accessToken, existing.fileId, jsonPayload)
                } else {
                    createBackupFile(accessToken, jsonPayload)
                }
            }
        }
    }

    fun downloadBackup(accessToken: String): DriveBackupResult {
        if (accessToken.isBlank()) {
            return DriveBackupResult.Unauthorized("Missing Google Drive access token")
        }
        val existing = findBackupFileId(accessToken)
        val fileId = when (existing) {
            is DriveBackupResult.Success -> existing.fileId
            else -> return existing
        }
        if (fileId.isBlank()) {
            return DriveBackupResult.Error("No cloud backup found in Google Drive", statusCode = 404)
        }

        val encodedId = URLEncoder.encode(fileId, Charsets.UTF_8.name())
        val downloadUrl = "$DRIVE_FILES_URL/$encodedId?alt=media"
        return executeSafeGet(downloadUrl, accessToken) { response ->
            if (response.body.isBlank()) {
                DriveBackupResult.Error("Downloaded backup file is empty")
            } else {
                DriveBackupResult.Success(fileId = fileId, payload = response.body)
            }
        }
    }

    internal fun findBackupFileId(accessToken: String): DriveBackupResult {
        val query = URLEncoder.encode("name='$BACKUP_FILE_NAME' and trashed=false", Charsets.UTF_8.name())
        val fields = URLEncoder.encode("files(id,name,modifiedTime)", Charsets.UTF_8.name())
        val url = "$DRIVE_FILES_URL?spaces=appDataFolder&q=$query&fields=$fields&pageSize=1"

        return executeSafeGet(url, accessToken) { response ->
            val fileId = FILE_ID_REGEX.find(response.body)?.groupValues?.getOrNull(1).orEmpty()
            DriveBackupResult.Success(fileId = fileId)
        }
    }

    private fun createBackupFile(accessToken: String, jsonPayload: String): DriveBackupResult {
        val boundary = "farmhisab_${UUID.randomUUID().toString().replace("-", "")}"
        val metadata = """{"name":"$BACKUP_FILE_NAME","parents":["appDataFolder"]}"""
        val body = buildMultipartBody(boundary, metadata, jsonPayload)

        return executeOnce(
            method = "POST",
            url = "$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id",
            accessToken = accessToken,
            contentType = "multipart/related; boundary=$boundary",
            body = body
        ) { response ->
            val fileId = FILE_ID_REGEX.find(response.body)?.groupValues?.getOrNull(1).orEmpty()
            DriveBackupResult.Success(fileId = fileId)
        }
    }

    private fun updateBackupFile(
        accessToken: String,
        fileId: String,
        jsonPayload: String
    ): DriveBackupResult {
        val encodedId = URLEncoder.encode(fileId, Charsets.UTF_8.name())
        return executeOnce(
            method = "PATCH",
            url = "$DRIVE_UPLOAD_URL/$encodedId?uploadType=media&fields=id",
            accessToken = accessToken,
            contentType = "application/json; charset=UTF-8",
            body = jsonPayload.toByteArray(Charsets.UTF_8)
        ) { response ->
            val updatedId = FILE_ID_REGEX.find(response.body)?.groupValues?.getOrNull(1) ?: fileId
            DriveBackupResult.Success(fileId = updatedId)
        }
    }

    private fun executeSafeGet(
        url: String,
        accessToken: String,
        onSuccess: (DriveHttpResponse) -> DriveBackupResult
    ): DriveBackupResult {
        var attempt = 0
        while (attempt < MAX_GET_ATTEMPTS) {
            attempt++
            val result = executeOnce("GET", url, accessToken, null, null, onSuccess)
            val shouldRetry = when (result) {
                is DriveBackupResult.RateLimited -> attempt < MAX_GET_ATTEMPTS && result.retryAfterSeconds <= 5L
                is DriveBackupResult.Error -> attempt < MAX_GET_ATTEMPTS && (result.statusCode == null || result.statusCode >= 500)
                else -> false
            }
            if (!shouldRetry) return result
            val delaySec = if (result is DriveBackupResult.RateLimited) result.retryAfterSeconds else 1L
            sleeper(delaySec * 1_000L)
        }
        return DriveBackupResult.Error("Google Drive request failed after retries")
    }

    private fun executeOnce(
        method: String,
        url: String,
        accessToken: String,
        contentType: String?,
        body: ByteArray?,
        onSuccess: (DriveHttpResponse) -> DriveBackupResult
    ): DriveBackupResult {
        val response = try {
            transport.execute(method, url, accessToken, contentType, body)
        } catch (_: SocketTimeoutException) {
            return DriveBackupResult.Error("Google Drive request timed out")
        } catch (e: IOException) {
            return DriveBackupResult.Error("Network error: ${e.message ?: "unreachable"}")
        }

        return when (response.statusCode) {
            in 200..299 -> onSuccess(response)
            401 -> DriveBackupResult.Unauthorized("Google Drive authorization expired; please reconnect")
            429 -> DriveBackupResult.RateLimited(
                retryAfterSeconds = response.retryAfterSeconds ?: DEFAULT_RETRY_AFTER_SEC,
                message = "Google Drive rate limit reached; try again shortly"
            )
            403 -> {
                if (response.body.contains("rateLimitExceeded", ignoreCase = true) ||
                    response.body.contains("userRateLimitExceeded", ignoreCase = true)
                ) {
                    DriveBackupResult.RateLimited(
                        retryAfterSeconds = response.retryAfterSeconds ?: DEFAULT_RETRY_AFTER_SEC,
                        message = "Google Drive rate limit reached; try again shortly"
                    )
                } else {
                    DriveBackupResult.Unauthorized("Google Drive permission denied; please reconnect")
                }
            }
            else -> DriveBackupResult.Error(
                message = "Google Drive error (HTTP ${response.statusCode})",
                statusCode = response.statusCode
            )
        }
    }

    private fun buildMultipartBody(boundary: String, metadataJson: String, payloadJson: String): ByteArray {
        val out = ByteArrayOutputStream()
        val header1 = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
        val header2 = "\r\n--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
        val footer = "\r\n--$boundary--\r\n"
        out.write(header1.toByteArray(Charsets.UTF_8))
        out.write(metadataJson.toByteArray(Charsets.UTF_8))
        out.write(header2.toByteArray(Charsets.UTF_8))
        out.write(payloadJson.toByteArray(Charsets.UTF_8))
        out.write(footer.toByteArray(Charsets.UTF_8))
        return out.toByteArray()
    }
}
