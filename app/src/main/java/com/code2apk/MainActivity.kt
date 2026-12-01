package com.code2apk

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay

val Bg = Color(0xFF0B0618)
val Surf = Color(0xFF17102E)
val Line = Color(0xFF2B2252)
val Pri = Color(0xFF7C3AED)
val PriL = Color(0xFFA855F7)
val Muted = Color(0xFF9A93B8)
val Ok = Color(0xFF22C55E)
val Blue = Color(0xFF3B6CF6)
val Grad = Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF9333EA)))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val st = AppState(applicationContext)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Pri, background = Bg, surface = Surf)) {
                Box(Modifier.fillMaxSize().background(Bg).systemBarsPadding()) { App(st) }
            }
        }
    }
}

@Composable
fun App(s: AppState) {
    BackHandler(s.screen == "settings" || (s.screen == "building" && s.error != null)) { s.screen = "home" }
    val tree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u ->
        s.showSheet = false; if (u != null) s.importTree(u)
    }
    val zipL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        s.showSheet = false; if (u != null) s.importZip(u)
    }
    when (s.screen) {
        "splash" -> Splash(s)
        "home" -> Home(s)
        "settings" -> Settings(s)
        "building" -> Building(s)
        "done" -> Done(s)
    }
    if (s.showSheet) TypeSheet(s, { tree.launch(null) }, { zipL.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) })
    if (s.showGit) GitDialog(s)
}

// ───── общие компоненты ─────
@Composable
fun PBtn(text: String, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Grad).clickable(onClick = onClick),
        Arrangement.Center, Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, null, tint = Color.White); Spacer(Modifier.width(10.dp)) }
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
fun OBtn(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    val sh = RoundedCornerShape(16.dp)
    Row(
        modifier.height(54.dp).clip(sh).background(Surf).border(1.dp, Line, sh).clickable(onClick = onClick),
        Arrangement.Center, Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, null, tint = Muted); Spacer(Modifier.width(10.dp)) }
        Text(text, color = Color.White, fontSize = 15.sp)
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val sh = RoundedCornerShape(18.dp)
    Column(modifier.clip(sh).background(Surf).border(1.dp, Line, sh).padding(14.dp), content = content)
}

@Composable
fun Field(label: String, v: String, pw: Boolean = false, onChange: (String) -> Unit) {
    Column(Modifier.padding(bottom = 10.dp)) {
        Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(bottom = 6.dp))
        OutlinedTextField(
            v, onChange, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp),
            visualTransformation = if (pw) PasswordVisualTransformation() else VisualTransformation.None,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PriL, unfocusedBorderColor = Line,
                focusedContainerColor = Bg, unfocusedContainerColor = Bg
            )
        )
    }
}

@Composable
fun ToggleRow(t: String, v: Boolean, on: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(t, color = Color.White)
        Switch(v, on, colors = SwitchDefaults.colors(checkedTrackColor = Pri, checkedThumbColor = Color.White))
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = if (onBack == null) 8.dp else 4.dp))
    }
}

// ───── экраны ─────
@Composable
fun Splash(s: AppState) {
    LaunchedEffect(Unit) { delay(1800); s.screen = "home" }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1E0B4A), Bg)))) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("</>", color = PriL, fontSize = 76.sp, fontWeight = FontWeight.Bold)
            Row {
                Text("Code2", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text("APK", color = PriL, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            }
            Text("Your Code. Android App.", color = Muted, modifier = Modifier.padding(top = 6.dp))
        }
        CircularProgressIndicator(Modifier.align(Alignment.BottomCenter).padding(bottom = 60.dp).size(32.dp), color = PriL, strokeWidth = 3.dp)
    }
}

