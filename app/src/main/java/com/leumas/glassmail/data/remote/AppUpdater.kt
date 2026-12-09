package com.leumas.glassmail.data.remote

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.coroutineContext

/** A newer GlassMail published as a GitHub release (tag `build-<versionCode>`, with the APK attached). */
data class AppUpdate(
    val versionCode: Long,
    val versionName: String,
    val title: String,
    val date: String,
    val notes: List<String>,
    val apkUrl: String,
    val sizeBytes: Long
)

sealed class UpdateStatus {
    data object Idle : UpdateStatus()
    data object Checking : UpdateStatus()
    data object UpToDate : UpdateStatus()
    data class Downloading(val progress: Float) : UpdateStatus()
    data class Ready(val apk: File) : UpdateStatus()
    /** Android needs "Install unknown apps" allowed for GlassMail first. */
    data class NeedsPermission(val apk: File) : UpdateStatus()
    /** The installed app was signed with a different key (an older build), so Android would refuse the update. */
    data object SignatureMismatch : UpdateStatus()
    data class Failed(val message: String) : UpdateStatus()
}

/**
 * Checks this repository's GitHub releases for a newer build, downloads its APK and hands it to Android's
 * installer. The repository is public, so no sign-in is needed.
 */
object AppUpdater {
    const val REPO = "samuelgarnett0/GlassMail"
    private const val API = "https://api.github.com/repos/$REPO/releases?per_page=15"

    fun currentVersionCode(context: Context): Long =
        context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode

    fun currentVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"

    /** Newest release with a higher version code than [currentCode], or null. */
    suspend fun check(currentCode: Long): AppUpdate? = withContext(Dispatchers.IO) {
        val conn = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "GlassMail-Android")
        }
        try {
            if (conn.responseCode != 200) error("GitHub answered ${conn.responseCode}")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            newest(JSONArray(text), currentCode)
        } finally {
            conn.disconnect()
        }
    }

    private fun newest(releases: JSONArray, currentCode: Long): AppUpdate? {
        var best: AppUpdate? = null
        for (i in 0 until releases.length()) {
            val r = releases.getJSONObject(i)
            if (r.optBoolean("draft")) continue
            val code = versionCodeFromTag(r.optString("tag_name")) ?: continue
            if (code <= currentCode || (best != null && code <= best.versionCode)) continue
            val assets = r.optJSONArray("assets") ?: continue
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk") } ?: continue
            val (title, notes) = parseNotes(r.optString("body"))
            val name = r.optString("name").removePrefix("GlassMail").trim().removePrefix("v").ifBlank { "build $code" }
            best = AppUpdate(
                versionCode = code,
                versionName = name,
                title = title ?: "A new version of GlassMail",
                date = formatDate(r.optString("published_at")),
                notes = notes,
                apkUrl = apk.getString("browser_download_url"),
                sizeBytes = apk.optLong("size")
            )
        }
        return best
    }

    fun versionCodeFromTag(tag: String): Long? = Regex("""^build-(\d+)$""").find(tag.trim())?.groupValues?.get(1)?.toLongOrNull()

    /** Release notes as written by CI: an optional `## Title` line, then `- change` bullets. */
    fun parseNotes(body: String): Pair<String?, List<String>> {
        var title: String? = null
        val notes = mutableListOf<String>()
        body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            when {
                line.startsWith("#") && title == null -> title = line.trimStart('#').trim()
                line.startsWith("- ") || line.startsWith("* ") -> notes += line.substring(2).trim()
                notes.isEmpty() && !line.startsWith("#") -> notes += line
            }
        }
        return title to notes
    }

    private fun formatDate(iso: String): String = runCatching {
        OffsetDateTime.parse(iso).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK))
    }.getOrDefault("")

    /** Downloads the APK into the cache, reporting progress 0..1. */
    suspend fun download(context: Context, update: AppUpdate, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "GlassMail-${update.versionCode}.apk")
        var url = URL(update.apkUrl)
        var conn: HttpURLConnection
        var redirects = 0
        while (true) {
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "GlassMail-Android")
            }
            val code = conn.responseCode
            if (code in 300..399 && redirects < 5) {
                url = URL(url, conn.getHeaderField("Location"))
                conn.disconnect()
                redirects++
                continue
            }
            if (code != 200) error("Download failed ($code)")
            break
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: update.sizeBytes
        try {
            conn.inputStream.use { input ->
                target.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var lastReport = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0 && done - lastReport > 256 * 1024) {
                            lastReport = done
                            onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        if (update.sizeBytes > 0 && target.length() != update.sizeBytes) {
            target.delete()
            error("Download was incomplete")
        }
        onProgress(1f)
        target
    }

    /**
     * False when the downloaded APK is signed with a different key from the installed app; Android would
     * refuse it. Null when it can't tell (then we let the installer decide).
     */
    fun signatureMatches(context: Context, apk: File): Boolean? = runCatching {
        val pm = context.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val archive = pm.getPackageArchiveInfo(apk.path, flags)?.signingInfo ?: return null
        val installed = pm.getPackageInfo(context.packageName, flags).signingInfo ?: return null
        val a = archive.apkContentsSigners?.map { it.toCharsString() }?.toSet() ?: return null
        val b = installed.apkContentsSigners?.map { it.toCharsString() }?.toSet() ?: return null
        a == b
    }.getOrNull()

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { }
    }

    /** Opens Android's installer for the downloaded APK. */
    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun releasesPage(context: Context) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$REPO/releases"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { }
    }
}
