package com.lichviet.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import com.lichviet.app.data.CustomCountdown
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

private data class CountdownRow(
    val id: String,
    val title: String,
    val icon: String,
    val date: LocalDate,
    val isBuiltin: Boolean
)

@Composable
fun CountdownScreen(
    customCountdowns: List<CustomCountdown>,
    onAddClick: () -> Unit,
    onDeleteCustom: (String) -> Unit
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            now = LocalDateTime.now()
        }
    }

    val today = now.toLocalDate()
    val rows = remember(today, customCountdowns) {
        val builtins = listOf(
            CountdownRow("b-tet", "Tết Nguyên Đán", "🧧", VietnamHolidays.nextOccurrenceLunar(today, 1, 1), true),
            CountdownRow("b-noel", "Lễ Giáng Sinh", "🎄", VietnamHolidays.nextOccurrenceSolar(today, 12, 25), true),
            CountdownRow("b-newyear", "Tết Dương Lịch", "🎆", VietnamHolidays.nextOccurrenceSolar(today, 1, 1), true),
            CountdownRow("b-hung", "Giỗ Tổ Hùng Vương", "🏯", VietnamHolidays.nextOccurrenceLunar(today, 3, 10), true),
            CountdownRow("b-trungthu", "Tết Trung Thu", "🥮", VietnamHolidays.nextOccurrenceLunar(today, 8, 15), true),
            CountdownRow("b-29", "Quốc Khánh 2/9", "🇻🇳", VietnamHolidays.nextOccurrenceSolar(today, 9, 2), true)
        )
        val customs = customCountdowns.mapNotNull { c ->
            runCatching { LocalDate.parse(c.dateIso) }.getOrNull()?.let { d ->
                CountdownRow(c.id, c.title, c.icon, d, false)
            }
        }
        (customs + builtins).sortedBy { it.date }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Đếm ngược sự kiện", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Cập nhật từng giây đến lễ, Tết & mục tiêu cá nhân", fontSize = 12.sp, color = Color(0xFF64748B))
                }
                Button(onClick = onAddClick, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Thêm mốc", fontSize = 12.sp)
                }
            }
        }

        items(rows, key = { it.id }) { item ->
            val targetDt = item.date.atStartOfDay()
            val diffSec = Duration.between(now, targetDt).seconds
            val lunar = LunarCalendar.solarToLunar(item.date)

            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(item.icon, fontSize = 24.sp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "Dương: %02d/%02d/%04d • Âm: %02d/%02d".format(
                                        item.date.dayOfMonth, item.date.monthValue, item.date.year, lunar.day, lunar.month
                                    ),
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                        if (!item.isBuiltin) {
                            IconButton(onClick = { onDeleteCustom(item.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color(0xFF94A3B8))
                            }
                        }
                    }

                    if (diffSec <= 0) {
                        Text("Đang diễn ra hoặc đã qua!", color = Color(0xFF059669), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        val d = diffSec / 86400
                        val h = (diffSec % 86400) / 3600
                        val m = (diffSec % 3600) / 60
                        val s = diffSec % 60
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            TimeBox("$d", "Ngày", Modifier.weight(1f))
                            TimeBox("%02d".format(h), "Giờ", Modifier.weight(1f))
                            TimeBox("%02d".format(m), "Phút", Modifier.weight(1f))
                            TimeBox("%02d".format(s), "Giây", Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeBox(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
            Text(label, fontSize = 10.sp, color = Color(0xFF64748B))
        }
    }
}
