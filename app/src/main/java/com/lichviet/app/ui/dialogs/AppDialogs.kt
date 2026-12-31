package com.lichviet.app.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lichviet.app.core.LunarCalendar
import com.lichviet.app.data.*
import kotlinx.coroutines.launch
import com.lichviet.app.core.AppUpdater
import com.lichviet.app.core.UpdateInfo
import com.lichviet.app.core.WeatherService
import com.lichviet.app.core.WeatherLocationOption
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.LocationOn
import com.lichviet.app.ui.theme.ThemeCatalog
import java.time.LocalDate

@Composable
fun AddReminderDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Reminder) -> Unit
) {
    val initLunar = remember(initialDate) { LunarCalendar.solarToLunar(initialDate) }
    var title by remember { mutableStateOf("") }
    var calType by remember { mutableStateOf(CalendarType.SOLAR) }
    var solarIso by remember { mutableStateOf(initialDate.toString()) }
    var lDay by remember { mutableStateOf(initLunar.day.toString()) }
    var lMonth by remember { mutableStateOf(initLunar.month.toString()) }
    var lYear by remember { mutableStateOf(initLunar.year.toString()) }
    var time by remember { mutableStateOf("08:00") }
    var repeat by remember { mutableStateOf(RepeatMode.NONE) }
    var category by remember { mutableStateOf(ReminderCategory.FAMILY) }
    var leadDays by remember { mutableIntStateOf(0) }
    var isAlarm by remember { mutableStateOf(false) }
    var shortMonthFallback by remember { mutableStateOf(true) }
    var includeLeap by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm nhắc nhở mới", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tiêu đề") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = calType == CalendarType.SOLAR, onClick = { calType = CalendarType.SOLAR }, label = { Text("☀️ Dương lịch") })
                    FilterChip(selected = calType == CalendarType.LUNAR, onClick = { calType = CalendarType.LUNAR }, label = { Text("🌙 Âm lịch") })
                }

                if (calType == CalendarType.SOLAR) {
                    OutlinedTextField(value = solarIso, onValueChange = { solarIso = it }, label = { Text("Ngày (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = lDay, onValueChange = { lDay = it }, label = { Text("Ngày") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = lMonth, onValueChange = { lMonth = it }, label = { Text("Tháng") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = lYear, onValueChange = { lYear = it }, label = { Text("Năm") }, modifier = Modifier.weight(1.2f), singleLine = true)
                    }
                    val conv = runCatching { LunarCalendar.lunarToSolar(lDay.toInt(), lMonth.toInt(), lYear.toInt(), false) }.getOrNull()
                    Text(
                        text = conv?.let { "Quy đổi Dương: %02d/%02d/%04d".format(it.dayOfMonth, it.monthValue, it.year) } ?: "Ngày âm chưa hợp lệ (nếu ngày 30 tháng thiếu sẽ tự nhắc ngày 29)",
                        fontSize = 11.sp,
                        color = Color(0xFFB45309)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = shortMonthFallback, onCheckedChange = { shortMonthFallback = it })
                        Text("Tháng thiếu: ngày 30 tự dời sang 29", fontSize = 11.5.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeLeap, onCheckedChange = { includeLeap = it })
                        Text("Nhắc thêm cả tháng nhuận (nếu có)", fontSize = 11.5.sp)
                    }
                }

                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Giờ nhắc (HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                // Category chips
                Text("Nhóm màu sắc:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReminderCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text("${cat.icon} ${cat.label}", fontSize = 11.sp) })
                    }
                }

                // Repeat modes
                Text("Lặp lại:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val modes = if (calType == CalendarType.LUNAR) {
                        listOf(RepeatMode.NONE, RepeatMode.MONTHLY, RepeatMode.YEARLY)
                    } else {
                        RepeatMode.entries
                    }
                    modes.forEach { mode ->
                        FilterChip(selected = repeat == mode, onClick = { repeat = mode }, label = { Text(mode.label, fontSize = 11.sp) })
                    }
                }

                // Advance lead-time reminder
                Text("Nhắc trước sự kiện:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Đúng ngày", 1 to "1 ngày", 3 to "3 ngày", 7 to "1 tuần").forEach { (d, lbl) ->
                        FilterChip(selected = leadDays == d, onClick = { leadDays = d }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }

                // Important alarm switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("⏰ Chuông báo thức quan trọng", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Switch(checked = isAlarm, onCheckedChange = { isAlarm = it })
                }

                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Ghi chú") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val rem = if (calType == CalendarType.SOLAR) {
                        Reminder(
                            id = "rem-${System.currentTimeMillis()}",
                            title = title.trim(),
                            calType = CalendarType.SOLAR,
                            solarDateIso = solarIso.trim(),
                            time = time.trim().ifEmpty { "08:00" },
                            repeat = repeat,
                            note = note.trim(),
                            category = category,
                            leadDays = leadDays,
                            isImportantAlarm = isAlarm
                        )
                    } else {
                        val d = lDay.toIntOrNull() ?: return@Button
                        val m = lMonth.toIntOrNull() ?: return@Button
                        val y = lYear.toIntOrNull() ?: return@Button
                        Reminder(
                            id = "rem-${System.currentTimeMillis()}",
                            title = title.trim(),
                            calType = CalendarType.LUNAR,
                            lunarDay = d,
                            lunarMonth = m,
                            lunarYear = y,
                            time = time.trim().ifEmpty { "08:00" },
                            repeat = repeat,
                            note = note.trim(),
                            category = category,
                            leadDays = leadDays,
                            isImportantAlarm = isAlarm,
                            lunarShortMonthFallback = shortMonthFallback,
                            includeLeapMonth = includeLeap
                        )
                    }
                    onSave(rem)
                }
            ) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
