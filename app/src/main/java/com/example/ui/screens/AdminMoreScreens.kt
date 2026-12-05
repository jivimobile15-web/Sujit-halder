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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FileHelper
import kotlinx.coroutines.launch
import com.example.data.model.AppNotification
import com.example.data.model.Homework
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolSubject
import com.example.data.model.TeacherRecord
import com.example.data.model.UiState
import com.example.data.model.UserSession
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyHomeworkState
import com.example.ui.components.HomeworkItemCard
import com.example.ui.components.SchoolLogoBadge
import com.example.ui.components.SchoolTopBar
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.SectionCard
import com.example.ui.theme.SchoolTheme

@Composable
fun AdminSubjectManagementScreen(
    config: SchoolConfig,
    classes: List<SchoolClass>,
    subjects: List<SchoolSubject>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveSubject: (existingId: String?, className: String, name: String, bengaliName: String, colorHex: String, onDone: () -> Unit) -> Unit,
    onDeleteSubject: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors
    val classNames = remember(classes) {
        classes.map { it.name }.ifEmpty { listOf("KG-I", "KG-II", "Class I", "Class II", "Class III", "Class IV", "Class V") }
    }
    val filterClassOptions = remember(classNames) { listOf("ALL") + classNames }
    var selectedClass by remember { mutableStateOf("ALL") }
    val filteredSubjects = remember(subjects, selectedClass) {
        subjects.filter { selectedClass == "ALL" || it.className == selectedClass }
    }
    var editing by remember { mutableStateOf<SchoolSubject?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingSubject by remember { mutableStateOf<SchoolSubject?>(null) }

    if (deletingSubject != null) {
        ConfirmDeleteDialog(
            title = "Delete Subject",
            message = "Remove \"${deletingSubject!!.name}\" from ${deletingSubject!!.className}?",
            onConfirm = {
                onDeleteSubject(deletingSubject!!.id)
                deletingSubject = null
            },
            onDismiss = { deletingSubject = null }
        )
    }

    if (showForm) {
        var cls by remember(editing?.id) { mutableStateOf(editing?.className ?: classNames.first()) }
        var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
        var bnName by remember(editing?.id) { mutableStateOf(editing?.bengaliName ?: "") }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) "Add Subject" else "Edit Subject", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ChipSelectorRow("Class", classNames, cls) { cls = it }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name (English) *") }, singleLine = true)
                    OutlinedTextField(value = bnName, onValueChange = { bnName = it }, label = { Text("Bengali Name (বাংলা নাম)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSaveSubject(editing?.id, cls, name, bnName, "#A43806") { showForm = false } },
                    enabled = !isBusy && name.isNotBlank()
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Subject Management",
                subtitle = config.schoolName,
                config = config,
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showForm = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Subject")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item(key = "filter_subject_class") {
                ChipSelectorRow(
                    label = "Filter by Class",
                    options = filterClassOptions,
                    selectedOption = selectedClass,
                    onSelect = { selectedClass = it }
                )
            }
            items(filteredSubjects, key = { it.id }, contentType = { "subject_row" }) { subj ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${subj.name} ${if (subj.bengaliName.isNotBlank()) "• ${subj.bengaliName}" else ""}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Class: ${subj.className}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = { editing = subj; showForm = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { deletingSubject = subj }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminHomeworkManagementScreen(
    config: SchoolConfig,
    classes: List<SchoolClass>,
    subjects: List<SchoolSubject>,
    teachers: List<TeacherRecord>,
    homeworksState: UiState<List<Homework>>,
    onBack: () -> Unit,
    onAddHomework: () -> Unit,
    onOpenHomework: (Homework) -> Unit,
    onEditHomework: (Homework) -> Unit,
    onDeleteHomework: (Homework) -> Unit,
    onOpenReport: (Homework) -> Unit,
    canLoadMore: Boolean = false,
    onLoadMore: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val subjectNames = remember(subjects) { subjects.map { it.name }.distinct() }
    var search by remember { mutableStateOf("") }
    var filterClass by remember { mutableStateOf("ALL") }
    var filterSection by remember { mutableStateOf("ALL") }
    var filterSubject by remember { mutableStateOf("ALL") }
    var filterTeacher by remember { mutableStateOf("ALL") }
    val filteredAdminHomeworks = remember(homeworksState, filterClass, filterSection, filterSubject, filterTeacher, search) {
        (homeworksState as? UiState.Success)?.data?.filter { hw ->
            (filterClass == "ALL" || hw.className == filterClass) &&
                (filterSection == "ALL" || hw.sectionName == filterSection) &&
                (filterSubject == "ALL" || hw.subjectName == filterSubject) &&
                (filterTeacher == "ALL" || hw.teacherId == filterTeacher) &&
                (search.isBlank() || hw.title.contains(search, true) || hw.dateKey.contains(search, true) || hw.teacherName.contains(search, true))
        }.orEmpty()
    }
    var pendingDelete by remember { mutableStateOf<Homework?>(null) }

    if (pendingDelete != null) {
        ConfirmDeleteDialog(
            title = "Delete Homework",
            message = "Delete \"${pendingDelete!!.title}\"?",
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
                title = "Homework Management",
                subtitle = config.schoolName,
                config = config,
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddHomework,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Homework")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item {
                SearchFieldBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search date (yyyy-MM-dd), title, or teacher..."
                )
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = filterClass == "ALL", onClick = { filterClass = "ALL" }, label = { Text("All Classes", fontWeight = FontWeight.Medium) })
                    classes.forEach { cls ->
                        FilterChip(selected = filterClass == cls.name, onClick = { filterClass = cls.name }, label = { Text(cls.name, fontWeight = FontWeight.Medium) })
                    }
                }
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "A", "B", "C").forEach { sec ->
                        FilterChip(selected = filterSection == sec, onClick = { filterSection = sec }, label = { Text(if (sec == "ALL") "All Sec" else "Sec $sec", fontWeight = FontWeight.Medium) })
                    }
                    FilterChip(selected = filterSubject == "ALL", onClick = { filterSubject = "ALL" }, label = { Text("All Subj", fontWeight = FontWeight.Medium) })
                    subjectNames.forEach { subj ->
                        FilterChip(selected = filterSubject == subj, onClick = { filterSubject = subj }, label = { Text(subj, fontWeight = FontWeight.Medium) })
                    }
                }
            }
            if (teachers.isNotEmpty()) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = filterTeacher == "ALL", onClick = { filterTeacher = "ALL" }, label = { Text("All Teachers", fontWeight = FontWeight.Medium) })
                        teachers.forEach { t ->
                            FilterChip(selected = filterTeacher == t.id, onClick = { filterTeacher = t.id }, label = { Text(t.name.substringBefore(" ("), fontWeight = FontWeight.Medium) })
                        }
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
                    if (filteredAdminHomeworks.isEmpty()) {
                        item(key = "empty_admin_hw") {
                            EmptyHomeworkState(
                                title = "No homework found",
                                subtitle = "ফিল্টার পরিবর্তন করে আবার চেষ্টা করুন।"
                            )
                        }
                    } else {
                        items(filteredAdminHomeworks, key = { it.id }, contentType = { "admin_hw_row" }) { hw ->
                            Column {
                                HomeworkItemCard(homework = hw, showClassBadge = true, onClick = { onOpenHomework(hw) })
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { onOpenReport(hw) }) { Text("Report", fontWeight = FontWeight.SemiBold) }
                                    TextButton(onClick = { onEditHomework(hw) }) { Text("Edit", fontWeight = FontWeight.SemiBold) }
                                    TextButton(onClick = { pendingDelete = hw }) { Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) }
                                }
                            }
                        }
                        if (canLoadMore) {
                            item(key = "load_more_admin_hw") {
                                OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                                    Text("Load More Homework", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}

@Composable
fun AdminNotificationManagementScreen(
    config: SchoolConfig,
    session: UserSession,
    classes: List<SchoolClass>,
    notifications: List<AppNotification>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSendNotification: (title: String, message: String, targetRole: String, className: String, sectionName: String, onDone: () -> Unit) -> Unit,
    onDeleteNotification: (String) -> Unit,
    canLoadMore: Boolean = false,
    onLoadMore: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors
    val classOptions = remember(classes) { listOf("ALL") + classes.map { it.name } }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var targetRole by remember { mutableStateOf("ALL") }
    var targetClass by remember { mutableStateOf("ALL") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Notification Management",
                subtitle = config.schoolName,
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
            item(key = "send_notice_card") {
                SectionCard(title = "Send Announcement / Notice") {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notification Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    ChipSelectorRow("Target Audience", listOf("ALL", "STUDENT", "TEACHER"), targetRole) { targetRole = it }
                    Spacer(modifier = Modifier.height(8.dp))
                    ChipSelectorRow("Class", classOptions, targetClass) { targetClass = it }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSendNotification(title, message, targetRole, targetClass, "ALL") {
                                title = ""
                                message = ""
                            }
                        },
                        enabled = !isBusy && title.isNotBlank() && message.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Broadcast Notification", fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(notifications, key = { it.id }, contentType = { "admin_notif_row" }) { notif ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                notif.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                notif.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "To: ${notif.targetRole} • ${notif.className}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = { onDeleteNotification(notif.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (canLoadMore) {
                item(key = "load_more_admin_notifs") {
                    OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                        Text("Load Older Notifications", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSchoolSettingsScreen(
    config: SchoolConfig,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveConfig: (SchoolConfig) -> Unit,
    onError: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var schoolName by remember(config.schoolName) { mutableStateOf(config.schoolName) }
    var subtitle by remember(config.schoolSubtitle) { mutableStateOf(config.schoolSubtitle) }
    var address by remember(config.address) { mutableStateOf(config.address) }
    var phone by remember(config.phone) { mutableStateOf(config.phone) }
    var sessionYear by remember(config.academicSession) { mutableStateOf(config.academicSession) }
    var submissionEnabled by remember(config.homeworkSubmissionEnabled) { mutableStateOf(config.homeworkSubmissionEnabled) }
    var logoKey by remember(config.logoKey) { mutableStateOf(config.logoKey) }
    var logoBase64 by remember(config.logoImageBase64) { mutableStateOf(config.logoImageBase64) }
    var isPickingLogo by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isPickingLogo = true
                FileHelper.readLogoBase64Async(context, uri)
                    .onSuccess { b64 ->
                        logoBase64 = b64
                        logoKey = "custom_base64"
                    }
                    .onFailure { onError(it.localizedMessage ?: "Could not load logo") }
                isPickingLogo = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "School Settings • স্কুল সেটিংস",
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
            SectionCard(title = "School Logo & Branding") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SchoolLogoBadge(
                        config = config.copy(logoKey = logoKey, logoImageBase64 = logoBase64),
                        size = 72.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = !isPickingLogo && !isBusy
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPickingLogo) "Processing..." else "Upload Custom Logo", fontWeight = FontWeight.SemiBold)
                        }
                        if (logoKey == "custom_base64") {
                            TextButton(onClick = { logoKey = "lotus_lamp"; logoBase64 = null }) {
                                Text("Reset to Default Crest", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                if (isPickingLogo) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("School Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle / English Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = sessionYear, onValueChange = { sessionYear = it }, label = { Text("Academic Session") }, modifier = Modifier.fillMaxWidth())
            }

            SectionCard(title = "Features") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Homework Submission",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Allow students to upload homework photos/PDFs",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = submissionEnabled, onCheckedChange = { submissionEnabled = it })
                }
            }

            Button(
                onClick = {
                    onSaveConfig(
                        config.copy(
                            schoolName = schoolName,
                            schoolSubtitle = subtitle,
                            address = address,
                            phone = phone,
                            academicSession = sessionYear,
                            homeworkSubmissionEnabled = submissionEnabled,
                            logoKey = logoKey,
                            logoImageBase64 = logoBase64
                        )
                    )
                },
                enabled = !isBusy && !isPickingLogo && schoolName.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save School Settings", fontWeight = FontWeight.Bold)
            }
        }
    }
}
