package com.mintdroid.launcher.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.mintdroid.launcher.ui.theme.MintColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LockScreenOverlay(
    requiredPin: String,
    onUnlock: () -> Unit
) {
    var timeStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val tf = SimpleDateFormat("HH:mm", Locale.getDefault())
        val df = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault())
        while (true) {
            val now = Date()
            timeStr = tf.format(now)
            dateStr = df.format(now)
            delay(5000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE8101411))
            .zIndex(50000f),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Text(timeStr, color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Light)
            Text(dateStr, color = MintColors.MintGreen, fontSize = 15.sp, fontWeight = FontWeight.Medium)

            Spacer(Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .width(290.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC222622))
                    .border(1.dp, MintColors.MintGreenDark, RoundedCornerShape(14.dp))
                    .padding(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MintColors.MintGreenDark),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(38.dp))
                }
                Text("mint@arm64", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)

                if (requiredPin.isNotEmpty()) {
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = {
                            enteredPin = it
                            errorMsg = null
                        },
                        placeholder = { Text("Enter desktop PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    errorMsg?.let { Text(it, color = MintColors.CloseRed, fontSize = 12.sp) }
                }

                Button(
                    onClick = {
                        if (requiredPin.isEmpty() || enteredPin == requiredPin) {
                            onUnlock()
                        } else {
                            errorMsg = "Incorrect PIN"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintColors.MintGreen)
                ) {
                    Icon(Icons.Rounded.LockOpen, null, tint = MintColors.OnAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Unlock Desktop", color = MintColors.OnAccent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
