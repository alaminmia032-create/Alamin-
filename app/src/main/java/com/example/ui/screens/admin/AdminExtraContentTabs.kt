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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CloudDuaItem
import com.example.data.model.QuizQuestionItem
import com.example.viewmodel.CloudUiState

@Composable
fun AdminDuasTab(
    state: CloudUiState<List<CloudDuaItem>>,
    onEdit: (CloudDuaItem) -> Unit,
    onDelete: (CloudDuaItem) -> Unit,
    onToggleActive: (CloudDuaItem, Boolean) -> Unit
) {
    when (state) {
        is CloudUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
        }
        is CloudUiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
        }
        is CloudUiState.Success -> {
            if (state.data.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "কোনো দোয়া নেই। নিচের + বাটনে ট্যাপ করে যাচাইকৃত সূত্রসহ দোয়া যোগ করুন।",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { dua ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (dua.active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dua.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(dua.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Switch(checked = dua.active, onCheckedChange = { onToggleActive(dua, it) })
                                }
                                if (dua.reference.isNotBlank()) {
                                    Text(
                                        "সূত্র: ${dua.reference}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    IconButton(onClick = { onEdit(dua) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDelete(dua) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
fun DuaEditorDialog(
    initial: CloudDuaItem?,
    defaultSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (CloudDuaItem) -> Unit
) {
    var category by remember(initial) { mutableStateOf(initial?.category ?: "সাধারণ") }
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var arabic by remember(initial) { mutableStateOf(initial?.arabic.orEmpty()) }
    var translit by remember(initial) { mutableStateOf(initial?.transliteration.orEmpty()) }
    var bn by remember(initial) { mutableStateOf(initial?.translationBn.orEmpty()) }
    var ref by remember(initial) { mutableStateOf(initial?.reference.orEmpty()) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "নতুন দোয়া যোগ করুন" else "দোয়া সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = category, onValueChange = { if (it.length <= 60) category = it }, label = { Text("বিভাগ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { if (it.length <= 120) title = it }, label = { Text("শিরোনাম") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_dua_title_input"))
                OutlinedTextField(value = arabic, onValueChange = { if (it.length <= 2000) arabic = it }, label = { Text("আরবি") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = translit, onValueChange = { if (it.length <= 1500) translit = it }, label = { Text("উচ্চারণ (ঐচ্ছিক)") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bn, onValueChange = { if (it.length <= 2000) bn = it }, label = { Text("বাংলা অর্থ") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ref, onValueChange = { if (it.length <= 300) ref = it }, label = { Text("সূত্র / রেফারেন্স") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ব্যবহারকারীদের দেখান")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CloudDuaItem(
                            id = initial?.id.orEmpty(),
                            category = category.trim().ifBlank { "সাধারণ" },
                            title = title.trim(),
                            arabic = arabic.trim(),
                            transliteration = translit.trim(),
                            translationBn = bn.trim(),
                            reference = ref.trim(),
                            active = active,
                            sortOrder = initial?.sortOrder ?: defaultSortOrder
                        )
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("admin_dua_save_button")
            ) { Text(stringResource(R.string.save)) }
        }
    )
}

@Composable
fun AdminQuizzesTab(
    state: CloudUiState<List<QuizQuestionItem>>,
    onEdit: (QuizQuestionItem) -> Unit,
    onDelete: (QuizQuestionItem) -> Unit,
    onToggleActive: (QuizQuestionItem, Boolean) -> Unit
) {
    when (state) {
        is CloudUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
        }
        is CloudUiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
        }
        is CloudUiState.Success -> {
            if (state.data.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "কোনো কুইজ প্রশ্ন নেই। নিচের + বাটনে ট্যাপ করে নতুন প্রশ্ন যোগ করুন।",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { q ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (q.active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            q.question,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(q.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Switch(checked = q.active, onCheckedChange = { onToggleActive(q, it) })
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    IconButton(onClick = { onEdit(q) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDelete(q) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
fun QuizEditorDialog(
    initial: QuizQuestionItem?,
    defaultSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (QuizQuestionItem) -> Unit
) {
    var category by remember(initial) { mutableStateOf(initial?.category ?: "সাধারণ") }
    var question by remember(initial) { mutableStateOf(initial?.question.orEmpty()) }
    var opt0 by remember(initial) { mutableStateOf(initial?.options?.getOrNull(0).orEmpty()) }
    var opt1 by remember(initial) { mutableStateOf(initial?.options?.getOrNull(1).orEmpty()) }
    var opt2 by remember(initial) { mutableStateOf(initial?.options?.getOrNull(2).orEmpty()) }
    var opt3 by remember(initial) { mutableStateOf(initial?.options?.getOrNull(3).orEmpty()) }
    var correctIdx by remember(initial) { mutableIntStateOf(initial?.correctIndex ?: 0) }
    var explanation by remember(initial) { mutableStateOf(initial?.explanation.orEmpty()) }
    var reference by remember(initial) { mutableStateOf(initial?.reference.orEmpty()) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

    val cleanOptions = listOf(opt0, opt1, opt2, opt3).map { it.trim() }.filter { it.isNotEmpty() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "নতুন কুইজ প্রশ্ন" else "কুইজ সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = category, onValueChange = { if (it.length <= 60) category = it }, label = { Text("বিভাগ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = question, onValueChange = { if (it.length <= 400) question = it }, label = { Text("প্রশ্ন") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth().testTag("admin_quiz_question_input"))
                OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("অপশন ১") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("অপশন ২") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("অপশন ৩ (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("অপশন ৪ (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (cleanOptions.size >= 2) {
                    Text("সঠিক উত্তর কোনটি?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cleanOptions.indices.forEach { idx ->
                            FilterChip(
                                selected = correctIdx.coerceIn(0, cleanOptions.lastIndex) == idx,
                                onClick = { correctIdx = idx },
                                label = { Text("${idx + 1}") }
                            )
                        }
                    }
                }

                OutlinedTextField(value = explanation, onValueChange = { if (it.length <= 1000) explanation = it }, label = { Text("ব্যাখ্যা (ঐচ্ছিক)") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reference, onValueChange = { if (it.length <= 300) reference = it }, label = { Text("সূত্র / রেফারেন্স") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ব্যবহারকারীদের দেখান")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        QuizQuestionItem(
                            id = initial?.id.orEmpty(),
                            category = category.trim().ifBlank { "সাধারণ" },
                            question = question.trim(),
                            options = cleanOptions,
                            correctIndex = correctIdx.coerceIn(0, cleanOptions.lastIndex),
                            explanation = explanation.trim(),
                            reference = reference.trim(),
                            active = active,
                            sortOrder = initial?.sortOrder ?: defaultSortOrder
                        )
                    )
                },
                enabled = question.isNotBlank() && cleanOptions.size >= 2,
                modifier = Modifier.testTag("admin_quiz_save_button")
            ) { Text(stringResource(R.string.save)) }
        }
    )
}
