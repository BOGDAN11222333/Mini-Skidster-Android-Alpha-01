
package com.miniskidster.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    var ipAddress by remember { mutableStateOf("192.168.44.254") }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "MINI-SKIDSTER",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Vehicle connection setup",
                style = MaterialTheme.typography.bodyMedium
            )

            HorizontalDivider()

            Text("1. BLUETOOTH", style = MaterialTheme.typography.titleMedium)
            Text("Connect to the ESP32 using Bluetooth.")
            Button(onClick = {}) {
                Text("Scan for ESP32")
            }

            HorizontalDivider()

            Text("2. WI-FI", style = MaterialTheme.typography.titleMedium)
            Text("Select a Wi-Fi network and provision the ESP32.")
            Button(onClick = {}) {
                Text("Scan Wi-Fi networks")
            }

            HorizontalDivider()

            Text("3. VEHICLE CONNECTION", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = ipAddress,
                onValueChange = { ipAddress = it },
                label = { Text("ESP32 IP address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(onClick = {}) {
                Text("PING")
            }

            Text("Status: Not connected")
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
