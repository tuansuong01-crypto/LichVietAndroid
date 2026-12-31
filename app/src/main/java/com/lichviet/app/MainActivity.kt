package com.lichviet.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.lichviet.app.core.LunarCalendar
import com.lichviet.app.core.VietnamHolidays
import com.lichviet.app.data.DayTask
import com.lichviet.app.data.IcsManager
import com.lichviet.app.data.ReminderRepository
import com.lichviet.app.ui.dialogs.AddCountdownDialog
import com.lichviet.app.ui.dialogs.AddReminderDialog
import com.lichviet.app.ui.dialogs.SettingsDialog
import kotlinx.coroutines.launch
import com.lichviet.app.ui.dialogs.UpdateAvailableDialog
import com.lichviet.app.ui.dialogs.WeatherLocationDialog
import com.lichviet.app.core.AppUpdater
import com.lichviet.app.core.UpdateCheckResult
import com.lichviet.app.core.UpdateInfo
import com.lichviet.app.core.WeatherService
import com.lichviet.app.core.WeatherInfo
import com.lichviet.app.ui.dialogs.ThemePickerDialog
import com.lichviet.app.ui.screens.CalendarScreen
import com.lichviet.app.ui.screens.CalendarViewMode
import com.lichviet.app.ui.screens.CountdownScreen
import com.lichviet.app.ui.screens.FengShuiScreen
import com.lichviet.app.ui.screens.PinLockScreen
import com.lichviet.app.ui.screens.RemindersScreen
import com.lichviet.app.ui.screens.ToolsScreen
import com.lichviet.app.ui.theme.LichVietTheme
import com.lichviet.app.ui.theme.ThemeCatalog
import com.lichviet.app.notification.LockScreenCalendarHelper
import com.lichviet.app.widget.WidgetUpdater
import java.time.LocalDate

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WidgetUpdater.updateAll(this)
        setContent {
            LichVietAppRoot(
                onTriggerBiometric = { onSuccess -> launchBiometricPrompt(onSuccess) }
            )
        }
    }

    private fun launchBiometricPrompt(onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val canAuth = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) return

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Mở khóa Lịch Việt Cá Nhân")
            .setSubtitle("Xác thực vân tay hoặc khuôn mặt")
            .setNegativeButtonText("Dùng mã PIN")
            .build()
        prompt.authenticate(info)
    }
}

