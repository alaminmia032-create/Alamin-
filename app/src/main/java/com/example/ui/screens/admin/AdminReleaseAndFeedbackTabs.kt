package com.example.ui.screens.admin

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppReleaseInfoConfig
import com.example.data.model.FeedbackCategory
import com.example.data.model.FeedbackMessageItem
import com.example.data.model.toBengaliDigits
import com.example.viewmodel.CloudUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminReleaseTab(
    state: CloudUiState<AppReleaseInfoConfig?>,
    fallback: AppReleaseInfoConfig,
    onSave: (AppReleaseInfoConfig) -> Unit
) {
    val active = (state as? CloudUiState.Success)?.data ?: fallback

    var shareUrl by remember(active) { mutableStateOf(active.shareUrl) }
    var shareMessage by remember(active) { mutableStateOf(active.shareMessage) }
    var updateEnabled by remember(active) { mutableStateOf(active.updateEnabled) }
    var latestVersionCodeText by remember(active) { mutableStateOf(active.latestVersionCode.toString()) }
    var latestVersionName by remember(active) { mutableStateOf(active.latestVersionName) }
    var updateMessage by remember(active) { mutableStateOf(active.updateMessage) }
    var downloadUrl by remember(active) { mutableStateOf(active.downloadUrl) }
    var contactEmail by remember(active) { mutableStateOf(active.contactEmail) }

    val shareValid = shareUrl.isBlank() || (shareUrl.trim().startsWith("https://") && shareUrl.trim().length <= 400)
    val parsedCode = latestVersionCodeText.trim().toIntOrNull()
    val codeValid = parsedCode != null && parsedCode in 1..1_000_000
    val downloadValid = if (updateEnabled) {
        downloadUrl.trim().startsWith("https://") && downloadUrl.trim().length in 8..400
    } else {
        downloadUrl.isBlank() || (downloadUrl.trim().startsWith("https://") && downloadUrl.trim().length <= 400)
    }
    val emailValid = AppReleaseInfoConfig.isValidOptionalEmail(contactEmail)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state is CloudUiState.Loading) {
            Box(modifier = Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
            }
        }
        if (state is CloudUiState.Error) {
            Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("অ্যাপ শেয়ার সেটিংস", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = shareUrl,
                    onValueChange = { if (it.length <= 400) shareUrl = it },
                    label = { Text("শেয়ার লিংক (HTTPS)") },
                    placeholder = { Text("https://example.com/app") },
                    isError = !shareValid,
                    supportingText = { Text("খালি অথবা https:// দিয়ে শুরু হতে হবে।") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_share_url_input")
                )
                OutlinedTextField(
                    value = shareMessage,
                    onValueChange = { if (it.length <= 300) shareMessage = it },
                    label = { Text("শেয়ার বার্তা (ঐচ্ছিক)") },
                    minLines = 2,
                    maxLines = 4,
                    supportingText = { Text("${toBengaliDigits(shareMessage.length)}/৩০০") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_share_message_input")
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("আপডেট নোটিশ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "বর্তমান অ্যাপ versionCode: ${toBengaliDigits(BuildConfig.VERSION_CODE)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = updateEnabled,
                        onCheckedChange = { updateEnabled = it },
                        modifier = Modifier.testTag("admin_update_enabled_switch")
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = latestVersionCodeText,
                        onValueChange = { latestVersionCodeText = it.filter { ch -> ch.isDigit() }.take(7) },
                        label = { Text("সর্বশেষ versionCode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = !codeValid,
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("admin_latest_version_code_input")
                    )
                    OutlinedTextField(
                        value = latestVersionName,
                        onValueChange = { if (it.length <= 40) latestVersionName = it },
                        label = { Text("ভার্সনের নাম") },
                        placeholder = { Text("1.1") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("admin_latest_version_name_input")
                    )
                }

                OutlinedTextField(
                    value = downloadUrl,
                    onValueChange = { if (it.length <= 400) downloadUrl = it },
                    label = { Text("আপডেট ডাউনলোড লিংক (HTTPS)") },
                    placeholder = { Text("https://example.com/app-release.apk") },
                    isError = !downloadValid,
                    supportingText = { Text("আপডেট নোটিশ চালু থাকলে https:// লিংক আবশ্যক।") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_update_download_url_input")
                )

                OutlinedTextField(
                    value = updateMessage,
                    onValueChange = { if (it.length <= 600) updateMessage = it },
                    label = { Text("নতুন কী আছে (আপডেট বার্তা)") },
                    minLines = 2,
                    maxLines = 5,
                    supportingText = { Text("${toBengaliDigits(updateMessage.length)}/৬০০") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_update_message_input")
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("প্রাইভেসি পলিসি যোগাযোগের ইমেইল", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { if (it.length <= 120) contactEmail = it },
                    label = { Text("যোগাযোগের ইমেইল (ঐচ্ছিক)") },
                    placeholder = { Text("your-email@example.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = !emailValid,
                    supportingText = { Text("ডেটা মোছার অনুরোধ ও সহায়তার জন্য প্রাইভেসি পাতায় দেখানো হবে।") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_contact_email_input")
                )
            }
        }

        Button(
            onClick = {
                onSave(
                    AppReleaseInfoConfig(
                        shareUrl = shareUrl.trim(),
                        shareMessage = shareMessage.trim(),
                        updateEnabled = updateEnabled,
                        latestVersionCode = parsedCode ?: 1,
                        latestVersionName = latestVersionName.trim(),
                        updateMessage = updateMessage.trim(),
                        downloadUrl = downloadUrl.trim(),
                        contactEmail = contactEmail.trim()
                    )
                )
            },
            enabled = shareValid && codeValid && downloadValid && emailValid,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_release_save_button")
        ) {
            Text(stringResource(R.string.save))
        }

        Spacer(modifier = Modifier.height(64.dp))
    }
}

@Composable
fun AdminFeedbackTab(
    state: CloudUiState<List<FeedbackMessageItem>>,
    onDelete: (FeedbackMessageItem) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    when (state) {
        is CloudUiState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary) }

        is CloudUiState.Error -> Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
        }

        is CloudUiState.Success -> {
            if (state.data.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "এখনো কোনো ফিডব্যাক আসেনি।",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { item ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = FeedbackCategory.fromRaw(item.category).labelBn +
                                                if (item.subject.isNotBlank()) " • ${item.subject}" else "",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val timeStr = item.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "এখনই"
                                        Text(
                                            text = "v${item.appVersionName} (কোড ${toBengaliDigits(item.appVersionCode)}) • $timeStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDelete(item) },
                                        modifier = Modifier.testTag("admin_delete_feedback_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.delete),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Text(
                                    text = item.message,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "UID: ${item.userId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}
