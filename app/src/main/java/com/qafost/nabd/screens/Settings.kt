package com.qafost.nabd.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.qafost.nabd.AppState
import com.qafost.nabd.BuildConfig
import com.qafost.nabd.data.Reciters
import com.qafost.nabd.notify.AdhkarNotifications
import com.qafost.nabd.notify.PrayerAlarms
import com.qafost.nabd.updates.Updates
import com.qafost.nabd.player.Playback
import com.qafost.nabd.player.Voice
import com.qafost.nabd.ui.Divider
import com.qafost.nabd.ui.NabdTheme
import com.qafost.nabd.ui.Pink
import com.qafost.nabd.ui.Kufi
import com.qafost.nabd.ui.PillTab
import com.qafost.nabd.ui.Tok
import com.qafost.nabd.ui.TopBar

@Composable
fun SettingsScreen(state: AppState, onBack: () -> Unit, onThemeMode: (String) -> Unit = {}, onOpenAlarmSetup: () -> Unit = {}) {
    val c = NabdTheme.colors
    val context = LocalContext.current
    var reciterOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var updateStatus by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(com.qafost.nabd.data.Backup.exportJson(context).toByteArray())
                } ?: error("no stream")
            }
            backupStatus = if (result.isSuccess) "اتحفظت النسخة" else "مقدرتش أكتب الملف"
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("no stream")
                com.qafost.nabd.data.Backup.importJson(context, text)
            }
            backupStatus = result.fold(
                onSuccess = { "اترجّعت $it قيمة — اقفل التطبيق وافتحه" },
                onFailure = { "الملف مش صالح" },
            )
        }
    }
    var updateBusy by remember { mutableStateOf(false) }

    fun runUpdate() {
        if (updateBusy) return
        scope.launch {
            updateBusy = true
            updateStatus = "جارٍ التحقق من آخر إصدار…"
            val latest = Updates.latest()
            if (latest == null) {
                updateStatus = "تعذّر الوصول لصفحة الإصدارات — جرّب تاني"
                updateBusy = false
                return@launch
            }
            if (latest.versionCode <= BuildConfig.VERSION_CODE) {
                updateStatus = "إنت على آخر إصدار (${BuildConfig.VERSION_NAME})"
                updateBusy = false
                return@launch
            }
            updateStatus = "جارٍ تنزيل ${latest.versionName}…"
            val file = runCatching {
                Updates.download(context, latest) { p -> updateStatus = "جارٍ التنزيل ${(p * 100).toInt()}%" }
            }.getOrNull()
            if (file == null) {
                updateStatus = "فشل التنزيل — افتح صفحة الإصدار ونزّل يدويًا"
                updateBusy = false
                return@launch
            }
            val started = runCatching { Updates.install(context, file) }.isSuccess
            updateStatus = if (started) "تم التنزيل — أكمل التسطيب من الشاشة" else "تم التنزيل بس التسطيب مش اتفتح — افتح صفحة الإصدار"
            updateBusy = false
        }
    }
    var qualityOpen by remember { mutableStateOf(false) }
    var methodOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TopBar(title = "الإعدادات", onBack = onBack)

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            GroupLabel("الاستماع")
            NavRow("القارئ", Playback.reciter.name) { reciterOpen = true }
            NavRow("جودة التحميل", state.prefs.quality) { qualityOpen = !qualityOpen }
            if (qualityOpen) {
                listOf("عالية", "متوسطة", "منخفضة").forEach { q ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            state.prefs.quality = q
                            qualityOpen = false
                        }.padding(vertical = 12.dp),
                    ) {
                        Text(q, color = if (q == state.prefs.quality) Pink else c.dim, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp))
                    }
                }
                Divider()
            }
            SwitchRow("التحميل على الواي فاي", state.prefs.wifiOnly) { state.prefs.wifiOnly = it }

            GroupLabel("التنبيهات")
            SwitchRow("أذان الصلوات", state.prefs.adhanEnabled) { state.prefs.adhanEnabled = it }
            SwitchRow("تنبيه قبل الأذان بخمس دقايق", state.prefs.adhanPre) {
                state.prefs.adhanPre = it
                state.prayer?.let { day -> PrayerAlarms.reschedule(context, day, state.prefs) }
            }
            GroupLabel("صوت الأذان")
            AdhanSoundPicker(state)

            AdhanPermissions()
            SwitchRow("أذكار الصباح والمساء", state.prefs.adhkarNotify) {
                state.prefs.adhkarNotify = it
                AdhkarNotifications.schedule(context, it)
            }
            SwitchRow("اهتزاز السبحة", state.prefs.vibration) { state.prefs.vibration = it }

            GroupLabel("الصوت معاك")
            SwitchRow("الصوت معاك", state.prefs.voiceOn) {
                state.prefs.voiceOn = it
                if (!it) Voice.stop()
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                listOf("male" to "راجل", "female" to "ست", "off" to "مقفول").forEach { (id, label) ->
                    PillTab(label, state.prefs.voiceGender == id) {
                        state.prefs.voiceGender = id
                        if (id == "off") Voice.stop() else Voice.play(context, Voice.sampleFile(id))
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "اسمعني",
                    color = Pink,
                    fontFamily = Kufi,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, Pink, RoundedCornerShape(50))
                        .clickable {
                            val g = if (state.prefs.voiceGender == "off") "female" else state.prefs.voiceGender
                            Voice.play(context, Voice.sampleFile(g))
                        }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    when {
                        !state.prefs.voiceOn -> "الصوت مقفول — بيشرح بالنص بس"
                        state.prefs.voiceGender == "off" -> "الصوت مقفول — بيشرح بالنص بس"
                        else -> "بيشرحلك كل شاشة أول مرة، والبلوب في كل صفحة"
                    },
                    color = c.dim,
                    fontFamily = Kufi,
                    fontSize = 12.sp,
                )
            }

            GroupLabel("النسخة الاحتياطية")
            Text(
                "بيتحفظ ملف فيه عدادات الأذكار والسبحة والورد وكل الإعدادات. تقدر ترجّعه على أي موبايل.",
                color = c.dim,
                fontFamily = Kufi,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BackupButton("صدّر نسخة") { exportLauncher.launch("nabd-backup.json") }
                BackupButton("استورد نسخة") { importLauncher.launch(arrayOf("application/json")) }
            }
            if (backupStatus.isNotEmpty()) {
                Text(
                    backupStatus,
                    color = Pink,
                    fontFamily = Kufi,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            GroupLabel("لون التطبيق")
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val darkNow = when (state.themeMode) { "light" -> false; "dark" -> true; else -> systemDark }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.qafost.nabd.ui.Accents.forEach { accent ->
                    val selected = state.prefs.accent == accent.id
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (darkNow) accent.dark else accent.light)
                            .border(if (selected) 2.dp else 0.dp, if (selected) c.text else Color.Transparent, CircleShape)
                            .clickable {
                                state.prefs.accent = accent.id
                                com.qafost.nabd.ui.setAccent(accent, darkNow)
                            },
                    )
                }
            }
            Text(
                "الأيقونة على الشاشة الرئيسية بتاخد نفس اللون (ممكن تحتاج ثانية أو سحب الشاشة عشان تتحدّث).",
                color = c.dim,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            Divider()

            GroupLabel("المظهر")
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("dark" to "غامق", "light" to "فاتح", "auto" to "تلقائي").forEach { (mode, label) ->
                    val selected = state.themeMode == mode
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, if (selected) Pink else c.line, RoundedCornerShape(50))
                            .clickable { state.themeMode = mode; state.prefs.themeMode = mode; onThemeMode(mode) }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    ) {
                        Text(label, color = if (selected) Pink else c.dim, fontSize = 12.sp)
                    }
                }
            }
            Divider()

            GroupLabel("عام")
            val place = remember { com.qafost.nabd.data.Places.saved(context) }
            fun reload() {
                scope.launch {
                    state.prayer = com.qafost.nabd.data.PrayerApi.load(
                        context,
                        com.qafost.nabd.data.Places.saved(context),
                        force = true,
                        method = state.prefs.calcMethod,
                        school = state.prefs.asrSchool,
                        tune = state.prefs.tuneParam(),
                    )
                }
            }
            val methodName = when (state.prefs.calcMethod) {
                5 -> "الهيئة المصرية العامة للمساحة"
                3 -> "رابطة العالم الإسلامي"
                4 -> "أم القرى (مكة المكرمة)"
                1 -> "جامعة العلوم الإسلامية بكراتشي"
                else -> "طريقة ${state.prefs.calcMethod}"
            }
            NavRow("طريقة الحساب", methodName) { methodOpen = !methodOpen }
            if (methodOpen) {
                listOf(
                    5 to "الهيئة المصرية العامة للمساحة",
                    3 to "رابطة العالم الإسلامي",
                    4 to "أم القرى (مكة المكرمة)",
                    1 to "جامعة العلوم الإسلامية بكراتشي",
                ).forEach { (m, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            state.prefs.calcMethod = m
                            methodOpen = false
                            reload()
                        }.padding(vertical = 12.dp),
                    ) {
                        Text(
                            (if (state.prefs.calcMethod == m) "✓ " else "") + label,
                            color = if (state.prefs.calcMethod == m) Pink else c.dim,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                }
                Divider()
            }
            NavRow("مذهب العصر", if (state.prefs.asrSchool == 1) "حنفي (ظل مثليه)" else "شافعي (ظل مثله)") {
                state.prefs.asrSchool = if (state.prefs.asrSchool == 1) 0 else 1
                reload()
            }
            Text(
                if (place != null) {
                    "المواقيت محسوبة على ${place.label} بطريقة $methodName من إحداثيات جهازك."
                } else {
                    "لسه مفيش موقع — المواقيت على القاهرة بطريقة $methodName. اسمح بصلاحية الموقع وافتح التطبيق تاني."
                },
                color = c.dim,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 16.dp, bottom = 10.dp),
            )
            // إذن الأذان الدقيق + استثناء البطارية (شاومي وغيرها)
            val am = context.getSystemService(android.app.AlarmManager::class.java)
            val exactOk = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S || (am?.canScheduleExactAlarms() ?: false)
            val pm = context.getSystemService(android.os.PowerManager::class.java)
            val batteryOk = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            NavRow("أذان في الميعاد بالظبط", if (exactOk) "مفعّل" else "محتاج إذن — اضغط") {
                onOpenAlarmSetup()
            }
            NavRow("الأذان والتطبيق مقفول", if (batteryOk) "مسموح" else "محتاج استثناء — اضغط") {
                onOpenAlarmSetup()
            }
            GroupLabel("ضبط الدقايق")
            listOf(
                "fajr" to "الفجر", "sunrise" to "الشروق", "dhuhr" to "الظهر",
                "asr" to "العصر", "maghrib" to "المغرب", "isha" to "العشاء",
            ).forEach { (key, name) ->
                val t = state.prefs.tune(key)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, color = c.text, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp))
                    Spacer(Modifier.weight(1f))
                    Text(
                        "−",
                        color = if (t > -30) c.text else c.dim,
                        fontSize = 20.sp,
                        modifier = Modifier.clickable {
                            state.prefs.setTune(key, t - 1); reload()
                        }.padding(horizontal = 14.dp),
                    )
                    Text(
                        if (t > 0) "+$t" else "$t",
                        color = if (t == 0) c.dim else Pink,
                        fontSize = 13.sp,
                    )
                    Text(
                        "+",
                        color = if (t < 30) c.text else c.dim,
                        fontSize = 20.sp,
                        modifier = Modifier.clickable {
                            state.prefs.setTune(key, t + 1); reload()
                        }.padding(horizontal = 14.dp),
                    )
                }
            }
            Divider()

            GroupLabel("التحديثات")
            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("تحقق من التحديثات", color = c.text, fontSize = 15.sp)
                    if (updateStatus.isNotEmpty()) {
                        Text(updateStatus, color = if (updateStatus.startsWith("إنت على")) c.dim else Pink, fontSize = 11.sp)
                    }
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .border(1.dp, Pink, CircleShape)
                        .clickable { runUpdate() }
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                ) {
                    Text(if (updateBusy) "…" else "تحقق", color = Pink, fontSize = 12.sp)
                }
            }
            Divider()
            NavRow("فتح صفحة الإصدار", "") { Updates.openReleasePage(context) }
            // «عن التطبيق»: the installed version and the key it is signed with, so a device whose
            // updates are refused can be diagnosed without a cable.
            NavRow("عن التطبيق", "الإصدار ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})") {}
            NavRow("بصمة التوقيع", signatureFingerprint(context)) {}
            Spacer(Modifier.height(30.dp))
        }
    }

    if (reciterOpen) {
        ReciterPicker(
            current = Playback.reciter,
            onPick = { r ->
                state.prefs.reciterId = r.id
                Playback.setReciter(context, r)
                reciterOpen = false
            },
            onDismiss = { reciterOpen = false },
        )
    }
}