@Composable
fun LichVietAppRoot(
    onTriggerBiometric: (onSuccess: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val repo = remember { ReminderRepository(context) }

    var settings by remember { mutableStateOf(repo.loadSettings()) }
    var isUnlocked by remember { mutableStateOf(!settings.pinLockEnabled || settings.pinCode.length < 4) }

    var activeTab by remember { mutableIntStateOf(0) }
    var calendarViewMode by remember { mutableStateOf(CalendarViewMode.DAY) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var reminders by remember { mutableStateOf(repo.loadReminders()) }
    var countdowns by remember { mutableStateOf(repo.loadCountdowns()) }
    var dayTasks by remember { mutableStateOf(repo.loadDayTasks()) }

    var showAddReminder by remember { mutableStateOf(false) }
    var showAddCountdown by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showWeatherLocation by remember { mutableStateOf(false) }
    var weatherInfo by remember { mutableStateOf<WeatherInfo?>(null) }
    var weatherLoading by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var updateStatusText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(settings.weatherEnabled, settings.weatherLat, settings.weatherLon, settings.weatherLocationName) {
        if (settings.weatherEnabled) {
            weatherLoading = true
            weatherInfo = WeatherService.fetchCurrentWeather(
                context = context,
                lat = settings.weatherLat,
                lon = settings.weatherLon,
                locationName = settings.weatherLocationName,
                forceRefresh = false
            )
            weatherLoading = false
            LockScreenCalendarHelper.update(context)
        } else {
            weatherInfo = null
            LockScreenCalendarHelper.update(context)
        }
    }

    val themeSpec = remember(settings.themePref, selectedDate) { ThemeCatalog.resolve(settings.themePref, selectedDate) }
    val today = remember { LocalDate.now() }
    val todayLunar = remember(today) { LunarCalendar.solarToLunar(today) }
    val todayCanChi = remember(today, todayLunar) { LunarCalendar.getCanChi(today, todayLunar) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) LockScreenCalendarHelper.update(context)
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        LockScreenCalendarHelper.update(context)
        availableUpdate = AppUpdater.checkForUpdate()
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            if (text.trimStart().startsWith("{")) {
                val backup = repo.parseJsonBackup(text)
                if (backup != null) {
                    reminders = backup.reminders + reminders
                    countdowns = backup.customCountdowns + countdowns
                    dayTasks = backup.dayTasks + dayTasks
                    repo.saveReminders(reminders)
                    repo.saveCountdowns(countdowns)
                    repo.saveDayTasks(dayTasks)
                    WidgetUpdater.updateAll(context)
                    Toast.makeText(context, "Đã nhập ${backup.reminders.size} nhắc nhở từ JSON", Toast.LENGTH_SHORT).show()
                }
            } else {
                val imported = IcsManager.parseFromIcs(text)
                reminders = imported + reminders
                repo.saveReminders(reminders)
                WidgetUpdater.updateAll(context)
                Toast.makeText(context, "Đã nhập ${imported.size} sự kiện từ file .ICS", Toast.LENGTH_SHORT).show()
            }
        }.onFailure {
            Toast.makeText(context, "Không thể đọc file đã chọn", Toast.LENGTH_SHORT).show()
        }
    }

    val exportIcsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(IcsManager.exportToIcs(reminders).toByteArray())
            }
            Toast.makeText(context, "Đã xuất file lịch .ICS thành công", Toast.LENGTH_SHORT).show()
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(repo.toJsonBackup(reminders, countdowns, dayTasks).toByteArray())
            }
            Toast.makeText(context, "Đã xuất sao lưu .JSON thành công", Toast.LENGTH_SHORT).show()
        }
    }

    val nextHolidayBanner = remember(today) {
        (0L..45L).firstNotNullOfOrNull { offset ->
            val d = today.plusDays(offset)
            val hol = VietnamHolidays.getHolidaysForDate(d).firstOrNull()
            if (hol != null) Triple(hol, d, offset) else null
        }
    }

    LichVietTheme(
        spec = themeSpec,
        darkModePref = settings.darkMode,
        largeText = settings.largeText
    ) {
        if (!isUnlocked) {
            PinLockScreen(
                expectedPin = settings.pinCode,
                biometricEnabled = settings.biometricEnabled,
                onRequestBiometric = { onTriggerBiometric { isUnlocked = true } },
                onUnlocked = { isUnlocked = true }
            )
            return@LichVietTheme
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                val isCompactDayHeader = (activeTab == 0 && calendarViewMode == CalendarViewMode.DAY)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = if (isCompactDayHeader) 18.dp else 24.dp, bottomEnd = if (isCompactDayHeader) 18.dp else 24.dp))
                        .background(Brush.linearGradient(listOf(themeSpec.headerStart, themeSpec.headerEnd)))
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = if (isCompactDayHeader) 8.dp else 14.dp)
                ) {
                    if (isCompactDayHeader) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Lịch Việt Cá Nhân ${themeSpec.motif}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Row {
                                IconButton(onClick = { showThemePicker = true }) {
                                    Icon(Icons.Default.Palette, contentDescription = "Chủ đề", tint = Color.White)
                                }
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(Icons.Default.Settings, contentDescription = "Cài đặt", tint = Color.White)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Column(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(themeSpec.accent)
                                            .padding(vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            LunarCalendar.weekdayVi(today).uppercase(),
                                            color = Color.White,
                                            fontSize = 7.5.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("%02d".format(today.dayOfMonth), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 18.sp, color = Color(0xFF0F172A))
                                            Text("-%02d".format(today.monthValue), fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 12.sp, color = Color(0xFF334155))
                                        }
                                        Text(
                                            "%02d/%02d AL".format(todayLunar.day, todayLunar.month),
                                            fontSize = 7.5.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB91C1C)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Lịch Việt Cá Nhân ${themeSpec.motif}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        "${LunarCalendar.weekdayVi(today)}, %02d/%02d/%04d".format(today.dayOfMonth, today.monthValue, today.year),
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        "Âm: %02d/%02d năm ${todayCanChi.year}".format(todayLunar.day, todayLunar.month),
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Row {
                                IconButton(onClick = { showThemePicker = true }) {
                                    Icon(Icons.Default.Palette, contentDescription = "Chủ đề", tint = Color.White)
                                }
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(Icons.Default.Settings, contentDescription = "Cài đặt", tint = Color.White)
                                }
                            }
                        }

                        if (nextHolidayBanner != null) {
                            val (hol, date, offset) = nextHolidayBanner
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(hol.icon, fontSize = 18.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(hol.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(
                                            if (offset == 0L) "Diễn ra hôm nay" else "Còn $offset ngày nữa (%02d/%02d)".format(date.dayOfMonth, date.monthValue),
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                        label = { Text("Lịch") }
                    )
                    NavigationBarItem(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                        label = { Text("Nhắc nhở") }
                    )
                    NavigationBarItem(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                        label = { Text("Phong thủy", fontSize = 10.sp, maxLines = 1) }
                    )
                    NavigationBarItem(
                        selected = activeTab == 3,
                        onClick = { activeTab = 3 },
                        icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                        label = { Text("Tra cứu", fontSize = 10.sp, maxLines = 1) }
                    )
                    NavigationBarItem(
                        selected = activeTab == 4,
                        onClick = { activeTab = 4 },
                        icon = { Icon(Icons.Default.HourglassTop, contentDescription = null) },
                        label = { Text("Đếm ngược", fontSize = 10.sp, maxLines = 1) }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                when (activeTab) {
                    0 -> CalendarScreen(
                        selectedDate = selectedDate,
                        onSelectDate = { selectedDate = it },
                        viewMode = calendarViewMode,
                        onChangeViewMode = { calendarViewMode = it },
                        reminders = reminders,
                        dayTasks = dayTasks,
                        themeSpec = themeSpec,
                        weatherEnabled = settings.weatherEnabled,
                        weatherLocationName = settings.weatherLocationName,
                        weatherInfo = weatherInfo,
                        weatherLoading = weatherLoading,
                        onRefreshWeather = {
                            coroutineScope.launch {
                                weatherLoading = true
                                weatherInfo = WeatherService.fetchCurrentWeather(
                                    context = context,
                                    lat = settings.weatherLat,
                                    lon = settings.weatherLon,
                                    locationName = settings.weatherLocationName,
                                    forceRefresh = true
                                )
                                weatherLoading = false
                            }
                        },
                        onChangeWeatherLocation = { showWeatherLocation = true },
                        onQuickAddReminder = {
                            selectedDate = it
                            showAddReminder = true
                        },
                        onDeleteReminder = { id ->
                            reminders = reminders.filterNot { it.id == id }
                            repo.saveReminders(reminders)
                            WidgetUpdater.updateAll(context)
                        },
                        onAddTask = { dt, txt ->
                            dayTasks = listOf(DayTask("task-${System.currentTimeMillis()}", dt.toString(), txt)) + dayTasks
                            repo.saveDayTasks(dayTasks)
                        },
                        onToggleTask = { id ->
                            dayTasks = dayTasks.map { if (it.id == id) it.copy(isDone = !it.isDone) else it }
                            repo.saveDayTasks(dayTasks)
                        },
                        onDeleteTask = { id ->
                            dayTasks = dayTasks.filterNot { it.id == id }
                            repo.saveDayTasks(dayTasks)
                        }
                    )
                    1 -> RemindersScreen(
                        reminders = reminders,
                        onAddClick = { showAddReminder = true },
                        onDelete = { id ->
                            reminders = reminders.filterNot { it.id == id }
                            repo.saveReminders(reminders)
                            WidgetUpdater.updateAll(context)
                        },
                        onImportFile = { importLauncher.launch(arrayOf("text/calendar", "application/json", "*/*")) },
                        onExportIcs = { exportIcsLauncher.launch("lich-viet-${today}.ics") },
                        onExportJson = { exportJsonLauncher.launch("lich-viet-backup-${today}.json") }
                    )
                    2 -> FengShuiScreen(
                        selectedDate = selectedDate,
                        onJumpToDate = { dt ->
                            selectedDate = dt
                            activeTab = 0
                        }
                    )
                    3 -> ToolsScreen()
                    4 -> CountdownScreen(
                        customCountdowns = countdowns,
                        onAddClick = { showAddCountdown = true },
                        onDeleteCustom = { id ->
                            countdowns = countdowns.filterNot { it.id == id }
                            repo.saveCountdowns(countdowns)
                        }
                    )
                }
            }
        }

        if (showAddReminder) {
            AddReminderDialog(
                initialDate = selectedDate,
                onDismiss = { showAddReminder = false },
                onSave = { rem ->
                    reminders = listOf(rem) + reminders
                    repo.saveReminders(reminders)
                    WidgetUpdater.updateAll(context)
                    showAddReminder = false
                }
            )
        }

        if (showAddCountdown) {
            AddCountdownDialog(
                onDismiss = { showAddCountdown = false },
                onSave = { cd ->
                    countdowns = listOf(cd) + countdowns
                    repo.saveCountdowns(countdowns)
                    showAddCountdown = false
                }
            )
        }

        if (showThemePicker) {
            ThemePickerDialog(
                currentPref = settings.themePref,
                onSelect = {
                    settings = settings.copy(themePref = it)
                    repo.saveSettings(settings)
                    showThemePicker = false
                },
                onDismiss = { showThemePicker = false }
            )
        }

        if (showSettings) {
            SettingsDialog(
                settings = settings,
                onUpdate = { updated ->
                    settings = updated
                    repo.saveSettings(updated)
                    LockScreenCalendarHelper.update(context)
                    Toast.makeText(context, "Đã lưu cài đặt", Toast.LENGTH_SHORT).show()
                },
                onOpenWeatherLocation = { showWeatherLocation = true },
                onRefreshLockScreen = {
                    LockScreenCalendarHelper.update(context)
                    Toast.makeText(context, "Đã cập nhật tờ lịch màn hình khóa", Toast.LENGTH_SHORT).show()
                },
                onCheckUpdate = {
                    coroutineScope.launch {
                        Toast.makeText(context, "Đang kiểm tra bản mới trên GitHub...", Toast.LENGTH_SHORT).show()
                        when (val res = AppUpdater.checkForUpdateDetailed()) {
                            is UpdateCheckResult.Available -> {
                                availableUpdate = res.info
                                updateStatusText = ""
                                downloadProgress = 0
                                showSettings = false
                            }
                            is UpdateCheckResult.UpToDate -> {
                                Toast.makeText(
                                    context,
                                    "Đang là bản mới nhất (máy: v${res.currentVersion}, GitHub: v${res.latestVersion})",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            is UpdateCheckResult.Error -> {
                                Toast.makeText(
                                    context,
                                    "Lỗi kiểm tra cập nhật: ${res.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                },
                onRestoreAutoBackup = {
                    val restored = repo.restoreFromAutoBackup()
                    if (restored != null) {
                        reminders = restored.reminders
                        countdowns = restored.customCountdowns
                        dayTasks = restored.dayTasks
                        repo.saveReminders(reminders)
                        repo.saveCountdowns(countdowns)
                        repo.saveDayTasks(dayTasks)
                        WidgetUpdater.updateAll(context)
                        Toast.makeText(context, "Đã khôi phục ${reminders.size} nhắc nhở", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Chưa có bản sao lưu tự động nào", Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = { showSettings = false }
            )
        }

        if (showWeatherLocation) {
            WeatherLocationDialog(
                currentName = settings.weatherLocationName,
                onSelect = { loc ->
                    settings = settings.copy(
                        weatherEnabled = true,
                        weatherLocationName = loc.name,
                        weatherLat = loc.lat,
                        weatherLon = loc.lon
                    )
                    repo.saveSettings(settings)
                    Toast.makeText(context, "Đã chọn vị trí: ${loc.name}", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showWeatherLocation = false }
            )
        }

        availableUpdate?.let { info ->
            UpdateAvailableDialog(
                updateInfo = info,
                isDownloading = isDownloadingUpdate,
                downloadProgress = downloadProgress,
                statusText = updateStatusText,
                onStartDownload = {
                    coroutineScope.launch {
                        isDownloadingUpdate = true
                        downloadProgress = 0
                        updateStatusText = ""
                        val file = AppUpdater.downloadApk(context, info) { pct ->
                            downloadProgress = pct
                        }
                        isDownloadingUpdate = false
                        if (file != null) {
                            val started = AppUpdater.installApk(context, file)
                            updateStatusText = if (started) {
                                "Đã tải xong! Hãy bấm 'Cập nhật' trên màn hình cài đặt."
                            } else {
                                "Hãy bật quyền 'Cài đặt ứng dụng không xác định' rồi bấm lại 'Tải & Cập nhật'."
                            }
                        } else {
                            updateStatusText = "Không tải được file APK. Vui lòng kiểm tra mạng và thử lại."
                        }
                    }
                },
                onDismiss = { availableUpdate = null }
            )
        }
    }
}
