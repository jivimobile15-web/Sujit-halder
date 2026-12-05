package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutWithCleanup
import com.example.data.AdminRepository
import com.example.data.SchoolRepository
import com.example.data.model.AppScreen
import com.example.data.model.UiState
import com.example.data.model.UserSession
import com.example.ui.screens.AdminClassSectionManagementScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminHomeworkManagementScreen
import com.example.ui.screens.AdminNotificationManagementScreen
import com.example.ui.screens.AdminSchoolSettingsScreen
import com.example.ui.screens.AdminStudentManagementScreen
import com.example.ui.screens.AdminSubjectManagementScreen
import com.example.ui.screens.AdminTeacherManagementScreen
import com.example.ui.screens.AttachmentViewerScreen
import com.example.ui.screens.DateWiseHomeworkScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.HomeworkDetailsScreen
import com.example.ui.screens.HomeworkEditorScreen
import com.example.ui.screens.HomeworkReportScreen
import com.example.ui.screens.HomeworkSubmissionScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PortalLoginScreen
import com.example.ui.screens.SchoolSplashScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudentProfileScreen
import com.example.ui.screens.SubjectWiseHomeworkScreen
import com.example.ui.screens.TeacherDashboardScreen
import com.example.ui.screens.TeacherHomeworkHistoryScreen
import com.example.ui.screens.TodaysHomeworkScreen
import com.example.ui.theme.RadharaniSchoolTheme
import com.example.viewmodel.SchoolViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

