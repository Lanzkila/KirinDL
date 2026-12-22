package com.junkfood.seal.util

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Reads pending Pre-release descriptions from the KirinDL fork for the About page only.
 *
 * A release remains a Pre-release while GitHub marks it as prerelease. After it is manually
 * promoted to Stable in the same repository, it is no longer returned by this query and is
 * available through the Stable release notes and updater instead.
 *
 * This reader does not participate in app-update discovery, version comparison, APK selection,
 * downloads, or installation.
 */
object PreReleaseNotesUtil {
    private const val RELEASES_ENDPOINT =
        "https://api.github.com/repos/Lanzkila/KirinDL/releases?per_page=100"

    private val jsonFormat = Json { ignoreUnknownKeys = true }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun getLatestPreReleaseNotesResult(): Result<UpdateUtil.Release> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request =
                    Request.Builder()
                        .url(RELEASES_ENDPOINT)
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "KirinDL About pre-release notes")
                        .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException(
                            "KirinDL Fork Pre-release notes request failed (HTTP ${response.code})"
                        )
                    }

                    val body =
                        response.body?.string()?.takeIf { it.isNotBlank() }
                            ?: throw IOException("KirinDL Fork Pre-release notes response was empty")

                    jsonFormat.decodeFromString<List<UpdateUtil.Release>>(body)
                        .asSequence()
                        .filter { it.draft != true && it.preRelease == true }
                        .filter { !it.tagName.isNullOrBlank() || !it.name.isNullOrBlank() }
                        .maxByOrNull {
                            it.publishedAt?.takeIf(String::isNotBlank)
                                ?: it.createdAt.orEmpty()
                        }
                        ?: throw IOException("No pending KirinDL Fork Pre-release notes were found")
                }
            }
        }
}
