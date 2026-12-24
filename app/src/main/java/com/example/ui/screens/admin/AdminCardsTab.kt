package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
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
import com.example.data.model.BuiltinCardTarget
import com.example.data.model.HOME_ICON_KEYS
import com.example.data.model.HomeCardItem
import com.example.data.model.HomeCardType
import com.example.data.model.toBengaliDigits
import com.example.ui.components.HomeCardIcon
import com.example.viewmodel.CloudUiState

@Composable
fun AdminCardsTab(
    state: CloudUiState<List<HomeCardItem>>,
    onEdit: (HomeCardItem) -> Unit,
    onDelete: (HomeCardItem) -> Unit,
    onToggleEnabled: (HomeCardItem, Boolean) -> Unit,
    onSwapOrder: (HomeCardItem, HomeCardItem) -> Unit,
    onSeedDefaults: (List<HomeCardItem>) -> Unit
) {
    when (state) {
        is CloudUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
        }
        is CloudUiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
        }
        is CloudUiState.Success -> {
            val cards = state.data.sortedBy { it.sortOrder }
            if (cards.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "এখনো Firestore-এ কোনো হোম কার্ড নেই।",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "নিচের বাটনে ট্যাপ করে ডিফল্ট কার্ডগুলো যুক্ত করুন অথবা + বাটনে নতুন কার্ড বানান।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onSeedDefaults(cards) },
                        modifier = Modifier.testTag("admin_seed_home_cards_button")
                    ) {
                        Text("ডিফল্ট হোম কার্ড যুক্ত করুন")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(cards, key = { _, it -> it.id }) { idx, card ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (card.enabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    HomeCardIcon(
                                        iconKey = card.iconKey,
                                        iconUrl = card.iconUrl,
                                        contentDescription = card.title,
                                        size = 44.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            card.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                        )
                                        Text(
                                            "${HomeCardType.fromRaw(card.cardType).labelBn} • ক্রম: ${toBengaliDigits(card.sortOrder + 1)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Switch(
                                        checked = card.enabled,
                                        onCheckedChange = { onToggleEnabled(card, it) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { onSwapOrder(card, cards[idx - 1]) },
                                        enabled = idx > 0
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে তুলুন")
                                    }
                                    IconButton(
                                        onClick = { onSwapOrder(card, cards[idx + 1]) },
                                        enabled = idx < cards.lastIndex
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নামান")
                                    }
                                    IconButton(onClick = { onEdit(card) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDelete(card) }) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeCardEditorDialog(
    initial: HomeCardItem?,
    defaultSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (HomeCardItem) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember(initial) { mutableStateOf(initial?.subtitle.orEmpty()) }
    var iconKey by remember(initial) { mutableStateOf(initial?.iconKey ?: "article") }
    var iconUrl by remember(initial) { mutableStateOf(initial?.iconUrl.orEmpty()) }
    var sortOrder by remember(initial) { mutableIntStateOf(initial?.sortOrder ?: defaultSortOrder) }
    var enabled by remember(initial) { mutableStateOf(initial?.enabled ?: true) }
    var cardType by remember(initial) { mutableStateOf(HomeCardType.fromRaw(initial?.cardType.orEmpty())) }
    var actionTarget by remember(initial) {
        mutableStateOf(
            initial?.actionTarget?.ifBlank {
                if (cardType == HomeCardType.BUILTIN) BuiltinCardTarget.PRAYER_TIMES.name else ""
            } ?: BuiltinCardTarget.PRAYER_TIMES.name
        )
    }
    var pageContent by remember(initial) { mutableStateOf(initial?.pageContent.orEmpty()) }

    val iconUrlOk = iconUrl.isBlank() || (iconUrl.trim().startsWith("https://") && iconUrl.trim().length <= 400)
    val targetOk = when (cardType) {
        HomeCardType.WEB_LINK -> actionTarget.trim().startsWith("https://") && actionTarget.trim().length in 8..400
        HomeCardType.BUILTIN -> BuiltinCardTarget.fromRaw(actionTarget) != null
        HomeCardType.TEXT_PAGE -> true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "নতুন হোম কার্ড যোগ করুন" else "হোম কার্ড সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("কার্ডের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_card_title_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { if (it.length <= 160) subtitle = it },
                    label = { Text("উপশিরোনাম (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("কার্ডের ধরন", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HomeCardType.entries.forEach { t ->
                        FilterChip(
                            selected = cardType == t,
                            onClick = {
                                cardType = t
                                if (t == HomeCardType.BUILTIN && BuiltinCardTarget.fromRaw(actionTarget) == null) {
                                    actionTarget = BuiltinCardTarget.PRAYER_TIMES.name
                                } else if (t != HomeCardType.BUILTIN && BuiltinCardTarget.fromRaw(actionTarget) != null) {
                                    actionTarget = ""
                                }
                            },
                            label = { Text(t.labelBn) }
                        )
                    }
                }

                when (cardType) {
                    HomeCardType.BUILTIN -> {
                        Text("কোন পেজ খুলবে", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BuiltinCardTarget.entries.forEach { target ->
                                FilterChip(
                                    selected = actionTarget == target.name,
                                    onClick = { actionTarget = target.name },
                                    label = { Text(target.labelBn) }
                                )
                            }
                        }
                    }
                    HomeCardType.TEXT_PAGE -> {
                        OutlinedTextField(
                            value = pageContent,
                            onValueChange = { if (it.length <= 8000) pageContent = it },
                            label = { Text("পাতার লেখা") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HomeCardType.WEB_LINK -> {
                        OutlinedTextField(
                            value = actionTarget,
                            onValueChange = { if (it.length <= 400) actionTarget = it },
                            label = { Text("ওয়েব লিংক (HTTPS)") },
                            placeholder = { Text("https://example.com") },
                            isError = actionTarget.isNotBlank() && !targetOk,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text("আইকন বেছে নিন", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HOME_ICON_KEYS.forEach { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = iconUrl,
                    onValueChange = { if (it.length <= 400) iconUrl = it },
                    label = { Text("কাস্টম আইকন ছবির HTTPS লিংক (ঐচ্ছিক)") },
                    isError = !iconUrlOk,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ক্রম: ${toBengaliDigits(sortOrder)}")
                    Row {
                        TextButton(onClick = { if (sortOrder > 0) sortOrder -= 1 }) { Text("−") }
                        TextButton(onClick = { if (sortOrder < 999) sortOrder += 1 }) { Text("+") }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("হোম স্ক্রিনে দেখান")
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        HomeCardItem(
                            id = initial?.id.orEmpty(),
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            iconKey = iconKey,
                            iconUrl = iconUrl.trim(),
                            sortOrder = sortOrder,
                            enabled = enabled,
                            cardType = cardType.name,
                            actionTarget = actionTarget.trim(),
                            pageContent = pageContent.trim()
                        )
                    )
                },
                enabled = title.isNotBlank() && iconUrlOk && targetOk,
                modifier = Modifier.testTag("admin_card_save_button")
            ) {
                Text(stringResource(R.string.save))
            }
        }
    )
}
