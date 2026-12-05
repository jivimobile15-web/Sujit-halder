package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.model.AppScreen
import com.example.data.model.Homework
import com.example.data.model.HomeworkSubmission
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolSubject
import com.example.data.model.StudentRecord
import com.example.data.model.UiState
import com.example.data.model.UserSession
import com.example.ui.components.EmptyHomeworkState
import com.example.ui.components.HomeworkItemCard
import com.example.ui.components.QuickActionTile
import com.example.ui.components.SchoolBrandHeaderCard
import com.example.ui.components.SchoolLogoBadge
import com.example.ui.components.SchoolTopBar
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.SectionCard
import com.example.ui.theme.SchoolTheme

@Composable
fun StudentDashboardScreen(
    config: SchoolConfig,
    session: UserSession,
    homeworksState: UiState<List<Homework>>,
    submissions: List<HomeworkSubmission>,
    unreadNotificationCount: Int,
    onNavigate: (AppScreen) -> Unit,
    onOpenHomework: (Homework) -> Unit,
    onSwitchAccount: () -> Unit
) {
    val semanticColors = SchoolTheme.colors
    val todayKey = remember { DateUtils.todayKey() }
    val subByHwId = remember(submissions) { submissions.associateBy { it.homeworkId } }
    val todayList = remember(homeworksState, todayKey) {
        (homeworksState as? UiState.Success)?.data?.filter { it.dateKey == todayKey }.orEmpty()
    }
    val previousList = remember(homeworksState, todayKey) {
        (homeworksState as? UiState.Success)?.data?.filter { it.dateKey < todayKey }?.take(4).orEmpty()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = config.schoolName,
                subtitle = "Student Portal • ${session.className}-${session.sectionName}",
                config = config,
                unreadNotificationCount = unreadNotificationCount,
                onNotificationClick = { onNavigate(AppScreen.Notifications) },
                trailingActions = {
                    IconButton(
                        onClick = { onNavigate(AppScreen.StudentProfile) },
                        modifier = Modifier.testTag("profile_top_button")
                    ) {
                        Icon(Icons.Default.Person, contentDescription = "Profile")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                SchoolBrandHeaderCard(
                    config = config,
                    badgeText = "📚 ${session.className}  •  🔹 Section ${session.sectionName}",
                    greetingText = "👋 ${session.displayName}",
                    detailText = "Student ID: ${session.studentCode ?: session.profileId} • Today: ${DateUtils.formatDisplay(todayKey)}"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile(
                            title = "Today's Homework",
                            subtitle = "আজকের হোমওয়ার্ক",
                            icon = Icons.Default.Today,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { onNavigate(AppScreen.TodaysHomework) },
                            testTag = "tile_todays_homework",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = "Previous & Dates",
                            subtitle = "তারিখ অনুযায়ী দেখুন",
                            icon = Icons.Default.History,
                            containerColor = semanticColors.infoContainer,
                            iconTint = semanticColors.onInfoContainer,
                            onClick = { onNavigate(AppScreen.DateWiseHomework()) },
                            testTag = "tile_date_wise_homework",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile(
                            title = "By Subject",
                            subtitle = "বিষয় অনুযায়ী",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            containerColor = semanticColors.warningContainer,
                            iconTint = semanticColors.onWarningContainer,
                            onClick = { onNavigate(AppScreen.SubjectWiseHomework) },
                            testTag = "tile_subject_wise_homework",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = "Notifications ($unreadNotificationCount)",
                            subtitle = "বিজ্ঞপ্তি ও প্রোফাইল",
                            icon = Icons.Default.Notifications,
                            containerColor = semanticColors.successContainer,
                            iconTint = semanticColors.onSuccessContainer,
                            onClick = { onNavigate(AppScreen.Notifications) },
                            testTag = "tile_notifications",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "📅 Today's Homework (${DateUtils.formatShort(todayKey)})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    TextButton(onClick = { onNavigate(AppScreen.TodaysHomework) }) {
                        Text("View All", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            when (homeworksState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        SectionCard(title = "Unable to load homework") {
                            Text(homeworksState.message, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                is UiState.Success -> {
                    if (todayList.isEmpty()) {
                        item(key = "empty_today") {
                            EmptyHomeworkState(
                                title = "No homework posted for today yet",
                                subtitle = "আজকের জন্য কোনো হোমওয়ার্ক এখনো দেওয়া হয়নি। আগের দিনের হোমওয়ার্ক দেখতে 'Previous & Dates' এ যান।"
                            )
                        }
                    } else {
                        items(todayList, key = { it.id }, contentType = { "homework_card" }) { hw ->
                            HomeworkItemCard(
                                homework = hw,
                                submission = subByHwId[hw.id],
                                onClick = { onOpenHomework(hw) }
                            )
                        }
                    }

                    if (previousList.isNotEmpty()) {
                        item(key = "previous_header") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "📖 Recent Previous Homework",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                TextButton(onClick = { onNavigate(AppScreen.DateWiseHomework()) }) {
                                    Text("Browse Dates", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        items(previousList, key = { "prev_${it.id}" }, contentType = { "homework_card" }) { hw ->
                            HomeworkItemCard(
                                homework = hw,
                                submission = subByHwId[hw.id],
                                onClick = { onOpenHomework(hw) }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSwitchAccount,
                    modifier = Modifier.fillMaxWidth().testTag("switch_role_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch Account / Portal Logout", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun TodaysHomeworkScreen(
    config: SchoolConfig,
    session: UserSession,
    homeworksState: UiState<List<Homework>>,
    submissions: List<HomeworkSubmission>,
    onBack: () -> Unit,
    onOpenHomework: (Homework) -> Unit
) {
    BackHandler(onBack = onBack)
    val todayKey = remember { DateUtils.todayKey() }
    var search by remember { mutableStateOf("") }
    val subByHwId = remember(submissions) { submissions.associateBy { it.homeworkId } }
    val filteredToday = remember(homeworksState, todayKey, search) {
        (homeworksState as? UiState.Success)?.data?.filter { hw ->
            hw.dateKey == todayKey && (
                search.isBlank() ||
                    hw.title.contains(search, true) ||
                    hw.subjectName.contains(search, true) ||
                    hw.description.contains(search, true) ||
                    hw.teacherName.contains(search, true)
                )
        }.orEmpty()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Today's Homework",
                subtitle = "${session.className}-${session.sectionName} • ${DateUtils.formatDisplay(todayKey)}",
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
                    placeholder = "Search subject, title or teacher..."
                )
            }
            when (homeworksState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(homeworksState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (filteredToday.isEmpty()) {
                        item(key = "empty_today_list") {
                            EmptyHomeworkState(
                                title = "No homework found for today",
                                subtitle = "আজকের তারিখে কোনো হোমওয়ার্ক পাওয়া যায়নি।"
                            )
                        }
                    } else {
                        items(filteredToday, key = { it.id }, contentType = { "homework_card" }) { hw ->
                            HomeworkItemCard(
                                homework = hw,
                                submission = subByHwId[hw.id],
                                onClick = { onOpenHomework(hw) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateWiseHomeworkScreen(
    config: SchoolConfig,
    session: UserSession,
    homeworksState: UiState<List<Homework>>,
    submissions: List<HomeworkSubmission>,
    initialDateKey: String?,
    onBack: () -> Unit,
    onOpenHomework: (Homework) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedDateKey by remember { mutableStateOf(initialDateKey ?: DateUtils.todayKey()) }
    var showAllDates by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val subByHwId = remember(submissions) { submissions.associateBy { it.homeworkId } }
    val groupedDateWise = remember(homeworksState, showAllDates, selectedDateKey, search) {
        (homeworksState as? UiState.Success)?.data?.filter { hw ->
            (showAllDates || hw.dateKey == selectedDateKey) && (
                search.isBlank() ||
                    hw.title.contains(search, true) ||
                    hw.subjectName.contains(search, true) ||
                    hw.description.contains(search, true)
                )
        }?.groupBy { it.dateKey }.orEmpty()
    }

    val quickDates = remember {
        listOf(
            "All Dates" to "ALL",
            "Today" to DateUtils.todayKey(),
            "Yesterday" to DateUtils.offsetDateKey(-1),
            DateUtils.formatShort(DateUtils.offsetDateKey(-2)) to DateUtils.offsetDateKey(-2)
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toMillis(selectedDateKey))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        selectedDateKey = DateUtils.toDateKey(millis)
                        showAllDates = false
                    }
                    showDatePicker = false
                }) { Text("Select", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Date-wise Homework",
                subtitle = "${session.className}-${session.sectionName} • Newest first",
                config = config,
                onBackClick = onBack,
                trailingActions = {
                    IconButton(onClick = { showDatePicker = true }, modifier = Modifier.testTag("pick_date_button")) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Pick date")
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
                SearchFieldBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Filter by subject or keyword..."
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickDates, key = { it.second }, contentType = { "quick_date_chip" }) { (label, key) ->
                        val selected = if (key == "ALL") showAllDates else (!showAllDates && selectedDateKey == key)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (key == "ALL") showAllDates = true
                                else {
                                    showAllDates = false
                                    selectedDateKey = key
                                }
                            },
                            label = { Text(label, fontWeight = FontWeight.Medium) }
                        )
                    }
                    item(key = "pick_date_chip") {
                        AssistChip(
                            onClick = { showDatePicker = true },
                            label = {
                                Text(
                                    if (showAllDates) "Pick Date" else DateUtils.formatDisplay(selectedDateKey),
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }

            when (homeworksState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(homeworksState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (groupedDateWise.isEmpty()) {
                        item(key = "empty_date_wise") {
                            EmptyHomeworkState(
                                title = "No homework on ${if (showAllDates) "any date" else DateUtils.formatDisplay(selectedDateKey)}",
                                subtitle = "অন্য কোনো তারিখ বেছে দেখুন।"
                            )
                        }
                    } else {
                        groupedDateWise.forEach { (dateKey, list) ->
                            item(key = "header_$dateKey", contentType = "date_header") {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "📅 ${DateUtils.formatDisplay(dateKey)} • ${session.className}-${session.sectionName}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            items(list, key = { it.id }, contentType = { "homework_card" }) { hw ->
                                HomeworkItemCard(
                                    homework = hw,
                                    submission = subByHwId[hw.id],
                                    onClick = { onOpenHomework(hw) }
                                )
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
fun SubjectWiseHomeworkScreen(
    config: SchoolConfig,
    session: UserSession,
    subjects: List<SchoolSubject>,
    homeworksState: UiState<List<Homework>>,
    submissions: List<HomeworkSubmission>,
    onBack: () -> Unit,
    onOpenHomework: (Homework) -> Unit
) {
    BackHandler(onBack = onBack)
    val classSubjects = remember(subjects, session.className) {
        subjects.filter { it.className == session.className }.map { it.name }.distinct()
    }
    var selectedSubject by remember { mutableStateOf("ALL") }
    val subByHwId = remember(submissions) { submissions.associateBy { it.homeworkId } }
    val filteredSubjectWise = remember(homeworksState, selectedSubject) {
        (homeworksState as? UiState.Success)?.data?.filter {
            selectedSubject == "ALL" || it.subjectName.equals(selectedSubject, ignoreCase = true)
        }.orEmpty()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Subject-wise Homework",
                subtitle = "${session.className}-${session.sectionName} • বিষয় অনুযায়ী",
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedSubject == "ALL",
                        onClick = { selectedSubject = "ALL" },
                        label = { Text("All Subjects", fontWeight = FontWeight.Medium) }
                    )
                    classSubjects.forEach { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj, fontWeight = FontWeight.Medium) }
                        )
                    }
                }
            }

            when (homeworksState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(homeworksState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (filteredSubjectWise.isEmpty()) {
                        item(key = "empty_subject_wise") {
                            EmptyHomeworkState(
                                title = "No homework for this subject",
                                subtitle = "এই বিষয়ের জন্য কোনো হোমওয়ার্ক এখনো নেই।"
                            )
                        }
                    } else {
                        items(filteredSubjectWise, key = { it.id }, contentType = { "homework_card" }) { hw ->
                            HomeworkItemCard(
                                homework = hw,
                                submission = subByHwId[hw.id],
                                onClick = { onOpenHomework(hw) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentProfileScreen(
    config: SchoolConfig,
    session: UserSession,
    studentProfile: StudentRecord?,
    onBack: () -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOutGoogle: () -> Unit
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Student Profile • প্রোফাইল",
                subtitle = config.schoolName,
                config = config,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(20.dp)
                    ) {
                        SchoolLogoBadge(config = config, size = 76.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = session.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = config.schoolName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(color = semanticColors.infoContainer, shape = MaterialTheme.shapes.small) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Class,
                                    contentDescription = null,
                                    tint = semanticColors.onInfoContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${session.className} • Section ${session.sectionName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.onInfoContainer
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Student Details • তথ্য") {
                    ProfileDetailRow("Student ID", studentProfile?.studentCode ?: (session.studentCode ?: session.profileId))
                    ProfileDetailRow("Class & Section", "${session.className} - ${session.sectionName}")
                    ProfileDetailRow("Roll Number", studentProfile?.rollNumber?.toString() ?: "-")
                    ProfileDetailRow("Parent / Guardian", studentProfile?.parentName?.ifBlank { "-" } ?: "-")
                    ProfileDetailRow("Registered Mobile", studentProfile?.mobile?.ifBlank { "-" } ?: "-")
                    ProfileDetailRow("Academic Session", config.academicSession)
                }
            }

            item {
                Button(
                    onClick = onSwitchAccount,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch Student / Role Login", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSignOutGoogle,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Sign out from Google Account", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f).padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.55f)
        )
    }
}
