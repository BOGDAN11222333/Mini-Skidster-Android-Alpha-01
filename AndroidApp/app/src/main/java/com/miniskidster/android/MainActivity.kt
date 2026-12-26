
package com.miniskidster.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.miniskidster.android.ui.theme.MiniSkidsterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MiniSkidsterTheme {
                ConnectionScreen()
            }
        }
    }
}

@Composable
fun ConnectionScreen() {
    var bleMenuExpanded by remember { mutableStateOf(false) }
    var wifiMenuExpanded by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // LEFT SIDE: BLE
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "BLE COMMUNICATION",
                    style = MaterialTheme.typography.titleMedium
                )

                Text("Status: Not connected")

                Box {
                    OutlinedButton(
                        onClick = { bleMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Select BLE device  ▼")
                    }

                    DropdownMenu(
                        expanded = bleMenuExpanded,
                        onDismissRequest = {
                            bleMenuExpanded = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Scan for devices first") },
                            onClick = { bleMenuExpanded = false }
                        )
                    }
                }

                Button(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("BLE SCAN")
                }

                Button(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("BLE CONNECT")
                }
            }

            // MIDDLE: GENERAL INFORMATION
            Column(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "GENERAL INFORMATION",
                    style = MaterialTheme.typography.titleMedium
                )

                HorizontalDivider()

                InfoItem(
                    title = "Wi-Fi network",
                    value = "Not connected"
                )

                InfoItem(
                    title = "ESP32 IP address",
                    value = "Waiting for ESP32"
                )

                InfoItem(
                    title = "Vehicle status",
                    value = "Disconnected"
                )

                InfoItem(
                    title = "Communication",
                    value = "Not started"
                )
            }

            // RIGHT SIDE: WIFI
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "WI-FI COMMUNICATION",
                    style = MaterialTheme.typography.titleMedium
                )

                Text("Status: Not connected")

                Box {
                    OutlinedButton(
                        onClick = { wifiMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Select Wi-Fi network  ▼")
                    }

                    DropdownMenu(
                        expanded = wifiMenuExpanded,
                        onDismissRequest = {
                            wifiMenuExpanded = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Scan for networks first") },
                            onClick = { wifiMenuExpanded = false }
                        )
                    }
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Wi-Fi password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("WI-FI SCAN")
                }

                Button(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("WI-FI CONNECT")
                }
            }
        }
    }
}

@Composable
fun InfoItem(
    title: String,
    value: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview(showBackground = true, widthDp = 900, heightDp = 400)
@Composable
fun ConnectionScreenPreview() {
    MiniSkidsterTheme {
        ConnectionScreen()
    }
}
