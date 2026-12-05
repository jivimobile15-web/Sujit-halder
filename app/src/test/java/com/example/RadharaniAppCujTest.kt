package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.DateUtils
import com.example.data.model.AppNotification
import com.example.data.model.AppScreen
import com.example.data.model.AttachmentMeta
import com.example.data.model.Homework
import com.example.data.model.HomeworkSubmission
import com.example.data.model.HomeworkView
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolSubject
import com.example.data.model.StudentRecord
import com.example.data.model.TeacherRecord
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.ui.screens.AdminClassSectionManagementScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminHomeworkManagementScreen
import com.example.ui.screens.AdminNotificationManagementScreen
import com.example.ui.screens.AdminSchoolSettingsScreen
import com.example.ui.screens.AdminStudentManagementScreen
import com.example.ui.screens.AdminSubjectManagementScreen
import com.example.ui.screens.AdminTeacherManagementScreen
import com.example.ui.screens.DateWiseHomeworkScreen
import com.example.ui.screens.HomeworkDetailsScreen
import com.example.ui.screens.HomeworkEditorScreen
import com.example.ui.screens.HomeworkReportScreen
import com.example.ui.screens.HomeworkSubmissionScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PortalLoginScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudentProfileScreen
import com.example.ui.screens.SubjectWiseHomeworkScreen
import com.example.ui.screens.TeacherDashboardScreen
import com.example.ui.screens.TeacherHomeworkHistoryScreen
import com.example.ui.screens.TodaysHomeworkScreen
import com.example.ui.theme.RadharaniSchoolTheme
import com.example.viewmodel.HomeworkReportData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
class RadharaniAppCujTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleConfig = SchoolConfig(
        schoolName = "রাধারানী আদর্শ বিদ্যামন্দির",
        schoolSubtitle = "Radharani Adarsha Vidyamandir",
        address = "West Bengal, India",
        phone = "+91 98000 00000",
        homeworkSubmissionEnabled = true,
        academicSession = "2026"
    )

    private val allClasses = listOf(
        SchoolClass(id = "kg_i", name = "KG-I", sortOrder = 1, sections = listOf("A", "B")),
        SchoolClass(id = "kg_ii", name = "KG-II", sortOrder = 2, sections = listOf("A", "B")),
        SchoolClass(id = "class_i", name = "Class I", sortOrder = 3, sections = listOf("A", "B")),
        SchoolClass(id = "class_ii", name = "Class II", sortOrder = 4, sections = listOf("A", "B")),
        SchoolClass(id = "class_iii", name = "Class III", sortOrder = 5, sections = listOf("A", "B")),
        SchoolClass(id = "class_iv", name = "Class IV", sortOrder = 6, sections = listOf("A", "B")),
        SchoolClass(id = "class_v", name = "Class V", sortOrder = 7, sections = listOf("A", "B"))
    )

    private val sampleSubjects = listOf(
        SchoolSubject(id = "kg_i_bn", className = "KG-I", name = "Bengali", bengaliName = "বাংলা"),
        SchoolSubject(id = "kg_i_en", className = "KG-I", name = "English", bengaliName = "ইংরেজি"),
        SchoolSubject(id = "kg_i_math", className = "KG-I", name = "Mathematics", bengaliName = "গণিত"),
        SchoolSubject(id = "class_v_bn", className = "Class V", name = "Bengali", bengaliName = "বাংলা"),
        SchoolSubject(id = "class_v_math", className = "Class V", name = "Mathematics", bengaliName = "গণিত"),
        SchoolSubject(id = "class_v_sci", className = "Class V", name = "Science", bengaliName = "বিজ্ঞান")
    )

    private val studentSession = UserSession(
        uid = "uid_stu",
        role = "STUDENT",
        profileId = "stu_sample_002",
        displayName = "Anushka Roy",
        className = "Class V",
        sectionName = "A",
        studentCode = "RAV-501"
    )

    private val teacherSession = UserSession(
        uid = "uid_tch",
        role = "TEACHER",
        profileId = "tch_sample_ananya",
        displayName = "Ananya Sen",
        assignedClasses = listOf("KG-I", "Class V"),
        assignedSubjects = listOf("Bengali", "English", "Mathematics"),
        teacherCode = "TCH-001"
    )

    private val adminSession = UserSession(
        uid = "uid_admin",
        role = "ADMIN",
        profileId = "admin_uid_admin",
        displayName = "School Admin"
    )

    private val todayKey = DateUtils.todayKey()

    private val sampleHomework = Homework(
        id = "hw_1",
        title = "Exercise 6.2",
        description = "Solve Exercise 6.2 Questions 1 to 8 neatly.",
        className = "Class V",
        sectionName = "A",
        subjectName = "Mathematics",
        dateKey = todayKey,
        teacherId = "tch_sample_ananya",
        teacherName = "Ananya Sen",
        attachmentMetas = listOf(
            AttachmentMeta("att_1", "worksheet.pdf", "application/pdf", 120_000L)
        )
    )

    private val sampleStudent = StudentRecord(
        id = "stu_sample_002",
        studentCode = "RAV-501",
        name = "Anushka Roy",
        mobile = "9876543211",
        className = "Class V",
        sectionName = "A",
        rollNumber = 1,
        parentName = "Dipankar Roy",
        active = true
    )

    private val sampleTeacher = TeacherRecord(
        id = "tch_sample_ananya",
        teacherCode = "TCH-001",
        name = "Ananya Sen",
        mobile = "9000000001",
        email = "ananya@vidyamandir.edu",
        assignedClasses = listOf("KG-I", "Class V"),
        assignedSubjects = listOf("Bengali", "English", "Mathematics"),
        active = true
    )

    @Test
    fun `portal login supports Student, Teacher, and Admin roles with proper access gating`() {
        var submittedRole: UserRole? = null
        var submittedId = ""
        var submittedPass = ""

        composeRule.setContent {
            RadharaniSchoolTheme {
                PortalLoginScreen(
                    config = sampleConfig,
                    currentUserEmail = "sujithalder15@gmail.com",
                    isBootstrappedAdminEmail = true,
                    isBusy = false,
                    statusMessage = null,
                    onLoginSubmit = { role, id, pass ->
                        submittedRole = role
                        submittedId = id
                        submittedPass = pass
                    },
                    onSignOutGoogle = {},
                    onDismissMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Student Login
        composeRule.onNodeWithTag("portal_id_input").performTextInput("RAV-501")
        composeRule.onNodeWithTag("portal_password_input").performTextInput("123456")
        composeRule.onNodeWithTag("login_button").performScrollTo().performClick()
        assertEquals(UserRole.STUDENT, submittedRole)
        assertEquals("RAV-501", submittedId)
        assertEquals("123456", submittedPass)

        // 2. Teacher Login
        composeRule.onNodeWithTag("role_tab_teacher").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_button").performScrollTo().performClick()
        assertEquals(UserRole.TEACHER, submittedRole)

        // 3. Admin Login enabled for bootstrapped email
        composeRule.onNodeWithTag("role_tab_admin").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_login_button").assertIsEnabled().performClick()
        assertEquals(UserRole.ADMIN, submittedRole)
    }

    @Test
    fun `non-admin email cannot click Admin Dashboard button`() {
        composeRule.setContent {
            RadharaniSchoolTheme {
                PortalLoginScreen(
                    config = sampleConfig,
                    currentUserEmail = "parent@gmail.com",
                    isBootstrappedAdminEmail = false,
                    isBusy = false,
                    statusMessage = null,
                    onLoginSubmit = { _, _, _ -> },
                    onSignOutGoogle = {},
                    onDismissMessage = {}
                )
            }
        }
        composeRule.onNodeWithTag("role_tab_admin").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_login_button").assertIsNotEnabled()
    }

    @Test
    fun `student dashboard, homework flow, notifications, profile, and submission buttons work on narrow mobile screen`() {
        var navigatedTo by mutableStateOf<AppScreen?>(null)
        var openedHomework: Homework? = null
        var switched = false

        composeRule.setContent {
            RadharaniSchoolTheme {
                when (val s = navigatedTo) {
                    null -> StudentDashboardScreen(
                        config = sampleConfig,
                        session = studentSession,
                        homeworksState = UiState.Success(listOf(sampleHomework)),
                        submissions = emptyList(),
                        unreadNotificationCount = 2,
                        onNavigate = { navigatedTo = it },
                        onOpenHomework = {
                            openedHomework = it
                            navigatedTo = AppScreen.HomeworkDetails(it.id)
                        },
                        onSwitchAccount = { switched = true }
                    )
                    is AppScreen.TodaysHomework -> TodaysHomeworkScreen(
                        config = sampleConfig,
                        session = studentSession,
                        homeworksState = UiState.Success(listOf(sampleHomework)),
                        submissions = emptyList(),
                        onBack = { navigatedTo = null },
                        onOpenHomework = { navigatedTo = AppScreen.HomeworkDetails(it.id) }
                    )
                    is AppScreen.DateWiseHomework -> DateWiseHomeworkScreen(
                        config = sampleConfig,
                        session = studentSession,
                        homeworksState = UiState.Success(listOf(sampleHomework)),
                        submissions = emptyList(),
                        initialDateKey = null,
                        onBack = { navigatedTo = null },
                        onOpenHomework = { navigatedTo = AppScreen.HomeworkDetails(it.id) }
                    )
                    is AppScreen.SubjectWiseHomework -> SubjectWiseHomeworkScreen(
                        config = sampleConfig,
                        session = studentSession,
                        subjects = sampleSubjects,
                        homeworksState = UiState.Success(listOf(sampleHomework)),
                        submissions = emptyList(),
                        onBack = { navigatedTo = null },
                        onOpenHomework = { navigatedTo = AppScreen.HomeworkDetails(it.id) }
                    )
                    is AppScreen.HomeworkDetails -> HomeworkDetailsScreen(
                        config = sampleConfig,
                        session = studentSession,
                        homework = sampleHomework,
                        submission = null,
                        onBack = { navigatedTo = null },
                        onOpenAttachment = { _, _, _, _ -> },
                        onOpenSubmission = { navigatedTo = AppScreen.HomeworkSubmissionScreen(it.id) },
                        onOpenReport = {},
                        onEditHomework = {}
                    )
                    is AppScreen.HomeworkSubmissionScreen -> HomeworkSubmissionScreen(
                        config = sampleConfig,
                        session = studentSession,
                        homework = sampleHomework,
                        existingSubmission = null,
                        isBusy = false,
                        onBack = { navigatedTo = AppScreen.HomeworkDetails(sampleHomework.id) },
                        onSubmit = { _, _ -> navigatedTo = null },
                        onError = {}
                    )
                    is AppScreen.Notifications -> NotificationsScreen(
                        config = sampleConfig,
                        notifications = listOf(
                            AppNotification("n1", "New Homework", "Math homework added", "STUDENT", "Class V", "A", "hw_1", "Ananya Sen")
                        ),
                        readIds = emptySet(),
                        onBack = { navigatedTo = null },
                        onNotificationClick = {}
                    )
                    is AppScreen.StudentProfile -> StudentProfileScreen(
                        config = sampleConfig,
                        session = studentSession,
                        studentProfile = sampleStudent,
                        onBack = { navigatedTo = null },
                        onSwitchAccount = { switched = true },
                        onSignOutGoogle = {}
                    )
                    else -> {}
                }
            }
        }
        composeRule.waitForIdle()

        // Quick action tiles & navigation
        composeRule.onNodeWithTag("tile_todays_homework").performClick()
        composeRule.waitForIdle()
        assertEquals(AppScreen.TodaysHomework, navigatedTo)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tile_date_wise_homework").performClick()
        composeRule.waitForIdle()
        assertTrue(navigatedTo is AppScreen.DateWiseHomework)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tile_subject_wise_homework").performClick()
        composeRule.waitForIdle()
        assertEquals(AppScreen.SubjectWiseHomework, navigatedTo)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tile_notifications").performClick()
        composeRule.waitForIdle()
        assertEquals(AppScreen.Notifications, navigatedTo)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_top_button").performClick()
        composeRule.waitForIdle()
        assertEquals(AppScreen.StudentProfile, navigatedTo)
        composeRule.onNodeWithText("RAV-501").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // Homework Details -> Submission flow
        composeRule.onNodeWithTag("homework_card_hw_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("hw_1", openedHomework?.id)
        composeRule.onNodeWithTag("open_submission_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("submission_note_input").performTextInput("Done neatly")
        composeRule.onNodeWithTag("submit_homework_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(null, navigatedTo)

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("switch_role_button"))
        composeRule.onNodeWithTag("switch_role_button").performClick()
        assertTrue(switched)
    }

    @Test
    fun `teacher dashboard, add homework, history, and view-submission report work properly`() {
        var publishedTitle = ""
        var checkedRemark = ""

        composeRule.setContent {
            var screen by mutableStateOf<AppScreen>(AppScreen.TeacherDashboard)
            RadharaniSchoolTheme {
                when (screen) {
                    AppScreen.TeacherDashboard -> TeacherDashboardScreen(
                        config = sampleConfig,
                        session = teacherSession,
                        homeworksState = UiState.Success(listOf(sampleHomework)),
                        unreadNotificationCount = 0,
                        onNavigate = { screen = it },
                        onOpenHomework = { screen = AppScreen.HomeworkDetails(it.id) },
                        onOpenReport = { screen = AppScreen.HomeworkReport(it.id) },
                        onSwitchAccount = {}
                    )
                    AppScreen.AddHomework -> HomeworkEditorScreen(
                        config = sampleConfig,
                        session = teacherSession,
                        classes = allClasses,
                        subjects = sampleSubjects,
                        editingHomework = null,
                        isBusy = false,
                        onBack = { screen = AppScreen.TeacherDashboard },
                        onSave = { title, _, _, _, _, _, _, _ ->
                            publishedTitle = title
                            screen = AppScreen.TeacherDashboard
                        },
                        onError = {}
                    )
                    AppScreen.TeacherHomeworkHistory -> TeacherHomeworkHistoryScreen(
                        config = sampleConfig,
                        session = teacherSession,
                        homeworksState = UiState.Success(listOf(sampleHomework)),
                        onBack = { screen = AppScreen.TeacherDashboard },
                        onOpenHomework = {},
                        onEditHomework = {},
                        onDeleteHomework = {},
                        onOpenReport = { screen = AppScreen.HomeworkReport(it.id) }
                    )
                    is AppScreen.HomeworkReport -> HomeworkReportScreen(
                        config = sampleConfig,
                        homework = sampleHomework,
                        reportState = UiState.Success(
                            HomeworkReportData(
                                students = listOf(sampleStudent),
                                views = listOf(HomeworkView("v1", "hw_1", "stu_sample_002", "Anushka Roy", "RAV-501", "Class V", "A")),
                                submissions = listOf(
                                    HomeworkSubmission("hw_1_stu_sample_002", "hw_1", "Exercise 6.2", "stu_sample_002", "Anushka Roy", "RAV-501", "Class V", "A", "Mathematics", "All done", status = "SUBMITTED")
                                )
                            )
                        ),
                        isBusy = false,
                        onBack = { screen = AppScreen.TeacherDashboard },
                        onOpenSubmissionFile = { _, _, _ -> },
                        onMarkChecked = { _, remark -> checkedRemark = remark }
                    )
                    else -> {}
                }
            }
        }
        composeRule.waitForIdle()

        // Open Add Homework
        composeRule.onNodeWithTag("tile_add_homework").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hw_title_input").performScrollTo().performTextInput("Bengali Poem")
        composeRule.onNodeWithTag("hw_desc_input").performScrollTo().performTextInput("Memorize first 8 lines")
        composeRule.onNodeWithTag("publish_homework_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("Bengali Poem", publishedTitle)

        // Open History -> Report -> Submissions tab
        composeRule.onNodeWithTag("tile_teacher_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Report").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1. Anushka Roy").assertIsDisplayed()
        composeRule.onNodeWithText("📤 Submissions").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mark Checked").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mark as Checked").performClick()
        composeRule.waitForIdle()
        assertEquals("", checkedRemark)
    }

    @Test
    fun `admin dashboard supports all KG-I to Class V management screens`() {
        var screen by mutableStateOf<AppScreen>(AppScreen.AdminDashboard)
        var savedSettings = false

        composeRule.setContent {
            RadharaniSchoolTheme {
                when (screen) {
                    AppScreen.AdminDashboard -> AdminDashboardScreen(
                        config = sampleConfig,
                        session = adminSession,
                        students = listOf(sampleStudent),
                        teachers = listOf(sampleTeacher),
                        classes = allClasses,
                        homeworksState = UiState.Success(listOf(sampleHomework)),
                        unreadNotificationCount = 1,
                        isBusy = false,
                        onNavigate = { screen = it },
                        onSeedSampleData = {},
                        onSwitchAccount = {}
                    )
                    AppScreen.AdminStudentManagement -> AdminStudentManagementScreen(
                        config = sampleConfig,
                        classes = allClasses,
                        students = listOf(sampleStudent),
                        isBusy = false,
                        onBack = { screen = AppScreen.AdminDashboard },
                        onSaveStudent = { _, _, _, _, _, _, _, _, _, _, onDone -> onDone() },
                        onDeleteStudent = {}
                    )
                    AppScreen.AdminTeacherManagement -> AdminTeacherManagementScreen(
                        config = sampleConfig,
                        classes = allClasses,
                        subjects = sampleSubjects,
                        teachers = listOf(sampleTeacher),
                        isBusy = false,
                        onBack = { screen = AppScreen.AdminDashboard },
                        onSaveTeacher = { _, _, _, _, _, _, _, _, _, _, onDone -> onDone() },
                        onDeleteTeacher = {}
                    )
                    AppScreen.AdminClassSectionManagement -> AdminClassSectionManagementScreen(
                        config = sampleConfig,
                        classes = allClasses,
                        isBusy = false,
                        onBack = { screen = AppScreen.AdminDashboard },
                        onSaveClass = { _, _, _, _, onDone -> onDone() },
                        onDeleteClass = {}
                    )
                    AppScreen.AdminSubjectManagement -> AdminSubjectManagementScreen(
                        config = sampleConfig,
                        classes = allClasses,
                        subjects = sampleSubjects,
                        isBusy = false,
                        onBack = { screen = AppScreen.AdminDashboard },
                        onSaveSubject = { _, _, _, _, _, onDone -> onDone() },
                        onDeleteSubject = {}
                    )
                    AppScreen.AdminHomeworkManagement -> AdminHomeworkManagementScreen(
                        config = sampleConfig,
                        classes = allClasses,
                        subjects = sampleSubjects,
                        teachers = listOf(sampleTeacher),
                        homeworksState = UiState.Success(listOf(sampleHomework)),
                        onBack = { screen = AppScreen.AdminDashboard },
                        onAddHomework = {},
                        onOpenHomework = {},
                        onEditHomework = {},
                        onDeleteHomework = {},
                        onOpenReport = {}
                    )
                    AppScreen.AdminNotificationManagement -> AdminNotificationManagementScreen(
                        config = sampleConfig,
                        session = adminSession,
                        classes = allClasses,
                        notifications = emptyList(),
                        isBusy = false,
                        onBack = { screen = AppScreen.AdminDashboard },
                        onSendNotification = { _, _, _, _, _, onDone -> onDone() },
                        onDeleteNotification = {}
                    )
                    AppScreen.AdminSchoolSettings -> AdminSchoolSettingsScreen(
                        config = sampleConfig,
                        isBusy = false,
                        onBack = { screen = AppScreen.AdminDashboard },
                        onSaveConfig = { savedSettings = true },
                        onError = {}
                    )
                    else -> {}
                }
            }
        }
        composeRule.waitForIdle()

        val adminTileTags = listOf(
            "admin_tile_students" to AppScreen.AdminStudentManagement,
            "admin_tile_teachers" to AppScreen.AdminTeacherManagement,
            "admin_tile_classes" to AppScreen.AdminClassSectionManagement,
            "admin_tile_subjects" to AppScreen.AdminSubjectManagement,
            "admin_tile_homework" to AppScreen.AdminHomeworkManagement,
            "admin_tile_notifications" to AppScreen.AdminNotificationManagement
        )

        adminTileTags.forEach { (tag, expected) ->
            composeRule.onNodeWithTag(tag).performScrollTo().performClick()
            composeRule.waitForIdle()
            assertEquals(expected, screen)
            if (expected == AppScreen.AdminClassSectionManagement) {
                composeRule.onNodeWithText("KG-I").assertIsDisplayed()
                composeRule.onNodeWithText("Class V").performScrollTo().assertIsDisplayed()
            }
            composeRule.onNodeWithTag("back_button").performClick()
            composeRule.waitForIdle()
        }

        // Test School Settings save button
        composeRule.onNodeWithTag("admin_tile_settings").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save School Settings").performScrollTo().performClick()
        assertTrue(savedSettings)
    }

    @Test
    fun `paginated admin student list and notifications screen respond immediately to clicks`() {
        var loadMoreStudentsClicked = false
        var loadMoreNotifsClicked = false
        var clickedNotifId: String? = null
        val manyStudents = (1..60).map { idx ->
            StudentRecord(
                id = "stu_$idx",
                studentCode = "RAV-${100 + idx}",
                name = "Student $idx",
                mobile = "98765432${idx.toString().padStart(2, '0')}",
                className = "Class V",
                sectionName = "A",
                rollNumber = idx.toLong(),
                active = true
            )
        }

        composeRule.setContent {
            var showNotifications by mutableStateOf(false)
            RadharaniSchoolTheme {
                if (!showNotifications) {
                    AdminStudentManagementScreen(
                        config = sampleConfig,
                        classes = allClasses,
                        students = manyStudents,
                        isBusy = false,
                        onBack = { showNotifications = true },
                        onSaveStudent = { _, _, _, _, _, _, _, _, _, _, onDone -> onDone() },
                        onDeleteStudent = {},
                        canLoadMore = true,
                        onLoadMore = { loadMoreStudentsClicked = true }
                    )
                } else {
                    NotificationsScreen(
                        config = sampleConfig,
                        notifications = listOf(
                            AppNotification("n1", "Holiday Notice", "School closed tomorrow", "ALL", "ALL", "ALL", null, "Admin")
                        ),
                        readIds = emptySet(),
                        onBack = {},
                        onNotificationClick = { clickedNotifId = it.id },
                        canLoadMore = true,
                        onLoadMore = { loadMoreNotifsClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Load More Students"))
        composeRule.onNodeWithText("Load More Students").performClick()
        assertTrue(loadMoreStudentsClicked)

        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Holiday Notice").performClick()
        assertEquals("n1", clickedNotifId)

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Load Older Notifications"))
        composeRule.onNodeWithText("Load Older Notifications").performClick()
        assertTrue(loadMoreNotifsClicked)
    }

    @Test
    fun `bengali and english typography render cleanly in both light and dark themes on narrow screen`() {
        val bengaliHomework = Homework(
            id = "hw_bn_1",
            title = "বাংলা গদ্য ও ব্যাকরণ অনুশীলন",
            description = "পাঠ্যবইয়ের তৃতীয় অধ্যায়ের প্রশ্নোত্তর পরিষ্কার হস্তাক্ষরে খাতায় লিখে আনবে এবং যুক্তাক্ষরগুলোর সঠিক উচ্চারণ অনুশীলন করবে।",
            className = "Class V",
            sectionName = "A",
            subjectName = "Bengali",
            dateKey = todayKey,
            teacherId = "tch_sample_ananya",
            teacherName = "অনন্যা সেন",
            attachmentMetas = listOf(
                AttachmentMeta("att_bn", "bangla_notes.pdf", "application/pdf", 85_000L)
            )
        )
        val bengaliNotifications = listOf(
            AppNotification(
                "notif_bn_1",
                "জরুরি বিদ্যালয় বিজ্ঞপ্তি",
                "আগামীকাল সকাল ১০টায় রাধারানী আদর্শ বিদ্যামন্দিরে অভিভাবক সভা অনুষ্ঠিত হবে।",
                "STUDENT",
                "Class V",
                "A",
                "hw_bn_1",
                "প্রধান শিক্ষক"
            )
        )

        var useDarkTheme by mutableStateOf(false)
        var screenMode by mutableStateOf(0)

        composeRule.setContent {
            RadharaniSchoolTheme(darkTheme = useDarkTheme) {
                when (screenMode) {
                    0 -> StudentDashboardScreen(
                        config = sampleConfig,
                        session = studentSession,
                        homeworksState = UiState.Success(listOf(bengaliHomework)),
                        submissions = emptyList(),
                        unreadNotificationCount = 1,
                        onNavigate = {},
                        onOpenHomework = {},
                        onSwitchAccount = {}
                    )
                    1 -> HomeworkDetailsScreen(
                        config = sampleConfig,
                        session = studentSession,
                        homework = bengaliHomework,
                        submission = null,
                        onBack = {},
                        onOpenAttachment = { _, _, _, _ -> },
                        onOpenSubmission = {},
                        onOpenReport = {},
                        onEditHomework = {}
                    )
                    2 -> NotificationsScreen(
                        config = sampleConfig,
                        notifications = bengaliNotifications,
                        readIds = emptySet(),
                        onBack = {},
                        onNotificationClick = {}
                    )
                    3 -> TeacherDashboardScreen(
                        config = sampleConfig,
                        session = teacherSession,
                        homeworksState = UiState.Success(listOf(bengaliHomework)),
                        unreadNotificationCount = 1,
                        onNavigate = {},
                        onOpenHomework = {},
                        onOpenReport = {},
                        onSwitchAccount = {}
                    )
                    else -> AdminDashboardScreen(
                        config = sampleConfig,
                        session = adminSession,
                        students = listOf(sampleStudent),
                        teachers = listOf(sampleTeacher),
                        classes = allClasses,
                        homeworksState = UiState.Success(listOf(bengaliHomework)),
                        unreadNotificationCount = 1,
                        isBusy = false,
                        onNavigate = {},
                        onSeedSampleData = {},
                        onSwitchAccount = {}
                    )
                }
            }
        }

        // Verify Light mode then Dark mode across all key dashboards and Bengali detail screens
        listOf(false, true).forEach { dark ->
            useDarkTheme = dark

            screenMode = 0
            composeRule.waitForIdle()
            composeRule.onAllNodesWithText("রাধারানী আদর্শ বিদ্যামন্দির").onFirst().assertIsDisplayed()
            composeRule.onNode(hasScrollToNodeAction())
                .performScrollToNode(hasText("বাংলা গদ্য ও ব্যাকরণ অনুশীলন"))
            composeRule.onNodeWithText("বাংলা গদ্য ও ব্যাকরণ অনুশীলন").assertIsDisplayed()

            screenMode = 1
            composeRule.waitForIdle()
            composeRule.onNodeWithText("বাংলা গদ্য ও ব্যাকরণ অনুশীলন").assertIsDisplayed()

            screenMode = 2
            composeRule.waitForIdle()
            composeRule.onNodeWithText("জরুরি বিদ্যালয় বিজ্ঞপ্তি").assertIsDisplayed()

            screenMode = 3
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Teacher Portal", substring = true).assertIsDisplayed()

            screenMode = 4
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Admin Control Center").assertIsDisplayed()
        }
    }
}