@Composable
fun Home(s: AppState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("</>", color = PriL, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text("Code2APK", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton({ s.screen = "settings" }) { Icon(Icons.Default.Settings, null, tint = Color.White) }
        }
        Spacer(Modifier.height(24.dp))
        val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
        Column(
            Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(20.dp)).clickable { s.showSheet = true }
                .drawBehind { drawRoundRect(PriL, style = Stroke(2f, pathEffect = dash), cornerRadius = CornerRadius(50f)) }
                .padding(20.dp),
            Arrangement.Center, Alignment.CenterHorizontally
        ) {
            if (s.busy) CircularProgressIndicator(Modifier.size(64.dp), color = PriL)
            else Icon(Icons.Default.DriveFolderUpload, null, tint = PriL, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(14.dp))
            Text("Upload Your Project", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text("Select a folder or ZIP archive\nwith your code", color = Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(20.dp))
        if (s.projName != null) {
            Panel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Folder, null, tint = Color(0xFF3B82F6), modifier = Modifier.size(42.dp))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(s.projName!!, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(s.projInfo, color = Muted, fontSize = 13.sp)
                    }
                    IconButton({ s.reset() }) { Icon(Icons.Default.Close, null, tint = Color.White) }
                }
            }
            Spacer(Modifier.height(16.dp))
            PBtn("Build APK", Icons.Default.RocketLaunch) { s.build() }
        } else {
            PBtn("Select Folder or ZIP", Icons.Default.FolderOpen) { s.showSheet = true }
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = Line)
                Text("or", color = Muted, modifier = Modifier.padding(horizontal = 12.dp))
                HorizontalDivider(Modifier.weight(1f), color = Line)
            }
            OBtn("Paste GitHub URL", Icons.Default.Link) { s.showGit = true }
            Spacer(Modifier.height(20.dp))
            Panel(Modifier.fillMaxWidth()) {
                Text("Supported:", color = Color.White, fontSize = 13.sp)
                Text("HTML · CSS · JS · React · Vue · Vite · Node · Gradle (native)", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
fun Opt(icon: ImageVector, t: String, sub: String, onClick: () -> Unit) {
    val sh = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(sh).background(Bg).border(1.dp, Line, sh).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Blue, modifier = Modifier.size(36.dp))
        Column(Modifier.padding(start = 14.dp)) {
            Text(t, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(sub, color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
fun TypeSheet(s: AppState, onFiles: () -> Unit, onZip: () -> Unit) {
    Dialog({ s.showSheet = false }) {
        val sh = RoundedCornerShape(24.dp)
        Column(Modifier.clip(sh).background(Surf).border(1.dp, Line, sh).padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Select Project Type", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.clickable { s.showSheet = false })
            }
            Opt(Icons.Default.Folder, "From Files", "Select a folder", onFiles)
            Opt(Icons.Default.FolderZip, "From ZIP Archive", "Select a ZIP file", onZip)
            Opt(Icons.Default.Link, "From GitHub", "Paste repository URL") { s.showSheet = false; s.showGit = true }
        }
    }
}

@Composable
fun GitDialog(s: AppState) {
    var url by remember { mutableStateOf("") }
    Dialog({ s.showGit = false }) {
        val sh = RoundedCornerShape(24.dp)
        Column(Modifier.clip(sh).background(Surf).border(1.dp, Line, sh).padding(18.dp)) {
            Text("GitHub repository", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 12.dp))
            Field("https://github.com/user/repo", url) { url = it }
            PBtn("Import") { s.showGit = false; if (url.isNotBlank()) s.importGit(url.trim()) }
        }
    }
}

@Composable
fun Settings(s: AppState) {
    val iconL = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) s.setIcon(u) }
    val bmp = remember(s.icon) { s.icon?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size).asImageBitmap() } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        TopBar("Settings") { s.screen = "home" }
        Panel(Modifier.fillMaxWidth()) {
            Text("App Details", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
            Field("App Name", s.appName) { s.appName = it }
            Field("Package Name", s.pkg) { s.pkg = it.trim() }
            Field("Version", s.version) { s.version = it.trim() }
        }
        Spacer(Modifier.height(16.dp))
        Text("App Icon", color = Color.White, fontWeight = FontWeight.SemiBold)
        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(Grad), Alignment.Center) {
                if (bmp != null) Image(bmp, null, Modifier.fillMaxSize())
                else Text("</>", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(14.dp))
            OBtn("Change Icon", null, Modifier.weight(1f)) { iconL.launch("image/*") }
        }
        Panel(Modifier.fillMaxWidth()) {
            Text("Advanced Options", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            ToggleRow("Enable Splash Screen", s.splash) { s.splash = it }
            ToggleRow("Enable Full Screen", s.full) { s.full = it }
        }
        Spacer(Modifier.height(16.dp))
        Panel(Modifier.fillMaxWidth()) {
            Text("GitHub Build (Actions)", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
            Field("Personal access token", s.token, true) { s.token = it }
            Field("Repository (user/repo)", s.repo) { s.repo = it.trim() }
            Text("Token scopes: repo + workflow. The repo must contain this project's workflows.", color = Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(18.dp))
        PBtn("Save Settings") { s.save(); s.screen = "home" }
    }
}

@Composable
fun StepRow(label: String, st: String?) {
    val sh = RoundedCornerShape(7.dp)
    val active = st == "done" || st == "in_progress"
    Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(22.dp).clip(sh).background(if (st == "done") Blue else Color.Transparent)
                .border(2.dp, when (st) { "done" -> Blue; "in_progress" -> PriL; else -> Line }, sh),
            Alignment.Center
        ) { if (st == "done") Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.width(14.dp))
        Text(label, color = if (active) Color.White else Muted)
    }
}

@Composable
fun Building(s: AppState) {
    val p by animateFloatAsState(s.progress, label = "p")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar("Building APK", if (s.error != null) ({ s.screen = "home" }) else null)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.size(200.dp), Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                drawArc(Line, 0f, 360f, false, style = Stroke(18f))
                drawArc(Brush.linearGradient(listOf(Pri, PriL)), -90f, 360f * p, false, style = Stroke(18f, cap = StrokeCap.Round))
            }
            Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(56.dp))
        }
        Text("${(p * 100).toInt()}%", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
        Text(if (s.error != null) "Build failed" else s.status.ifEmpty { "Generating APK…" }, color = Muted)
        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            StepRow("Parsing project files", s.steps["Parsing project files"])
            StepRow("Building resources", s.steps["Building resources"])
            StepRow("Compiling APK", s.steps["Compiling APK"])
            StepRow("Finalizing", s.steps["Finalizing"])
        }
        Spacer(Modifier.height(24.dp))
        if (s.error != null) {
            Panel(Modifier.fillMaxWidth()) { Text(s.error!!, color = Color(0xFFFF6B6B)) }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OBtn("Settings", null, Modifier.weight(1f)) { s.screen = "settings" }
                Box(Modifier.weight(1f)) { PBtn("Retry") { s.build() } }
            }
        } else {
            Panel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lightbulb, null, tint = PriL)
                    Text("This may take a few minutes…", color = Muted, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}

@Composable
fun Done(s: AppState) {
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.size(120.dp).clip(CircleShape).background(Ok), Alignment.Center) {
            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(70.dp))
        }
        Text("APK Ready!", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 24.dp))
        Text("Your app has been successfully built.", color = Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 28.dp))
        PBtn("Download APK", Icons.Default.Download) { s.installApk() }
        Spacer(Modifier.height(12.dp))
        OBtn("Build Another", Icons.Default.Refresh) { s.reset() }
    }
}
