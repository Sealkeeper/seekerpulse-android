package com.seekerpulse.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seekerpulse.app.ui.theme.SeekerColors

@Composable
fun SettingsDialog(
    initialApiKey: String,
    initialUsePro: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit,
) {
    var apiKey by remember(initialApiKey) { mutableStateOf(initialApiKey) }
    var usePro by remember(initialUsePro) { mutableStateOf(initialUsePro) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SeekerColors.SurfaceElevated,
        titleContentColor = SeekerColors.TextPrimary,
        textContentColor = SeekerColors.TextSecondary,
        title = {
            Text(
                text = "CoinGecko API & Telemetry",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "SeekerPulse works out-of-the-box with CoinGecko public market endpoints. " +
                        "Optionally add your own Demo or Pro API key below (stored only locally on device).",
                    fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Optional CoinGecko API Key") },
                    placeholder = { Text("CG-...") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Use CoinGecko Pro Host",
                        color = SeekerColors.TextPrimary,
                        fontSize = 14.sp,
                    )
                    Switch(
                        checked = usePro,
                        onCheckedChange = { usePro = it },
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Powered by CoinGecko API • Solana Mobile Wallet Adapter 2.0.3",
                    fontSize = 11.sp,
                    color = SeekerColors.SolanaGreen,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(apiKey, usePro) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SeekerColors.SolanaGreen,
                    contentColor = SeekerColors.Background,
                ),
            ) {
                Text("Save & Sync", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SeekerColors.TextSecondary)
            }
        },
    )
}
