package com.lichviet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lichviet.app.core.LunarCalendar
import com.lichviet.app.data.CalendarType
import com.lichviet.app.data.Reminder
import com.lichviet.app.data.ReminderCategory

@Composable
fun RemindersScreen(
    reminders: List<Reminder>,
    onAddClick: () -> Unit,
    onDelete: (String) -> Unit,
    onImportFile: () -> Unit,
    onExportIcs: () -> Unit,
    onExportJson: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var calFilter by remember { mutableStateOf("ALL") }
    var selectedCategory by remember { mutableStateOf<ReminderCategory?>(null) }

    val filtered = remember(reminders, searchQuery, calFilter, selectedCategory) {
        reminders.filter { r ->
            val matchType = when (calFilter) {
                "SOLAR" -> r.calType == CalendarType.SOLAR
                "LUNAR" -> r.calType == CalendarType.LUNAR
                else -> true
            }
            val matchCat = selectedCategory == null || r.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchText = q.isEmpty() || r.title.lowercase().contains(q) || r.note.lowercase().contains(q)
            matchType && matchCat && matchText
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Search & Filter Card
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Tìm nhắc nhở theo tên hoặc ghi chú...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = calFilter == "ALL", onClick = { calFilter = "ALL" }, label = { Text("Tất cả", fontSize = 11.sp) })
                            FilterChip(selected = calFilter == "SOLAR", onClick = { calFilter = "SOLAR" }, label = { Text("Dương", fontSize = 11.sp) })
                            FilterChip(selected = calFilter == "LUNAR", onClick = { calFilter = "LUNAR" }, label = { Text("Âm", fontSize = 11.sp) })
                        }
                        Button(onClick = onAddClick, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tạo mới", fontSize = 12.sp)
                        }
                    }

                    // Category color filter row
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Mọi nhóm", fontSize = 11.sp) }
                        )
                        ReminderCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text("${cat.icon} ${cat.label}", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        // Import / Export Card
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nhập & Xuất Lịch (Google .ICS / Sao lưu .JSON)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onImportFile, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nhập file", fontSize = 12.sp)
                        }
                        Button(onClick = onExportIcs, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Xuất .ICS", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text(".JSON", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { rem ->
            val isLunar = rem.calType == CalendarType.LUNAR
            val dateDesc = if (isLunar) {
                val s = LunarCalendar.lunarToSolar(rem.lunarDay, rem.lunarMonth, rem.lunarYear, false)
                val sStr = s?.let { " (Dương: %02d/%02d/%04d)".format(it.dayOfMonth, it.monthValue, it.year) } ?: ""
                "Âm lịch %02d/%02d/%04d%s".format(rem.lunarDay, rem.lunarMonth, rem.lunarYear, sStr)
            } else {
                "Dương lịch ${rem.solarDateIso ?: ""}"
            }
            val catColor = Color(rem.category.colorHex)

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(catColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(rem.category.icon, fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(rem.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (rem.isImportantAlarm) {
                                Icon(Icons.Default.Alarm, contentDescription = "Báo thức", tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp))
                            }
                        }
                        Text(dateDesc, fontSize = 12.sp, color = Color(0xFF64748B))
                        Text(
                            "${rem.time} • ${rem.repeat.label}" +
                                if (rem.leadDays > 0) " • Nhắc trước ${rem.leadDays} ngày" else "",
                            fontSize = 11.sp,
                            color = catColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (rem.note.isNotBlank()) Text(rem.note, fontSize = 11.sp, color = Color(0xFF64748B))
                    }
                    IconButton(onClick = { onDelete(rem.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color(0xFF94A3B8))
                    }
                }
            }
        }
    }
}
