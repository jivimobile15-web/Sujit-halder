package com.example.data

import android.content.Context
import android.util.LruCache
import com.example.R
import com.example.data.model.AppNotification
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
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class SchoolRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val attachmentCache = LruCache<String, HomeworkAttachment>(25)
    private val submissionFileCache = LruCache<String, SubmissionFile>(25)
    private val studentProfileCache = ConcurrentHashMap<String, StudentRecord>()
    private val studentsSectionCache = ConcurrentHashMap<String, List<StudentRecord>>()
    private val viewedHomeworkKeys = ConcurrentHashMap.newKeySet<String>()

    fun clearSessionCaches() {
        attachmentCache.evictAll()
        submissionFileCache.evictAll()
        studentProfileCache.clear()
        studentsSectionCache.clear()
        viewedHomeworkKeys.clear()
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamErrors(path: String, uid: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
        throw error
    }

    fun observeSchoolConfig(): Flow<SchoolConfig> = flow {
        val uid = requireUserId()
        val path = "school_config/main"
        emitAll(
            db.collection("school_config").document("main")
                .snapshots()
                .map { snap ->
                    snap.toObject(SchoolConfig::class.java, ServerTimestampBehavior.ESTIMATE)
                        ?: SchoolConfig()
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors(path, uid)
        )
    }

    fun observeUserSession(uid: String): Flow<UserSession?> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid) { "User ID mismatch in session observer." }
        val path = "user_sessions/$uid"
        emitAll(
            db.collection("user_sessions").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserSession::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors(path, uid)
        )
    }

    fun observeClasses(): Flow<List<SchoolClass>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("classes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SchoolClass::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("classes", uid)
        )
    }

    fun observeSubjects(): Flow<List<SchoolSubject>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("subjects")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SchoolSubject::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.className }, { it.name }))
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("subjects", uid)
        )
    }

    fun observeStudentHomeworks(className: String, sectionName: String): Flow<List<Homework>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("homeworks")
                .whereEqualTo("className", className)
                .whereEqualTo("sectionName", sectionName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Homework::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Homework> { it.dateKey }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("homeworks", uid)
        )
    }

    fun observeTeacherHomeworks(teacherId: String): Flow<List<Homework>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("homeworks")
                .whereEqualTo("teacherId", teacherId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Homework::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Homework> { it.dateKey }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("homeworks", uid)
        )
    }

    fun observeAllHomeworks(limit: Long = 60L): Flow<List<Homework>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("homeworks")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(limit)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Homework::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Homework> { it.dateKey }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("homeworks", uid)
        )
    }

    fun observeNotificationsForStudent(className: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .whereIn("className", listOf(className, "ALL"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("notifications", uid)
        )
    }

    fun observeAllNotifications(limit: Long = 50L): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("notifications", uid)
        )
    }

    fun observeNotificationReads(uid: String): Flow<Set<String>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        emitAll(
            db.collection("users").document(uid).collection("notification_reads")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("users/$uid/notification_reads", uid)
        )
    }

    fun observeStudentSubmissions(studentId: String): Flow<List<HomeworkSubmission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("homework_submissions")
                .whereEqualTo("studentId", studentId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HomeworkSubmission::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("homework_submissions", uid)
        )
    }

    fun observeHomeworkViews(homeworkId: String, className: String): Flow<List<HomeworkView>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("homework_views")
                .whereEqualTo("homeworkId", homeworkId)
                .whereEqualTo("className", className)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HomeworkView::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("homework_views", uid)
        )
    }

    fun observeHomeworkSubmissions(homeworkId: String, className: String): Flow<List<HomeworkSubmission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("homework_submissions")
                .whereEqualTo("homeworkId", homeworkId)
                .whereEqualTo("className", className)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HomeworkSubmission::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("homework_submissions", uid)
        )
    }

    suspend fun loginWithCredentials(
        role: UserRole,
        identifier: String,
        password: String
    ): Result<UserSession> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter ID/Mobile and Password."))
        }
        val prefix = if (role == UserRole.STUDENT) "stu" else "tch"
        val lookupId = SecurityUtils.lookupKey(prefix, cleanId)
        val lookupPath = "login_lookup/$lookupId"

        return try {
            val lookupSnap = db.collection("login_lookup").document(lookupId).get().await()
            if (!lookupSnap.exists()) {
                return Result.failure(IllegalArgumentException("Account not found for \"$cleanId\". Check ID/Mobile or contact Admin."))
            }
            val active = lookupSnap.getBoolean("active") ?: false
            if (!active) {
                return Result.failure(IllegalStateException("This account is currently inactive. Please contact School Admin."))
            }
            val salt = lookupSnap.getString("passwordSalt") ?: ""
            val expectedHash = lookupSnap.getString("passwordHash") ?: ""
            if (!SecurityUtils.verifyPassword(password, salt, expectedHash)) {
                return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
            }
            val profileId = lookupSnap.getString("profileId") ?: ""
            if (profileId.isBlank()) {
                return Result.failure(IllegalStateException("Profile reference missing."))
            }

            // Note: Student/Teacher cannot read their own full doc BEFORE user_sessions/{uid} exists
            //Wait! Check firestore.rules!
            // If login_lookup only holds profileId, salt, hash, how does user_sessions/{uid} get className/sectionName?
            // Let's check! In firestore.rules, `allow get` on `students/{studentId}` requires `isCurrentSessionStudent(studentId)` which checks `user_sessions/{uid}`!
            // That's a classic chicken-and-egg unless `login_lookup` OR `user_sessions` handles it cleanly!
            // WAIT: Let's verify how `user_sessions/{uid}` can be written BEFORE reading `students/{studentId}`!
            // Look! If `login_lookup/{lookupKey}` stores `className`, `sectionName`, `displayName`, `studentCode` (for student) or `assignedClasses`, `assignedSubjects`, `assignedClassSections`, `teacherCode`, `displayName` (for teacher) — OR `login_lookup` stays non-listable (`allow list: if false`, ONLY `allow get` with exact secret ID/mobile + verified password!), then reading `login_lookup/{lookupId}` gives the exact metadata needed to write `user_sessions/{uid}` in ONE round-trip!
            val displayName = lookupSnap.getString("displayName") ?: cleanId
            val className = lookupSnap.getString("className") ?: ""
            val sectionName = lookupSnap.getString("sectionName") ?: ""
            val studentCode = lookupSnap.getString("studentCode")
            val teacherCode = lookupSnap.getString("teacherCode")
            @Suppress("UNCHECKED_CAST")
            val assignedClasses = (lookupSnap.get("assignedClasses") as? List<String>) ?: emptyList()
            @Suppress("UNCHECKED_CAST")
            val assignedSubjects = (lookupSnap.get("assignedSubjects") as? List<String>) ?: emptyList()
            @Suppress("UNCHECKED_CAST")
            val assignedClassSections = (lookupSnap.get("assignedClassSections") as? List<String>) ?: emptyList()

            val sessionPayload = buildMap<String, Any> {
                put("uid", uid)
                put("role", role.name)
                put("profileId", profileId)
                put("displayName", displayName)
                put("className", className)
                put("sectionName", sectionName)
                put("assignedClasses", assignedClasses)
                put("assignedSubjects", assignedSubjects)
                put("assignedClassSections", assignedClassSections)
                if (studentCode != null) put("studentCode", studentCode)
                if (teacherCode != null) put("teacherCode", teacherCode)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            db.collection("user_sessions").document(uid).set(sessionPayload).await()

            Result.success(
                UserSession(
                    id = uid,
                    uid = uid,
                    role = role.name,
                    profileId = profileId,
                    displayName = displayName,
                    className = className,
                    sectionName = sectionName,
                    assignedClasses = assignedClasses,
                    assignedSubjects = assignedSubjects,
                    assignedClassSections = assignedClassSections,
                    studentCode = studentCode,
                    teacherCode = teacherCode
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, lookupPath)
            Result.failure(e)
        }
    }

    suspend fun touchStudentLastActive(profileId: String) {
        if (profileId.isBlank()) return
        try {
            db.collection("students").document(profileId).update(
                mapOf(
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal background activity ping
        }
    }

    suspend fun loginAsAdmin(displayName: String): Result<UserSession> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "user_sessions/$uid"
        return try {
            val payload = mapOf(
                "uid" to uid,
                "role" to UserRole.ADMIN.name,
                "profileId" to "admin_$uid",
                "displayName" to displayName.ifBlank { "School Admin" },
                "className" to "",
                "sectionName" to "",
                "assignedClasses" to emptyList<String>(),
                "assignedSubjects" to emptyList<String>(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("user_sessions").document(uid).set(payload).await()
            Result.success(
                UserSession(
                    id = uid,
                    uid = uid,
                    role = UserRole.ADMIN.name,
                    profileId = "admin_$uid",
                    displayName = displayName.ifBlank { "School Admin" }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearSession(): Result<Unit> {
        clearSessionCaches()
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "user_sessions/$uid"
        return try {
            db.collection("user_sessions").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun getStudentProfile(studentId: String, forceRefresh: Boolean = false): Result<StudentRecord?> {
        if (!forceRefresh) {
            studentProfileCache[studentId]?.let { return Result.success(it) }
        }
        val path = "students/$studentId"
        return try {
            requireUserId()
            val snap = db.collection("students").document(studentId).get().await()
            val record = snap.toObject(StudentRecord::class.java, ServerTimestampBehavior.ESTIMATE)
            if (record != null) {
                studentProfileCache[studentId] = record
            }
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun getTeacherProfile(teacherId: String): Result<TeacherRecord?> {
        val path = "teachers/$teacherId"
        return try {
            requireUserId()
            val snap = db.collection("teachers").document(teacherId).get().await()
            Result.success(snap.toObject(TeacherRecord::class.java, ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun getStudentsForClassSection(
        className: String,
        sectionName: String,
        forceRefresh: Boolean = false
    ): Result<List<StudentRecord>> {
        val cacheKey = "$className|$sectionName"
        if (!forceRefresh) {
            studentsSectionCache[cacheKey]?.let { return Result.success(it) }
        }
        val path = "students"
        return try {
            requireUserId()
            val snap = db.collection("students")
                .whereEqualTo("className", className)
                .whereEqualTo("sectionName", sectionName)
                .get()
                .await()
            val list = snap.toObjects(StudentRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.rollNumber }
            studentsSectionCache[cacheKey] = list
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun publishHomework(
        title: String,
        description: String,
        className: String,
        sectionName: String,
        subjectName: String,
        dateKey: String,
        teacherId: String,
        teacherName: String,
        pendingAttachments: List<PendingAttachment>
    ): Result<String> {
        val path = "homeworks"
        return try {
            val uid = requireUserId()
            require(title.isNotBlank() && title.length <= 160) { "Homework title is required (max 160 chars)." }
            require(description.isNotBlank() && description.length <= 5000) { "Homework details are required." }
            val hwRef = db.collection("homeworks").document()
            val hwId = hwRef.id

            val metas = if (pendingAttachments.isEmpty()) {
                emptyList()
            } else {
                coroutineScope {
                    pendingAttachments.take(5).map { att ->
                        async {
                            val attRef = db.collection("homework_attachments").document()
                            val attPayload = mapOf(
                                "homeworkId" to hwId,
                                "className" to className,
                                "sectionName" to sectionName,
                                "fileName" to att.fileName.take(200),
                                "mimeType" to att.mimeType.take(120),
                                "sizeBytes" to att.sizeBytes,
                                "dataBase64" to att.dataBase64,
                                "uploadedBy" to uid,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                            attRef.set(attPayload).await()
                            mapOf(
                                "attachmentId" to attRef.id,
                                "fileName" to att.fileName.take(200),
                                "mimeType" to att.mimeType.take(120),
                                "sizeBytes" to att.sizeBytes
                            )
                        }
                    }.awaitAll()
                }
            }

            val hwPayload = mapOf(
                "title" to title.trim(),
                "description" to description.trim(),
                "className" to className,
                "sectionName" to sectionName,
                "subjectName" to subjectName,
                "dateKey" to dateKey,
                "teacherId" to teacherId,
                "teacherName" to teacherName,
                "attachmentMetas" to metas,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            // Automatically send notification to relevant students in the same batch
            val notifRef = db.collection("notifications").document()
            val notifPayload = mapOf(
                "title" to "🔔 New Homework • নতুন হোমওয়ার্ক",
                "message" to "New $subjectName homework has been added for $className-$sectionName: ${title.trim()}",
                "targetRole" to "STUDENT",
                "className" to className,
                "sectionName" to sectionName,
                "homeworkId" to hwId,
                "senderName" to teacherName,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.batch()
                .set(hwRef, hwPayload)
                .set(notifRef, notifPayload)
                .commit()
                .await()

            Result.success(hwId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHomework(
        homeworkId: String,
        title: String,
        description: String,
        className: String,
        sectionName: String,
        subjectName: String,
        dateKey: String,
        existingMetas: List<AttachmentMeta>,
        newAttachments: List<PendingAttachment>
    ): Result<Unit> {
        val path = "homeworks/$homeworkId"
        return try {
            val uid = requireUserId()
            require(homeworkId.isNotBlank()) { "Homework ID missing" }
            require(title.isNotBlank() && title.length <= 160) { "Homework title required" }
            require(description.isNotBlank() && description.length <= 5000) { "Homework description required" }

            val allMetas = existingMetas.map {
                mapOf(
                    "attachmentId" to it.attachmentId,
                    "fileName" to it.fileName,
                    "mimeType" to it.mimeType,
                    "sizeBytes" to it.sizeBytes
                )
            }.toMutableList()

            val remainingSlots = (5 - allMetas.size).coerceAtLeast(0)
            if (remainingSlots > 0 && newAttachments.isNotEmpty()) {
                val uploadedMetas = coroutineScope {
                    newAttachments.take(remainingSlots).map { att ->
                        async {
                            val attRef = db.collection("homework_attachments").document()
                            attRef.set(
                                mapOf(
                                    "homeworkId" to homeworkId,
                                    "className" to className,
                                    "sectionName" to sectionName,
                                    "fileName" to att.fileName.take(200),
                                    "mimeType" to att.mimeType.take(120),
                                    "sizeBytes" to att.sizeBytes,
                                    "dataBase64" to att.dataBase64,
                                    "uploadedBy" to uid,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                            mapOf(
                                "attachmentId" to attRef.id,
                                "fileName" to att.fileName.take(200),
                                "mimeType" to att.mimeType.take(120),
                                "sizeBytes" to att.sizeBytes
                            )
                        }
                    }.awaitAll()
                }
                allMetas.addAll(uploadedMetas)
            }

            db.collection("homeworks").document(homeworkId).update(
                mapOf(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "className" to className,
                    "sectionName" to sectionName,
                    "subjectName" to subjectName,
                    "dateKey" to dateKey,
                    "attachmentMetas" to allMetas,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHomework(homeworkId: String): Result<Unit> {
        val path = "homeworks/$homeworkId"
        return try {
            requireUserId()
            db.collection("homeworks").document(homeworkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun getAttachment(attachmentId: String): Result<HomeworkAttachment?> {
        attachmentCache.get(attachmentId)?.let { return Result.success(it) }
        val path = "homework_attachments/$attachmentId"
        return try {
            requireUserId()
            val snap = db.collection("homework_attachments").document(attachmentId).get().await()
            val item = snap.toObject(HomeworkAttachment::class.java, ServerTimestampBehavior.ESTIMATE)
            if (item != null) {
                attachmentCache.put(attachmentId, item)
            }
            Result.success(item)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun getSubmissionFile(fileId: String): Result<SubmissionFile?> {
        submissionFileCache.get(fileId)?.let { return Result.success(it) }
        val path = "submission_files/$fileId"
        return try {
            requireUserId()
            val snap = db.collection("submission_files").document(fileId).get().await()
            val item = snap.toObject(SubmissionFile::class.java, ServerTimestampBehavior.ESTIMATE)
            if (item != null) {
                submissionFileCache.put(fileId, item)
            }
            Result.success(item)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun markHomeworkViewed(homework: Homework, session: UserSession): Result<Unit> {
        if (session.userRole != UserRole.STUDENT) return Result.success(Unit)
        val viewId = "${homework.id}_${session.profileId}"
        if (viewedHomeworkKeys.contains(viewId)) return Result.success(Unit)
        val path = "homework_views/$viewId"
        return try {
            requireUserId()
            val payload = mapOf(
                "homeworkId" to homework.id,
                "studentId" to session.profileId,
                "studentName" to session.displayName,
                "studentCode" to (session.studentCode ?: session.profileId),
                "className" to homework.className,
                "sectionName" to homework.sectionName,
                "viewedAt" to FieldValue.serverTimestamp()
            )
            db.collection("homework_views").document(viewId).set(payload).await()
            viewedHomeworkKeys.add(viewId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitHomework(
        homework: Homework,
        session: UserSession,
        note: String,
        attachment: PendingAttachment?,
        existingSubmission: HomeworkSubmission? = null
    ): Result<Unit> {
        val subId = "${homework.id}_${session.profileId}"
        val path = "homework_submissions/$subId"
        return try {
            requireUserId()
            val preservedAttachmentId = if (attachment == null) existingSubmission?.attachmentId else null
            val preservedAttachmentName = if (attachment == null) existingSubmission?.attachmentName else null
            val preservedAttachmentMime = if (attachment == null) existingSubmission?.attachmentMimeType else null

            require(note.isNotBlank() || attachment != null || preservedAttachmentId != null) {
                "Please add a note or attach your homework file."
            }

            var uploadedFileId: String? = preservedAttachmentId
            var uploadedFileName: String? = preservedAttachmentName
            var uploadedFileMime: String? = preservedAttachmentMime

            val batch = db.batch()
            if (attachment != null) {
                val fileId = "sub_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val fileRef = db.collection("submission_files").document(fileId)
                batch.set(
                    fileRef,
                    mapOf(
                        "homeworkId" to homework.id,
                        "studentId" to session.profileId,
                        "className" to homework.className,
                        "sectionName" to homework.sectionName,
                        "fileName" to attachment.fileName.take(200),
                        "mimeType" to attachment.mimeType.take(120),
                        "sizeBytes" to attachment.sizeBytes,
                        "dataBase64" to attachment.dataBase64,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                uploadedFileId = fileId
                uploadedFileName = attachment.fileName.take(200)
                uploadedFileMime = attachment.mimeType.take(120)
            }

            val payload = buildMap<String, Any> {
                put("homeworkId", homework.id)
                put("homeworkTitle", homework.title.take(160))
                put("studentId", session.profileId)
                put("studentName", session.displayName)
                put("studentCode", session.studentCode ?: session.profileId)
                put("className", homework.className)
                put("sectionName", homework.sectionName)
                put("subjectName", homework.subjectName)
                put("note", note.trim().take(2000))
                if (uploadedFileId != null) put("attachmentId", uploadedFileId)
                if (uploadedFileName != null) put("attachmentName", uploadedFileName)
                if (uploadedFileMime != null) put("attachmentMimeType", uploadedFileMime)
                put("status", "SUBMITTED")
                put("teacherRemark", "")
                put("submittedAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            batch.set(db.collection("homework_submissions").document(subId), payload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewSubmission(
        submissionId: String,
        remark: String,
        teacherId: String,
        teacherName: String
    ): Result<Unit> {
        val path = "homework_submissions/$submissionId"
        return try {
            requireUserId()
            db.collection("homework_submissions").document(submissionId).update(
                mapOf(
                    "status" to "CHECKED",
                    "teacherRemark" to remark.trim().take(1000),
                    "checkedByTeacherId" to teacherId,
                    "checkedByTeacherName" to teacherName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid/notification_reads/$notificationId"
        return try {
            db.collection("users").document(uid)
                .collection("notification_reads").document(notificationId)
                .set(mapOf("readAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
