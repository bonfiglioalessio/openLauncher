package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FavoriteAppTest {

    private fun favoriteApp(
        position: Int = 0,
        pkg: String = "com.example.app",
        activity: String? = null,
        displayName: String = "Example",
        userHandleString: String = "0",
    ) = FavoriteApp(position, pkg, activity, displayName, userHandleString)

    @Test
    fun `default activityClassName is null`() {
        val fav = favoriteApp()
        assertNull(fav.activityClassName)
    }

    @Test
    fun `default userHandleString is zero`() {
        val fav = FavoriteApp(position = 0, packageName = "com.example", displayName = "Example")
        assertEquals("0", fav.userHandleString)
    }

    @Test
    fun `appKey combines packageName and userHandleString`() {
        val fav = favoriteApp(pkg = "com.chat", userHandleString = "10")
        assertEquals("com.chat|10", fav.appKey)
    }

    @Test
    fun `different position means not equal`() {
        val a = favoriteApp(position = 0)
        val b = favoriteApp(position = 1)
        assertNotEquals(a, b)
    }
}
