package com.example

import com.example.data.download.MediaDownloadManager
import com.example.localization.AppLocalization
import com.example.model.AppLanguage
import com.example.model.MediaPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun detectPlatform_recognizesAllSupportedPlatforms() {
    assertEquals(MediaPlatform.YOUTUBE, MediaPlatform.detectFromUrl("https://youtu.be/dQw4w9WgXcQ"))
    assertEquals(MediaPlatform.YOUTUBE, MediaPlatform.detectFromUrl("https://www.youtube.com/watch?v=123"))
    assertEquals(MediaPlatform.TIKTOK, MediaPlatform.detectFromUrl("https://vm.tiktok.com/ZM8abc/"))
    assertEquals(MediaPlatform.FACEBOOK, MediaPlatform.detectFromUrl("https://fb.watch/xyz/"))
    assertEquals(MediaPlatform.INSTAGRAM, MediaPlatform.detectFromUrl("https://www.instagram.com/reel/abc/"))
    assertEquals(MediaPlatform.X_TWITTER, MediaPlatform.detectFromUrl("https://x.com/user/status/12345"))
    assertNull(MediaPlatform.detectFromUrl("https://example.org/video"))
  }

  @Test
  fun bilingualStrings_containAllGuideStepsInBothLanguages() {
    val en = AppLocalization.get(AppLanguage.EN)
    val mm = AppLocalization.get(AppLanguage.MM)
    assertEquals(4, en.guideSteps.size)
    assertEquals(4, mm.guideSteps.size)
    assertTrue(mm.appGuideTitle.isNotBlank())
    assertNotNull(en.appName)
  }

  @Test
  fun formatFileSize_formatsBytesKbAndMb() {
    assertEquals("0 KB", MediaDownloadManager.formatFileSize(0L))
    assertEquals("512 KB", MediaDownloadManager.formatFileSize(512L * 1024L))
    assertEquals("2.5 MB", MediaDownloadManager.formatFileSize((2.5 * 1024 * 1024).toLong()))
  }
}
