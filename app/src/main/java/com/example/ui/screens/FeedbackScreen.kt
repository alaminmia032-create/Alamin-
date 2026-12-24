package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.FeedbackCategory
import com.example.data.model.toBengaliDigits
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackScreen(
    isSignedIn: Boolean,
    lastSentMillis: Long,
    onSignInClick: () -> Unit,
    onSubmitFeedback: (
        category: FeedbackCategory,
        subject: String,
        message: String,
        onComplete: (Boolean) -> Unit
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var category by remember { mutableStateOf(FeedbackCategory.SUGGESTION) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val cooldownMs = 60_000L
    val remainingSec = (((lastSentMillis + cooldownMs) - nowMillis).coerceAtLeast(0L) + 999L) / 1000L

    LaunchedEffect(lastSentMillis, remainingSec > 0) {
        if (remainingSec > 0) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val trimmedMsgLen = message.trim().length
    val isValid = trimmedMsgLen in 10..800 && subject.trim().length <= 80 && remainingSec == 0L && !isSending

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("feedback_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                title = {
                    Text(
                        text = "ফিডব্যাক ও পরামর্শ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "আপনার পাঠানো ভুল বা পরামর্শ গোপনীয়ভাবে জমা হয়—শুধুমাত্র অ্যাডমিন দেখতে ও মুছতে পারবেন। স্প্যাম ঠেকাতে প্রতি ৬০ সেকেন্ডে একবার পাঠানো যাবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (!isSignedIn) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ফিডব্যাক পাঠাতে Google লগইন প্রয়োজন",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ভুয়া বার্তা ও স্প্যাম প্রতিরোধের জন্য ফিডব্যাক পাঠানোর আগে Google অ্যাকাউন্ট দিয়ে লগইন করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onSignInClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("feedback_sign_in_button")
                            ) {
                                Text(stringResource(R.string.sign_in_google))
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "ধরন নির্বাচন করুন",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FeedbackCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat.labelBn, maxLines = 1) },
                                        modifier = Modifier.testTag("feedback_cat_${cat.name.lowercase()}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = subject,
                                onValueChange = { if (it.length <= 80) subject = it },
                                label = { Text("বিষয় (ঐচ্ছিক)") },
                                singleLine = true,
                                supportingText = { Text("${toBengaliDigits(subject.length)}/৮০") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feedback_subject_input")
                            )

                            OutlinedTextField(
                                value = message,
                                onValueChange = { if (it.length <= 800) message = it },
                                label = { Text("বিস্তারিত লিখুন *") },
                                placeholder = { Text("কোথায় সমস্যা হয়েছে বা কী উন্নতি চান তা লিখুন...") },
                                minLines = 4,
                                maxLines = 8,
                                isError = message.isNotEmpty() && trimmedMsgLen < 10,
                                supportingText = {
                                    Text(
                                        if (message.isNotEmpty() && trimmedMsgLen < 10)
                                            "কমপক্ষে ১০ অক্ষর লিখুন (${toBengaliDigits(trimmedMsgLen)}/৮০০)"
                                        else
                                            "${toBengaliDigits(trimmedMsgLen)}/৮০০ অক্ষর"
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feedback_message_input")
                            )

                            Text(
                                text = "অ্যাপ ভার্সন: v${BuildConfig.VERSION_NAME} (কোড ${toBengaliDigits(BuildConfig.VERSION_CODE)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (remainingSec > 0L) {
                                Text(
                                    text = "পরবর্তী ফিডব্যাক পাঠাতে ${toBengaliDigits(remainingSec.toInt())} সেকেন্ড অপেক্ষা করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = {
                                    isSending = true
                                    onSubmitFeedback(category, subject, message) { ok ->
                                        isSending = false
                                        if (ok) {
                                            subject = ""
                                            message = ""
                                            nowMillis = System.currentTimeMillis()
                                        }
                                    }
                                },
                                enabled = isValid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("feedback_submit_button")
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("ফিডব্যাক পাঠান")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