private fun getConfiguredFirestore(databaseId: String): FirebaseFirestore {
    val db = FirebaseFirestore.getInstance(databaseId)
    runCatching {
        db.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(
                PersistentCacheSettings.newBuilder()
                    .setSizeBytes(100L * 1024L * 1024L)
                    .build()
            )
            .build()
    }
    return db
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RadharaniSchoolTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    var splashCompleted by remember { mutableStateOf(false) }
    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    if (!splashCompleted) {
        SchoolSplashScreen(onFinished = { splashCompleted = true })
        return
    }

    val user = currentUser
    if (user == null) {
        GoogleAuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedAppContainer(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = user.displayName.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedAppContainer(
    uid: String,
    email: String,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SchoolViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = getConfiguredFirestore(databaseId)
                SchoolViewModel(
                    schoolRepo = SchoolRepository(db),
                    adminRepo = AdminRepository(db),
                    currentUserId = uid,
                    currentUserEmail = email,
                    currentUserDisplayName = displayName
                )
            }
        }
    )

    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val sessionState by viewModel.userSession.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val performGoogleSignOut: () -> Unit = {
        signOutWithCleanup(
            credentialManager = credentialManager,
            scope = scope,
            beforeSignOut = { viewModel.logoutPortalOnly() }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { outerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(outerPadding)) {
            when (val sState = sessionState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = sState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = performGoogleSignOut) {
                                Text("Sign Out & Retry", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val session = sState.data
                    LaunchedEffect(session?.role, session?.profileId) {
                        viewModel.syncRootScreenForSession(session)
                    }
                    if (session == null) {
                        PortalLoginScreen(
                            config = config,
                            currentUserEmail = email,
                            isBootstrappedAdminEmail = viewModel.isBootstrappedAdminEmail,
                            isBusy = isBusy,
                            statusMessage = statusMessage,
                            onLoginSubmit = { role, id, pass -> viewModel.loginPortal(role, id, pass) },
                            onSignOutGoogle = performGoogleSignOut,
                            onDismissMessage = { viewModel.clearStatusMessage() }
                        )
                    } else {
                        PortalRouter(
                            viewModel = viewModel,
                            session = session,
                            onSignOutGoogle = performGoogleSignOut
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalRouter(
    viewModel: SchoolViewModel,
    session: UserSession,
    onSignOutGoogle: () -> Unit
) {
    val config by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val homeworksState by viewModel.homeworks.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val readNotifIds by viewModel.readNotificationIds.collectAsStateWithLifecycle()
    val submissions by viewModel.studentSubmissions.collectAsStateWithLifecycle()
    val studentProfile by viewModel.studentProfile.collectAsStateWithLifecycle()
    val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
    val allTeachers by viewModel.allTeachers.collectAsStateWithLifecycle()
    val screenStack by viewModel.screenStack.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val loadedAttachment by viewModel.loadedAttachment.collectAsStateWithLifecycle()
    val loadedSubmissionFile by viewModel.loadedSubmissionFile.collectAsStateWithLifecycle()
    val isAttachmentLoading by viewModel.isAttachmentLoading.collectAsStateWithLifecycle()
    val reportState by viewModel.reportData.collectAsStateWithLifecycle()
    val studentLimit by viewModel.studentLimit.collectAsStateWithLifecycle()
    val teacherLimit by viewModel.teacherLimit.collectAsStateWithLifecycle()
    val homeworkLimit by viewModel.adminHomeworkLimit.collectAsStateWithLifecycle()
    val notificationLimit by viewModel.notificationLimit.collectAsStateWithLifecycle()

    val unreadCount = remember(notifications, readNotifIds) {
        notifications.count { it.id !in readNotifIds }
    }
    val allHomeworkList = (homeworksState as? UiState.Success)?.data ?: emptyList()

    val currentScreen = screenStack.lastOrNull() ?: return
    val saveableStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(currentScreen) {
        viewModel.onScreenEntered(currentScreen)
    }

    val routeKey = remember(currentScreen) {
        when (currentScreen) {
            is AppScreen.DateWiseHomework -> "date_wise_${currentScreen.initialDateKey.orEmpty()}"
            is AppScreen.HomeworkDetails -> "hw_detail_${currentScreen.homeworkId}"
            is AppScreen.AttachmentViewer -> "att_viewer_${currentScreen.attachmentId}"
            is AppScreen.HomeworkSubmissionScreen -> "hw_sub_${currentScreen.homeworkId}"
            is AppScreen.EditHomework -> "edit_hw_${currentScreen.homeworkId}"
            is AppScreen.HomeworkReport -> "report_${currentScreen.homeworkId}"
            else -> currentScreen::class.simpleName ?: currentScreen.toString()
        }
    }

    saveableStateHolder.SaveableStateProvider(routeKey) {
        when (currentScreen) {
            is AppScreen.StudentDashboard -> StudentDashboardScreen(
                config = config,
                session = session,
                homeworksState = homeworksState,
                submissions = submissions,
                unreadNotificationCount = unreadCount,
                onNavigate = { viewModel.navigateTo(it) },
                onOpenHomework = { viewModel.openHomeworkDetails(it, session) },
                onSwitchAccount = { viewModel.switchPortalRole() }
            )

            is AppScreen.TodaysHomework -> TodaysHomeworkScreen(
                config = config,
                session = session,
                homeworksState = homeworksState,
                submissions = submissions,
                onBack = { viewModel.navigateBack() },
                onOpenHomework = { viewModel.openHomeworkDetails(it, session) }
            )

            is AppScreen.DateWiseHomework -> DateWiseHomeworkScreen(
                config = config,
                session = session,
                homeworksState = homeworksState,
                submissions = submissions,
                initialDateKey = currentScreen.initialDateKey,
                onBack = { viewModel.navigateBack() },
                onOpenHomework = { viewModel.openHomeworkDetails(it, session) }
            )

            is AppScreen.SubjectWiseHomework -> SubjectWiseHomeworkScreen(
                config = config,
                session = session,
                subjects = subjects,
                homeworksState = homeworksState,
                submissions = submissions,
                onBack = { viewModel.navigateBack() },
                onOpenHomework = { viewModel.openHomeworkDetails(it, session) }
            )

            is AppScreen.HomeworkDetails -> {
                val hw = allHomeworkList.firstOrNull { it.id == currentScreen.homeworkId }
                val sub = submissions.firstOrNull { it.homeworkId == currentScreen.homeworkId }
                HomeworkDetailsScreen(
                    config = config,
                    session = session,
                    homework = hw,
                    submission = sub,
                    onBack = { viewModel.navigateBack() },
                    onOpenAttachment = { attId, name, mime, isSub ->
                        viewModel.openAttachment(attId, name, mime, isSub)
                    },
                    onOpenSubmission = { target ->
                        viewModel.navigateTo(AppScreen.HomeworkSubmissionScreen(target.id))
                    },
                    onOpenReport = { target -> viewModel.openHomeworkReport(target) },
                    onEditHomework = { target -> viewModel.navigateTo(AppScreen.EditHomework(target.id)) }
                )
            }

            is AppScreen.AttachmentViewer -> AttachmentViewerScreen(
                config = config,
                fileName = currentScreen.fileName,
                mimeType = currentScreen.mimeType,
                attachment = loadedAttachment,
                submissionFile = loadedSubmissionFile,
                isLoading = isAttachmentLoading,
                onBack = { viewModel.navigateBack() },
                onStatusMessage = { viewModel.showStatus(it) }
            )

            is AppScreen.Notifications -> NotificationsScreen(
                config = config,
                notifications = notifications,
                readIds = readNotifIds,
                onBack = { viewModel.navigateBack() },
                onNotificationClick = { notif ->
                    viewModel.markNotificationAsRead(notif.id)
                    val targetHw = notif.homeworkId?.let { id -> allHomeworkList.firstOrNull { it.id == id } }
                    if (targetHw != null) {
                        viewModel.openHomeworkDetails(targetHw, session)
                    }
                },
                canLoadMore = notifications.size.toLong() >= notificationLimit,
                onLoadMore = { viewModel.loadMoreNotifications() }
            )

            is AppScreen.StudentProfile -> StudentProfileScreen(
                config = config,
                session = session,
                studentProfile = studentProfile,
                onBack = { viewModel.navigateBack() },
                onSwitchAccount = { viewModel.switchPortalRole() },
                onSignOutGoogle = onSignOutGoogle
            )

            is AppScreen.HomeworkSubmissionScreen -> {
                val hw = allHomeworkList.firstOrNull { it.id == currentScreen.homeworkId }
                val existingSub = submissions.firstOrNull { it.homeworkId == currentScreen.homeworkId }
                HomeworkSubmissionScreen(
                    config = config,
                    session = session,
                    homework = hw,
                    existingSubmission = existingSub,
                    isBusy = isBusy,
                    onBack = { viewModel.navigateBack() },
                    onSubmit = { note, att ->
                        if (hw != null) {
                            viewModel.submitStudentHomework(hw, session, note, att) {
                                viewModel.navigateBack()
                            }
                        }
                    },
                    onError = { viewModel.showStatus(it) }
                )
            }

            is AppScreen.TeacherDashboard -> TeacherDashboardScreen(
                config = config,
                session = session,
                homeworksState = homeworksState,
                unreadNotificationCount = unreadCount,
                onNavigate = { viewModel.navigateTo(it) },
                onOpenHomework = { viewModel.openHomeworkDetails(it, session) },
                onOpenReport = { viewModel.openHomeworkReport(it) },
                onSwitchAccount = { viewModel.switchPortalRole() }
            )

            is AppScreen.AddHomework -> HomeworkEditorScreen(
                config = config,
                session = session,
                classes = classes,
                subjects = subjects,
                editingHomework = null,
                isBusy = isBusy,
                onBack = { viewModel.navigateBack() },
                onSave = { title, desc, cls, sec, subj, dateKey, _, newAtts ->
                    viewModel.publishHomework(title, desc, cls, sec, subj, dateKey, session, newAtts) {
                        viewModel.navigateBack()
                    }
                },
                onError = { viewModel.showStatus(it) }
            )

            is AppScreen.EditHomework -> {
                val hw = allHomeworkList.firstOrNull { it.id == currentScreen.homeworkId }
                HomeworkEditorScreen(
                    config = config,
                    session = session,
                    classes = classes,
                    subjects = subjects,
                    editingHomework = hw,
                    isBusy = isBusy,
                    onBack = { viewModel.navigateBack() },
                    onSave = { title, desc, cls, sec, subj, dateKey, existingMetas, newAtts ->
                        if (hw != null) {
                            viewModel.updateHomework(hw.id, title, desc, cls, sec, subj, dateKey, existingMetas, newAtts) {
                                viewModel.navigateBack()
                            }
                        }
                    },
                    onError = { viewModel.showStatus(it) }
                )
            }

            is AppScreen.TeacherHomeworkHistory -> TeacherHomeworkHistoryScreen(
                config = config,
                session = session,
                homeworksState = homeworksState,
                onBack = { viewModel.navigateBack() },
                onOpenHomework = { viewModel.openHomeworkDetails(it, session) },
                onEditHomework = { viewModel.navigateTo(AppScreen.EditHomework(it.id)) },
                onDeleteHomework = { viewModel.deleteHomework(it.id) },
                onOpenReport = { viewModel.openHomeworkReport(it) }
            )

            is AppScreen.HomeworkReport -> {
                val hw = allHomeworkList.firstOrNull { it.id == currentScreen.homeworkId }
                HomeworkReportScreen(
                    config = config,
                    homework = hw,
                    reportState = reportState,
                    isBusy = isBusy,
                    onBack = { viewModel.navigateBack() },
                    onOpenSubmissionFile = { fileId, name, mime ->
                        viewModel.openAttachment(fileId, name, mime, isSubmissionFile = true)
                    },
                    onMarkChecked = { sub, remark ->
                        if (hw != null) {
                            viewModel.reviewStudentSubmission(hw, sub.id, remark, session)
                        }
                    }
                )
            }

            is AppScreen.AdminDashboard -> AdminDashboardScreen(
                config = config,
                session = session,
                students = allStudents,
                teachers = allTeachers,
                classes = classes,
                homeworksState = homeworksState,
                unreadNotificationCount = unreadCount,
                isBusy = isBusy,
                onNavigate = { viewModel.navigateTo(it) },
                onSeedSampleData = { viewModel.seedSampleSchoolData() },
                onSwitchAccount = { viewModel.switchPortalRole() }
            )

            is AppScreen.AdminStudentManagement -> AdminStudentManagementScreen(
                config = config,
                classes = classes,
                students = allStudents,
                isBusy = isBusy,
                onBack = { viewModel.navigateBack() },
                onSaveStudent = { id, code, name, mobile, cls, sec, roll, parent, pass, active, onDone ->
                    viewModel.saveStudent(id, code, name, mobile, cls, sec, roll, parent, pass, active, onDone)
                },
                onDeleteStudent = { viewModel.deleteStudent(it) },
                canLoadMore = allStudents.size.toLong() >= studentLimit,
                onLoadMore = { viewModel.loadMoreStudents() }
            )

            is AppScreen.AdminTeacherManagement -> AdminTeacherManagementScreen(
                config = config,
                classes = classes,
                subjects = subjects,
                teachers = allTeachers,
                isBusy = isBusy,
                onBack = { viewModel.navigateBack() },
                onSaveTeacher = { id, code, name, mobile, email, clsList, secList, subjList, pass, active, onDone ->
                    viewModel.saveTeacher(id, code, name, mobile, email, clsList, secList, subjList, pass, active, onDone)
                },
                onDeleteTeacher = { viewModel.deleteTeacher(it) },
                canLoadMore = allTeachers.size.toLong() >= teacherLimit,
                onLoadMore = { viewModel.loadMoreTeachers() }
            )

            is AppScreen.AdminClassSectionManagement -> AdminClassSectionManagementScreen(
                config = config,
                classes = classes,
                isBusy = isBusy,
                onBack = { viewModel.navigateBack() },
                onSaveClass = { id, name, order, sections, onDone ->
                    viewModel.saveSchoolClass(id, name, order, sections, onDone)
                },
                onDeleteClass = { viewModel.deleteSchoolClass(it) }
            )

            is AppScreen.AdminSubjectManagement -> AdminSubjectManagementScreen(
                config = config,
                classes = classes,
                subjects = subjects,
                isBusy = isBusy,
                onBack = { viewModel.navigateBack() },
                onSaveSubject = { id, cls, name, bn, color, onDone ->
                    viewModel.saveSubject(id, cls, name, bn, color, onDone)
                },
                onDeleteSubject = { viewModel.deleteSubject(it) }
            )

            is AppScreen.AdminHomeworkManagement -> AdminHomeworkManagementScreen(
                config = config,
                classes = classes,
                subjects = subjects,
                teachers = allTeachers,
                homeworksState = homeworksState,
                onBack = { viewModel.navigateBack() },
                onAddHomework = { viewModel.navigateTo(AppScreen.AddHomework) },
                onOpenHomework = { viewModel.openHomeworkDetails(it, session) },
                onEditHomework = { viewModel.navigateTo(AppScreen.EditHomework(it.id)) },
                onDeleteHomework = { viewModel.deleteHomework(it.id) },
                onOpenReport = { viewModel.openHomeworkReport(it) },
                canLoadMore = allHomeworkList.size.toLong() >= homeworkLimit,
                onLoadMore = { viewModel.loadMoreHomeworks() }
            )

            is AppScreen.AdminNotificationManagement -> AdminNotificationManagementScreen(
                config = config,
                session = session,
                classes = classes,
                notifications = notifications,
                isBusy = isBusy,
                onBack = { viewModel.navigateBack() },
                onSendNotification = { title, msg, role, cls, sec, onDone ->
                    viewModel.sendNotification(title, msg, role, cls, sec, session.displayName, onDone)
                },
                onDeleteNotification = { viewModel.deleteNotification(it) },
                canLoadMore = notifications.size.toLong() >= notificationLimit,
                onLoadMore = { viewModel.loadMoreNotifications() }
            )

            is AppScreen.AdminSchoolSettings -> AdminSchoolSettingsScreen(
                config = config,
                isBusy = isBusy,
                onBack = { viewModel.navigateBack() },
                onSaveConfig = { updated -> viewModel.updateSchoolConfig(updated) },
                onError = { viewModel.showStatus(it) }
            )
        }
    }
}
