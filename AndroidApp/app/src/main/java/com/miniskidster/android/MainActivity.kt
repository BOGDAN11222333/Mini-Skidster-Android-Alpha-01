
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
    var wifiPassword by remember { mutableStateOf("") }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(12.dp)
        ) {

            Text(
                text = "MINI-SKIDSTER",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Vehicle connection setup",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // LEFT PANEL: BLUETOOTH

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "1. BLUETOOTH",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Text("BLE communication")

                        Text("Status: Not connected")

                        OutlinedTextField(
                            value = "No devices scanned",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Discovered ESP32 devices") },
                            modifier = Modifier.fillMaxWidth()
                        )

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
                }

                // MIDDLE PANEL: GENERAL INFORMATION

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "GENERAL INFORMATION",
                            style = MaterialTheme.typography.titleLarge
                        )

                        HorizontalDivider()

                        Text("Wi-Fi network: Not connected")

                        Text("ESP32 IP address:")

                        Text(
                            "Not received yet",
                            style = MaterialTheme.typography.titleMedium
                        )

                        HorizontalDivider()

                        Text("Vehicle status: Disconnected")

                        Text("Communication: Inactive")
                    }
                }

                // RIGHT PANEL: WI-FI

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "2. WI-FI",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Text("Wi-Fi communication")

                        Text("Status: Not connected")

                        OutlinedTextField(
                            value = "No networks scanned",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Available Wi-Fi networks") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = wifiPassword,
                            onValueChange = { wifiPassword = it },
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
    }
}

@Preview(showBackground = true)
@Composable
fun ConnectionScreenPreview() {
    MiniSkidsterTheme {
        ConnectionScreen()
    }
}