fun AddCountdownDialog(
    onDismiss: () -> Unit,
    onSave: (CustomCountdown) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(LocalDate.now().plusDays(30).toString()) }
    var icon by remember { mutableStateOf("🎯") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm mốc đếm ngược", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên sự kiện") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Ngày (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("🎯", "🎂", "✈️", "💍", "🎓", "🏮").forEach { em ->
                        FilterChip(selected = icon == em, onClick = { icon = em }, label = { Text(em) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) return@Button
                if (runCatching { LocalDate.parse(dateIso.trim()) }.isFailure) return@Button
                onSave(CustomCountdown("cd-${System.currentTimeMillis()}", title.trim(), dateIso.trim(), icon))
            }) { Text("Tạo") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
fun ThemePickerDialog(
    currentPref: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chủ đề theo mùa & Lễ, Tết", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeRow("✨", "Tự động theo mùa / Lễ / Tết", currentPref == "auto") { onSelect("auto") }
                ThemeCatalog.themes.forEach { t ->
                    ThemeRow(t.motif, t.title, currentPref == t.id) { onSelect(t.id) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Đóng") } }
    )
}

@Composable
private fun ThemeRow(icon: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 18.sp)
                Spacer(Modifier.width(10.dp))
                Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp)
            }
            if (selected) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onUpdate: (AppSettings) -> Unit,
    onRestoreAutoBackup: () -> Unit,
    onOpenWeatherLocation: () -> Unit,
    onRefreshLockScreen: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    var darkMode by remember { mutableStateOf(settings.darkMode) }
    var largeText by remember { mutableStateOf(settings.largeText) }
    var autoBackup by remember { mutableStateOf(settings.autoBackupEnabled) }
    var pinEnabled by remember { mutableStateOf(settings.pinLockEnabled) }
    var pinCode by remember { mutableStateOf(settings.pinCode) }
    var bioEnabled by remember { mutableStateOf(settings.biometricEnabled) }
    var weatherEnabled by remember { mutableStateOf(settings.weatherEnabled) }
    var lockScreenEnabled by remember { mutableStateOf(settings.lockScreenCalendarEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cài đặt giao diện & Bảo mật", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Chế độ hiển thị (Dark Mode):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("system" to "Hệ thống", "light" to "Sáng", "dark" to "Tối").forEach { (k, lbl) ->
                        FilterChip(selected = darkMode == k, onClick = { darkMode = k }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Cỡ chữ lớn (dễ đọc)", fontSize = 13.sp)
                    Switch(checked = largeText, onCheckedChange = { largeText = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tự động sao lưu JSON cục bộ", fontSize = 13.sp)
                    Switch(checked = autoBackup, onCheckedChange = { autoBackup = it })
                }

                OutlinedButton(onClick = onRestoreAutoBackup, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                    Text("Khôi phục từ bản sao lưu tự động", fontSize = 12.sp)
                }

                HorizontalDivider()

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("🌤️ Hiển thị thời tiết trên tờ lịch", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Switch(checked = weatherEnabled, onCheckedChange = { weatherEnabled = it })
                }
                if (weatherEnabled) {
                    OutlinedButton(
                        onClick = onOpenWeatherLocation,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Vị trí: ${settings.weatherLocationName}", fontSize = 12.sp, maxLines = 1)
                    }
                }

                HorizontalDivider()

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("📱 Tờ lịch trên màn hình khóa", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Switch(checked = lockScreenEnabled, onCheckedChange = { lockScreenEnabled = it })
                }
                if (lockScreenEnabled) {
                    OutlinedButton(
                        onClick = onRefreshLockScreen,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cập nhật tờ lịch màn hình khóa ngay", fontSize = 12.sp)
                    }
                    Text(
                        "Mẹo: Vào Cài đặt máy → Thông báo → Màn hình khóa → bật 'Hiển thị nội dung đầy đủ' nếu bị ẩn.",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }

                HorizontalDivider()

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("🔒 Khóa ứng dụng bằng PIN", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Switch(checked = pinEnabled, onCheckedChange = { pinEnabled = it })
                }

                if (pinEnabled) {
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { if (it.length <= 6) pinCode = it },
                        label = { Text("Đặt mã PIN (4-6 số)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cho phép mở bằng vân tay", fontSize = 12.sp)
                        Switch(checked = bioEnabled, onCheckedChange = { bioEnabled = it })
                    }
                }

                HorizontalDivider()
                OutlinedButton(
                    onClick = onCheckUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("🔄 Kiểm tra cập nhật (GitHub)", fontSize = 12.sp)
                }
                Text("Lịch Việt Cá Nhân • Phiên bản v2.5.1", fontSize = 11.sp, color = Color(0xFF94A3B8))
            }
        },
        confirmButton = {
            Button(onClick = {
                val safePinEnabled = pinEnabled && pinCode.length >= 4
                onUpdate(
                    settings.copy(
                        darkMode = darkMode,
                        largeText = largeText,
                        autoBackupEnabled = autoBackup,
                        pinLockEnabled = safePinEnabled,
                        pinCode = if (safePinEnabled) pinCode else "",
                        biometricEnabled = bioEnabled,
                        weatherEnabled = weatherEnabled,
                        lockScreenCalendarEnabled = lockScreenEnabled
                    )
                )
                onDismiss()
            }) { Text("Lưu cài đặt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Đóng") } }
    )
}


@Composable
fun WeatherLocationDialog(
    currentName: String,
    onSelect: (WeatherLocationOption) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<WeatherLocationOption>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chọn vị trí thời tiết", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Đang chọn: $currentName", fontSize = 12.sp, color = Color(0xFF0284C7), fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Nhập tên xã, huyện, tỉnh...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            if (searchQuery.trim().length >= 2) {
                                isSearching = true
                                scope.launch {
                                    searchResults = WeatherService.searchLocations(searchQuery)
                                    isSearching = false
                                }
                            }
                        },
                        enabled = !isSearching
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Tìm", modifier = Modifier.size(18.dp))
                    }
                }

                if (isSearching) {
                    Text("Đang tìm địa điểm...", fontSize = 12.sp, color = Color(0xFF64748B))
                } else if (searchResults.isNotEmpty()) {
                    Text("Kết quả tìm kiếm:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                    searchResults.forEach { loc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelect(loc)
                                onDismiss()
                            }
                        ) {
                            Text(
                                "📍 ${loc.name}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                HorizontalDivider()
                Text("Địa điểm phổ biến:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                WeatherService.PRESET_LOCATIONS.forEach { loc ->
                    val isCurrent = loc.name == currentName
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onSelect(loc)
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = if (isCurrent) "✓ ${loc.name}" else "📍 ${loc.name}",
                            fontSize = 12.5.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Đóng") } }
    )
}


@Composable
fun UpdateAvailableDialog(
    updateInfo: UpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Int,
    statusText: String,
    onStartDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        title = { Text("Có bản cập nhật mới v${updateInfo.versionName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Phiên bản hiện tại: v${AppUpdater.currentVersion()}  →  Mới: v${updateInfo.versionName}",
                    fontSize = 12.sp,
                    color = Color(0xFF0284C7),
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        updateInfo.releaseNotes,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Đang tải về... $downloadProgress%", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                } else if (statusText.isNotEmpty()) {
                    Text(statusText, fontSize = 12.sp, color = Color(0xFF475569))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onStartDownload,
                enabled = !isDownloading
            ) {
                Text(if (isDownloading) "Đang tải..." else "Tải & Cập nhật")
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) { Text("Để sau") }
            }
        }
    )
}
