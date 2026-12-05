package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    STUDENT,
    TEACHER,
    ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: STUDENT
    }
}

enum class SubmissionStatus {
    SUBMITTED,
    CHECKED;

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: SUBMITTED
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Immutable
@Keep
@IgnoreExtraProperties
data class SchoolConfig(
    @DocumentId val id: String = "main",
    val schoolName: String = "রাধারানী আদর্শ বিদ্যামন্দির",
    val schoolSubtitle: String = "Radharani Adarsha Vidyamandir",
    val address: String = "West Bengal, India",
    val phone: String = "",
    val logoKey: String = "lotus_lamp",
    val logoImageBase64: String? = null,
    val homeworkSubmissionEnabled: Boolean = true,
    val academicSession: String = "2026",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class UserSession(
    @DocumentId val id: String = "",
    val uid: String = "",
    val role: String = "STUDENT",
    val profileId: String = "",
    val displayName: String = "",
    val className: String = "",
    val sectionName: String = "",
    val assignedClasses: List<String> = emptyList(),
    val assignedSubjects: List<String> = emptyList(),
    val assignedClassSections: List<String> = emptyList(),
    val studentCode: String? = null,
    val teacherCode: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val userRole: UserRole get() = UserRole.fromRaw(role)
}

@Immutable
@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val name: String = "",
    val sortOrder: Long = 0L,
    val sections: List<String> = listOf("A"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class SchoolSubject(
    @DocumentId val id: String = "",
    val className: String = "",
    val name: String = "",
    val bengaliName: String = "",
    val colorHex: String = "#B84A14",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val studentCode: String = "",
    val name: String = "",
    val mobile: String = "",
    val className: String = "",
    val sectionName: String = "",
    val rollNumber: Long = 0L,
    val parentName: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val active: Boolean = true,
    val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class TeacherRecord(
    @DocumentId val id: String = "",
    val teacherCode: String = "",
    val name: String = "",
    val mobile: String = "",
    val email: String = "",
    val assignedClasses: List<String> = emptyList(),
    val assignedClassSections: List<String> = emptyList(),
    val assignedSubjects: List<String> = emptyList(),
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class AttachmentMeta(
    val attachmentId: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L
)

@Immutable
@Keep
@IgnoreExtraProperties
data class Homework(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val className: String = "",
    val sectionName: String = "",
    val subjectName: String = "",
    val dateKey: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val attachmentMetas: List<AttachmentMeta> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class HomeworkAttachment(
    @DocumentId val id: String = "",
    val homeworkId: String = "",
    val className: String = "",
    val sectionName: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val dataBase64: String = "",
    val uploadedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class HomeworkView(
    @DocumentId val id: String = "",
    val homeworkId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentCode: String = "",
    val className: String = "",
    val sectionName: String = "",
    @ServerTimestamp val viewedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class HomeworkSubmission(
    @DocumentId val id: String = "",
    val homeworkId: String = "",
    val homeworkTitle: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentCode: String = "",
    val className: String = "",
    val sectionName: String = "",
    val subjectName: String = "",
    val note: String = "",
    val attachmentId: String? = null,
    val attachmentName: String? = null,
    val attachmentMimeType: String? = null,
    val status: String = "SUBMITTED",
    val teacherRemark: String = "",
    val checkedByTeacherId: String? = null,
    val checkedByTeacherName: String? = null,
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val submissionStatus: SubmissionStatus get() = SubmissionStatus.fromRaw(status)
}

@Immutable
@Keep
@IgnoreExtraProperties
data class SubmissionFile(
    @DocumentId val id: String = "",
    val homeworkId: String = "",
    val studentId: String = "",
    val className: String = "",
    val sectionName: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val dataBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val targetRole: String = "ALL",
    val className: String = "ALL",
    val sectionName: String = "ALL",
    val homeworkId: String? = null,
    val senderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Immutable
data class PendingAttachment(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dataBase64: String
)

sealed interface AppScreen {
    // Student Screens
    data object StudentDashboard : AppScreen
    data object TodaysHomework : AppScreen
    data class DateWiseHomework(val initialDateKey: String? = null) : AppScreen
    data object SubjectWiseHomework : AppScreen
    data class HomeworkDetails(val homeworkId: String) : AppScreen
    data class AttachmentViewer(
        val attachmentId: String,
        val fileName: String,
        val mimeType: String,
        val isSubmissionFile: Boolean = false
    ) : AppScreen
    data object Notifications : AppScreen
    data object StudentProfile : AppScreen
    data class HomeworkSubmissionScreen(val homeworkId: String) : AppScreen

    // Teacher Screens
    data object TeacherDashboard : AppScreen
    data object AddHomework : AppScreen
    data class EditHomework(val homeworkId: String) : AppScreen
    data object TeacherHomeworkHistory : AppScreen

    // Shared Report Screen (Teacher & Admin)
    data class HomeworkReport(val homeworkId: String) : AppScreen

    // Admin Screens
    data object AdminDashboard : AppScreen
    data object AdminStudentManagement : AppScreen
    data object AdminTeacherManagement : AppScreen
    data object AdminClassSectionManagement : AppScreen
    data object AdminSubjectManagement : AppScreen
    data object AdminHomeworkManagement : AppScreen
    data object AdminNotificationManagement : AppScreen
    data object AdminSchoolSettings : AppScreen
}
