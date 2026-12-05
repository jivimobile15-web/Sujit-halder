package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolConfig
import com.example.data.model.StudentRecord
import com.example.data.model.TeacherRecord
import com.example.data.model.UserRole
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

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must be signed in with Google.")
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

    fun observeAllStudents(limit: Long = 60L): Flow<List<StudentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("students")
                .orderBy("name", Query.Direction.ASCENDING)
                .limit(limit)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudentRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.className }, { it.sectionName }, { it.rollNumber }, { it.name }))
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("students", uid)
        )
    }

    fun observeAllTeachers(limit: Long = 60L): Flow<List<TeacherRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teachers")
                .orderBy("name", Query.Direction.ASCENDING)
                .limit(limit)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeacherRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .flowOn(Dispatchers.Default)
                .handleStreamErrors("teachers", uid)
        )
    }

    suspend fun ensureDefaultSchoolSetup(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            coroutineScope {
                val cfgTask = async { db.collection("school_config").document("main").get().await() }
                val classesTask = async { db.collection("classes").limit(1).get().await() }
                val subjectsTask = async { db.collection("subjects").limit(1).get().await() }

                val cfgSnap = cfgTask.await()
                val classesEmpty = classesTask.await().isEmpty
                val subjectsEmpty = subjectsTask.await().isEmpty

                if (!cfgSnap.exists() || classesEmpty || subjectsEmpty) {
                    val batch = db.batch()
                    if (!cfgSnap.exists()) {
                        batch.set(
                            db.collection("school_config").document("main"),
                            mapOf(
                                "schoolName" to "রাধারানী আদর্শ বিদ্যামন্দির",
                                "schoolSubtitle" to "Radharani Adarsha Vidyamandir",
                                "address" to "West Bengal, India",
                                "phone" to "+91 98000 00000",
                                "logoKey" to "lotus_lamp",
                                "homeworkSubmissionEnabled" to true,
                                "academicSession" to "2026",
                                "updatedBy" to uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    if (classesEmpty) {
                        val defaultClasses = listOf(
                            Triple("kg_i", "KG-I", 1L),
                            Triple("kg_ii", "KG-II", 2L),
                            Triple("class_i", "Class I", 3L),
                            Triple("class_ii", "Class II", 4L),
                            Triple("class_iii", "Class III", 5L),
                            Triple("class_iv", "Class IV", 6L),
                            Triple("class_v", "Class V", 7L)
                        )
                        for ((id, name, order) in defaultClasses) {
                            batch.set(
                                db.collection("classes").document(id),
                                mapOf(
                                    "name" to name,
                                    "sortOrder" to order,
                                    "sections" to listOf("A", "B"),
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }

                    if (subjectsEmpty) {
                        val lowerSubjects = listOf(
                            Triple("Bengali", "বাংলা", "#B84A14"),
                            Triple("English", "ইংরেজি", "#16697A"),
                            Triple("Mathematics", "গণিত", "#D98200")
                        )
                        val upperSubjects = lowerSubjects + listOf(
                            Triple("Science", "বিজ্ঞান", "#1B7F4B"),
                            Triple("General Knowledge", "সাধারণ জ্ঞান", "#6A4C93")
                        )
                        val allClasses = listOf("KG-I", "KG-II", "Class I", "Class II", "Class III", "Class IV", "Class V")
                        for (cls in allClasses) {
                            val list = if (cls in listOf("KG-I", "KG-II", "Class I")) lowerSubjects else upperSubjects
                            for ((subjName, bnName, color) in list) {
                                val docId = SecurityUtils.sanitizeIdSegment("${cls}_$subjName")
                                batch.set(
                                    db.collection("subjects").document(docId),
                                    mapOf(
                                        "className" to cls,
                                        "name" to subjName,
                                        "bengaliName" to bnName,
                                        "colorHex" to color,
                                        "createdAt" to FieldValue.serverTimestamp(),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "school_config/main")
            Result.failure(e)
        }
    }

    suspend fun seedSampleSchoolData(): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            ensureDefaultSchoolSetup().getOrThrow()

            coroutineScope {
                val t1 = async {
                    saveTeacher(
                        existingId = "tch_sample_ananya",
                        teacherCode = "TCH-001",
                        name = "Ananya Sen (অনন্যা সেন)",
                        mobile = "9000000001",
                        email = "ananya@vidyamandir.edu",
                        assignedClasses = listOf("KG-I", "Class I", "Class V"),
                        assignedSections = listOf("A", "B"),
                        assignedSubjects = listOf("Bengali", "English", "Mathematics"),
                        password = "123456",
                        active = true
                    ).getOrThrow()
                }
                val t2 = async {
                    saveTeacher(
                        existingId = "tch_sample_soumen",
                        teacherCode = "TCH-002",
                        name = "Soumen Dutta (সৌমেন দত্ত)",
                        mobile = "9000000002",
                        email = "soumen@vidyamandir.edu",
                        assignedClasses = listOf("Class III", "Class IV", "Class V"),
                        assignedSections = listOf("A", "B"),
                        assignedSubjects = listOf("Mathematics", "Science"),
                        password = "123456",
                        active = true
                    ).getOrThrow()
                }
                val s1 = async {
                    saveStudent(
                        existingId = "stu_sample_001",
                        studentCode = "RAV-101",
                        name = "Aarav Chatterjee (আরভ চ্যাটার্জী)",
                        mobile = "9876543210",
                        className = "KG-I",
                        sectionName = "A",
                        rollNumber = 1,
                        parentName = "Subrata Chatterjee",
                        password = "123456",
                        active = true
                    ).getOrThrow()
                }
                val s2 = async {
                    saveStudent(
                        existingId = "stu_sample_002",
                        studentCode = "RAV-501",
                        name = "Anushka Roy (অনুষ্কা রায়)",
                        mobile = "9876543211",
                        className = "Class V",
                        sectionName = "A",
                        rollNumber = 1,
                        parentName = "Dipankar Roy",
                        password = "123456",
                        active = true
                    ).getOrThrow()
                }
                awaitAll(t1, t2, s1, s2)
            }

            val today = DateUtils.todayKey()
            val sampleHomeworks = listOf(
                Triple("KG-I", "Bengali", "Learn letters অ–ঔ (স্বরবর্ণ অভ্যাস)"),
                Triple("KG-I", "English", "Write capital letters A–E neatly twice"),
                Triple("KG-I", "Mathematics", "Count and write Numbers 1–10"),
                Triple("Class V", "Bengali", "Read Chapter 5 & write 10 new words"),
                Triple("Class V", "English", "Complete Grammar Exercise 4 (Noun & Pronoun)"),
                Triple("Class V", "Mathematics", "Solve Exercise 6.2 Questions 1 to 8"),
                Triple("Class V", "Science", "Read Chapter 3: Plants and Environment")
            )
            coroutineScope {
                val hwChecks = sampleHomeworks.mapIndexed { idx, _ ->
                    val hwId = "hw_sample_${idx + 1}"
                    async { db.collection("homeworks").document(hwId).get().await() }
                }
                val welcomeRef = db.collection("notifications").document("notif_welcome_2026")
                val welcomeTask = async { welcomeRef.get().await() }

                val hwSnaps = hwChecks.awaitAll()
                val welcomeSnap = welcomeTask.await()

                val batch = db.batch()
                var hasWrites = false
                sampleHomeworks.forEachIndexed { idx, item ->
                    if (!hwSnaps[idx].exists()) {
                        val (cls, subj, desc) = item
                        val hwId = "hw_sample_${idx + 1}"
                        batch.set(
                            db.collection("homeworks").document(hwId),
                            mapOf(
                                "title" to desc.substringBefore(" (").take(60),
                                "description" to desc,
                                "className" to cls,
                                "sectionName" to "A",
                                "subjectName" to subj,
                                "dateKey" to today,
                                "teacherId" to if (subj == "Science") "tch_sample_soumen" else "tch_sample_ananya",
                                "teacherName" to if (subj == "Science") "Soumen Dutta" else "Ananya Sen",
                                "attachmentMetas" to emptyList<Map<String, Any>>(),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        hasWrites = true
                    }
                }
                if (!welcomeSnap.exists()) {
                    batch.set(
                        welcomeRef,
                        mapOf(
                            "title" to "🏫 Welcome to রাধারানী আদর্শ বিদ্যামন্দির",
                            "message" to "Daily homework updates for KG-I to Class V are now live. Sample login: Student RAV-101 or RAV-501 (Pass: 123456), Teacher TCH-001 (Pass: 123456).",
                            "targetRole" to "ALL",
                            "className" to "ALL",
                            "sectionName" to "ALL",
                            "senderName" to "Principal / Admin ($uid)",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    hasWrites = true
                }
                if (hasWrites) {
                    batch.commit().await()
                }
            }

            Result.success("Sample classes, subjects, accounts & homework added!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "sample_seed")
            Result.failure(e)
        }
    }

    suspend fun saveStudent(
        existingId: String?,
        studentCode: String,
        name: String,
        mobile: String,
        className: String,
        sectionName: String,
        rollNumber: Long,
        parentName: String,
        password: String?,
        active: Boolean
    ): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() }
            ?: "stu_${SecurityUtils.sanitizeIdSegment(studentCode)}"
        val path = "students/$docId"
        return try {
            requireUserId()
            require(studentCode.isNotBlank()) { "Student ID is required." }
            require(name.isNotBlank()) { "Student name is required." }

            val existingSnap = db.collection("students").document(docId).get().await()
            val salt: String
            val hash: String
            if (!password.isNullOrBlank()) {
                salt = SecurityUtils.generateSalt()
                hash = SecurityUtils.hashPassword(password, salt)
            } else if (existingSnap.exists()) {
                salt = existingSnap.getString("passwordSalt") ?: SecurityUtils.generateSalt()
                hash = existingSnap.getString("passwordHash") ?: SecurityUtils.hashPassword("123456", salt)
            } else {
                return Result.failure(IllegalArgumentException("Password is required for new student."))
            }

            val oldCode = existingSnap.getString("studentCode")?.trim().orEmpty()
            val oldMobile = existingSnap.getString("mobile")?.trim().orEmpty()
            val newCode = studentCode.trim()
            val newMobile = mobile.trim()

            // Update student document and login_lookup keys in parallel
            val lookupFields = mapOf(
                "role" to UserRole.STUDENT.name,
                "profileId" to docId,
                "displayName" to name.trim(),
                "className" to className,
                "sectionName" to sectionName,
                "studentCode" to newCode,
                "passwordSalt" to salt,
                "passwordHash" to hash,
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val newCodeKey = SecurityUtils.lookupKey("stu", newCode)
            val newMobileKey = if (newMobile.isNotBlank()) SecurityUtils.lookupKey("stu", newMobile) else null

            coroutineScope {
                val mainWrite = async {
                    if (existingSnap.exists()) {
                        db.collection("students").document(docId).update(
                            mapOf(
                                "studentCode" to newCode,
                                "name" to name.trim(),
                                "mobile" to newMobile,
                                "className" to className,
                                "sectionName" to sectionName,
                                "rollNumber" to rollNumber,
                                "parentName" to parentName.trim(),
                                "passwordSalt" to salt,
                                "passwordHash" to hash,
                                "active" to active,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        db.collection("students").document(docId).set(
                            mapOf(
                                "studentCode" to newCode,
                                "name" to name.trim(),
                                "mobile" to newMobile,
                                "className" to className,
                                "sectionName" to sectionName,
                                "rollNumber" to rollNumber,
                                "parentName" to parentName.trim(),
                                "passwordSalt" to salt,
                                "passwordHash" to hash,
                                "active" to active,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                val tasks = mutableListOf(
                    mainWrite,
                    async { upsertLoginLookup(newCodeKey, lookupFields) }
                )
                if (oldCode.isNotBlank()) {
                    val oldCodeKey = SecurityUtils.lookupKey("stu", oldCode)
                    if (oldCodeKey != newCodeKey) {
                        tasks.add(async { runCatching { db.collection("login_lookup").document(oldCodeKey).delete().await() } })
                    }
                }
                if (newMobileKey != null && newMobileKey != newCodeKey) {
                    tasks.add(async { upsertLoginLookup(newMobileKey, lookupFields) })
                }
                if (oldMobile.isNotBlank()) {
                    val oldMobileKey = SecurityUtils.lookupKey("stu", oldMobile)
                    if (oldMobileKey != newMobileKey && oldMobileKey != newCodeKey) {
                        tasks.add(async { runCatching { db.collection("login_lookup").document(oldMobileKey).delete().await() } })
                    }
                }
                tasks.awaitAll()
            }

            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(student: StudentRecord): Result<Unit> {
        val path = "students/${student.id}"
        return try {
            requireUserId()
            coroutineScope {
                val mainDel = async { db.collection("students").document(student.id).delete().await() }
                val codeDel = async {
                    runCatching {
                        db.collection("login_lookup").document(SecurityUtils.lookupKey("stu", student.studentCode)).delete().await()
                    }
                }
                val mobDel = if (student.mobile.isNotBlank()) {
                    async {
                        runCatching {
                            db.collection("login_lookup").document(SecurityUtils.lookupKey("stu", student.mobile)).delete().await()
                        }
                    }
                } else null
                mainDel.await()
                codeDel.await()
                mobDel?.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTeacher(
        existingId: String?,
        teacherCode: String,
        name: String,
        mobile: String,
        email: String,
        assignedClasses: List<String>,
        assignedSections: List<String>,
        assignedSubjects: List<String>,
        password: String?,
        active: Boolean
    ): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() }
            ?: "tch_${SecurityUtils.sanitizeIdSegment(teacherCode)}"
        val path = "teachers/$docId"
        return try {
            requireUserId()
            require(teacherCode.isNotBlank()) { "Teacher ID is required." }
            require(name.isNotBlank()) { "Teacher name is required." }

            val existingSnap = db.collection("teachers").document(docId).get().await()
            val salt: String
            val hash: String
            if (!password.isNullOrBlank()) {
                salt = SecurityUtils.generateSalt()
                hash = SecurityUtils.hashPassword(password, salt)
            } else if (existingSnap.exists()) {
                salt = existingSnap.getString("passwordSalt") ?: SecurityUtils.generateSalt()
                hash = existingSnap.getString("passwordHash") ?: SecurityUtils.hashPassword("123456", salt)
            } else {
                return Result.failure(IllegalArgumentException("Password is required for new teacher."))
            }

            val classSections = assignedClasses.flatMap { cls ->
                assignedSections.map { sec -> "$cls|$sec" }
            }.take(40)

            val oldCode = existingSnap.getString("teacherCode")?.trim().orEmpty()
            val oldMobile = existingSnap.getString("mobile")?.trim().orEmpty()
            val newCode = teacherCode.trim()
            val newMobile = mobile.trim()

            val lookupFields = mapOf(
                "role" to UserRole.TEACHER.name,
                "profileId" to docId,
                "displayName" to name.trim(),
                "teacherCode" to newCode,
                "assignedClasses" to assignedClasses.take(20),
                "assignedClassSections" to classSections,
                "assignedSubjects" to assignedSubjects.take(30),
                "passwordSalt" to salt,
                "passwordHash" to hash,
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val newCodeKey = SecurityUtils.lookupKey("tch", newCode)
            val newMobileKey = if (newMobile.isNotBlank()) SecurityUtils.lookupKey("tch", newMobile) else null

            coroutineScope {
                val mainWrite = async {
                    if (existingSnap.exists()) {
                        db.collection("teachers").document(docId).update(
                            mapOf(
                                "teacherCode" to newCode,
                                "name" to name.trim(),
                                "mobile" to newMobile,
                                "email" to email.trim(),
                                "assignedClasses" to assignedClasses.take(20),
                                "assignedClassSections" to classSections,
                                "assignedSubjects" to assignedSubjects.take(30),
                                "passwordSalt" to salt,
                                "passwordHash" to hash,
                                "active" to active,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        db.collection("teachers").document(docId).set(
                            mapOf(
                                "teacherCode" to newCode,
                                "name" to name.trim(),
                                "mobile" to newMobile,
                                "email" to email.trim(),
                                "assignedClasses" to assignedClasses.take(20),
                                "assignedClassSections" to classSections,
                                "assignedSubjects" to assignedSubjects.take(30),
                                "passwordSalt" to salt,
                                "passwordHash" to hash,
                                "active" to active,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                val tasks = mutableListOf(
                    mainWrite,
                    async { upsertLoginLookup(newCodeKey, lookupFields) }
                )
                if (oldCode.isNotBlank()) {
                    val oldCodeKey = SecurityUtils.lookupKey("tch", oldCode)
                    if (oldCodeKey != newCodeKey) {
                        tasks.add(async { runCatching { db.collection("login_lookup").document(oldCodeKey).delete().await() } })
                    }
                }
                if (newMobileKey != null && newMobileKey != newCodeKey) {
                    tasks.add(async { upsertLoginLookup(newMobileKey, lookupFields) })
                }
                if (oldMobile.isNotBlank()) {
                    val oldMobileKey = SecurityUtils.lookupKey("tch", oldMobile)
                    if (oldMobileKey != newMobileKey && oldMobileKey != newCodeKey) {
                        tasks.add(async { runCatching { db.collection("login_lookup").document(oldMobileKey).delete().await() } })
                    }
                }
                tasks.awaitAll()
            }

            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeacher(teacher: TeacherRecord): Result<Unit> {
        val path = "teachers/${teacher.id}"
        return try {
            requireUserId()
            coroutineScope {
                val mainDel = async { db.collection("teachers").document(teacher.id).delete().await() }
                val codeDel = async {
                    runCatching {
                        db.collection("login_lookup").document(SecurityUtils.lookupKey("tch", teacher.teacherCode)).delete().await()
                    }
                }
                val mobDel = if (teacher.mobile.isNotBlank()) {
                    async {
                        runCatching {
                            db.collection("login_lookup").document(SecurityUtils.lookupKey("tch", teacher.mobile)).delete().await()
                        }
                    }
                } else null
                mainDel.await()
                codeDel.await()
                mobDel?.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSchoolClass(
        existingId: String?,
        name: String,
        sortOrder: Long,
        sections: List<String>
    ): Result<Unit> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: SecurityUtils.sanitizeIdSegment(name)
        val path = "classes/$docId"
        return try {
            requireUserId()
            require(name.isNotBlank()) { "Class name is required." }
            val cleanSections = sections.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct().take(15)
            val snap = db.collection("classes").document(docId).get().await()
            if (snap.exists()) {
                db.collection("classes").document(docId).update(
                    mapOf(
                        "name" to name.trim(),
                        "sortOrder" to sortOrder,
                        "sections" to cleanSections.ifEmpty { listOf("A") },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("classes").document(docId).set(
                    mapOf(
                        "name" to name.trim(),
                        "sortOrder" to sortOrder,
                        "sections" to cleanSections.ifEmpty { listOf("A") },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSchoolClass(classItem: SchoolClass): Result<Unit> {
        val path = "classes/${classItem.id}"
        return try {
            requireUserId()
            db.collection("classes").document(classItem.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSubject(
        existingId: String?,
        className: String,
        name: String,
        bengaliName: String,
        colorHex: String
    ): Result<Unit> {
        val docId = existingId?.takeIf { it.isNotBlank() }
            ?: SecurityUtils.sanitizeIdSegment("${className}_$name")
        val path = "subjects/$docId"
        return try {
            requireUserId()
            require(className.isNotBlank() && name.isNotBlank()) { "Class and Subject name are required." }
            val snap = db.collection("subjects").document(docId).get().await()
            if (snap.exists()) {
                db.collection("subjects").document(docId).update(
                    mapOf(
                        "className" to className,
                        "name" to name.trim(),
                        "bengaliName" to bengaliName.trim(),
                        "colorHex" to colorHex.ifBlank { "#B84A14" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("subjects").document(docId).set(
                    mapOf(
                        "className" to className,
                        "name" to name.trim(),
                        "bengaliName" to bengaliName.trim(),
                        "colorHex" to colorHex.ifBlank { "#B84A14" },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        val path = "subjects/$subjectId"
        return try {
            requireUserId()
            db.collection("subjects").document(subjectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendNotification(
        title: String,
        message: String,
        targetRole: String,
        className: String,
        sectionName: String,
        senderName: String
    ): Result<Unit> {
        val path = "notifications"
        return try {
            requireUserId()
            require(title.isNotBlank() && message.isNotBlank()) { "Title and message are required." }
            db.collection("notifications").document().set(
                mapOf(
                    "title" to title.trim().take(160),
                    "message" to message.trim().take(1000),
                    "targetRole" to targetRole,
                    "className" to className,
                    "sectionName" to sectionName,
                    "senderName" to senderName.take(100),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSchoolConfig(config: SchoolConfig): Result<Unit> {
        val path = "school_config/main"
        return try {
            val uid = requireUserId()
            val payload = buildMap<String, Any> {
                put("schoolName", config.schoolName.trim().ifBlank { "রাধারানী আদর্শ বিদ্যামন্দির" })
                put("schoolSubtitle", config.schoolSubtitle.trim())
                put("address", config.address.trim())
                put("phone", config.phone.trim())
                put("logoKey", config.logoKey)
                config.logoImageBase64?.let { put("logoImageBase64", it) }
                put("homeworkSubmissionEnabled", config.homeworkSubmissionEnabled)
                put("academicSession", config.academicSession.trim().ifBlank { "2026" })
                put("updatedBy", uid)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("school_config").document("main").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun upsertLoginLookup(lookupId: String, fieldsWithoutCreatedAt: Map<String, Any>) {
        val ref = db.collection("login_lookup").document(lookupId)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(fieldsWithoutCreatedAt).await()
        } else {
            ref.set(fieldsWithoutCreatedAt + ("createdAt" to FieldValue.serverTimestamp())).await()
        }
    }
}
