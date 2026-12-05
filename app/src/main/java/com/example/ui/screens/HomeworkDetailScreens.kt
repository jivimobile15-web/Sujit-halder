package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.DateUtils
import com.example.data.FileHelper
import com.example.data.model.AppNotification
import com.example.data.model.Homework
import com.example.data.model.HomeworkAttachment
import com.example.data.model.HomeworkSubmission
import com.example.data.model.PendingAttachment
import com.example.data.model.SchoolConfig
import com.example.data.model.SubmissionFile
import com.example.data.model.SubmissionStatus
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.ui.components.AttachmentChip
import com.example.ui.components.EmptyHomeworkState
import com.example.ui.components.SchoolTopBar
import com.example.ui.components.SectionCard
import com.example.ui.components.SubjectPill
import com.example.ui.theme.SchoolTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun HomeworkDetailsScreen(
    config: SchoolConfig,
    session: UserSession,
    homework: Homework?,
    submission: HomeworkSubmission?,
    onBack: () -> Unit,
    onOpenAttachment: (attachmentId: String, fileName: String, mimeType: String, isSubmissionFile: Boolean) -> Unit,
    onOpenSubmission: (Homework) -> Unit,
    onOpenReport: (Homework) -> Unit,
    onEditHomework: (Homework) -> Unit
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Homework Details",
                subtitle = config.schoolName,
                config = config,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        if (homework == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            ) {
                Text(
                    "Homework not found or may have been deleted.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            return@Scaffold
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = semanticColors.cardSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SubjectPill(homework.subjectName)
                        Surface(color = semanticColors.infoContainer, shape = MaterialTheme.shapes.small) {
                            Text(
                                text = "${homework.className}-${homework.sectionName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.onInfoContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = homework.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "📅 ${DateUtils.formatDisplay(homework.dateKey)}  •  👨‍🏫 ${homework.teacherName}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = homework.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (homework.attachmentMetas.isNotEmpty()) {
                SectionCard(title = "📎 Attachments (${homework.attachmentMetas.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        homework.attachmentMetas.forEach { meta ->
                            AttachmentChip(
                                meta = meta,
                                onClick = {
                                    onOpenAttachment(meta.attachmentId, meta.fileName, meta.mimeType, false)
                                }
                            )
                        }
                    }
                }
            }

            if (session.userRole == UserRole.STUDENT && config.homeworkSubmissionEnabled) {
                SectionCard(title = "📤 Homework Submission") {
                    if (submission != null) {
                        val isChecked = submission.submissionStatus == SubmissionStatus.CHECKED
                        val statusBg = if (isChecked) semanticColors.successContainer else semanticColors.warningContainer
                        val statusFg = if (isChecked) semanticColors.onSuccessContainer else semanticColors.onWarningContainer
                        Surface(
                            color = statusBg,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = statusFg
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isChecked) "Status: Checked by Teacher" else "Status: Submitted (Pending Review)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = statusFg
                                    )
                                    if (submission.note.isNotBlank()) {
                                        Text(
                                            submission.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = statusFg
                                        )
                                    }
                                    if (submission.teacherRemark.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Teacher Remark: ${submission.teacherRemark}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = statusFg
                                        )
                                    }
                                }
                            }
                        }
                        if (submission.attachmentId != null && submission.attachmentName != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    onOpenAttachment(
                                        submission.attachmentId,
                                        submission.attachmentName,
                                        submission.attachmentMimeType ?: "application/octet-stream",
                                        true
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.AttachFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "View Submitted File (${submission.attachmentName})",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (submission == null || submission.submissionStatus != SubmissionStatus.CHECKED) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onOpenSubmission(homework) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("open_submission_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (submission == null) "Submit Homework • জমা দিন" else "Update Submission",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (session.userRole == UserRole.TEACHER || session.userRole == UserRole.ADMIN) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onOpenReport(homework) },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("open_report_button")
                    ) {
                        Icon(Icons.Default.People, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "View & Submissions",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { onEditHomework(homework) },
                        modifier = Modifier.heightIn(min = 50.dp).testTag("edit_homework_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                }
            }
        }
    }
}

@Composable
fun AttachmentViewerScreen(
    config: SchoolConfig,
    fileName: String,
    mimeType: String,
    attachment: HomeworkAttachment?,
    submissionFile: SubmissionFile?,
    isLoading: Boolean,
    onBack: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val base64 = attachment?.dataBase64 ?: submissionFile?.dataBase64
    val resolvedName = attachment?.fileName ?: submissionFile?.fileName ?: fileName
    val resolvedMime = attachment?.mimeType ?: submissionFile?.mimeType ?: mimeType

    var isDecodingBytes by remember(base64) { mutableStateOf(base64 != null) }
    val rawBytes by produceState<ByteArray?>(initialValue = null, key1 = base64) {
        if (base64 == null) {
            isDecodingBytes = false
            value = null
            return@produceState
        }
        isDecodingBytes = true
        value = FileHelper.decodeBase64Async(base64)
        isDecodingBytes = false
    }

    var isSavingFile by remember { mutableStateOf(false) }

    fun saveAndOpenFile(openExternal: Boolean) {
        val bytes = rawBytes ?: return
        if (isSavingFile) return
        scope.launch {
            isSavingFile = true
            val safeName = resolvedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val targetDir = File(
                if (openExternal) context.cacheDir else context.filesDir,
                if (openExternal) "attachments" else "downloads"
            )
            FileHelper.saveBytesToFileAsync(File(targetDir, safeName), bytes)
                .onSuccess { outFile ->
                    if (openExternal) {
                        runCatching {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, resolvedMime)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Open $resolvedName"))
                        }.onFailure {
                            onStatusMessage("Could not open file externally: ${it.localizedMessage}")
                        }
                    } else {
                        onStatusMessage("Saved to app downloads: ${outFile.name}")
                    }
                }
                .onFailure {
                    onStatusMessage("Could not save file: ${it.localizedMessage}")
                }
            isSavingFile = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = resolvedName,
                subtitle = "Attachment Viewer • ${config.schoolName}",
                config = config,
                onBackClick = onBack,
                trailingActions = {
                    if (rawBytes != null) {
                        IconButton(onClick = { saveAndOpenFile(false) }, enabled = !isSavingFile) {
                            Icon(Icons.Default.Download, contentDescription = "Save file")
                        }
                        IconButton(onClick = { saveAndOpenFile(true) }, enabled = !isSavingFile) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open externally")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)
        ) {
            when {
                isLoading || isDecodingBytes -> CircularProgressIndicator()
                rawBytes == null -> Text(
                    "Attachment content unavailable.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                resolvedMime.startsWith("image/") -> {
                    val bytesSnapshot = rawBytes!!
                    var isDecodingImage by remember(bytesSnapshot) { mutableStateOf(true) }
                    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = bytesSnapshot) {
                        isDecodingImage = true
                        value = FileHelper.decodeSampledBitmapAsync(bytesSnapshot, maxDimension = 1920)?.asImageBitmap()
                        isDecodingImage = false
                    }
                    when {
                        isDecodingImage -> CircularProgressIndicator()
                        bitmap != null -> {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = SchoolTheme.colors.cardSurface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Image(
                                    bitmap = bitmap!!,
                                    contentDescription = resolvedName,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(8.dp)
                                )
                            }
                        }
                        else -> Text("Unable to decode image.", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                resolvedMime.contains("pdf", ignoreCase = true) -> {
                    PdfPagesViewer(pdfBytes = rawBytes!!, fileName = resolvedName)
                }
                else -> {
                    SectionCard(title = "Document Attachment") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    resolvedName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${rawBytes!!.size / 1024} KB • $resolvedMime",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { saveAndOpenFile(true) }, enabled = !isSavingFile, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSavingFile) "Opening..." else "Open in Document App", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = { saveAndOpenFile(false) }, enabled = !isSavingFile, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Copy", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPagesViewer(pdfBytes: ByteArray, fileName: String) {
    val context = LocalContext.current
    var pages by remember(pdfBytes) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isRendering by remember(pdfBytes) { mutableStateOf(true) }

    LaunchedEffect(pdfBytes) {
        isRendering = true
        val rendered = withContext(Dispatchers.IO) {
            val tempFile = File(context.cacheDir, "preview_${fileName.hashCode()}.pdf")
            val result = mutableListOf<Bitmap>()
            try {
                tempFile.writeBytes(pdfBytes)
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = renderer.pageCount.coerceAtMost(15)
                        for (i in 0 until count) {
                            coroutineContext.ensureActive()
                            renderer.openPage(i).use { page ->
                                val bmp = Bitmap.createBitmap(
                                    (page.width * 2).coerceAtMost(1400),
                                    (page.height * 2).coerceAtMost(2000),
                                    Bitmap.Config.ARGB_8888
                                )
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                result.add(bmp)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Keep any rendered pages or fall through cleanly
            } finally {
                tempFile.delete()
            }
            result.toList()
        }
        pages = rendered
        isRendering = false
    }

    DisposableEffect(pdfBytes) {
        onDispose {
            pages.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    when {
        isRendering -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "Rendering PDF pages...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        pages.isEmpty() -> Text("Unable to render PDF preview.", color = MaterialTheme.colorScheme.onSurface)
        else -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(pages, contentType = { "pdf_page" }) { bmp ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    config: SchoolConfig,
    notifications: List<AppNotification>,
    readIds: Set<String>,
    onBack: () -> Unit,
    onNotificationClick: (AppNotification) -> Unit,
    canLoadMore: Boolean = false,
    onLoadMore: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Notifications • বিজ্ঞপ্তি",
                subtitle = config.schoolName,
                config = config,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            if (notifications.isEmpty()) {
                item(key = "empty_notif") {
                    EmptyHomeworkState(
                        title = "No notifications yet",
                        subtitle = "নতুন হোমওয়ার্ক বা স্কুল নোটিশ এলে এখানে দেখতে পাবেন।"
                    )
                }
            } else {
                items(notifications, key = { it.id }, contentType = { "notification" }) { notif ->
                    val isRead = notif.id in readIds
                    Card(
                        onClick = { onNotificationClick(notif) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isRead) semanticColors.cardSurface else semanticColors.unreadNoticeBg
                        ),
                        border = BorderStroke(
                            width = if (isRead) 1.dp else 1.5.dp,
                            color = if (isRead) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isRead) semanticColors.infoContainer else MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (isRead) semanticColors.onInfoContainer else MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!isRead) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    notif.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${notif.className}${if (notif.sectionName != "ALL") "-${notif.sectionName}" else ""} • ${notif.senderName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (canLoadMore) {
                    item(key = "load_more_notifs") {
                        OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                            Text("Load Older Notifications", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeworkSubmissionScreen(
    config: SchoolConfig,
    session: UserSession,
    homework: Homework?,
    existingSubmission: HomeworkSubmission?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (note: String, attachment: PendingAttachment?) -> Unit,
    onError: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val semanticColors = SchoolTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var note by remember(existingSubmission?.id) { mutableStateOf(existingSubmission?.note ?: "") }
    var pendingAttachment by remember { mutableStateOf<PendingAttachment?>(null) }
    var isPickingFile by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isPickingFile = true
                FileHelper.readAttachmentFromUriAsync(context, uri)
                    .onSuccess { pendingAttachment = it }
                    .onFailure { onError(it.localizedMessage ?: "Failed to load image") }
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
                    .onSuccess { pendingAttachment = it }
                    .onFailure { onError(it.localizedMessage ?: "Failed to load file") }
                isPickingFile = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SchoolTopBar(
                title = "Submit Homework • জমা দিন",
                subtitle = homework?.title ?: config.schoolName,
                config = config,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        if (homework == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Homework not found.", color = MaterialTheme.colorScheme.onSurface)
            }
            return@Scaffold
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            SectionCard(title = "${homework.subjectName} • ${homework.className}-${homework.sectionName}") {
                Text(
                    homework.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Student: ${session.displayName} (${session.studentCode ?: session.profileId})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Your Answer / Note (ঐচ্ছিক নোট)") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("submission_note_input")
            )

            SectionCard(title = "Attach Homework Photo or PDF/File") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isPickingFile && !isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF / File", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (isPickingFile) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Preparing attachment...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (pendingAttachment != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = semanticColors.successContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = semanticColors.onSuccessContainer)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${pendingAttachment!!.fileName} (${pendingAttachment!!.sizeBytes / 1024} KB)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semanticColors.onSuccessContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { pendingAttachment = null }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Remove attachment",
                                    tint = semanticColors.onSuccessContainer
                                )
                            }
                        }
                    }
                } else if (existingSubmission?.attachmentName != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = semanticColors.infoContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, tint = semanticColors.onInfoContainer)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Current file kept: ${existingSubmission.attachmentName}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = semanticColors.onInfoContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSubmit(note, pendingAttachment) },
                enabled = !isBusy && !isPickingFile,
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("submit_homework_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Submit Homework • জমা দিন",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
