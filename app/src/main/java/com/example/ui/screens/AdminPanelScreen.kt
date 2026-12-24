package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppBrandingConfig
import com.example.data.model.AppNotice
import com.example.data.model.AppReleaseInfoConfig
import com.example.data.model.CloudDuaItem
import com.example.data.model.FeedbackMessageItem
import com.example.data.model.HomeCardItem
import com.example.data.model.QariSource
import com.example.data.model.QariSourceType
import com.example.data.model.QuizQuestionItem
import com.example.ui.screens.admin.AdminBrandingTab
import com.example.ui.screens.admin.AdminCardsTab
import com.example.ui.screens.admin.AdminDuasTab
import com.example.ui.screens.admin.AdminFeedbackTab
import com.example.ui.screens.admin.AdminQuizzesTab
import com.example.ui.screens.admin.AdminReleaseTab
import com.example.ui.screens.admin.DuaEditorDialog
import com.example.ui.screens.admin.HomeCardEditorDialog
import com.example.ui.screens.admin.QuizEditorDialog
import com.example.viewmodel.CloudUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    brandingState: CloudUiState<AppBrandingConfig?>,
    fallbackBranding: AppBrandingConfig,
    homeCardsState: CloudUiState<List<HomeCardItem>>,
    noticesState: CloudUiState<List<AppNotice>>,
    cloudDuasState: CloudUiState<List<CloudDuaItem>>,
    quizzesState: CloudUiState<List<QuizQuestionItem>>,
    qariSourcesState: CloudUiState<List<QariSource>>,
    releaseInfoState: CloudUiState<AppReleaseInfoConfig?>,
    fallbackReleaseInfo: AppReleaseInfoConfig,
    feedbackMessagesState: CloudUiState<List<FeedbackMessageItem>>,
    onBack: () -> Unit,
    onSaveBranding: (AppBrandingConfig) -> Unit,
    onSaveHomeCard: (HomeCardItem) -> Unit,
    onDeleteHomeCard: (String) -> Unit,
    onSwapHomeCardOrder: (HomeCardItem, HomeCardItem) -> Unit,
    onSeedDefaultHomeCards: (List<HomeCardItem>) -> Unit,
    onSaveNotice: (id: String?, title: String, message: String, active: Boolean) -> Unit,
    onDeleteNotice: (id: String) -> Unit,
    onSaveDua: (CloudDuaItem) -> Unit,
    onDeleteDua: (String) -> Unit,
    onSaveQuiz: (QuizQuestionItem) -> Unit,
    onDeleteQuiz: (String) -> Unit,
    onSaveQari: (id: String?, name: String, audioPattern: String, type: QariSourceType, active: Boolean) -> Unit,
    onDeleteQari: (id: String) -> Unit,
    onSaveReleaseInfo: (AppReleaseInfoConfig) -> Unit,
    onDeleteFeedback: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingCard by remember { mutableStateOf<HomeCardItem?>(null) }
    var showCardDialog by remember { mutableStateOf(false) }

    var editingNotice by remember { mutableStateOf<AppNotice?>(null) }
    var showNoticeDialog by remember { mutableStateOf(false) }

    var editingDua by remember { mutableStateOf<CloudDuaItem?>(null) }
    var showDuaDialog by remember { mutableStateOf(false) }

    var editingQuiz by remember { mutableStateOf<QuizQuestionItem?>(null) }
    var showQuizDialog by remember { mutableStateOf(false) }

    var editingQari by remember { mutableStateOf<QariSource?>(null) }
    var showQariDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_panel_admin),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "অ্যাডমিন প্যানেল",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab in 1..5) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            1 -> { editingCard = null; showCardDialog = true }
                            2 -> { editingNotice = null; showNoticeDialog = true }
                            3 -> { editingDua = null; showDuaDialog = true }
                            4 -> { editingQuiz = null; showQuizDialog = true }
                            5 -> { editingQari = null; showQariDialog = true }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("admin_add_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "যোগ করুন"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "নিরাপত্তা নীতি: শুধু অ্যাডমিন UID লিখতে পারবে। কুরআনের আরবি/বাংলা টেক্সট পরিবর্তন বা অন্য ব্যবহারকারীর বুকমার্ক দেখা সম্ভব নয়।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("ব্র্যান্ডিং") },
                    icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_branding")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("হোম কার্ড") },
                    icon = { Icon(Icons.Rounded.DashboardCustomize, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_cards")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("নোটিশ") },
                    icon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_notices")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("দোয়া") },
                    icon = { Icon(Icons.Rounded.VolunteerActivism, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_duas")
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text("কুইজ") },
                    icon = { Icon(Icons.Rounded.Quiz, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_quizzes")
                )
                Tab(
                    selected = selectedTab == 5,
                    onClick = { selectedTab = 5 },
                    text = { Text("ক্বারী অডিও") },
                    icon = { Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_qaris")
                )
                Tab(
                    selected = selectedTab == 6,
                    onClick = { selectedTab = 6 },
                    text = { Text("শেয়ার ও আপডেট") },
                    icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_release")
                )
                Tab(
                    selected = selectedTab == 7,
                    onClick = { selectedTab = 7 },
                    text = { Text("ফিডব্যাক") },
                    icon = { Icon(Icons.Rounded.Feedback, contentDescription = null) },
                    modifier = Modifier.testTag("admin_tab_feedback")
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (selectedTab) {
                    0 -> AdminBrandingTab(
                        state = brandingState,
                        fallbackBranding = fallbackBranding,
                        onSaveBranding = onSaveBranding
                    )
                    1 -> AdminCardsTab(
                        state = homeCardsState,
                        onEdit = { editingCard = it; showCardDialog = true },
                        onDelete = { onDeleteHomeCard(it.id) },
                        onToggleEnabled = { card, enabled -> onSaveHomeCard(card.copy(enabled = enabled)) },
                        onSwapOrder = onSwapHomeCardOrder,
                        onSeedDefaults = onSeedDefaultHomeCards
                    )
                    2 -> AdminNoticesList(
                        state = noticesState,
                        onEdit = { editingNotice = it; showNoticeDialog = true },
                        onDelete = { onDeleteNotice(it.id) },
                        onToggleActive = { notice, active -> onSaveNotice(notice.id, notice.title, notice.message, active) }
                    )
                    3 -> AdminDuasTab(
                        state = cloudDuasState,
                        onEdit = { editingDua = it; showDuaDialog = true },
                        onDelete = { onDeleteDua(it.id) },
                        onToggleActive = { dua, active -> onSaveDua(dua.copy(active = active)) }
                    )
                    4 -> AdminQuizzesTab(
                        state = quizzesState,
                        onEdit = { editingQuiz = it; showQuizDialog = true },
                        onDelete = { onDeleteQuiz(it.id) },
                        onToggleActive = { q, active -> onSaveQuiz(q.copy(active = active)) }
                    )
                    5 -> AdminQariList(
                        state = qariSourcesState,
                        onEdit = { editingQari = it; showQariDialog = true },
                        onDelete = { onDeleteQari(it.id) },
                        onToggleActive = { qari, active ->
                            onSaveQari(qari.id, qari.name, qari.audioPattern, QariSourceType.fromRaw(qari.sourceType), active)
                        }
                    )
                    6 -> AdminReleaseTab(
                        state = releaseInfoState,
                        fallback = fallbackReleaseInfo,
                        onSave = onSaveReleaseInfo
                    )
                    7 -> AdminFeedbackTab(
                        state = feedbackMessagesState,
                        onDelete = { onDeleteFeedback(it.id) }
                    )
                }
            }
        }
    }

    if (showCardDialog) {
        val nextOrder = (homeCardsState as? CloudUiState.Success)?.data?.size ?: 0
        HomeCardEditorDialog(
            initial = editingCard,
            defaultSortOrder = nextOrder,
            onDismiss = { showCardDialog = false },
            onSave = {
                onSaveHomeCard(it)
                showCardDialog = false
            }
        )
    }

    if (showNoticeDialog) {
        NoticeEditorDialog(
            initial = editingNotice,
            onDismiss = { showNoticeDialog = false },
            onSave = { title, message, active ->
                onSaveNotice(editingNotice?.id, title, message, active)
                showNoticeDialog = false
            }
        )
    }

    if (showDuaDialog) {
        val nextOrder = (cloudDuasState as? CloudUiState.Success)?.data?.size ?: 0
        DuaEditorDialog(
            initial = editingDua,
            defaultSortOrder = nextOrder,
            onDismiss = { showDuaDialog = false },
            onSave = {
                onSaveDua(it)
                showDuaDialog = false
            }
        )
    }

    if (showQuizDialog) {
        val nextOrder = (quizzesState as? CloudUiState.Success)?.data?.size ?: 0
        QuizEditorDialog(
            initial = editingQuiz,
            defaultSortOrder = nextOrder,
            onDismiss = { showQuizDialog = false },
            onSave = {
                onSaveQuiz(it)
                showQuizDialog = false
            }
        )
    }

    if (showQariDialog) {
        QariEditorDialog(
            initial = editingQari,
            onDismiss = { showQariDialog = false },
            onSave = { name, pattern, type, active ->
                onSaveQari(editingQari?.id, name, pattern, type, active)
                showQariDialog = false
            }
        )
    }
}

@Composable
private fun AdminNoticesList(
    state: CloudUiState<List<AppNotice>>,
    onEdit: (AppNotice) -> Unit,
    onDelete: (AppNotice) -> Unit,
    onToggleActive: (AppNotice, Boolean) -> Unit
) {
    when (state) {
        is CloudUiState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary) }

        is CloudUiState.Error -> Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
        }

        is CloudUiState.Success -> {
            if (state.data.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "কোনো নোটিশ নেই। নিচের + বাটনে ট্যাপ করে নতুন নোটিশ যোগ করুন।",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { notice ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (notice.active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = notice.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (notice.active) "সক্রিয়" else "লুকানো",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (notice.active) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = notice.active,
                                        onCheckedChange = { onToggleActive(notice, it) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = notice.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { onEdit(notice) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "সম্পাদনা",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDelete(notice) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.delete),
                                            tint = MaterialTheme.colorScheme.error
                                        )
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
private fun AdminQariList(
    state: CloudUiState<List<QariSource>>,
    onEdit: (QariSource) -> Unit,
    onDelete: (QariSource) -> Unit,
    onToggleActive: (QariSource, Boolean) -> Unit
) {
    when (state) {
        is CloudUiState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary) }

        is CloudUiState.Error -> Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
        }

        is CloudUiState.Success -> {
            if (state.data.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "কোনো অতিরিক্ত ক্বারী অডিও নেই। নিচের + বাটনে ট্যাপ করে যোগ করুন।",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { qari ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (qari.active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = qari.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = QariSourceType.fromRaw(qari.sourceType).labelBn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Switch(
                                        checked = qari.active,
                                        onCheckedChange = { onToggleActive(qari, it) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = qari.audioPattern,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { onEdit(qari) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "সম্পাদনা",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDelete(qari) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.delete),
                                            tint = MaterialTheme.colorScheme.error
                                        )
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
private fun NoticeEditorDialog(
    initial: AppNotice?,
    onDismiss: () -> Unit,
    onSave: (title: String, message: String, active: Boolean) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var message by remember(initial) { mutableStateOf(initial?.message.orEmpty()) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "নতুন নোটিশ যোগ করুন" else "নোটিশ সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("শিরোনাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_notice_title_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 1000) message = it },
                    label = { Text("নোটিশের বিবরণ") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_notice_message_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ব্যবহারকারীদের দেখান")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, message, active) },
                enabled = title.isNotBlank() && message.isNotBlank(),
                modifier = Modifier.testTag("admin_notice_save_button")
            ) {
                Text(stringResource(R.string.save))
            }
        }
    )
}

@Composable
private fun QariEditorDialog(
    initial: QariSource?,
    onDismiss: () -> Unit,
    onSave: (name: String, pattern: String, type: QariSourceType, active: Boolean) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var pattern by remember(initial) { mutableStateOf(initial?.audioPattern.orEmpty()) }
    var sourceType by remember(initial) {
        mutableStateOf(QariSourceType.fromRaw(initial?.sourceType.orEmpty()))
    }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

    val isValidHttps = pattern.trim().startsWith("https://") && pattern.trim().length in 8..300

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "নতুন ক্বারী অডিও যোগ করুন" else "ক্বারী অডিও সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 120) name = it },
                    label = { Text("ক্বারীর নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_qari_name_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QariSourceType.entries.forEach { type ->
                        FilterChip(
                            selected = sourceType == type,
                            onClick = { sourceType = type },
                            label = {
                                Text(
                                    if (type == QariSourceType.EDITION_API) "Edition API"
                                    else "MP3 প্যাটার্ন"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { if (it.length <= 300) pattern = it },
                    label = { Text("HTTPS অডিও লিংক") },
                    placeholder = {
                        Text(
                            if (sourceType == QariSourceType.EDITION_API)
                                "https://api.alquran.cloud/v1/surah/{surah}/ar.alafasy"
                            else
                                "https://example.com/{surah3}{ayah3}.mp3"
                        )
                    },
                    supportingText = { Text("শুধুমাত্র https:// লিংক অনুমোদিত।") },
                    isError = pattern.isNotBlank() && !isValidHttps,
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_qari_pattern_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ব্যবহারকারীদের জন্য চালু")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, pattern, sourceType, active) },
                enabled = name.isNotBlank() && isValidHttps,
                modifier = Modifier.testTag("admin_qari_save_button")
            ) {
                Text(stringResource(R.string.save))
            }
        }
    )
}
