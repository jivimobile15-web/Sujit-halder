package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.FileHelper
import com.example.data.model.AppScreen
import com.example.data.model.AttachmentMeta
import com.example.data.model.Homework
import com.example.data.model.HomeworkSubmission
import com.example.data.model.PendingAttachment
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolSubject
import com.example.data.model.SubmissionStatus
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyHomeworkState
import com.example.ui.components.HomeworkItemCard
import com.example.ui.components.QuickActionTile
import com.example.ui.components.SchoolBrandHeaderCard
import com.example.ui.components.SchoolTopBar
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.SectionCard
import com.example.ui.theme.SchoolTheme
import com.example.viewmodel.HomeworkReportData
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherDashboardScreen(
    config: SchoolConfig,
    session: UserSession,
    homeworksState: UiState<List<Homework>>,
    unreadNotificationCount: Int,
    onNavigate: (AppScreen) -> Unit,
    onOpenHomework: (Homework) -> Unit,
    onOpenReport: (Homework) -> Unit,
    onSwitchAccount: () -> Unit
) {
    val semanticColors = SchoolTheme.colors
    val recentHomeworks = remember(homeworksState) {
        (homeworksState as? UiState.Success)?.data?.take(6).orEmpty()
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = config.schoolName,
                subtitle = "Teacher Portal • ${session.displayName}",
                config = config,
                unreadNotificationCount = unreadNotificationCount,
                onNotificationClick = { onNavigate(AppScreen.Notifications) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigate(AppScreen.AddHomework) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_homework")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Homework")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item {
                SchoolBrandHeaderCard(
                    config = config,
                    badgeText = "👨‍🏫 Teacher ID: ${session.teacherCode ?: session.profileId}",
                    greetingText = session.displayName,
                    detailText = "Classes: ${session.assignedClasses.joinToString(", ").ifBlank { "None assigned" }}"
                )
            }

            item {
                SectionCard(title = "Assigned Classes & Subjects") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        session.assignedClasses.forEach { cls ->
                            Surface(color = semanticColors.infoContainer, shape = MaterialTheme.shapes.small) {
                                Text(
                                    cls,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semanticColors.onInfoContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        session.assignedSubjects.forEach { subj ->
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                                Text(
                                    subj,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = "Add Homework",
                        subtitle = "নতুন হোমওয়ার্ক দিন",
                        icon = Icons.Default.Add,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onNavigate(AppScreen.AddHomework) },
                        testTag = "tile_add_homework",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Homework History",
                        subtitle = "তালিকা ও রিপোর্ট",
                        icon = Icons.Default.History,
                        containerColor = semanticColors.infoContainer,
                        iconTint = semanticColors.onInfoContainer,
                        onClick = { onNavigate(AppScreen.TeacherHomeworkHistory) },
                        testTag = "tile_teacher_history",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Recent Published Homework",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    TextButton(onClick = { onNavigate(AppScreen.TeacherHomeworkHistory) }) {
                        Text("See All", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            when (homeworksState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(homeworksState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (recentHomeworks.isEmpty()) {
                        item(key = "empty_teacher_recent") {
                            EmptyHomeworkState(
                                title = "No homework published yet",
                                subtitle = "নীচের + বোতামে ক্লিক করে আজকের হোমওয়ার্ক প্রকাশ করুন।"
                            )
                        }
                    } else {
                        items(recentHomeworks, key = { it.id }, contentType = { "teacher_hw_card" }) { hw ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HomeworkItemCard(
                                    homework = hw,
                                    showClassBadge = true,
                                    onClick = { onOpenHomework(hw) }
                                )
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { onOpenReport(hw) }) {
                                        Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("View & Submissions", fontWeight = FontWeight.SemiBold)
                                    }
                                    TextButton(onClick = { onNavigate(AppScreen.EditHomework(hw.id)) }) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSwitchAccount,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_switch_account")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch Account / Portal Logout", fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(64.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeworkEditorScreen(
    config: SchoolConfig,
    session: UserSession,
    classes: List<SchoolClass>,
    subjects: List<SchoolSubject>,
    editingHomework: Homework?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
        title: String,
        description: String,
        className: String,
        sectionName: String,
        subjectName: String,
        dateKey: String,
        existingMetas: List<AttachmentMeta>,
        newAttachments: List<PendingAttachment>
    ) -> Unit,
    onError: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayKey = remember { DateUtils.todayKey() }
    val tomorrowKey = remember { DateUtils.offsetDateKey(1) }

    val availableClasses = remember(classes, session) {
        if (session.userRole == UserRole.ADMIN) {
            classes.map { it.name }
        } else {
            val allowed = session.assignedClasses.toSet()
            classes.map { it.name }.filter { it in allowed }.ifEmpty { session.assignedClasses }
        }
    }

    var selectedClass by remember(editingHomework?.id, availableClasses) {
        mutableStateOf(editingHomework?.className ?: availableClasses.firstOrNull().orEmpty())
    }
    val sectionsForClass = remember(classes, selectedClass) {
        classes.firstOrNull { it.name == selectedClass }?.sections?.ifEmpty { listOf("A") } ?: listOf("A", "B")
    }
    var selectedSection by remember(editingHomework?.id, sectionsForClass) {
        mutableStateOf(
            editingHomework?.sectionName?.takeIf { it in sectionsForClass }
                ?: sectionsForClass.firstOrNull()
                ?: "A"
        )
    }

    val availableSubjects = remember(subjects, selectedClass, session) {
        val classSubjects = subjects.filter { it.className == selectedClass }.map { it.name }
        if (session.userRole == UserRole.ADMIN) {
            classSubjects.ifEmpty { listOf("Bengali", "English", "Mathematics", "Science") }
        } else {
            val assigned = session.assignedSubjects.toSet()
            classSubjects.filter { it in assigned }.ifEmpty { session.assignedSubjects }
        }
    }
    var selectedSubject by remember(editingHomework?.id, availableSubjects) {
        mutableStateOf(
            editingHomework?.subjectName?.takeIf { it in availableSubjects }
                ?: availableSubjects.firstOrNull().orEmpty()
        )
    }

    var dateKey by remember(editingHomework?.id) {
        mutableStateOf(editingHomework?.dateKey ?: todayKey)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var title by remember(editingHomework?.id) { mutableStateOf(editingHomework?.title ?: "") }
    var description by remember(editingHomework?.id) { mutableStateOf(editingHomework?.description ?: "") }
    var existingMetas by remember(editingHomework?.id) {
        mutableStateOf(editingHomework?.attachmentMetas ?: emptyList())
    }
    var newAttachments by remember { mutableStateOf<List<PendingAttachment>>(emptyList()) }
    var isPickingFile by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isPickingFile = true
                FileHelper.readAttachmentFromUriAsync(context, uri)
                    .onSuccess { att -> newAttachments = (newAttachments + att).take(5) }
                    .onFailure { onError(it.localizedMessage ?: "Failed to attach image") }
                isPickingFile = false
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isPickingFile = true
                FileHelper.readAttachmentFromUriAsync(context, uri)
                    .onSuccess { att -> newAttachments = (newAttachments + att).take(5) }
                    .onFailure { onError(it.localizedMessage ?: "Failed to attach file") }
                isPickingFile = false
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toMillis(dateKey))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateKey = DateUtils.toDateKey(it) }
                    showDatePicker = false
                }) { Text("Select", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = if (editingHomework == null) "Add Homework • নতুন হোমওয়ার্ক" else "Edit Homework",
                subtitle = config.schoolName,
                config = config,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (availableClasses.isEmpty() || availableSubjects.isEmpty()) {
                SectionCard(title = "Assignment Notice") {
                    Text(
                        "No classes or subjects are currently assigned to your account. Please ask School Admin to assign classes and subjects.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                SectionCard(title = "1. Select Class, Section & Subject") {
                    ChipSelectorRow(
                        label = "Class (শ্রেণী)",
                        options = availableClasses,
                        selectedOption = selectedClass,
                        onSelect = { selectedClass = it }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ChipSelectorRow(
                        label = "Section (বিভাগ)",
                        options = sectionsForClass,
                        selectedOption = selectedSection,
                        onSelect = { selectedSection = it }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ChipSelectorRow(
                        label = "Subject (বিষয়)",
                        options = availableSubjects,
                        selectedOption = selectedSubject,
                        onSelect = { selectedSubject = it }
                    )
                }

                SectionCard(title = "2. Homework Date (তারিখ)") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = dateKey == todayKey,
                            onClick = { dateKey = todayKey },
                            label = { Text("Today", fontWeight = FontWeight.Medium) }
                        )
                        FilterChip(
                            selected = dateKey == tomorrowKey,
                            onClick = { dateKey = tomorrowKey },
                            label = { Text("Tomorrow", fontWeight = FontWeight.Medium) }
                        )
                        OutlinedButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(DateUtils.formatShort(dateKey), fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }

                SectionCard(title = "3. Write Homework") {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Homework Title / Chapter *") },
                        placeholder = { Text("e.g. Exercise 6.2 or Learn letters অ–ঔ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("hw_title_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Homework Instructions *") },
                        placeholder = { Text("Write clear instructions for students and parents...") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("hw_desc_input")
                    )
                }

                SectionCard(title = "4. Attachments (JPG/PNG, PDF, DOC/DOCX)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !isPickingFile && !isBusy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Photo", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                filePicker.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/msword",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "image/*"
                                    )
                                )
                            },
                            enabled = !isPickingFile && !isBusy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF / DOC", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (isPickingFile) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Preparing attachment...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    existingMetas.forEach { meta ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(color = semanticColors.infoContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    meta.fileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semanticColors.onInfoContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { existingMetas = existingMetas.filterNot { it.attachmentId == meta.attachmentId } }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = semanticColors.onInfoContainer)
                                }
                            }
                        }
                    }

                    newAttachments.forEachIndexed { index, att ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(color = semanticColors.warningContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "${att.fileName} (${att.sizeBytes / 1024} KB)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semanticColors.onWarningContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { newAttachments = newAttachments.filterIndexed { i, _ -> i != index } }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = semanticColors.onWarningContainer)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            title,
                            description,
                            selectedClass,
                            selectedSection,
                            selectedSubject,
                            dateKey,
                            existingMetas,
                            newAttachments
                        )
                    },
                    enabled = !isBusy && !isPickingFile && title.isNotBlank() && description.isNotBlank() && selectedClass.isNotBlank() && selectedSubject.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("publish_homework_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Publish, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (editingHomework == null) "Publish Homework • প্রকাশ করুন" else "Save Changes",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherHomeworkHistoryScreen(
    config: SchoolConfig,
    session: UserSession,
    homeworksState: UiState<List<Homework>>,
    onBack: () -> Unit,
    onOpenHomework: (Homework) -> Unit,
    onEditHomework: (Homework) -> Unit,
    onDeleteHomework: (Homework) -> Unit,
    onOpenReport: (Homework) -> Unit
) {
    BackHandler(onBack = onBack)
    var search by remember { mutableStateOf("") }
    var filterClass by remember { mutableStateOf("ALL") }
    var filterSubject by remember { mutableStateOf("ALL") }
    var pendingDelete by remember { mutableStateOf<Homework?>(null) }
    val filteredHistory = remember(homeworksState, filterClass, filterSubject, search) {
        (homeworksState as? UiState.Success)?.data?.filter { hw ->
            (filterClass == "ALL" || hw.className == filterClass) &&
                (filterSubject == "ALL" || hw.subjectName == filterSubject) &&
                (search.isBlank() || hw.title.contains(search, true) || hw.dateKey.contains(search, true) || hw.subjectName.contains(search, true))
        }.orEmpty()
    }

    if (pendingDelete != null) {
        ConfirmDeleteDialog(
            title = "Delete Homework",
            message = "Delete \"${pendingDelete!!.title}\" for ${pendingDelete!!.className}-${pendingDelete!!.sectionName}?",
            onConfirm = {
                onDeleteHomework(pendingDelete!!)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Homework History",
                subtitle = session.displayName,
                config = config,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item {
                SearchFieldBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search title, date (yyyy-MM-dd), or class..."
                )
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = filterClass == "ALL", onClick = { filterClass = "ALL" }, label = { Text("All Classes", fontWeight = FontWeight.Medium) })
                    session.assignedClasses.forEach { cls ->
                        FilterChip(selected = filterClass == cls, onClick = { filterClass = cls }, label = { Text(cls, fontWeight = FontWeight.Medium) })
                    }
                }
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = filterSubject == "ALL", onClick = { filterSubject = "ALL" }, label = { Text("All Subjects", fontWeight = FontWeight.Medium) })
                    session.assignedSubjects.forEach { subj ->
                        FilterChip(selected = filterSubject == subj, onClick = { filterSubject = subj }, label = { Text(subj, fontWeight = FontWeight.Medium) })
                    }
                }
            }

            when (homeworksState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item { Text(homeworksState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    if (filteredHistory.isEmpty()) {
                        item(key = "empty_teacher_history") {
                            EmptyHomeworkState(
                                title = "No matching homework",
                                subtitle = "অন্য ফিল্টার বা সার্চ দিয়ে দেখুন।"
                            )
                        }
                    } else {
                        items(filteredHistory, key = { it.id }, contentType = { "teacher_hw_card" }) { hw ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                HomeworkItemCard(homework = hw, showClassBadge = true, onClick = { onOpenHomework(hw) })
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { onOpenReport(hw) }) {
                                        Text("Report", fontWeight = FontWeight.SemiBold)
                                    }
                                    TextButton(onClick = { onEditHomework(hw) }) {
                                        Text("Edit", fontWeight = FontWeight.SemiBold)
                                    }
                                    TextButton(onClick = { pendingDelete = hw }) {
                                        Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeworkReportScreen(
    config: SchoolConfig,
    homework: Homework?,
    reportState: UiState<HomeworkReportData>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onOpenSubmissionFile: (fileId: String, fileName: String, mimeType: String) -> Unit,
    onMarkChecked: (submission: HomeworkSubmission, remark: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors
    var selectedTab by remember { mutableStateOf(0) } // 0 = View Status, 1 = Submissions
    var reviewingSubmission by remember { mutableStateOf<HomeworkSubmission?>(null) }
    var remarkInput by remember { mutableStateOf("") }

    if (reviewingSubmission != null) {
        AlertDialog(
            onDismissRequest = { reviewingSubmission = null },
            title = { Text("Review: ${reviewingSubmission!!.studentName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (reviewingSubmission!!.note.isNotBlank()) {
                        Text(
                            "Student Note: ${reviewingSubmission!!.note}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedTextField(
                        value = remarkInput,
                        onValueChange = { remarkInput = it },
                        label = { Text("Teacher Remark (মন্তব্য)") },
                        placeholder = { Text("e.g. Well done! Keep it up.") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMarkChecked(reviewingSubmission!!, remarkInput)
                        reviewingSubmission = null
                    },
                    enabled = !isBusy
                ) {
                    Text("Mark as Checked", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewingSubmission = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "View & Submission Report",
                subtitle = homework?.let { "${it.subjectName} • ${it.className}-${it.sectionName}" } ?: config.schoolName,
                config = config,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (homework != null) {
                SectionCard(title = "${homework.subjectName} Homework – ${homework.className}-${homework.sectionName}") {
                    Text(
                        homework.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        DateUtils.formatDisplay(homework.dateKey),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("👁️ Viewed Status", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("📤 Submissions", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }

            when (reportState) {
                is UiState.Loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Text(reportState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    val data = reportState.data
                    val viewedIds = remember(data.views) { data.views.map { it.studentId }.toSet() }
                    val subByStudent = remember(data.submissions) { data.submissions.associateBy { it.studentId } }

                    if (selectedTab == 0) {
                        val total = data.students.size.coerceAtLeast(viewedIds.size)
                        val viewedCount = viewedIds.size
                        val notViewedCount = (total - viewedCount).coerceAtLeast(0)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatPillCard("Total Students", total.toString(), semanticColors.infoContainer, semanticColors.onInfoContainer, Modifier.weight(1f))
                            StatPillCard("Viewed", viewedCount.toString(), semanticColors.successContainer, semanticColors.onSuccessContainer, Modifier.weight(1f))
                            StatPillCard("Not Viewed", notViewedCount.toString(), semanticColors.errorContainer, semanticColors.onErrorContainer, Modifier.weight(1f))
                        }

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                            if (data.students.isEmpty() && data.views.isEmpty()) {
                                item(key = "empty_report_views") {
                                    Text(
                                        "No students enrolled in this class & section yet.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(data.students, key = { it.id }, contentType = { "report_view_row" }) { stu ->
                                    val hasViewed = stu.id in viewedIds
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${stu.rollNumber}. ${stu.name}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    "ID: ${stu.studentCode}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            val pillBg = if (hasViewed) semanticColors.successContainer else semanticColors.errorContainer
                                            val pillFg = if (hasViewed) semanticColors.onSuccessContainer else semanticColors.onErrorContainer
                                            Surface(
                                                color = pillBg,
                                                shape = MaterialTheme.shapes.small
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(
                                                        if (hasViewed) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                        contentDescription = null,
                                                        tint = pillFg,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        if (hasViewed) "Viewed" else "Not Viewed",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = pillFg
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val submittedCount = data.submissions.size
                        val total = data.students.size.coerceAtLeast(submittedCount)
                        val pendingCount = (total - submittedCount).coerceAtLeast(0)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatPillCard("Total", total.toString(), semanticColors.infoContainer, semanticColors.onInfoContainer, Modifier.weight(1f))
                            StatPillCard("Submitted", submittedCount.toString(), semanticColors.successContainer, semanticColors.onSuccessContainer, Modifier.weight(1f))
                            StatPillCard("Pending", pendingCount.toString(), semanticColors.warningContainer, semanticColors.onWarningContainer, Modifier.weight(1f))
                        }

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                            items(data.students, key = { "sub_${it.id}" }, contentType = { "report_sub_row" }) { stu ->
                                val sub = subByStudent[stu.id]
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "${stu.rollNumber}. ${stu.name}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                                            )
                                            val statusText = when (sub?.submissionStatus) {
                                                SubmissionStatus.CHECKED -> "Checked"
                                                SubmissionStatus.SUBMITTED -> "Submitted"
                                                null -> "Not Submitted"
                                            }
                                            val statusColors = when (sub?.submissionStatus) {
                                                SubmissionStatus.CHECKED -> semanticColors.successContainer to semanticColors.onSuccessContainer
                                                SubmissionStatus.SUBMITTED -> semanticColors.warningContainer to semanticColors.onWarningContainer
                                                null -> semanticColors.errorContainer to semanticColors.onErrorContainer
                                            }
                                            Surface(color = statusColors.first, shape = MaterialTheme.shapes.small) {
                                                Text(
                                                    text = statusText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statusColors.second,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (sub != null) {
                                            if (sub.note.isNotBlank()) {
                                                Text(
                                                    sub.note,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (sub.teacherRemark.isNotBlank()) {
                                                Text(
                                                    "Remark: ${sub.teacherRemark}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = semanticColors.successAccent
                                                )
                                            }
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (sub.attachmentId != null && sub.attachmentName != null) {
                                                    OutlinedButton(onClick = {
                                                        onOpenSubmissionFile(
                                                            sub.attachmentId,
                                                            sub.attachmentName,
                                                            sub.attachmentMimeType ?: "application/octet-stream"
                                                        )
                                                    }) {
                                                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("View File", fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                                Button(onClick = {
                                                    remarkInput = sub.teacherRemark
                                                    reviewingSubmission = sub
                                                }) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        if (sub.submissionStatus == SubmissionStatus.CHECKED) "Edit Remark" else "Mark Checked",
                                                        fontWeight = FontWeight.Bold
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
            }
        }
    }
}

@Composable
private fun StatPillCard(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(color = bg, shape = MaterialTheme.shapes.medium, modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = fg, fontWeight = FontWeight.Bold)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
