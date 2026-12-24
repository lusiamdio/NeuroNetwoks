package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.QrAndPdfUtils
import com.example.data.model.UserProfile
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RedAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiStudioViewModel
import com.example.ui.viewmodel.NetworkingState

@Composable
fun AiNetworkingScreen(
    profile: UserProfile,
    aiViewModel: AiStudioViewModel,
    onCreditUsed: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val state by aiViewModel.networkingState.collectAsState()
    var mode by remember { mutableStateOf("Icebreakers") }
    var contextText by remember {
        mutableStateOf(
            "Role: ${profile.jobTitle} at ${profile.company} (${profile.industry}). Meeting Series B investors & enterprise AI buyers."
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("AI Networking", style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text("ICEBREAKERS • ELEVATOR PITCH • FOLLOW-UP", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Icebreakers", "Pitch", "Follow-up").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = contextText,
                    onValueChange = { contextText = it },
                    label = { Text("Networking Context") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Button(
                    onClick = { aiViewModel.generateNetworking(mode, contextText, profile, onCreditUsed) },
                    enabled = state !is NetworkingState.Loading,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                ) {
                    if (state is NetworkingState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                    else Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate with AI", fontWeight = FontWeight.Bold)
                }
            }
            item {
                when (val s = state) {
                    is NetworkingState.Success -> {
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("${mode.uppercase()} RESULT", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                                Text(s.text, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                OutlinedButton(
                                    onClick = {
                                        QrAndPdfUtils.copyToClipboard(context, mode, s.text)
                                        onToast("Copied to clipboard")
                                    },
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                                ) {
                                    Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp), tint = BrightCyan)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy to Clipboard", color = BrightCyan)
                                }
                            }
                        }
                    }
                    is NetworkingState.Error -> Text(s.message, color = RedAccent)
                    NetworkingState.Idle -> Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, BorderWhiteSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Tailored copy will appear here using your saved profile context.",
                            color = TextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                    NetworkingState.Loading -> {}
                }
            }
        }
    }
}
