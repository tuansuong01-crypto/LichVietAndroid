package com.lichviet.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lichviet.app.core.*
import java.time.LocalDate

@Composable
fun FengShuiScreen(
    selectedDate: LocalDate,
    onJumpToDate: (LocalDate) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0: Ngày tốt, 1: Con số, 2: Văn khấn

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-navigation pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("📅 Ngày tốt", fontSize = 12.sp) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("🔢 Số hợp tuổi", fontSize = 12.sp) },
                modifier = Modifier.weight(1.1f)
            )
            FilterChip(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                label = { Text("🙏 Văn khấn", fontSize = 12.sp) },
                modifier = Modifier.weight(1f)
            )
        }

        when (subTab) {
            0 -> GoodDaysSubTab(selectedDate, onJumpToDate)
            1 -> LuckyNumbersSubTab(selectedDate)
            2 -> PrayersSubTab()
        }
    }
}

@Composable
private fun GoodDaysSubTab(
    selectedDate: LocalDate,
    onJumpToDate: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    var purpose by remember { mutableStateOf(FengShuiPurpose.GRAND_OPENING) }
    var startIso by remember { mutableStateOf(today.toString()) }
    var endIso by remember { mutableStateOf(today.plusDays(30).toString()) }
    var onlyGood by remember { mutableStateOf(true) }

    val startDt = runCatching { LocalDate.parse(startIso.trim()) }.getOrNull()
    val endDt = runCatching { LocalDate.parse(endIso.trim()) }.getOrNull()

    val results = remember(startDt, endDt, purpose, onlyGood) {
        if (startDt == null || endDt == null) emptyList()
        else {
            val all = FengShuiEngine.findGoodDays(startDt, endDt, purpose)
            if (onlyGood) all.filter { it.score >= 70 } else all
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chọn mục đích xem ngày tốt", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FengShuiPurpose.entries.forEach { p ->
                            FilterChip(
                                selected = purpose == p,
                                onClick = { purpose = p },
                                label = { Text("${p.icon} ${p.label}", fontSize = 11.5.sp) }
                            )
                        }
                    }
                    Text(purpose.desc, fontSize = 11.5.sp, color = Color(0xFF64748B))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startIso, onValueChange = { startIso = it }, label = { Text("Từ (yyyy-MM-dd)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = endIso, onValueChange = { endIso = it }, label = { Text("Đến (yyyy-MM-dd)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(onClick = { startIso = today.toString(); endIso = today.plusDays(14).toString() }, label = { Text("14 ngày", fontSize = 11.sp) })
                            AssistChip(onClick = { startIso = today.toString(); endIso = today.plusDays(30).toString() }, label = { Text("30 ngày", fontSize = 11.sp) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = onlyGood, onCheckedChange = { onlyGood = it })
                            Text("Chỉ ngày tốt", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (startDt == null || endDt == null) {
            item {
                Text("Vui lòng nhập đúng định dạng ngày yyyy-MM-dd", color = Color(0xFFDC2626), fontSize = 12.sp, modifier = Modifier.padding(8.dp))
            }
        } else if (results.isEmpty()) {
            item {
                Text("Không có ngày đạt điểm tốt trong khoảng này. Hãy thử tắt bộ lọc 'Chỉ ngày tốt' hoặc mở rộng ngày.", fontSize = 12.sp, color = Color(0xFF64748B), modifier = Modifier.padding(8.dp))
            }
        } else {
            items(results, key = { it.date.toString() }) { res ->
                val badgeColor = when {
                    res.score >= 85 -> Color(0xFF059669)
                    res.score >= 70 -> Color(0xFF2563EB)
                    res.score >= 50 -> Color(0xFFD97706)
                    else -> Color(0xFFDC2626)
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable { onJumpToDate(res.date) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${LunarCalendar.weekdayVi(res.date)}, %02d/%02d/%04d".format(res.date.dayOfMonth, res.date.monthValue, res.date.year),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.14f)) {
                                Text(
                                    "${res.ratingLabel} (${res.score}đ)",
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            "Âm: %02d/%02d/%04d • Ngày ${res.canChi.day} • ${res.note}".format(res.lunar.day, res.lunar.month, res.lunar.year),
                            fontSize = 12.sp,
                            color = Color(0xFF475569)
                        )
                        Text(
                            "Giờ tốt: ${res.hoangDaoHours.take(3).joinToString(", ")} (chạm để xem chi tiết)",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LuckyNumbersSubTab(selectedDate: LocalDate) {
    var birthYearInput by remember { mutableStateOf("1992") }
    var targetDateIso by remember { mutableStateOf(selectedDate.toString()) }

    val birthYear = birthYearInput.toIntOrNull()
    val targetDate = runCatching { LocalDate.parse(targetDateIso.trim()) }.getOrNull() ?: selectedDate

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tra cứu con số tốt & xấu theo tuổi, ngày", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = birthYearInput,
                            onValueChange = { if (it.length <= 4) birthYearInput = it },
                            label = { Text("Năm sinh (Dương)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetDateIso,
                            onValueChange = { targetDateIso = it },
                            label = { Text("Ngày xem (yyyy-MM-dd)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    if (birthYear == null || birthYear !in 1920..2026) {
                        Text("Vui lòng nhập năm sinh từ 1920 đến 2026.", color = Color(0xFFDC2626), fontSize = 12.sp)
                    } else {
                        val res = remember(birthYear, targetDate) {
                            FengShuiEngine.calculateLuckyNumbers(birthYear, targetDate)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Tuổi ${res.birthYear} (${res.canChiYear})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Bản mệnh: ${res.napAmName} (Hành ${res.menh.label})", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                Text("Ngũ hành ngày xem: Hành ${res.dayElement.label}", fontSize = 12.sp, color = Color(0xFF475569))
                                Text("Màu sắc hợp mệnh: ${res.menh.colors}", fontSize = 12.sp, color = Color(0xFF475569))
                            }
                        }

                        Text("🌟 Con số hợp nhất hôm nay (Tuổi + Ngày):", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        NumberBallRow(res.combinedTodayNumbers, Color(0xFF059669))

                        Text("✅ Con số tốt theo bản mệnh tuổi ${res.birthYear}:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        NumberBallRow(res.ageLuckyNumbers, Color(0xFF2563EB))

                        Text("⚠️ Con số nên hạn chế (tương khắc mệnh ${res.menh.label}):", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        NumberBallRow(res.ageAvoidNumbers, Color(0xFFDC2626))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBEB),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "🧭 Hướng xuất hành ngày này: Tài Thần (${res.taiThanDir}) • Hỷ Thần (${res.hyThanDir})",
                                fontSize = 12.sp,
                                color = Color(0xFF92400E),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberBallRow(numbers: List<Int>, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        numbers.forEach { n ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(n.toString(), color = color, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun PrayersSubTab() {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("Tất cả") }
    var activePrayer by remember { mutableStateOf<PrayerTemplate?>(null) }

    val categories = listOf("Tất cả", "Hàng tháng", "Lễ Tết", "Công việc", "Nhà cửa", "Gia đình")
    val filtered = remember(query, selectedCat) {
        PrayerTemplates.items.filter { p ->
            val matchCat = selectedCat == "Tất cả" || p.category == selectedCat
            val q = query.trim().lowercase()
            val matchQ = q.isEmpty() || p.title.lowercase().contains(q) || p.occasion.lowercase().contains(q)
            matchCat && matchQ
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Tìm bài văn khấn (khai trương, rằm, giỗ...)...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        label = { Text(cat, fontSize = 11.5.sp) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { p ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().clickable { activePrayer = p }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(p.icon, fontSize = 24.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(p.occasion, fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }
    }

    activePrayer?.let { prayer ->
        AlertDialog(
            onDismissRequest = { activePrayer = null },
            title = { Text("${prayer.icon} ${prayer.title}", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(prayer.content, fontSize = 14.sp, lineHeight = 22.sp)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText(prayer.title, prayer.content))
                    Toast.makeText(context, "Đã sao chép bài văn khấn", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sao chép")
                }
            },
            dismissButton = {
                TextButton(onClick = { activePrayer = null }) { Text("Đóng") }
            }
        )
    }
}
