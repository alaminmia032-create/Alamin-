package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.QuranDataImporter

@Composable
fun ApiAudioSetupDialog(
    initialApiUrl: String,
    initialAudioPattern: String,
    onDismiss: () -> Unit,
    onSaveUrlsOnly: (apiUrl: String, audioPattern: String) -> Unit,
    onFetchFromApi: (apiUrl: String, audioPattern: String) -> Unit
) {
    var apiUrl by remember(initialApiUrl) { mutableStateOf(initialApiUrl) }
    var audioPattern by remember(initialAudioPattern) { mutableStateOf(initialAudioPattern) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.configure_api_button)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "আপনার যাচাইকৃত JSON API লিংক এবং অডিও URL প্যাটার্ন দিন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = apiUrl,
                    onValueChange = { apiUrl = it },
                    label = { Text("যাচাইকৃত কুরআন API লিংক") },
                    placeholder = { Text("https://example.com/quran_bn.json") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_url_input")
                )

                OutlinedTextField(
                    value = audioPattern,
                    onValueChange = { audioPattern = it },
                    label = { Text("অডিও URL প্যাটার্ন") },
                    placeholder = { Text("https://example.com/{surah3}{ayah3}.mp3") },
                    supportingText = {
                        Text("আয়াতভিত্তিক: {surah3}{ayah3}.mp3 • সূরাভিত্তিক: {surah3}.mp3")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_url_pattern_input")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onSaveUrlsOnly(apiUrl, audioPattern)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("save_audio_url_button")
                ) {
                    Text(stringResource(R.string.save))
                }
                Button(
                    onClick = {
                        onFetchFromApi(apiUrl, audioPattern)
                        onDismiss()
                    },
                    enabled = apiUrl.isNotBlank(),
                    modifier = Modifier.testTag("fetch_api_button")
                ) {
                    Text("API লোড")
                }
            }
        }
    )
}

@Composable
fun SchemaGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("যাচাইকৃত JSON ফাইলের ফরম্যাট") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "নিচের কাঠামোর যেকোনো যাচাইকৃত JSON ফাইল ইম্পোর্ট করলে ১১৪টি সূরা, আরবি আয়াত, বাংলা অনুবাদ ও অডিও লিংক স্বয়ংক্রিয়ভাবে অ্যাপে যুক্ত হবে:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = QuranDataImporter.SCHEMA_EXAMPLE,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        ),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
fun AudioNotConfiguredDialog(
    isAdmin: Boolean = false,
    onDismiss: () -> Unit,
    onOpenSetup: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.audio_not_configured)) },
        text = {
            Text(
                if (isAdmin) stringResource(R.string.audio_not_configured_desc)
                else "এই সূরার অডিও এখন পাওয়া যাচ্ছে না। ইন্টারনেট সংযোগ যাচাই করে কিছুক্ষণ পর আবার চেষ্টা করুন।"
            )
        },
        dismissButton = if (isAdmin) {
            {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        } else null,
        confirmButton = {
            if (isAdmin) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenSetup()
                    },
                    modifier = Modifier.testTag("open_audio_setup_button")
                ) {
                    Text(stringResource(R.string.configure_api_button))
                }
            } else {
                Button(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    )
}