/** The signing certificate fingerprint of the installed APK, short enough to read out loud. */
private fun signatureFingerprint(context: android.content.Context): String = runCatching {
    val info = context.packageManager.getPackageInfo(
        context.packageName,
        android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES,
    )
    val signer = info.signingInfo?.apkContentsSigners?.firstOrNull() ?: return@runCatching "—"
    val digest = java.security.MessageDigest.getInstance("SHA-256").digest(signer.toByteArray())
    digest.take(4).joinToString("") { "%02x".format(it) }
}.getOrDefault("—")

/** صوتين أذان مضمّنين جوه التطبيق — كل واحد بيتسمع قبل ما تختاره، ومحتاجينش نت. */
@Composable
private fun AdhanSoundPicker(state: AppState) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }

    fun stopPreview() {
        runCatching { player?.release() }
        player = null
        playing = null
    }

    DisposableEffect(Unit) { onDispose { runCatching { player?.release() } } }

    fun preview(which: String) {
        if (playing == which) return stopPreview()
        stopPreview()
        val res = if (which == "2") com.qafost.nabd.R.raw.adhan_2 else com.qafost.nabd.R.raw.adhan_1
        player = runCatching {
            android.media.MediaPlayer.create(context, res)?.apply {
                setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setOnCompletionListener { stopPreview() }
                start()
            }
        }.getOrNull()
        playing = if (player != null) which else null
    }

    SoundRow("عاقب عزيز", "١:٢٧", state.prefs.adhanSound == "1", playing == "1",
        onSelect = {
            state.prefs.adhanSound = "1"
            state.prayer?.let { PrayerAlarms.reschedule(context, it, state.prefs) }
        },
        onPreview = { preview("1") },
    )
    SoundRow("أذان هادئ", "٢:٣٤", state.prefs.adhanSound == "2", playing == "2",
        onSelect = {
            state.prefs.adhanSound = "2"
            state.prayer?.let { PrayerAlarms.reschedule(context, it, state.prefs) }
        },
        onPreview = { preview("2") },
    )
    Text(
        "بيتسمع من غير نت — الأذان جوه التطبيق.",
        color = NabdTheme.colors.dim, fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

/** سطر اختيار صوت: دوس على السطر تختار، ودوس على الزرار تسمع قبل ما تختار. */
@Composable
private fun SoundRow(
    title: String,
    duration: String,
    selected: Boolean,
    isPlaying: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
) {
    val c = NabdTheme.colors
    Column {
        Row(
            Modifier.fillMaxWidth().clickable { onSelect() }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(20.dp).clip(CircleShape)
                    .background(if (selected) c.pink else Color.Transparent)
                    .border(1.5.dp, if (selected) c.pink else c.dim, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Text("✓", color = Color.White, fontSize = 11.sp)
            }
            Spacer(Modifier.width(12.dp))
            Text(title, color = c.text, fontSize = 15.sp)
            Spacer(Modifier.width(6.dp))
            Text(duration, color = c.dim, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(34.dp).clip(CircleShape)
                    .border(1.dp, c.dim, CircleShape).clickable { onPreview() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "وقّف" else "اسمع",
                    tint = c.pink, modifier = Modifier.size(18.dp),
                )
            }
        }
        Divider()
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text,
        color = NabdTheme.colors.dim,
        fontSize = 11.sp,
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun NavRow(title: String, value: String, onClick: () -> Unit) {
    val c = NabdTheme.colors
    Column {
        Row(
            Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = c.text, fontSize = 15.sp)
            Spacer(Modifier.weight(1f))
            Text(value, color = c.dim, fontSize = 12.sp)
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = c.dim, modifier = Modifier.size(16.dp))
        }
        Divider()
    }
}

/**
 * كل صلاحية محتاجة الأذان يشتغل صح، وحالتها الحقيقية على الجهاز — بنود تظهر بس لما تكون ناقصة،
 * وكل بند بيفتح شاشة النظام اللي بتسمح بيها. لو كله تمام مفيش أي حاجة بتظهر.
 */
@Composable
private fun AdhanPermissions() {
    val context = LocalContext.current
    val built = remember {
        val list = mutableListOf<Triple<String, String, android.content.Intent>>()
        val packageUri = android.net.Uri.parse("package:${context.packageName}")
        val notificationsOn = android.os.Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!notificationsOn) {
            list += Triple(
                "الإشعارات مقفولة للتطبيق",
                "من غيرها مش هيوصلك أذان ولا تنبيه قبل الصلاة",
                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
        val exactOn = android.os.Build.VERSION.SDK_INT < 31 ||
            context.getSystemService(android.app.AlarmManager::class.java)?.canScheduleExactAlarms() == true
        if (!exactOn) {
            list += Triple(
                "الألارم الدقيق مش مسموح",
                "من غيره الأذان ممكن يتأخر دقايق عن وقته",
                android.content.Intent(
                    "android.settings.REQUEST_SCHEDULE_EXACT_ALARM",
                    packageUri,
                ),
            )
        }
        val fullScreenOn = android.os.Build.VERSION.SDK_INT < 34 ||
            context.getSystemService(android.app.NotificationManager::class.java)
                ?.canUseFullScreenIntent() == true
        if (!fullScreenOn) {
            list += Triple(
                "التطبيق مش مسموحله يفتح نفسه وقت الأذان",
                "الشاشة مش هتولّع لوحدها، بس هيطلعلك إشعار تدوس عليه",
                android.content.Intent(
                    "android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT",
                    packageUri,
                ),
            )
        }
        list
    }
    if (built.isEmpty()) return
    GroupLabel("صلاحيات الأذان")
    built.forEach { (title, why, intent) ->
        Row(
            Modifier.fillMaxWidth().clickable { runCatching { context.startActivity(intent) } }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Tok.warn, fontSize = 14.sp)
                Text(why, color = NabdTheme.colors.dim, fontSize = 11.sp)
            }
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Pink)
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = NabdTheme.colors
    Column {
        Row(
            Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = c.text, fontSize = 15.sp)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .width(46.dp)
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(if (checked) Pink else c.line)
                    .padding(3.dp),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(Modifier.size(20.dp).clip(CircleShape).background(if (checked) Color.White else c.dim))
            }
        }
        Divider()
    }
}

@Composable
private fun BackupButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, Pink, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(text, color = Pink, fontFamily = Kufi, fontSize = 13.sp)
    }
}
