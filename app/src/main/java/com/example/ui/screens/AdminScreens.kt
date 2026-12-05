package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppScreen
import com.example.data.model.Homework
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolSubject
import com.example.data.model.StudentRecord
import com.example.data.model.TeacherRecord
import com.example.data.model.UiState
import com.example.data.model.UserSession
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.QuickActionTile
import com.example.ui.components.SchoolBrandHeaderCard
import com.example.ui.components.SchoolTopBar
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.SectionCard
import com.example.ui.theme.SchoolTheme

@Composable
fun AdminDashboardScreen(
    config: SchoolConfig,
    session: UserSession,
    students: List<StudentRecord>,
    teachers: List<TeacherRecord>,
    classes: List<SchoolClass>,
    homeworksState: UiState<List<Homework>>,
    unreadNotificationCount: Int,
    isBusy: Boolean,
    onNavigate: (AppScreen) -> Unit,
    onSeedSampleData: () -> Unit,
    onSwitchAccount: () -> Unit
) {
    val semanticColors = SchoolTheme.colors
    val hwCount = (homeworksState as? UiState.Success)?.data?.size ?: 0
    val activeStudents = remember(students) { students.count { it.lastActiveAt != null } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = config.schoolName,
                subtitle = "Admin Control Panel • ${session.displayName}",
                config = config,
                unreadNotificationCount = unreadNotificationCount,
                onNotificationClick = { onNavigate(AppScreen.AdminNotificationManagement) },
                trailingActions = {
                    IconButton(
                        onClick = { onNavigate(AppScreen.AdminSchoolSettings) },
                        modifier = Modifier.testTag("admin_settings_icon")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "School Settings")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item {
                SchoolBrandHeaderCard(
                    config = config,
                    badgeText = "🛡️ School Admin • Session ${config.academicSession}",
                    greetingText = "Admin Control Center",
                    detailText = "${students.size} Students ($activeStudents active) • ${teachers.size} Teachers • ${classes.size} Classes • $hwCount Homework"
                )
            }

            if (students.isEmpty() || teachers.isEmpty()) {
                item {
                    SectionCard(title = "🚀 Quick School Setup (এক ক্লিকে নমুনা ডেটা)") {
                        Text(
                            "Need ready-to-test students, teachers & sample homework for KG-I to Class V? Tap below to create sample accounts (Student: RAV-101 / RAV-501, Teacher: TCH-001, Pass: 123456).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onSeedSampleData,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth().testTag("seed_sample_data_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Initialize Sample School Data", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = "Students (${students.size})",
                        subtitle = "ID, পাসওয়ার্ড ও প্রোফাইল",
                        icon = Icons.Default.People,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onNavigate(AppScreen.AdminStudentManagement) },
                        testTag = "admin_tile_students",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Teachers (${teachers.size})",
                        subtitle = "শিক্ষক ও বিষয় বন্টন",
                        icon = Icons.Default.School,
                        containerColor = semanticColors.infoContainer,
                        iconTint = semanticColors.onInfoContainer,
                        onClick = { onNavigate(AppScreen.AdminTeacherManagement) },
                        testTag = "admin_tile_teachers",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = "Classes & Sections",
                        subtitle = "KG-I থেকে Class V",
                        icon = Icons.Default.Class,
                        containerColor = semanticColors.warningContainer,
                        iconTint = semanticColors.onWarningContainer,
                        onClick = { onNavigate(AppScreen.AdminClassSectionManagement) },
                        testTag = "admin_tile_classes",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Subjects",
                        subtitle = "ক্লাস অনুযায়ী বিষয়",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        containerColor = semanticColors.successContainer,
                        iconTint = semanticColors.onSuccessContainer,
                        onClick = { onNavigate(AppScreen.AdminSubjectManagement) },
                        testTag = "admin_tile_subjects",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        title = "All Homework ($hwCount)",
                        subtitle = "দেখুন, যোগ ও রিপোর্ট",
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onNavigate(AppScreen.AdminHomeworkManagement) },
                        testTag = "admin_tile_homework",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Notifications",
                        subtitle = "নোটিশ পাঠান",
                        icon = Icons.Default.Notifications,
                        containerColor = semanticColors.infoContainer,
                        iconTint = semanticColors.onInfoContainer,
                        onClick = { onNavigate(AppScreen.AdminNotificationManagement) },
                        testTag = "admin_tile_notifications",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                QuickActionTile(
                    title = "School Settings & Branding",
                    subtitle = "স্কুলের নাম, লোগো ও Homework Submission চালু/বন্ধ করুন",
                    icon = Icons.Default.Settings,
                    containerColor = semanticColors.warningContainer,
                    iconTint = semanticColors.onWarningContainer,
                    onClick = { onNavigate(AppScreen.AdminSchoolSettings) },
                    testTag = "admin_tile_settings",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedButton(
                    onClick = onSwitchAccount,
                    modifier = Modifier.fillMaxWidth().testTag("admin_switch_account")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch Role / Portal Logout", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun AdminStudentManagementScreen(
    config: SchoolConfig,
    classes: List<SchoolClass>,
    students: List<StudentRecord>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveStudent: (
        existingId: String?,
        studentCode: String,
        name: String,
        mobile: String,
        className: String,
        sectionName: String,
        rollNumber: Long,
        parentName: String,
        password: String?,
        active: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteStudent: (StudentRecord) -> Unit,
    canLoadMore: Boolean = false,
    onLoadMore: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors
    val filterClassOptions = remember(classes) { listOf("ALL") + classes.map { it.name } }
    var search by remember { mutableStateOf("") }
    var filterClass by remember { mutableStateOf("ALL") }
    val filteredStudents = remember(students, filterClass, search) {
        students.filter { s ->
            (filterClass == "ALL" || s.className == filterClass) &&
                (search.isBlank() || s.name.contains(search, true) || s.studentCode.contains(search, true) || s.mobile.contains(search, true))
        }
    }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingStudent by remember { mutableStateOf<StudentRecord?>(null) }

    if (deletingStudent != null) {
        ConfirmDeleteDialog(
            title = "Delete Student",
            message = "Remove ${deletingStudent!!.name} (${deletingStudent!!.studentCode})?",
            onConfirm = {
                onDeleteStudent(deletingStudent!!)
                deletingStudent = null
            },
            onDismiss = { deletingStudent = null }
        )
    }

    if (showForm) {
        StudentFormDialog(
            classes = classes,
            existing = editingStudent,
            isBusy = isBusy,
            onDismiss = { showForm = false },
            onSave = { code, name, mobile, cls, sec, roll, parent, pass, active ->
                onSaveStudent(editingStudent?.id, code, name, mobile, cls, sec, roll, parent, pass, active) {
                    showForm = false
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Student Management (${students.size})",
                subtitle = config.schoolName,
                config = config,
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingStudent = null
                    showForm = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_student_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Student")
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
                    placeholder = "Search student name, ID, or mobile..."
                )
            }
            item(key = "filter_class") {
                ChipSelectorRow(
                    label = "Filter by Class",
                    options = filterClassOptions,
                    selectedOption = filterClass,
                    onSelect = { filterClass = it }
                )
            }

            items(filteredStudents, key = { it.id }, contentType = { "student_row" }) { stu ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stu.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "ID: ${stu.studentCode} • ${stu.className}-${stu.sectionName} (Roll ${stu.rollNumber})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Mobile: ${stu.mobile.ifBlank { "-" }} • Active: ${if (stu.active) "Yes" else "No"}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            editingStudent = stu
                            showForm = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit student", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { deletingStudent = stu }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete student", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (canLoadMore) {
                item(key = "load_more_students") {
                    OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                        Text("Load More Students", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}

@Composable
private fun StudentFormDialog(
    classes: List<SchoolClass>,
    existing: StudentRecord?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Long, String, String?, Boolean) -> Unit
) {
    val classNames = remember(classes) {
        classes.map { it.name }.ifEmpty { listOf("KG-I", "KG-II", "Class I", "Class II", "Class III", "Class IV", "Class V") }
    }
    var code by remember { mutableStateOf(existing?.studentCode ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var mobile by remember { mutableStateOf(existing?.mobile ?: "") }
    var selectedClass by remember { mutableStateOf(existing?.className ?: classNames.first()) }
    val sections = remember(classes, selectedClass) {
        classes.firstOrNull { it.name == selectedClass }?.sections?.ifEmpty { listOf("A") } ?: listOf("A", "B")
    }
    var selectedSection by remember(sections) {
        mutableStateOf(existing?.sectionName?.takeIf { it in sections } ?: sections.first())
    }
    var roll by remember { mutableStateOf(existing?.rollNumber?.toString() ?: "1") }
    var parentName by remember { mutableStateOf(existing?.parentName ?: "") }
    var password by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Student" else "Edit Student", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Student ID * (e.g. RAV-105)") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name *") }, singleLine = true)
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Registered Mobile") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                ChipSelectorRow("Class", classNames, selectedClass) { selectedClass = it }
                ChipSelectorRow("Section", sections, selectedSection) { selectedSection = it }
                OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent Name") }, singleLine = true)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (existing == null) "Password *" else "New Password (leave blank to keep)") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Account Active", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        code,
                        name,
                        mobile,
                        selectedClass,
                        selectedSection,
                        roll.toLongOrNull() ?: 1L,
                        parentName,
                        password.takeIf { it.isNotBlank() },
                        active
                    )
                },
                enabled = !isBusy && code.isNotBlank() && name.isNotBlank() && (existing != null || password.isNotBlank())
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminTeacherManagementScreen(
    config: SchoolConfig,
    classes: List<SchoolClass>,
    subjects: List<SchoolSubject>,
    teachers: List<TeacherRecord>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveTeacher: (
        existingId: String?,
        teacherCode: String,
        name: String,
        mobile: String,
        email: String,
        assignedClasses: List<String>,
        assignedSections: List<String>,
        assignedSubjects: List<String>,
        password: String?,
        active: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteTeacher: (TeacherRecord) -> Unit,
    canLoadMore: Boolean = false,
    onLoadMore: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors
    var editingTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingTeacher by remember { mutableStateOf<TeacherRecord?>(null) }

    if (deletingTeacher != null) {
        ConfirmDeleteDialog(
            title = "Delete Teacher",
            message = "Remove ${deletingTeacher!!.name} (${deletingTeacher!!.teacherCode})?",
            onConfirm = {
                onDeleteTeacher(deletingTeacher!!)
                deletingTeacher = null
            },
            onDismiss = { deletingTeacher = null }
        )
    }

    if (showForm) {
        TeacherFormDialog(
            classes = classes,
            subjects = subjects,
            existing = editingTeacher,
            isBusy = isBusy,
            onDismiss = { showForm = false },
            onSave = { code, name, mobile, email, clsList, secList, subjList, pass, active ->
                onSaveTeacher(editingTeacher?.id, code, name, mobile, email, clsList, secList, subjList, pass, active) {
                    showForm = false
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Teacher Management (${teachers.size})",
                subtitle = config.schoolName,
                config = config,
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTeacher = null
                    showForm = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_teacher_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Teacher")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            items(teachers, key = { it.id }, contentType = { "teacher_row" }) { tch ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tch.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "ID: ${tch.teacherCode} • Mobile: ${tch.mobile}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                "Classes: ${tch.assignedClasses.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Subjects: ${tch.assignedSubjects.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            editingTeacher = tch
                            showForm = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit teacher", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { deletingTeacher = tch }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete teacher", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (canLoadMore) {
                item(key = "load_more_teachers") {
                    OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                        Text("Load More Teachers", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherFormDialog(
    classes: List<SchoolClass>,
    subjects: List<SchoolSubject>,
    existing: TeacherRecord?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, List<String>, List<String>, List<String>, String?, Boolean) -> Unit
) {
    val allClasses = remember(classes) {
        classes.map { it.name }.ifEmpty { listOf("KG-I", "KG-II", "Class I", "Class II", "Class III", "Class IV", "Class V") }
    }
    val allSubjects = remember(subjects) {
        subjects.map { it.name }.distinct().ifEmpty { listOf("Bengali", "English", "Mathematics", "Science") }
    }
    val allSections = remember(classes) {
        classes.flatMap { it.sections }.distinct().ifEmpty { listOf("A", "B") }
    }

    var code by remember { mutableStateOf(existing?.teacherCode ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var mobile by remember { mutableStateOf(existing?.mobile ?: "") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var assignedClasses by remember { mutableStateOf(existing?.assignedClasses?.toSet() ?: setOf(allClasses.first())) }
    var assignedSubjects by remember { mutableStateOf(existing?.assignedSubjects?.toSet() ?: setOf(allSubjects.first())) }
    var password by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Teacher" else "Edit Teacher", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Teacher ID * (e.g. TCH-003)") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Teacher Name *") }, singleLine = true)
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)

                Text("Assign Classes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    allClasses.forEach { cls ->
                        FilterChip(
                            selected = cls in assignedClasses,
                            onClick = {
                                assignedClasses = if (cls in assignedClasses) assignedClasses - cls else assignedClasses + cls
                            },
                            label = { Text(cls, fontWeight = FontWeight.Medium) }
                        )
                    }
                }

                Text("Assign Subjects", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    allSubjects.forEach { subj ->
                        FilterChip(
                            selected = subj in assignedSubjects,
                            onClick = {
                                assignedSubjects = if (subj in assignedSubjects) assignedSubjects - subj else assignedSubjects + subj
                            },
                            label = { Text(subj, fontWeight = FontWeight.Medium) }
                        )
                    }
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (existing == null) "Password *" else "New Password (optional)") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Account Active", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        code, name, mobile, email,
                        assignedClasses.toList(), allSections, assignedSubjects.toList(),
                        password.takeIf { it.isNotBlank() }, active
                    )
                },
                enabled = !isBusy && code.isNotBlank() && name.isNotBlank() && (existing != null || password.isNotBlank())
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminClassSectionManagementScreen(
    config: SchoolConfig,
    classes: List<SchoolClass>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveClass: (existingId: String?, name: String, sortOrder: Long, sections: List<String>, onDone: () -> Unit) -> Unit,
    onDeleteClass: (SchoolClass) -> Unit
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors
    var editing by remember { mutableStateOf<SchoolClass?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingClass by remember { mutableStateOf<SchoolClass?>(null) }

    if (deletingClass != null) {
        ConfirmDeleteDialog(
            title = "Delete Class",
            message = "Delete \"${deletingClass!!.name}\" and its section configuration?",
            onConfirm = {
                onDeleteClass(deletingClass!!)
                deletingClass = null
            },
            onDismiss = { deletingClass = null }
        )
    }

    if (showForm) {
        var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
        var order by remember(editing?.id) { mutableStateOf(editing?.sortOrder?.toString() ?: (classes.size + 1).toString()) }
        var sectionsText by remember(editing?.id) { mutableStateOf(editing?.sections?.joinToString(", ") ?: "A, B") }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) "Create Class & Sections" else "Edit Class", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Class Name (e.g. KG-I, Class V)") }, singleLine = true)
                    OutlinedTextField(value = order, onValueChange = { order = it }, label = { Text("Sort Order") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = sectionsText, onValueChange = { sectionsText = it }, label = { Text("Sections (comma separated e.g. A, B, C)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val secs = sectionsText.split(",").map { it.trim().uppercase() }.filter { it.isNotBlank() }
                        onSaveClass(editing?.id, name, order.toLongOrNull() ?: 1L, secs) { showForm = false }
                    },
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
                title = "Class & Section Management",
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
                Icon(Icons.Default.Add, contentDescription = "Add Class")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            items(classes, key = { it.id }, contentType = { "class_row" }) { cls ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                cls.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Sections: ${cls.sections.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = { editing = cls; showForm = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { deletingClass = cls }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}
