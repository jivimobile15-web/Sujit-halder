package com.example

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.data.DateUtils
import com.example.data.FileHelper
import com.example.data.SecurityUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `school branding and firebase database configuration are present`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("রাধারানী বিদ্যামন্দির", context.getString(R.string.app_name))
        assertEquals("রাধারানী আদর্শ বিদ্যামন্দির", context.getString(R.string.school_full_name))
        val firestoreDbId = context.getString(R.string.firestore_database_id)
        assertTrue(firestoreDbId.startsWith("ai-studio-android-"))
    }

    @Test
    fun `password hashing and lookup key normalization work reliably`() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword("123456", salt)
        assertEquals(64, hash.length)
        assertTrue(SecurityUtils.verifyPassword("123456", salt, hash))
        assertFalse(SecurityUtils.verifyPassword("wrong", salt, hash))

        assertEquals("stu_RAV_101", SecurityUtils.lookupKey("stu", " rav-101 "))
        assertEquals("tch_9000000001", SecurityUtils.lookupKey("tch", "9000000001"))
    }

    @Test
    fun `date formatting produces expected display strings`() {
        assertEquals("1 December 2026", DateUtils.formatDisplay("2026-12-01"))
        assertEquals("01 Dec 2026", DateUtils.formatShort("2026-12-01"))
    }

    @Test
    fun `async file helper decodes base64, downsamples large bitmaps, and writes files off main thread`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceBitmap = Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888)
        val outStream = ByteArrayOutputStream()
        sourceBitmap.compress(Bitmap.CompressFormat.PNG, 100, outStream)
        val pngBytes = outStream.toByteArray()
        sourceBitmap.recycle()

        val encoded = Base64.encodeToString(pngBytes, Base64.NO_WRAP)
        val decodedBytes = FileHelper.decodeBase64Async(encoded)
        assertNotNull(decodedBytes)
        assertEquals(pngBytes.size, decodedBytes!!.size)

        val sampledBitmap = FileHelper.decodeSampledBitmapAsync(decodedBytes, maxDimension = 160)
        assertNotNull(sampledBitmap)
        assertTrue(sampledBitmap!!.width <= 160)
        assertTrue(sampledBitmap.height <= 160)
        sampledBitmap.recycle()

        val targetFile = File(context.cacheDir, "test_async_save/sample.png")
        val saveResult = FileHelper.saveBytesToFileAsync(targetFile, decodedBytes)
        assertTrue(saveResult.isSuccess)
        assertTrue(targetFile.exists())
        assertEquals(decodedBytes.size.toLong(), targetFile.length())
        assertTrue(targetFile.delete())
    }
}
