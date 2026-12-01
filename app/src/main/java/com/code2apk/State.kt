package com.code2apk

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class AppState(val ctx: Context) {
    private val p = ctx.getSharedPreferences("c2a", 0)

    var screen by mutableStateOf("splash")
    var showSheet by mutableStateOf(false)
    var showGit by mutableStateOf(false)
    var busy by mutableStateOf(false)

    var projName by mutableStateOf<String?>(null)
    var projInfo by mutableStateOf("")

    var appName by mutableStateOf(p.getString("name", "My App")!!)
    var pkg by mutableStateOf(p.getString("pkg", "com.example.myapp")!!)
    var version by mutableStateOf(p.getString("ver", "1.0.0")!!)
    var splash by mutableStateOf(p.getBoolean("splash", true))
    var full by mutableStateOf(p.getBoolean("full", false))
    var token by mutableStateOf(p.getString("token", "")!!)
    var repo by mutableStateOf(p.getString("repo", "")!!)
    var icon by mutableStateOf<ByteArray?>(null)

    var progress by mutableStateOf(0f)
    var status by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    val steps = mutableStateMapOf<String, String>()
    var apk: File? = null

    val zip get() = File(ctx.cacheDir, "project.zip")
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun save() {
        p.edit().putString("name", appName).putString("pkg", pkg).putString("ver", version)
            .putBoolean("splash", splash).putBoolean("full", full)
            .putString("token", token).putString("repo", repo).apply()
    }

    fun toast(s: String) = Handler(Looper.getMainLooper()).post { Toast.makeText(ctx, s, Toast.LENGTH_LONG).show() }

    private fun launchIo(b: suspend () -> Unit) {
        scope.launch(Dispatchers.IO) {
            busy = true
            try { b() } catch (e: Exception) { toast(e.message ?: e.toString()) } finally { busy = false }
        }
    }

    private fun finishImport(name: String) {
        val n = ZipFile(zip).use { z -> z.entries().asSequence().count { !it.isDirectory } }
        projInfo = "%.1f MB · %d files".format(zip.length() / 1048576.0, n)
        projName = name
        if (appName == "My App") appName = name
    }

    fun importZip(uri: Uri) = launchIo {
        var name = "Project"
        ctx.contentResolver.query(uri, null, null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)).removeSuffix(".zip")
        }
        zip.delete()
        ctx.contentResolver.openInputStream(uri)!!.use { i -> zip.outputStream().use { i.copyTo(it) } }
        finishImport(name)
    }

    fun importTree(uri: Uri) = launchIo {
        val root = DocumentFile.fromTreeUri(ctx, uri)!!
        ZipOutputStream(zip.outputStream().buffered()).use { z -> addDir(z, root, "") }
        finishImport(root.name ?: "Project")
    }

    private fun addDir(z: ZipOutputStream, d: DocumentFile, prefix: String) {
        for (f in d.listFiles()) {
            val n = f.name ?: continue
            if (f.isDirectory) {
                if (n != ".git" && n != "node_modules" && n != ".gradle") addDir(z, f, "$prefix$n/")
            } else {
                z.putNextEntry(ZipEntry("$prefix$n"))
                ctx.contentResolver.openInputStream(f.uri)?.use { it.copyTo(z) }
                z.closeEntry()
            }
        }
    }

    fun importGit(url: String) = launchIo {
        val m = Regex("github\\.com[/:]([^/]+)/([^/#?]+)").find(url) ?: throw IOException("Bad GitHub URL")
        val o = m.groupValues[1]
        val r = m.groupValues[2].removeSuffix(".git")
        Gh.download("https://api.github.com/repos/$o/$r/zipball", token.trim(), zip)
        finishImport(r)
    }

    fun setIcon(uri: Uri) = launchIo {
        val bmp = ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it) }
        val s = Bitmap.createScaledBitmap(bmp, 192, 192, true)
        icon = ByteArrayOutputStream().also { s.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    fun build() {
        error = null; progress = 0f; status = ""; steps.clear(); screen = "building"
        scope.launch(Dispatchers.IO) {
            try { Gh.build(this@AppState); screen = "done" }
            catch (e: Exception) { error = e.message ?: e.toString() }
        }
    }

    fun reset() { projName = null; zip.delete(); steps.clear(); error = null; screen = "home" }

    fun installApk() {
        val f = apk ?: return
        val name = appName.replace(Regex("[^\\w.-]"), "_") + ".apk"
        val v = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)?.let { u ->
            ctx.contentResolver.openOutputStream(u)?.use { o -> f.inputStream().use { it.copyTo(o) } }
        }
        toast("Saved: Downloads/$name")
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fp", f)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

object Gh {
    private fun req(m: String, url: String, tok: String, body: String? = null): Pair<Int, String> {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = m
        c.connectTimeout = 30000
        c.readTimeout = 120000
        c.setRequestProperty("Authorization", "Bearer $tok")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        if (body != null) {
            val b = body.toByteArray()
            c.doOutput = true
            c.setFixedLengthStreamingMode(b.size)
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(b) }
        }
        val code = c.responseCode
        val text = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        c.disconnect()
        return code to text
    }

    fun download(url: String, tok: String, out: File) {
        var u = url
        var auth = tok.isNotEmpty()
        repeat(6) {
            val c = URL(u).openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            if (auth) c.setRequestProperty("Authorization", "Bearer $tok")
            c.setRequestProperty("Accept", "application/octet-stream")
            val code = c.responseCode
            if (code in 300..399) {
                u = c.getHeaderField("Location"); auth = false; c.disconnect(); return@repeat
            }
            if (code >= 400) throw IOException("Download HTTP $code")
            c.inputStream.use { i -> out.outputStream().use { i.copyTo(it) } }
            return
        }
        throw IOException("Too many redirects")
    }

    private fun put(base: String, path: String, data: ByteArray, tok: String) {
        val body = JSONObject().put("message", "job $path")
            .put("content", Base64.encodeToString(data, Base64.NO_WRAP)).toString()
        val (c, t) = req("PUT", "$base/contents/$path", tok, body)
        if (c !in 200..201) throw IOException("Upload failed $c: ${t.take(150)}")
    }

    fun build(s: AppState) {
        s.save()
        val repo = s.repo.trim()
        val tok = s.token.trim()
        if (!Regex("[\\w.-]+/[\\w.-]+").matches(repo) || tok.isEmpty())
            throw IOException("Open Settings and set GitHub token + repository (user/repo)")
        if (s.zip.length() > 40L * 1024 * 1024) throw IOException("Project is larger than 40 MB")
        val base = "https://api.github.com/repos/$repo"

        val (c0, t0) = req("GET", base, tok)
        if (c0 != 200) throw IOException("GitHub $c0 — check token / repository")
        val branch = JSONObject(t0).getString("default_branch")
        val id = java.lang.Long.toString(System.currentTimeMillis(), 36)

        s.status = "Uploading project…"; s.progress = 0.02f
        put(base, "jobs/$id/project.zip", s.zip.readBytes(), tok)
        s.icon?.let { put(base, "jobs/$id/icon.png", it, tok) }
        s.progress = 0.08f
        val cfg = JSONObject().put("name", s.appName).put("package", s.pkg).put("version", s.version)
            .put("splash", s.splash).put("fullscreen", s.full)
        put(base, "jobs/$id/config.json", cfg.toString().toByteArray(), tok)

        val (c1, t1) = req(
            "POST", "$base/actions/workflows/build-user-apk.yml/dispatches", tok,
            JSONObject().put("ref", branch).put("inputs", JSONObject().put("job", id)).toString()
        )
        if (c1 != 204) throw IOException("Workflow dispatch failed $c1: ${t1.take(150)}")
        s.status = "Generating APK…"; s.progress = 0.1f

        var runId = 0L
        var htmlUrl = ""
        var finished = false
        for (i in 0 until 900) {
            Thread.sleep(4000)
            if (runId == 0L) {
                val (c, t) = req("GET", "$base/actions/workflows/build-user-apk.yml/runs?event=workflow_dispatch&per_page=10", tok)
                if (c == 200) {
                    val a = JSONObject(t).getJSONArray("workflow_runs")
                    for (k in 0 until a.length()) {
                        val r = a.getJSONObject(k)
                        if (r.optString("display_title") == "Build $id") { runId = r.getLong("id"); htmlUrl = r.getString("html_url") }
                    }
                }
                continue
            }
            val (c, t) = req("GET", "$base/actions/runs/$runId/jobs", tok)
            if (c != 200) continue
            val jobs = JSONObject(t).getJSONArray("jobs")
            if (jobs.length() == 0) continue
            val j = jobs.getJSONObject(0)
            val st = j.getJSONArray("steps")
            var done = 0
            for (k in 0 until st.length()) {
                val x = st.getJSONObject(k)
                val completed = x.getString("status") == "completed"
                if (completed) done++
                s.steps[x.getString("name")] = if (completed) "done" else x.getString("status")
            }
            s.progress = 0.1f + 0.88f * done / maxOf(1, st.length())
            if (j.getString("status") == "completed") {
                if (j.optString("conclusion") != "success") throw IOException("Build failed. Logs: $htmlUrl")
                finished = true
                break
            }
        }
        if (!finished) throw IOException("Timeout waiting for build")

        s.status = "Downloading APK…"
        val (c2, t2) = req("GET", "$base/releases/tags/job-$id", tok)
        if (c2 != 200) throw IOException("Release not found ($c2)")
        val assetUrl = JSONObject(t2).getJSONArray("assets").getJSONObject(0).getString("url")
        val dir = File(s.ctx.cacheDir, "apk").apply { mkdirs() }
        val out = File(dir, "app.apk")
        download(assetUrl, tok, out)
        s.apk = out
        s.progress = 1f
    }
}
