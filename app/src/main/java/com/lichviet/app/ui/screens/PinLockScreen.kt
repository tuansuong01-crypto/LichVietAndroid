package com.lichviet.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PinLockScreen(
    expectedPin: String,
    biometricEnabled: Boolean,
    onRequestBiometric: () -> Unit,
    onUnlocked: () -> Unit
) {
    var inputPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (biometricEnabled) onRequestBiometric()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text("Lịch Việt Cá Nhân đang khóa", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Nhập mã PIN 4 số hoặc dùng vân tay để mở", fontSize = 12.sp, color = Color(0xFF64748B))
            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = inputPin,
                onValueChange = {
                    if (it.length <= 6) {
                        inputPin = it
                        errorMsg = ""
                    }
                },
                label = { Text("Mã PIN") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(errorMsg, color = Color(0xFFDC2626), fontSize = 12.sp)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (inputPin == expectedPin) onUnlocked() else errorMsg = "Mã PIN chưa đúng, vui lòng thử lại."
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Mở khóa", fontWeight = FontWeight.Bold)
            }

            if (biometricEnabled) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRequestBiometric,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Mở bằng vân tay / sinh trắc học")
                }
            }
        }
    }
}
