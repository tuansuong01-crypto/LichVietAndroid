package com.lichviet.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lichviet.app.core.LunarCalendar
import com.lichviet.app.core.VietnamHolidays
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

@Composable
fun ToolsScreen() {
    val today = remember { LocalDate.now() }
    var solarToLunarMode by remember { mutableStateOf(true) }

    var sDay by remember { mutableStateOf(today.dayOfMonth.toString()) }
    var sMonth by remember { mutableStateOf(today.monthValue.toString()) }
    var sYear by remember { mutableStateOf(today.year.toString()) }

    var lDay by remember { mutableStateOf("1") }
    var lMonth by remember { mutableStateOf("1") }
    var lYear by remember { mutableStateOf((today.year + 1).toString()) }
    var lLeap by remember { mutableStateOf(false) }

    var startIso by remember { mutableStateOf(today.toString()) }
    var endIso by remember { mutableStateOf(VietnamHolidays.nextOccurrenceLunar(today, 1, 1).toString()) }

    var holidayYear by remember { mutableIntStateOf(today.year) }
    val officialBreaks = remember(holidayYear) { VietnamHolidays.getOfficialBreaksForYear(holidayYear) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Card 1: Lunar <-> Solar Converter
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tra cứu & Chuyển đổi Âm ↔ Dương", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = solarToLunarMode, onClick = { solarToLunarMode = true }, label = { Text("Dương → Âm") })
                        FilterChip(selected = !solarToLunarMode, onClick = { solarToLunarMode = false }, label = { Text("Âm → Dương") })
                    }

                    if (solarToLunarMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = sDay, onValueChange = { sDay = it }, label = { Text("Ngày") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = sMonth, onValueChange = { sMonth = it }, label = { Text("Tháng") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = sYear, onValueChange = { sYear = it }, label = { Text("Năm") }, modifier = Modifier.weight(1.2f), singleLine = true)
                        }
                        val parsed = runCatching { LocalDate.of(sYear.toInt(), sMonth.toInt(), sDay.toInt()) }.getOrNull()
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (parsed == null) {
                                    Text("Ngày dương lịch không hợp lệ", color = Color(0xFFDC2626), fontSize = 13.sp)
                                } else {
                                    val lunar = LunarCalendar.solarToLunar(parsed)
                                    val cc = LunarCalendar.getCanChi(parsed, lunar)
                                    val (term, _) = LunarCalendar.getSolarTerm(parsed)
                                    val hols = VietnamHolidays.getHolidaysForDate(parsed)
                                    Text(
                                        "Âm lịch: %02d/%02d%s/%04d".format(lunar.day, lunar.month, if (lunar.isLeap) " (nhuận)" else "", lunar.year),
                                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                                    )
                                    Text("${LunarCalendar.weekdayVi(parsed)} • Năm ${cc.year}, Tháng ${cc.month}, Ngày ${cc.day}", fontSize = 12.sp)
                                    Text("Tiết khí: $term", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    if (hols.isNotEmpty()) {
                                        Text("🎉 ${hols.joinToString(" • ") { it.name }}", fontSize = 12.sp, color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = lDay, onValueChange = { lDay = it }, label = { Text("Ngày Âm") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = lMonth, onValueChange = { lMonth = it }, label = { Text("Tháng Âm") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = lYear, onValueChange = { lYear = it }, label = { Text("Năm Âm") }, modifier = Modifier.weight(1.2f), singleLine = true)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = lLeap, onCheckedChange = { lLeap = it })
                            Text("Tháng nhuận", fontSize = 13.sp)
                        }
                        val solar = runCatching { LunarCalendar.lunarToSolar(lDay.toInt(), lMonth.toInt(), lYear.toInt(), lLeap) }.getOrNull()
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (solar == null) {
                                    Text("Không tồn tại ngày âm lịch này", color = Color(0xFFDC2626), fontSize = 13.sp)
                                } else {
                                    val lunar = LunarCalendar.solarToLunar(solar)
                                    val cc = LunarCalendar.getCanChi(solar, lunar)
                                    Text(
                                        "Dương lịch: ${LunarCalendar.weekdayVi(solar)}, %02d/%02d/%04d".format(solar.dayOfMonth, solar.monthValue, solar.year),
                                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                                    )
                                    Text("Năm ${cc.year} • Tháng ${cc.month} • Ngày ${cc.day}", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Count Days Between Two Dates
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Đếm số ngày giữa 2 mốc thời gian", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startIso, onValueChange = { startIso = it }, label = { Text("Từ (yyyy-MM-dd)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = endIso, onValueChange = { endIso = it }, label = { Text("Đến (yyyy-MM-dd)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = {
                            startIso = today.toString()
                            endIso = VietnamHolidays.nextOccurrenceLunar(today, 1, 1).toString()
                        }, label = { Text("Đến Tết Âm", fontSize = 11.sp) })
                        AssistChip(onClick = {
                            startIso = today.toString()
                            endIso = LocalDate.of(today.year, 12, 31).toString()
                        }, label = { Text("Đến cuối năm", fontSize = 11.sp) })
                    }

                    val d1 = runCatching { LocalDate.parse(startIso.trim()) }.getOrNull()
                    val d2 = runCatching { LocalDate.parse(endIso.trim()) }.getOrNull()
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (d1 == null || d2 == null) {
                                Text("Nhập đúng định dạng ngày yyyy-MM-dd", color = Color(0xFFDC2626), fontSize = 12.sp)
                            } else {
                                val totalDays = abs(ChronoUnit.DAYS.between(d1, d2))
                                val weeks = totalDays / 7
                                val rem = totalDays % 7
                                val start = if (d1.isBefore(d2)) d1 else d2
                                val end = if (d1.isBefore(d2)) d2 else d1
                                var workDays = 0L
                                var cur = start
                                while (cur.isBefore(end)) {
                                    if (cur.dayOfWeek != DayOfWeek.SATURDAY && cur.dayOfWeek != DayOfWeek.SUNDAY) workDays++
                                    cur = cur.plusDays(1)
                                }
                                Text("Tổng cộng: $totalDays ngày", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("Quy đổi: $weeks tuần $rem ngày • Ngày làm việc (T2–T6): $workDays ngày", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Official Public Holidays by Year
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🇻🇳 Lịch nghỉ lễ chính thức $holidayYear", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { holidayYear-- }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("‹ ${holidayYear - 1}", fontSize = 11.sp) }
                            TextButton(onClick = { holidayYear++ }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("${holidayYear + 1} ›", fontSize = 11.sp) }
                        }
                    }
                    officialBreaks.forEach { b ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(b.icon, fontSize = 20.sp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(b.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        "${LunarCalendar.weekdayVi(b.startDate)}, %02d/%02d/%04d • ${b.note}".format(
                                            b.startDate.dayOfMonth, b.startDate.monthValue, b.startDate.year
                                        ),
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
