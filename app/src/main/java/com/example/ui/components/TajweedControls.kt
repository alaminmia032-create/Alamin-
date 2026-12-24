package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

object TajweedColorParser {
    private val COLOR_MAP = mapOf(
        'h' to Color(0xFF9E9E9E), // Hamzat al-wasl / silent
        's' to Color(0xFF9E9E9E), // Silent letter
        'l' to Color(0xFF9E9E9E), // Lam Shamsiyyah
        'n' to Color(0xFF2E7D32), // Ghunnah
        'g' to Color(0xFF2E7D32), // Ghunnah
        'q' to Color(0xFF1565C0), // Qalqalah
        'p' to Color(0xFFC62828), // Madd (long elongation)
        'm' to Color(0xFFC62828), // Madd
        'o' to Color(0xFFC62828), // Madd Obligatory
        'f' to Color(0xFF6A1B9A), // Ikhfa
        'c' to Color(0xFF6A1B9A), // Ikhfa Shafawi
        'i' to Color(0xFFEF6C00), // Iqlab
        'u' to Color(0xFF00838F), // Idgham with Ghunnah
        'a' to Color(0xFF00838F), // Idgham
        'd' to Color(0xFF00838F), // Idgham
        'w' to Color(0xFF00838F)  // Idgham without Ghunnah
    )

    val LEGEND = listOf(
        Color(0xFF2E7D32) to "গুন্নাহ (নাক দিয়ে উচ্চারণ)",
        Color(0xFF1565C0) to "কলকলাহ (প্রতিধ্বনি)",
        Color(0xFFC62828) to "মাদ্দ (দীর্ঘ টান)",
        Color(0xFF6A1B9A) to "ইখফা (গোপন করে পড়া)",
        Color(0xFFEF6C00) to "ইকলাব (মীমে রূপান্তর)",
        Color(0xFF00838F) to "ইদগাম (মিলিয়ে পড়া)",
        Color(0xFF9E9E9E) to "অনুচ্চারিত অক্ষর"
    )

    // Parses verified Al Quran Cloud style bracket markup: [q:1[ب]
    private val TOKEN_REGEX = Regex("\\[([a-zA-Z])(?::[0-9]+)?\\[([^\\]]*)\\]")

    fun parseToAnnotatedString(verifiedMarkup: String): AnnotatedString {
        return buildAnnotatedString {
            var lastIdx = 0
            TOKEN_REGEX.findAll(verifiedMarkup).forEach { match ->
                if (match.range.first > lastIdx) {
                    append(verifiedMarkup.substring(lastIdx, match.range.first))
                }
                val code = match.groupValues[1].lowercase().firstOrNull()
                val text = match.groupValues[2]
                val color = COLOR_MAP[code]
                if (color != null) {
                    withStyle(SpanStyle(color = color)) {
                        append(text)
                    }
                } else {
                    append(text)
                }
                lastIdx = match.range.last + 1
            }
            if (lastIdx < verifiedMarkup.length) {
                append(verifiedMarkup.substring(lastIdx))
            }
        }
    }
}

@Composable
fun TajweedSettingsDialog(
    tajweedEnabled: Boolean,
    hasVerifiedData: Boolean,
    sourceLabel: String,
    isLoading: Boolean = false,
    showImportButton: Boolean = false,
    onToggleTajweed: (Boolean) -> Unit,
    onImportJsonClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("তাজবিদ রঙিন পাঠ", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("তাজবিদ রঙ চালু করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (sourceLabel.isNotBlank()) "উৎস: $sourceLabel"
                            else "উৎস: Al Quran Cloud (quran-tajweed)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = tajweedEnabled,
                        onCheckedChange = onToggleTajweed,
                        modifier = Modifier.testTag("tajweed_toggle_switch")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            isLoading -> "এই সূরার তাজবিদ ডেটা Al Quran Cloud থেকে লোড হচ্ছে..."
                            hasVerifiedData -> "তাজবিদ রঙ চালু থাকলে সূরা খোলার সাথে সাথে Al Quran Cloud (quran-tajweed) থেকে রঙিন পাঠ দেখানো হবে এবং একবার লোড হলে অফলাইনে সংরক্ষিত থাকবে।"
                            else -> "চালু করে যেকোনো সূরা খুললে Al Quran Cloud-এর যাচাইকৃত quran-tajweed এডিশন থেকে স্বয়ংক্রিয়ভাবে লোড ও অফলাইনে সংরক্ষণ হবে।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Text("রঙের ব্যাখ্যা", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TajweedColorParser.LEGEND.forEach { (color, desc) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(desc, style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (showImportButton) {
                    OutlinedButton(
                        onClick = onImportJsonClick,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tajweed_import_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("যাচাইকৃত তাজবিদ JSON ইম্পোর্ট")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("বন্ধ করুন")
            }
        }
    )
}
