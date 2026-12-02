package com.androcoder.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Willkommen bei AndroCoder", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Dein Multi-Provider-Multi-Account KI-Coder — lokal, privat, mächtig.")
        Text("Schritt 1: Lege unter „Accounts“ einen Provider und einen API-Key an.")
        Text("Schritt 2: Wähle im Chat Provider, Modell und Account.")
        Text("Schritt 3: Für Datei-/Code-Aufgaben nutze den Agent-Modus mit Sandbox.")
        Text("Alle Schlüssel bleiben verschlüsselt auf deinem Gerät.")
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
            Text("Los geht's")
        }
    }
}