package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DuaZikrItem
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuaZikrScreen(
    items: List<DuaZikrItem>,
    sourceLabel: String,
    isAdmin: Boolean = false,
    onBack: () -> Unit,
    onImportJsonClick: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("সব") }

    val categories = remember(items) {
        listOf("সব") + items.map { it.category }.distinct()
    }
    val filtered = remember(items, selectedCategory, search) {
        val q = search.trim()
        items.filter { item ->
            val catOk = selectedCategory == "সব" || item.category == selectedCategory
            val qOk = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.translationBn.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.reference.contains(q, ignoreCase = true)
            catOk && qOk
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dua_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                title = {
                    Column {
                        Text("দোয়া ও যিকির", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (sourceLabel.isNotBlank()) {
                            Text("উৎস: $sourceLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                },
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = onImportJsonClick, modifier = Modifier.testTag("dua_import_button")) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = "যাচাইকৃত JSON ইম্পোর্ট")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            if (items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("যাচাইকৃত দোয়া ও যিকিরের উৎস প্রয়োজন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(
                                "আপনার নির্দেশনা অনুযায়ী এখানে নিজে থেকে কোনো দোয়া, যিকির বা হাদিস লেখা হয়নি। অনুগ্রহ করে বিভাগ ও সূত্রসহ যাচাইকৃত JSON ফাইল ইম্পোর্ট করুন অথবা নির্ভরযোগ্য API/ফাইল দিন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "ফরম্যাট: [{\"category\":\"সকাল-সন্ধ্যা\",\"title\":\"...\",\"arabic\":\"...\",\"translationBn\":\"...\",\"reference\":\"...\"}]",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center
                            )
                            if (isAdmin) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onImportJsonClick,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dua_import_empty_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("যাচাইকৃত JSON ইম্পোর্ট করুন")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "dua_search") {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("দোয়া, যিকির বা সূত্র খুঁজুন") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("dua_search_input")
                        )
                    }
                    item(key = "dua_categories") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories, key = { it }) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { dua ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dua.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        if (dua.title.isNotBlank()) {
                                            Text(dua.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    IconButton(onClick = {
                                        val shareText = buildString {
                                            if (dua.title.isNotBlank()) appendLine(dua.title)
                                            if (dua.arabic.isNotBlank()) {
                                                appendLine()
                                                appendLine(dua.arabic)
                                            }
                                            if (dua.translationBn.isNotBlank()) {
                                                appendLine()
                                                appendLine(dua.translationBn)
                                            }
                                            if (dua.reference.isNotBlank()) {
                                                appendLine()
                                                append("সূত্র: ${dua.reference}")
                                            }
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, dua.title.ifBlank { "দোয়া" }))
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "শেয়ার")
                                    }
                                }
                                if (dua.arabic.isNotBlank()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = dua.arabic,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 24.sp,
                                            lineHeight = 38.sp,
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.Start
                                        )
                                    }
                                }
                                if (dua.transliteration.isNotBlank()) {
                                    Text(dua.transliteration, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (dua.translationBn.isNotBlank()) {
                                    Text(dua.translationBn, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (dua.reference.isNotBlank()) {
                                    Text(
                                        text = "সূত্র: ${dua.reference}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
