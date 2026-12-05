package com.example.viewmodel

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.data.DateUtils
import com.example.data.SchoolRepository
import com.example.data.model.AppNotification
import com.example.data.model.AppScreen
import com.example.data.model.AttachmentMeta
import com.example.data.model.Homework
import com.example.data.model.HomeworkAttachment
import com.example.data.model.HomeworkSubmission
import com.example.data.model.HomeworkView
import com.example.data.model.PendingAttachment
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolSubject
import com.example.data.model.StudentRecord
import com.example.data.model.SubmissionFile
import com.example.data.model.TeacherRecord
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HomeworkReportData(
    val students: List<StudentRecord> = emptyList(),
    val views: List<HomeworkView> = emptyList(),
    val submissions: List<HomeworkSubmission> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModel(
    private val schoolRepo: SchoolRepository,
    private val adminRepo: AdminRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String
) : ViewModel() {

    private companion object {
        const val TAG = "SchoolViewModel"
        const val STOP_TIMEOUT_MILLIS = 30_000L
        const val ADMIN_EMAIL = "sujithalder15@gmail.com"
        const val PAGE_SIZE = 60L
        const val NOTIF_PAGE_SIZE = 50L
    }

    val isBootstrappedAdminEmail: Boolean =
        currentUserEmail.equals(ADMIN_EMAIL, ignoreCase = true)

    private var reportJob: Job? = null
    private var attachmentJob: Job? = null
    private var defaultSetupChecked = false
    private var lastTouchedStudentId: String? = null

    private val classesRequested = MutableStateFlow(false)
    private val subjectsRequested = MutableStateFlow(false)

    private val _adminHomeworkLimit = MutableStateFlow(PAGE_SIZE)
    val adminHomeworkLimit: StateFlow<Long> = _adminHomeworkLimit.asStateFlow()

    private val _studentLimit = MutableStateFlow(PAGE_SIZE)
    val studentLimit: StateFlow<Long> = _studentLimit.asStateFlow()

    private val _teacherLimit = MutableStateFlow(PAGE_SIZE)
    val teacherLimit: StateFlow<Long> = _teacherLimit.asStateFlow()

    private val _notificationLimit = MutableStateFlow(NOTIF_PAGE_SIZE)
    val notificationLimit: StateFlow<Long> = _notificationLimit.asStateFlow()

    private fun <T> Flow<T>.toSafeUiState(defaultMessage: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, defaultMessage, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: defaultMessage))
            }

    private fun <T> Flow<List<T>>.toSafeList(label: String): StateFlow<List<T>> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error loading $label", firestoreError ?: error)
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val schoolConfig: StateFlow<SchoolConfig> = schoolRepo.observeSchoolConfig()
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(SchoolConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SchoolConfig())

    val userSession: StateFlow<UiState<UserSession?>> = schoolRepo.observeUserSession(currentUserId)
        .toSafeUiState("Failed to load active session")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val activeSession: Flow<UserSession?> = userSession.map { (it as? UiState.Success)?.data }

    // Lazy-loaded only when a screen needs classes or subjects
    val classes: StateFlow<List<SchoolClass>> = classesRequested
        .flatMapLatest { requested ->
            if (requested) schoolRepo.observeClasses() else flowOf(emptyList())
        }
        .toSafeList("classes")

    val subjects: StateFlow<List<SchoolSubject>> = subjectsRequested
        .flatMapLatest { requested ->
            if (requested) schoolRepo.observeSubjects() else flowOf(emptyList())
        }
        .toSafeList("subjects")

    val homeworks: StateFlow<UiState<List<Homework>>> = activeSession
        .flatMapLatest { session ->
            when (session?.userRole) {
                UserRole.STUDENT -> schoolRepo.observeStudentHomeworks(session.className, session.sectionName)
                    .toSafeUiState("Failed to load student homework")
                UserRole.TEACHER -> schoolRepo.observeTeacherHomeworks(session.profileId)
                    .toSafeUiState("Failed to load teacher homework")
                UserRole.ADMIN -> _adminHomeworkLimit.flatMapLatest { limit ->
                    schoolRepo.observeAllHomeworks(limit)
                }.toSafeUiState("Failed to load all homework")
                null -> flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val notifications: StateFlow<List<AppNotification>> = activeSession
        .flatMapLatest { session ->
            when (session?.userRole) {
                UserRole.STUDENT -> schoolRepo.observeNotificationsForStudent(session.className)
                    .map { list ->
                        list.filter { n ->
                            (n.targetRole == "ALL" || n.targetRole == "STUDENT") &&
                                (n.sectionName == "ALL" || n.sectionName == session.sectionName)
                        }
                    }
                UserRole.TEACHER -> _notificationLimit.flatMapLatest { limit ->
                    schoolRepo.observeAllNotifications(limit)
                }.map { list ->
                    list.filter { n ->
                        (n.targetRole == "ALL" || n.targetRole == "TEACHER") &&
                            (n.className == "ALL" || n.className in session.assignedClasses)
                    }
                }
                UserRole.ADMIN -> _notificationLimit.flatMapLatest { limit ->
                    schoolRepo.observeAllNotifications(limit)
                }
                null -> flowOf(emptyList())
            }
        }
        .toSafeList("notifications")

    val readNotificationIds: StateFlow<Set<String>> = schoolRepo.observeNotificationReads(currentUserId)
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val studentSubmissions: StateFlow<List<HomeworkSubmission>> = activeSession
        .flatMapLatest { session ->
            if (session?.userRole == UserRole.STUDENT) {
                schoolRepo.observeStudentSubmissions(session.profileId)
            } else {
                flowOf(emptyList())
            }
        }
        .toSafeList("submissions")

    val allStudents: StateFlow<List<StudentRecord>> = activeSession
        .flatMapLatest { session ->
            if (session?.userRole == UserRole.ADMIN) {
                _studentLimit.flatMapLatest { limit -> adminRepo.observeAllStudents(limit) }
            } else {
                flowOf(emptyList())
            }
        }
        .toSafeList("students")

    val allTeachers: StateFlow<List<TeacherRecord>> = activeSession
        .flatMapLatest { session ->
            if (session?.userRole == UserRole.ADMIN) {
                _teacherLimit.flatMapLatest { limit -> adminRepo.observeAllTeachers(limit) }
            } else {
                flowOf(emptyList())
            }
        }
        .toSafeList("teachers")

    private val _screenStack = MutableStateFlow<List<AppScreen>>(emptyList())
    val screenStack: StateFlow<List<AppScreen>> = _screenStack.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _studentProfile = MutableStateFlow<StudentRecord?>(null)
    val studentProfile: StateFlow<StudentRecord?> = _studentProfile.asStateFlow()

    private val _loadedAttachment = MutableStateFlow<HomeworkAttachment?>(null)
    val loadedAttachment: StateFlow<HomeworkAttachment?> = _loadedAttachment.asStateFlow()

    private val _loadedSubmissionFile = MutableStateFlow<SubmissionFile?>(null)
    val loadedSubmissionFile: StateFlow<SubmissionFile?> = _loadedSubmissionFile.asStateFlow()

    private val _isAttachmentLoading = MutableStateFlow(false)
    val isAttachmentLoading: StateFlow<Boolean> = _isAttachmentLoading.asStateFlow()

    private val _reportData = MutableStateFlow<UiState<HomeworkReportData>>(UiState.Loading)
    val reportData: StateFlow<UiState<HomeworkReportData>> = _reportData.asStateFlow()

    // Search & filter states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showStatus(message: String) {
        _statusMessage.value = message
    }

    fun ensureClassesLoaded() {
        if (!classesRequested.value) classesRequested.value = true
    }

    fun ensureSubjectsLoaded() {
        if (!subjectsRequested.value) subjectsRequested.value = true
    }

    fun loadMoreHomeworks() {
        _adminHomeworkLimit.value += PAGE_SIZE
    }

    fun loadMoreStudents() {
        _studentLimit.value += PAGE_SIZE
    }

    fun loadMoreTeachers() {
        _teacherLimit.value += PAGE_SIZE
    }

    fun loadMoreNotifications() {
        _notificationLimit.value += NOTIF_PAGE_SIZE
    }

    fun onScreenEntered(screen: AppScreen) {
        when (screen) {
            AppScreen.SubjectWiseHomework -> ensureSubjectsLoaded()
            AppScreen.AddHomework, is AppScreen.EditHomework -> {
                ensureClassesLoaded()
                ensureSubjectsLoaded()
            }
            AppScreen.AdminDashboard,
            AppScreen.AdminStudentManagement,
            AppScreen.AdminClassSectionManagement,
            AppScreen.AdminNotificationManagement -> ensureClassesLoaded()
            AppScreen.AdminTeacherManagement,
            AppScreen.AdminSubjectManagement,
            AppScreen.AdminHomeworkManagement -> {
                ensureClassesLoaded()
                ensureSubjectsLoaded()
            }
            else -> Unit
        }
    }

    fun syncRootScreenForSession(session: UserSession?) {
        if (session == null) {
            _screenStack.value = emptyList()
            return
        }
        val expectedRoot = when (session.userRole) {
            UserRole.STUDENT -> AppScreen.StudentDashboard
            UserRole.TEACHER -> AppScreen.TeacherDashboard
            UserRole.ADMIN -> AppScreen.AdminDashboard
        }
        val current = _screenStack.value
        if (current.isEmpty() || current.first() != expectedRoot) {
            _screenStack.value = listOf(expectedRoot)
        }
        if (session.userRole == UserRole.STUDENT) {
            if (_studentProfile.value?.id != session.profileId) {
                viewModelScope.launch {
                    schoolRepo.getStudentProfile(session.profileId).onSuccess {
                        _studentProfile.value = it
                    }
                }
            }
            if (lastTouchedStudentId != session.profileId) {
                lastTouchedStudentId = session.profileId
                viewModelScope.launch {
                    schoolRepo.touchStudentLastActive(session.profileId)
                }
            }
        } else if (session.userRole == UserRole.ADMIN) {
            ensureClassesLoaded()
            if (!defaultSetupChecked) {
                defaultSetupChecked = true
                viewModelScope.launch {
                    adminRepo.ensureDefaultSchoolSetup()
                }
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        onScreenEntered(screen)
        _screenStack.value = _screenStack.value + screen
    }

    fun navigateBack() {
        val current = _screenStack.value
        if (current.size > 1) {
            val popped = current.last()
            if (popped is AppScreen.HomeworkReport) {
                reportJob?.cancel()
                reportJob = null
            } else if (popped is AppScreen.AttachmentViewer) {
                attachmentJob?.cancel()
                attachmentJob = null
            }
            _screenStack.value = current.dropLast(1)
        }
    }

    fun loginPortal(role: UserRole, identifier: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = if (role == UserRole.ADMIN) {
                if (!isBootstrappedAdminEmail) {
                    Result.failure(IllegalAccessException("Only authorized School Admin Google account ($ADMIN_EMAIL) can enter Admin Panel."))
                } else {
                    schoolRepo.loginAsAdmin(currentUserDisplayName)
                }
            } else {
                schoolRepo.loginWithCredentials(role, identifier, password)
            }
            _isBusy.value = false
            res.onSuccess { session ->
                syncRootScreenForSession(session)
                _statusMessage.value = "Welcome, ${session.displayName}!"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Login failed"
            }
        }
    }

    suspend fun logoutPortalOnly() {
        reportJob?.cancel()
        reportJob = null
        attachmentJob?.cancel()
        attachmentJob = null
        defaultSetupChecked = false
        lastTouchedStudentId = null
        classesRequested.value = false
        subjectsRequested.value = false
        schoolRepo.clearSession()
        _screenStack.value = emptyList()
        _studentProfile.value = null
    }

    fun switchPortalRole() {
        viewModelScope.launch {
            _isBusy.value = true
            logoutPortalOnly()
            _isBusy.value = false
        }
    }

    fun openHomeworkDetails(homework: Homework, session: UserSession) {
        navigateTo(AppScreen.HomeworkDetails(homework.id))
        if (session.userRole == UserRole.STUDENT) {
            viewModelScope.launch {
                schoolRepo.markHomeworkViewed(homework, session)
            }
        }
    }

    fun openAttachment(attachmentId: String, fileName: String, mimeType: String, isSubmissionFile: Boolean = false) {
        attachmentJob?.cancel()
        _loadedAttachment.value = null
        _loadedSubmissionFile.value = null
        _isAttachmentLoading.value = true
        navigateTo(AppScreen.AttachmentViewer(attachmentId, fileName, mimeType, isSubmissionFile))
        attachmentJob = viewModelScope.launch {
            if (isSubmissionFile) {
                schoolRepo.getSubmissionFile(attachmentId)
                    .onSuccess { _loadedSubmissionFile.value = it }
                    .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to load file" }
            } else {
                schoolRepo.getAttachment(attachmentId)
                    .onSuccess { _loadedAttachment.value = it }
                    .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to load attachment" }
            }
            _isAttachmentLoading.value = false
        }
    }

    fun submitStudentHomework(
        homework: Homework,
        session: UserSession,
        note: String,
        attachment: PendingAttachment?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val existing = studentSubmissions.value.firstOrNull { it.homeworkId == homework.id }
            schoolRepo.submitHomework(homework, session, note, attachment, existing)
                .onSuccess {
                    _statusMessage.value = "Homework submitted successfully!"
                    onDone()
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Submission failed"
                }
            _isBusy.value = false
        }
    }

    fun markNotificationAsRead(notificationId: String) {
        viewModelScope.launch {
            schoolRepo.markNotificationRead(notificationId)
        }
    }

    fun publishHomework(
        title: String,
        description: String,
        className: String,
        sectionName: String,
        subjectName: String,
        dateKey: String,
        session: UserSession,
        attachments: List<PendingAttachment>,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            schoolRepo.publishHomework(
                title = title,
                description = description,
                className = className,
                sectionName = sectionName,
                subjectName = subjectName,
                dateKey = dateKey,
                teacherId = session.profileId,
                teacherName = session.displayName,
                pendingAttachments = attachments
            ).onSuccess {
                _statusMessage.value = "Homework published & students notified!"
                onDone()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to publish homework"
            }
            _isBusy.value = false
        }
    }

    fun updateHomework(
        homeworkId: String,
        title: String,
        description: String,
        className: String,
        sectionName: String,
        subjectName: String,
        dateKey: String,
        existingMetas: List<AttachmentMeta>,
        newAttachments: List<PendingAttachment>,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            schoolRepo.updateHomework(
                homeworkId, title, description, className, sectionName, subjectName, dateKey, existingMetas, newAttachments
            ).onSuccess {
                _statusMessage.value = "Homework updated!"
                onDone()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Update failed"
            }
            _isBusy.value = false
        }
    }

    fun deleteHomework(homeworkId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            schoolRepo.deleteHomework(homeworkId)
                .onSuccess {
                    _statusMessage.value = "Homework deleted."
                    onDone()
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Delete failed"
                }
            _isBusy.value = false
        }
    }

    fun openHomeworkReport(homework: Homework) {
        navigateTo(AppScreen.HomeworkReport(homework.id))
        loadHomeworkReport(homework)
    }

    fun loadHomeworkReport(homework: Homework) {
        reportJob?.cancel()
        _reportData.value = UiState.Loading
        reportJob = viewModelScope.launch {
            val studentsRes = schoolRepo.getStudentsForClassSection(homework.className, homework.sectionName)
            studentsRes.onFailure { err ->
                _reportData.value = UiState.Error(err.localizedMessage ?: "Could not load student list")
                return@launch
            }
            val classStudents = studentsRes.getOrDefault(emptyList())
            combine(
                schoolRepo.observeHomeworkViews(homework.id, homework.className),
                schoolRepo.observeHomeworkSubmissions(homework.id, homework.className)
            ) { views, subs ->
                HomeworkReportData(students = classStudents, views = views, submissions = subs)
            }.catch { err ->
                val firestoreError = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && err is CancellationException) throw err
                _reportData.value = UiState.Error((firestoreError ?: err).localizedMessage ?: "Failed to load report")
            }.collect { data ->
                _reportData.value = UiState.Success(data)
            }
        }
    }

    fun reviewStudentSubmission(
        homework: Homework,
        submissionId: String,
        remark: String,
        session: UserSession
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            schoolRepo.reviewSubmission(submissionId, remark, session.profileId, session.displayName)
                .onSuccess {
                    _statusMessage.value = "Submission marked as Checked!"
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to save remark"
                }
            _isBusy.value = false
        }
    }

    // Admin actions
    fun seedSampleSchoolData() {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.seedSampleSchoolData()
                .onSuccess { _statusMessage.value = it }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Setup failed" }
            _isBusy.value = false
        }
    }

    fun saveStudent(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.saveStudent(existingId, studentCode, name, mobile, className, sectionName, rollNumber, parentName, password, active)
                .onSuccess {
                    _statusMessage.value = "Student saved successfully!"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save student" }
            _isBusy.value = false
        }
    }

    fun deleteStudent(student: StudentRecord) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.deleteStudent(student)
                .onSuccess { _statusMessage.value = "Student removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to remove student" }
            _isBusy.value = false
        }
    }

    fun saveTeacher(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.saveTeacher(existingId, teacherCode, name, mobile, email, assignedClasses, assignedSections, assignedSubjects, password, active)
                .onSuccess {
                    _statusMessage.value = "Teacher saved successfully!"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save teacher" }
            _isBusy.value = false
        }
    }

    fun deleteTeacher(teacher: TeacherRecord) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.deleteTeacher(teacher)
                .onSuccess { _statusMessage.value = "Teacher removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to remove teacher" }
            _isBusy.value = false
        }
    }

    fun saveSchoolClass(existingId: String?, name: String, sortOrder: Long, sections: List<String>, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.saveSchoolClass(existingId, name, sortOrder, sections)
                .onSuccess {
                    _statusMessage.value = "Class saved!"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save class" }
            _isBusy.value = false
        }
    }

    fun deleteSchoolClass(item: SchoolClass) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.deleteSchoolClass(item)
                .onSuccess { _statusMessage.value = "Class deleted." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete class" }
            _isBusy.value = false
        }
    }

    fun saveSubject(existingId: String?, className: String, name: String, bengaliName: String, colorHex: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.saveSubject(existingId, className, name, bengaliName, colorHex)
                .onSuccess {
                    _statusMessage.value = "Subject saved!"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save subject" }
            _isBusy.value = false
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.deleteSubject(subjectId)
                .onSuccess { _statusMessage.value = "Subject removed." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete subject" }
            _isBusy.value = false
        }
    }

    fun sendNotification(
        title: String,
        message: String,
        targetRole: String,
        className: String,
        sectionName: String,
        senderName: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.sendNotification(title, message, targetRole, className, sectionName, senderName)
                .onSuccess {
                    _statusMessage.value = "Notification sent!"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to send notification" }
            _isBusy.value = false
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.deleteNotification(id)
                .onSuccess { _statusMessage.value = "Notification deleted." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete notification" }
            _isBusy.value = false
        }
    }

    fun updateSchoolConfig(config: SchoolConfig, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.updateSchoolConfig(config)
                .onSuccess {
                    _statusMessage.value = "School settings updated!"
                    onDone()
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update settings" }
            _isBusy.value = false
        }
    }

    fun defaultDateKey(): String = DateUtils.todayKey()
}
