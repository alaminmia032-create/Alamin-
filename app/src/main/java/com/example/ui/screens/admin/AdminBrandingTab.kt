package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppBrandingConfig
import com.example.data.model.ThemePreset
import com.example.ui.components.BrandLogoImage
import com.example.ui.theme.parseHexColorOrNull
import com.example.viewmodel.CloudUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminBrandingTab(
    state: CloudUiState<AppBrandingConfig?>,
    fallbackBranding: AppBrandingConfig,
    onSaveBranding: (AppBrandingConfig) -> Unit
) {
    val current = when (state) {
        is CloudUiState.Success -> state.data ?: fallbackBranding
        else -> fallbackBranding
    }

    var appName by remember(current.appName) { mutableStateOf(current.appName) }
    var logoUrl by remember(current.logoUrl) { mutableStateOf(current.logoUrl) }
    var themePreset by remember(current.themePreset) { mutableStateOf(ThemePreset.fromRaw(current.themePreset)) }
    var primaryHex by remember(current.primaryColorHex) { mutableStateOf(current.primaryColorHex) }
    var accentHex by remember(current.accentColorHex) { mutableStateOf(current.accentColorHex) }

    val logoValid = logoUrl.isBlank() || (logoUrl.trim().startsWith("https://") && logoUrl.trim().length <= 400)
    val primaryValid = AppBrandingConfig.isValidHexColor(primaryHex)
    val accentValid = AppBrandingConfig.isValidHexColor(accentHex)
    val canSave = appName.trim().isNotEmpty() && logoValid && primaryValid && accentValid

    val previewPrimary = parseHexColorOrNull(primaryHex) ?: MaterialTheme.colorScheme.primary
    val previewAccent = parseHexColorOrNull(accentHex) ?: MaterialTheme.colorScheme.secondary

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (state is CloudUiState.Loading && fallbackBranding == AppBrandingConfig()) {
            CircularProgressIndicator(
                modifier = Modifier.padding(top = 48.dp),
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state is CloudUiState.Error) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        state.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Live Preview Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = previewPrimary,
                border = BorderStroke(2.dp, previewAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandLogoImage(
                        logoUrl = logoUrl,
                        contentDescription = "লোগো প্রিভিউ",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(2.dp, previewAccent, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appName.ifBlank { "অ্যাপের নাম" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "লাইভ ব্র্যান্ডিং ও থিম প্রিভিউ",
                            style = MaterialTheme.typography.labelSmall,
                            color = previewAccent
                        )
                    }
                }
            }

            OutlinedTextField(
                value = appName,
                onValueChange = { if (it.length <= 80) appName = it },
                label = { Text("অ্যাপের ভেতরে দেখানো নাম") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_branding_name_input")
            )

            OutlinedTextField(
                value = logoUrl,
                onValueChange = { if (it.length <= 400) logoUrl = it },
                label = { Text("লোগো ছবির HTTPS লিংক (ঐচ্ছিক)") },
                placeholder = { Text("https://example.com/logo.png") },
                supportingText = { Text("খালি রাখলে ডিফল্ট লোগো দেখাবে।") },
                isError = !logoValid,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_branding_logo_input")
            )

            Text(
                "থিমের রং প্রিসেট",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = themePreset == preset,
                        onClick = {
                            themePreset = preset
                            if (preset != ThemePreset.CUSTOM) {
                                primaryHex = preset.primaryHex
                                accentHex = preset.accentHex
                            }
                        },
                        leadingIcon = if (preset != ThemePreset.CUSTOM) {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColorOrNull(preset.primaryHex) ?: Color.Gray)
                                        .border(1.dp, parseHexColorOrNull(preset.accentHex) ?: Color.White, CircleShape)
                                )
                            }
                        } else null,
                        label = { Text(preset.labelBn) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = primaryHex,
                    onValueChange = {
                        primaryHex = it.take(7)
                        themePreset = ThemePreset.CUSTOM
                    },
                    label = { Text("প্রাইমারি (#RRGGBB)") },
                    isError = !primaryValid,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = accentHex,
                    onValueChange = {
                        accentHex = it.take(7)
                        themePreset = ThemePreset.CUSTOM
                    },
                    label = { Text("অ্যাকসেন্ট (#RRGGBB)") },
                    isError = !accentValid,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    onSaveBranding(
                        AppBrandingConfig(
                            appName = appName.trim(),
                            logoUrl = logoUrl.trim(),
                            themePreset = themePreset.name,
                            primaryColorHex = primaryHex.trim(),
                            accentColorHex = accentHex.trim()
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_branding_save_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ব্র্যান্ডিং ও থিম সংরক্ষণ করুন")
            }

            OutlinedButton(
                onClick = {
                    val def = ThemePreset.EMERALD_GOLD
                    appName = "Alamin এর কোরআন শরীফ"
                    logoUrl = ""
                    themePreset = def
                    primaryHex = def.primaryHex
                    accentHex = def.accentHex
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("ডিফল্টে ফিরিয়ে আনুন (তারপর সংরক্ষণ করুন)")
            }

            Spacer(modifier = Modifier.height(64.dp))
        }
    }
}
