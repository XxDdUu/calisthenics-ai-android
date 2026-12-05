package com.calisthenics.ai.ui.video

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.SavedStateHandle
import com.calisthenics.ai.data.remote.api.StreamingFileRequestBody
import com.calisthenics.ai.data.remote.api.UploadProgressTracker
import com.calisthenics.ai.domain.model.AnalysisResult
import com.calisthenics.ai.domain.model.QuotaEntitlement
import com.calisthenics.ai.domain.repository.AnalysisRepository
import com.calisthenics.ai.domain.usecase.AnalyzeImageUseCase
import com.calisthenics.ai.domain.usecase.AnalyzeVideoUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
class VideoUploadStreamingTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `StreamingFileRequestBody writes complete file in fixed chunks and reports progress`() {
        val tempFile = Files.createTempFile("stream_body_", ".mp4").toFile()
        try {
            val payload = ByteArray(260 * 1024) { (it % 251).toByte() }
            tempFile.writeBytes(payload)

            val progressEvents = mutableListOf<Pair<Long, Long>>()
            val body = StreamingFileRequestBody(
                file = tempFile,
                mediaType = "video/mp4".toMediaTypeOrNull(),
                chunkSizeBytes = 64L * 1024L,
                onProgress = { sent, total -> progressEvents.add(sent to total) }
            )

            val sink = Buffer()
            body.writeTo(sink)

            assertEquals(payload.size.toLong(), body.contentLength())
            assertFalse(body.isOneShot())
            assertTrue(payload.contentEquals(sink.readByteArray()))
            assertTrue(progressEvents.isNotEmpty())
            assertEquals(payload.size.toLong() to payload.size.toLong(), progressEvents.last())
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `VideoSelectionViewModel rejects video exceeding 100 MB limit before upload`() =
        runTest(testDispatcher) {
            val analyzeVideoUseCase: AnalyzeVideoUseCase = mockk()
            val analyzeImageUseCase: AnalyzeImageUseCase = mockk()
            val analysisRepository: AnalysisRepository = mockk()
            val context: Context = mockk(relaxed = true)
            val contentResolver: ContentResolver = mockk(relaxed = true)
            val uri: Uri = mockk(relaxed = true)
            val tempDir = Files.createTempDirectory("vm_oversize_").toFile()

            try {
                every { context.cacheDir } returns tempDir
                every { context.contentResolver } returns contentResolver
                every { uri.scheme } returns "content"
                every { contentResolver.query(uri, null, null, null, null) } answers {
                    mockk<Cursor>(relaxed = true).apply {
                        every { moveToFirst() } returns true
                        every { getColumnIndex(OpenableColumns.DISPLAY_NAME) } returns 0
                        every { getColumnIndex(OpenableColumns.SIZE) } returns 1
                        every { getString(0) } returns "huge_planche.mp4"
                        every { getLong(1) } returns 105L * 1024L * 1024L
                    }
                }
                every { contentResolver.openInputStream(uri) } returns null
                coEvery { analysisRepository.getVideoAnalysisQuota() } returns Result.success(
                    QuotaEntitlement(membershipTier = "PRO", dailyLimit = null, usedToday = 0, remainingToday = null)
                )

                val viewModel = VideoSelectionViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("exerciseCode" to "PLANCHE")),
                    analyzeVideoUseCase = analyzeVideoUseCase,
                    analyzeImageUseCase = analyzeImageUseCase,
                    analysisRepository = analysisRepository,
                    uploadProgressTracker = UploadProgressTracker()
                ).apply {
                    ioDispatcher = testDispatcher
                }
                advanceUntilIdle()

                viewModel.onVideoSelected(context, uri)
                advanceUntilIdle()

                var navigated = false
                viewModel.analyzeVideo(context) { navigated = true }
                advanceUntilIdle()

                assertFalse(navigated)
                assertFalse(viewModel.uiState.value.isUploading)
                assertNotNull(viewModel.uiState.value.error)
                assertTrue(viewModel.uiState.value.error!!.contains("100 MB"))
                coVerify(exactly = 0) { analyzeVideoUseCase(any(), any(), any(), any(), any()) }
                assertTrue(tempDir.listFiles().isNullOrEmpty())
            } finally {
                tempDir.deleteRecursively()
            }
        }

    @Test
    fun `VideoSelectionViewModel cleans staged cache file on upload error`() =
        runTest(testDispatcher) {
            val analyzeVideoUseCase: AnalyzeVideoUseCase = mockk()
            val analyzeImageUseCase: AnalyzeImageUseCase = mockk()
            val analysisRepository: AnalysisRepository = mockk()
            val context: Context = mockk(relaxed = true)
            val contentResolver: ContentResolver = mockk(relaxed = true)
            val uri: Uri = mockk(relaxed = true)
            val tempDir = Files.createTempDirectory("vm_cleanup_").toFile()

            try {
                every { context.cacheDir } returns tempDir
                every { context.contentResolver } returns contentResolver
                every { uri.scheme } returns "file"
                every { uri.path } returns "/sdcard/Movies/clip.mp4"
                every { contentResolver.openInputStream(uri) } answers {
                    ByteArrayInputStream(ByteArray(4096) { 7 })
                }
                coEvery { analysisRepository.getVideoAnalysisQuota() } returns Result.success(
                    QuotaEntitlement(membershipTier = "PRO", dailyLimit = null, usedToday = 0, remainingToday = null)
                )
                coEvery {
                    analyzeVideoUseCase(any(), any(), any(), any(), any())
                } returns Result.failure(IOException("Connection reset"))

                val viewModel = VideoSelectionViewModel(
                    savedStateHandle = SavedStateHandle(mapOf("exerciseCode" to "PUSH_UP")),
                    analyzeVideoUseCase = analyzeVideoUseCase,
                    analyzeImageUseCase = analyzeImageUseCase,
                    analysisRepository = analysisRepository,
                    uploadProgressTracker = UploadProgressTracker()
                ).apply {
                    ioDispatcher = testDispatcher
                }
                advanceUntilIdle()

                viewModel.onVideoSelected(context, uri)
                advanceUntilIdle()
                viewModel.analyzeVideo(context) {}
                advanceUntilIdle()

                assertTrue(
                    "Staged upload cache file must be deleted after failure",
                    tempDir.listFiles()?.none { it.name.startsWith("upload_media_") } == true
                )
            } finally {
                tempDir.deleteRecursively()
            }
        }
}
