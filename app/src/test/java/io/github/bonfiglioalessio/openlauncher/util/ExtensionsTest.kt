package io.github.bonfiglioalessio.openlauncher.util

import android.content.Intent
import android.os.Process
import android.os.UserHandle
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class ExtensionsTest {

    @Test
    fun `uninstallApp attaches EXTRA_USER for target UserHandle`() {
        val app = RuntimeEnvironment.getApplication()
        val userHandle: UserHandle = Process.myUserHandle()

        app.uninstallApp("com.example.workapp", userHandle)

        val startedIntent = Shadows.shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_DELETE, startedIntent.action)
        assertEquals("package:com.example.workapp", startedIntent.dataString)
        @Suppress("DEPRECATION")
        assertEquals(userHandle, startedIntent.getParcelableExtra<UserHandle>(Intent.EXTRA_USER))
    }
}
