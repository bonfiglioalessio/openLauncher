package io.github.bonfiglioalessio.openlauncher.data.backup

import android.os.Process
import androidx.datastore.preferences.core.mutablePreferencesOf
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsAlignment
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsDisplayMode
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsShape
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.model.decodeAppKeyValues
import io.github.bonfiglioalessio.openlauncher.data.model.decodeCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.model.encodeAppKeyValues
import io.github.bonfiglioalessio.openlauncher.data.model.encodeCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.standby.StandbyNightMode
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.FavoritesSpacing
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetHeight
import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Robolectric provides the real `org.json` the codec is built on. */
@RunWith(RobolectricTestRunner::class)
class LauncherBackupTest {

    private val oldPhone = ProfileSerials(personal = 0L, work = 10L)
    private val newPhone = ProfileSerials(personal = 0L, work = 13L)

    private fun app(pkg: String, serial: Long = 0L, isPrivate: Boolean = false) = AppInfo(
        appLabel = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = Process.myUserHandle(),
        userSerialNumber = serial,
        isWorkProfile = serial == newPhone.work,
        isPrivateSpace = isPrivate,
    )

    private fun target(
        apps: List<AppInfo>,
        profiles: ProfileSerials = newPhone,
        iconPacks: Set<String> = emptySet(),
        hasCustomFont: Boolean = false,
        hasCustomAppFont: Boolean = false,
    ) = RestoreTarget(
        profiles = profiles,
        installedApps = apps.associateBy { it.appKey },
        isIconPackAvailable = { it in iconPacks },
        hasCustomFont = hasCustomFont,
        hasCustomAppFont = hasCustomAppFont,
        availableLanguages = setOf(AppLocale.SYSTEM, "en", "it", "es"),
        folderFallbackName = "Folder",
    )

    private fun roundTrip(backup: LauncherBackup): LauncherBackup =
        (decodeLauncherBackup(encodeLauncherBackup(backup)) as BackupDecodeResult.Success).backup

    @Test
    fun `notificationBadgeStyle backs up, restores dot, and drops unknown choice`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.NOTIFICATION_BADGE_STYLE to "dot",
        )
        val backup = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals("dot", backup.settings.choices[PrefsRepository.NOTIFICATION_BADGE_STYLE.name])

        val plan = planRestore(backup, target(emptyList()))
        assertEquals("dot", plan.prefValues[PrefsRepository.NOTIFICATION_BADGE_STYLE])

        val invalid = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = BackupSettingValues(
                    choices = mapOf(PrefsRepository.NOTIFICATION_BADGE_STYLE.name to "unknown"),
                ),
                home = emptyList(),
                todos = null,
            ),
        )
        assertNull(invalid.settings.choices[PrefsRepository.NOTIFICATION_BADGE_STYLE.name])
    }

    @Test
    fun `export then import keeps settings, Home order and app references across profiles`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.LEFT_HAND_MODE to true,
            PrefsRepository.ALPHABET_ON_BOTH_SIDES to true,
            PrefsRepository.TEXT_SIZE_SCALE to 115,
            PrefsRepository.SEPARATE_TEXT_SIZES to true,
            PrefsRepository.HOME_TEXT_SIZE_SP to 28,
            PrefsRepository.DRAWER_TEXT_SIZE_SP to 19,
            PrefsRepository.HOME_ICON_SIZE_DP to 44,
            PrefsRepository.DRAWER_ICON_SIZE_DP to 26,
            PrefsRepository.CLOCK_STYLE to "classic",
            PrefsRepository.SHOW_CLOCK to false,
            PrefsRepository.CLOCK_POSITION_PERCENT to 25,
            PrefsRepository.THEME_MODE to "light",
            PrefsRepository.DYNAMIC_COLOR to true,
            PrefsRepository.GLASS_CONTROLS to true,
            PrefsRepository.APP_FONT_PRESET to AppFontPreset.SYSTEM.id,
            PrefsRepository.WALLPAPER_DIM_PERCENT to 20,
            PrefsRepository.WALLPAPER_BLUR_MODE to "always",
            PrefsRepository.WALLPAPER_BLUR_LEVEL to 3,
            PrefsRepository.ALLOW_HOME_ROTATION to true,
            PrefsRepository.TWO_COLUMN_LAYOUT to true,
            PrefsRepository.HOME_SIDE_PADDING_OFFSET_DP to 24,
            PrefsRepository.WIDGET_CORNER_RADIUS_DP to 16,
            PrefsRepository.HIDDEN_APP_KEYS to setOf("com.games.app|0", "com.secret.app|99"),
            PrefsRepository.CUSTOM_APP_LABELS to encodeCustomAppLabels(
                mapOf("com.mail.app|10" to "Work mail", "com.secret.app|99" to "Hidden"),
            ),
            PrefsRepository.CUSTOM_APP_ICONS to encodeAppKeyValues(
                mapOf(
                    "com.mail.app|10" to "original",
                    "com.games.app|0" to "pack:com.icons.pack:ic_game",
                    "com.chat.app|10" to "bogus",
                ),
            ),
            PrefsRepository.QUICK_CHIPS_RAW to "action:all_apps\napp:com.mail.app|10",
            PrefsRepository.SWIPE_RIGHT_ACTION to "app:com.mail.app|0",
            PrefsRepository.MUTED_HUB_PACKAGES to setOf("com.chat.app"),
        )
        val settings = exportSettings(prefs, oldPhone)
        val home = exportHome(
            favorites = listOf(
                FavoriteApp(position = 0, packageName = "com.mail.app", displayName = "Mail", userHandleString = "0"),
                FavoriteApp(position = 2, packageName = "com.secret.app", displayName = "Secret", userHandleString = "99"),
            ),
            folders = listOf(HomeFolder(id = 7, name = "Work", position = 1)),
            folderApps = listOf(
                FolderApp(folderId = 7, position = 1, packageName = "com.chat.app", displayName = "Chat", userHandleString = "10"),
                FolderApp(folderId = 7, position = 0, packageName = "com.mail.app", displayName = "Mail", userHandleString = "10"),
            ),
            profiles = oldPhone,
        )
        val backup = roundTrip(
            LauncherBackup(appVersion = "1.3.0", language = "it", settings = settings, home = home, todos = null),
        )

        // Private Space (serial 99) never leaves the device.
        assertEquals(listOf(PortableAppKey("com.games.app", BackupProfile.PERSONAL)), backup.settings.hiddenApps)
        assertEquals(1, backup.home.count { it is BackupHomeEntry.App })

        val installed = listOf(
            app("com.mail.app"),
            app("com.games.app"),
            app("com.mail.app", serial = 13L),
            app("com.chat.app", serial = 13L),
        )
        val plan = planRestore(backup, target(installed))

        assertEquals(true, plan.prefValues[PrefsRepository.LEFT_HAND_MODE])
        assertEquals(true, plan.prefValues[PrefsRepository.ALPHABET_ON_BOTH_SIDES])
        assertEquals(115, plan.prefValues[PrefsRepository.TEXT_SIZE_SCALE])
        assertEquals(true, plan.prefValues[PrefsRepository.SEPARATE_TEXT_SIZES])
        assertEquals(28, plan.prefValues[PrefsRepository.HOME_TEXT_SIZE_SP])
        assertEquals(19, plan.prefValues[PrefsRepository.DRAWER_TEXT_SIZE_SP])
        assertEquals(44, plan.prefValues[PrefsRepository.HOME_ICON_SIZE_DP])
        assertEquals(26, plan.prefValues[PrefsRepository.DRAWER_ICON_SIZE_DP])
        assertEquals("classic", plan.prefValues[PrefsRepository.CLOCK_STYLE])
        assertEquals(false, plan.prefValues[PrefsRepository.SHOW_CLOCK])
        assertEquals(25, plan.prefValues[PrefsRepository.CLOCK_POSITION_PERCENT])
        assertEquals("light", plan.prefValues[PrefsRepository.THEME_MODE])
        assertEquals(true, plan.prefValues[PrefsRepository.DYNAMIC_COLOR])
        assertEquals(true, plan.prefValues[PrefsRepository.GLASS_CONTROLS])
        assertEquals(AppFontPreset.SYSTEM.id, plan.prefValues[PrefsRepository.APP_FONT_PRESET])
        assertEquals(20, plan.prefValues[PrefsRepository.WALLPAPER_DIM_PERCENT])
        assertEquals("always", plan.prefValues[PrefsRepository.WALLPAPER_BLUR_MODE])
        assertEquals(3, plan.prefValues[PrefsRepository.WALLPAPER_BLUR_LEVEL])
        assertEquals(16, plan.prefValues[PrefsRepository.WIDGET_CORNER_RADIUS_DP])
        assertEquals(true, plan.prefValues[PrefsRepository.ALLOW_HOME_ROTATION])
        assertEquals(true, plan.prefValues[PrefsRepository.TWO_COLUMN_LAYOUT])
        assertEquals(24, plan.prefValues[PrefsRepository.HOME_SIDE_PADDING_OFFSET_DP])
        assertEquals(setOf("com.games.app|0"), plan.prefValues[PrefsRepository.HIDDEN_APP_KEYS])
        @Suppress("UNCHECKED_CAST")
        val labels = decodeCustomAppLabels(plan.prefValues[PrefsRepository.CUSTOM_APP_LABELS] as Set<String>)
        assertEquals(mapOf("com.mail.app|13" to "Work mail"), labels)
        // The pack icon is dropped because the pack is not installed on the new phone.
        @Suppress("UNCHECKED_CAST")
        val icons = decodeAppKeyValues(plan.prefValues[PrefsRepository.CUSTOM_APP_ICONS] as Set<String>)
        assertEquals(mapOf("com.mail.app|13" to "original"), icons)
        assertEquals(2, backup.settings.customIcons.size)
        assertEquals("action:all_apps\napp:com.mail.app|13", plan.prefValues[PrefsRepository.QUICK_CHIPS_RAW])
        assertEquals("app:com.mail.app|0", plan.prefValues[PrefsRepository.SWIPE_RIGHT_ACTION])
        assertEquals(setOf("com.chat.app"), plan.prefValues[PrefsRepository.MUTED_HUB_PACKAGES])
        assertEquals("it", plan.language)

        assertEquals(listOf("com.mail.app|0"), plan.favorites.map { "${it.packageName}|${it.userHandleString}" })
        assertEquals(0, plan.favorites.single().position)
        val folder = plan.folders.single()
        assertEquals("Work", folder.name)
        assertEquals(1, folder.position)
        assertEquals(
            listOf("com.mail.app|13", "com.chat.app|13"),
            folder.apps.map { "${it.packageName}|${it.userHandleString}" },
        )
        assertEquals(0, plan.skippedApps)
        assertNull(plan.todos)
    }

    @Test
    fun `apps that are not installed or have no Work profile are skipped and counted`() {
        val backup = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                hiddenApps = listOf(PortableAppKey("com.gone.app", BackupProfile.PERSONAL)),
                swipeLeft = "app:com.gone.app|personal",
            ),
            home = listOf(
                BackupHomeEntry.App(BackupApp(PortableAppKey("com.mail.app", BackupProfile.PERSONAL), null, "Mail")),
                BackupHomeEntry.App(BackupApp(PortableAppKey("com.mail.app", BackupProfile.PERSONAL), null, "Mail")),
                BackupHomeEntry.App(BackupApp(PortableAppKey("com.slack.app", BackupProfile.WORK), null, "Slack")),
                BackupHomeEntry.Folder("", listOf(BackupApp(PortableAppKey("com.gone.app", BackupProfile.PERSONAL), null, "Gone"))),
            ),
            todos = null,
        )
        val plan = planRestore(
            backup,
            target(listOf(app("com.mail.app")), profiles = ProfileSerials(personal = 0L, work = null)),
        )

        assertEquals(1, plan.favorites.size)
        assertEquals("Folder", plan.folders.single().name)
        assertTrue(plan.folders.single().apps.isEmpty())
        assertFalse(PrefsRepository.HIDDEN_APP_KEYS in plan.prefValues)
        assertFalse(PrefsRepository.SWIPE_LEFT_ACTION in plan.prefValues)
        assertEquals(2, plan.skippedApps)
    }

    @Test
    fun `missing font file, missing icon pack and Gemini bar are resolved for this install`() {
        val backup = LauncherBackup(
            appVersion = null,
            language = "xx",
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.CLOCK_FONT_PRESET.name to ClockFontPreset.CUSTOM.id,
                    PrefsRepository.APP_FONT_PRESET.name to AppFontPreset.CUSTOM.id,
                    PrefsRepository.ICON_PACK_PACKAGE.name to "com.icons.pack",
                    PrefsRepository.BOTTOM_BAR_MODE.name to BottomBarMode.GEMINI.id,
                ),
            ),
            home = emptyList(),
            todos = null,
        )

        val plan = planRestore(backup, target(emptyList()))
        assertFalse(PrefsRepository.CLOCK_FONT_PRESET in plan.prefValues)
        assertFalse(PrefsRepository.APP_FONT_PRESET in plan.prefValues)
        assertFalse(PrefsRepository.ICON_PACK_PACKAGE in plan.prefValues)
        assertEquals(true, plan.prefValues[PrefsRepository.SHOW_GEMINI_BAR])
        assertNull(plan.language)

        val withAssets = planRestore(
            backup,
            target(emptyList(), iconPacks = setOf("com.icons.pack"), hasCustomFont = true, hasCustomAppFont = true),
        )
        assertEquals(ClockFontPreset.CUSTOM.id, withAssets.prefValues[PrefsRepository.CLOCK_FONT_PRESET])
        assertEquals(AppFontPreset.CUSTOM.id, withAssets.prefValues[PrefsRepository.APP_FONT_PRESET])
        assertEquals("com.icons.pack", withAssets.prefValues[PrefsRepository.ICON_PACK_PACKAGE])
    }

    @Test
    fun `to-dos travel only when exported`() {
        val todos = exportTodos(
            listOf(
                TodoTask(id = 4, text = "Call Anna", scheduledAt = 1_800_000_000_000, createdAt = 2L),
                TodoTask(id = 9, text = "Buy milk", isDone = true, createdAt = 1L),
            ),
        )
        val backup = roundTrip(
            LauncherBackup(null, null, BackupSettingValues(), emptyList(), todos),
        )
        val restored = planRestore(backup, target(emptyList())).todos!!
        assertEquals(listOf("Buy milk", "Call Anna"), restored.map { it.text })
        assertTrue(restored.first().isDone)
        assertEquals(1_800_000_000_000, restored.last().scheduledAt)

        val withoutTodos = roundTrip(LauncherBackup(null, null, BackupSettingValues(), emptyList(), null))
        assertNull(withoutTodos.todos)
    }

    @Test
    fun `other files and newer backups are refused`() {
        assertEquals(BackupDecodeResult.NotABackup, decodeLauncherBackup("not json"))
        assertEquals(BackupDecodeResult.NotABackup, decodeLauncherBackup("""{"theme":"dark"}"""))
        assertEquals(
            BackupDecodeResult.NewerVersion,
            decodeLauncherBackup("""{"format":"$BACKUP_FORMAT","version":${BACKUP_VERSION + 1}}"""),
        )
    }

    @Test
    fun `hand-edited values are clamped or dropped one by one`() {
        val json = """
            {
              "format": "$BACKUP_FORMAT",
              "version": 1,
              "settings": {
                "text_size_scale": 400,
                "home_text_size_sp": 99,
                "wallpaper_dim_percent": "dark",
                "widget_corner_radius_dp": -1,
                "left_hand_mode": "yes",
                "hide_nav_bar": false,
                "clock_style": "comic_sans",
                "web_search_engine": "kagi",
                "hidden_apps": ["com.ok.app|personal", "../etc|personal", "com.ok.app|private", 42],
                "custom_app_labels": {"com.ok.app|personal": "  Mail\napp  ", "com.ok.app|work": ""},
                "quick_chips": ["action:hub", "app:bad", "launch:rockets"],
                "swipe_left_action": "explode"
              },
              "home": [
                {"type": "app", "package": "com.ok.app"},
                {"type": "widget", "id": 3},
                {"type": "app", "package": "not a package"}
              ]
            }
        """.trimIndent()
        val backup = (decodeLauncherBackup(json) as BackupDecodeResult.Success).backup
        val s = backup.settings

        assertEquals(150, s.numbers[PrefsRepository.TEXT_SIZE_SCALE.name])
        assertEquals(32, s.numbers[PrefsRepository.HOME_TEXT_SIZE_SP.name])
        assertFalse(PrefsRepository.WALLPAPER_DIM_PERCENT.name in s.numbers)
        assertEquals(-1, s.numbers[PrefsRepository.WIDGET_CORNER_RADIUS_DP.name])
        assertFalse(PrefsRepository.LEFT_HAND_MODE.name in s.flags)
        assertEquals(false, s.flags[PrefsRepository.HIDE_NAV_BAR.name])
        assertFalse(PrefsRepository.CLOCK_STYLE.name in s.choices)
        assertEquals("kagi", s.choices[PrefsRepository.WEB_SEARCH_ENGINE.name])
        assertEquals(listOf(PortableAppKey("com.ok.app", BackupProfile.PERSONAL)), s.hiddenApps)
        assertEquals(mapOf(PortableAppKey("com.ok.app", BackupProfile.PERSONAL) to "Mail app"), s.customLabels)
        assertEquals(listOf("action:hub"), s.quickChips)
        assertNull(s.swipeLeft)
        assertEquals(1, backup.home.size)
        assertNull(backup.todos)
    }

    @Test
    fun `mediaWidgetStyle round-trips through backup codec and restore plan`() {
        val original = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.MEDIA_WIDGET_STYLE.name to MediaWidgetStyle.EXPANDED.id,
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val decoded = roundTrip(original)
        assertEquals(
            MediaWidgetStyle.EXPANDED.id,
            decoded.settings.choices[PrefsRepository.MEDIA_WIDGET_STYLE.name],
        )
        val plan = planRestore(decoded, target(emptyList()))
        assertEquals(
            MediaWidgetStyle.EXPANDED.id,
            plan.prefValues[PrefsRepository.MEDIA_WIDGET_STYLE],
        )
    }

    @Test
    fun `mediaWidgetHeight round-trips through backup codec and restore plan`() {
        val original = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.MEDIA_WIDGET_HEIGHT.name to MediaWidgetHeight.COMPACT.id,
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val decoded = roundTrip(original)
        assertEquals(
            MediaWidgetHeight.COMPACT.id,
            decoded.settings.choices[PrefsRepository.MEDIA_WIDGET_HEIGHT.name],
        )
        val plan = planRestore(decoded, target(emptyList()))
        assertEquals(
            MediaWidgetHeight.COMPACT.id,
            plan.prefValues[PrefsRepository.MEDIA_WIDGET_HEIGHT],
        )
    }

    @Test
    fun `favoritesDisplayMode round-trips through backup codec and restore plan`() {
        val original = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.FAVORITES_DISPLAY_MODE.name to FavoritesDisplayMode.NAMES_ONLY.id,
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val decoded = roundTrip(original)
        assertEquals(
            FavoritesDisplayMode.NAMES_ONLY.id,
            decoded.settings.choices[PrefsRepository.FAVORITES_DISPLAY_MODE.name],
        )
        val plan = planRestore(decoded, target(emptyList()))
        assertEquals(
            FavoritesDisplayMode.NAMES_ONLY.id,
            plan.prefValues[PrefsRepository.FAVORITES_DISPLAY_MODE],
        )
    }

    @Test
    fun `drawerDisplayMode and searchDisplayMode round-trip through backup codec and ignore unknown ids`() {
        val original = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.DRAWER_DISPLAY_MODE.name to FavoritesDisplayMode.NAMES_ONLY.id,
                    PrefsRepository.SEARCH_DISPLAY_MODE.name to FavoritesDisplayMode.ICONS_ONLY.id,
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val decoded = roundTrip(original)
        assertEquals(
            FavoritesDisplayMode.NAMES_ONLY.id,
            decoded.settings.choices[PrefsRepository.DRAWER_DISPLAY_MODE.name],
        )
        assertEquals(
            FavoritesDisplayMode.ICONS_ONLY.id,
            decoded.settings.choices[PrefsRepository.SEARCH_DISPLAY_MODE.name],
        )
        val plan = planRestore(decoded, target(emptyList()))
        assertEquals(
            FavoritesDisplayMode.NAMES_ONLY.id,
            plan.prefValues[PrefsRepository.DRAWER_DISPLAY_MODE],
        )
        assertEquals(
            FavoritesDisplayMode.ICONS_ONLY.id,
            plan.prefValues[PrefsRepository.SEARCH_DISPLAY_MODE],
        )

        val unknown = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.DRAWER_DISPLAY_MODE.name to "bogus_mode",
                    PrefsRepository.SEARCH_DISPLAY_MODE.name to "unknown_mode",
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val unknownPlan = planRestore(roundTrip(unknown), target(emptyList()))
        assertFalse(PrefsRepository.DRAWER_DISPLAY_MODE in unknownPlan.prefValues)
        assertFalse(PrefsRepository.SEARCH_DISPLAY_MODE in unknownPlan.prefValues)
    }

    @Test
    fun `favoritesSpacing round-trips through backup codec and ignores unknown ids`() {
        listOf(FavoritesSpacing.COMPACT, FavoritesSpacing.RELAXED).forEach { spacing ->
            val original = LauncherBackup(
                appVersion = null,
                language = null,
                settings = BackupSettingValues(
                    choices = mapOf(
                        PrefsRepository.FAVORITES_SPACING.name to spacing.id,
                    ),
                ),
                home = emptyList(),
                todos = null,
            )
            val decoded = roundTrip(original)
            assertEquals(
                spacing.id,
                decoded.settings.choices[PrefsRepository.FAVORITES_SPACING.name],
            )
            val plan = planRestore(decoded, target(emptyList()))
            assertEquals(
                spacing.id,
                plan.prefValues[PrefsRepository.FAVORITES_SPACING],
            )
        }

        val unknownBackup = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.FAVORITES_SPACING.name to "ultra_dense",
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val unknownDecoded = roundTrip(unknownBackup)
        val unknownPlan = planRestore(unknownDecoded, target(emptyList()))
        assertNull(unknownPlan.prefValues[PrefsRepository.FAVORITES_SPACING])
    }

    @Test
    fun `quickChips style preferences round-trip through backup codec and ignore unknown ids`() {
        for (placement in QuickChipsPlacement.entries) {
            val original = LauncherBackup(
                appVersion = null,
                language = null,
                settings = BackupSettingValues(
                    choices = mapOf(
                        PrefsRepository.QUICK_CHIPS_PLACEMENT.name to placement.id,
                        PrefsRepository.QUICK_CHIPS_SHAPE.name to QuickChipsShape.PILL.id,
                        PrefsRepository.QUICK_CHIPS_ALIGNMENT.name to QuickChipsAlignment.CENTER.id,
                        PrefsRepository.QUICK_CHIPS_DISPLAY_MODE.name to QuickChipsDisplayMode.ICONS_ONLY.id,
                    ),
                ),
                home = emptyList(),
                todos = null,
            )
            val decoded = roundTrip(original)
            val plan = planRestore(decoded, target(emptyList()))
            assertEquals(
                placement.id,
                plan.prefValues[PrefsRepository.QUICK_CHIPS_PLACEMENT],
            )
            assertEquals(
                QuickChipsShape.PILL.id,
                plan.prefValues[PrefsRepository.QUICK_CHIPS_SHAPE],
            )
            assertEquals(
                QuickChipsAlignment.CENTER.id,
                plan.prefValues[PrefsRepository.QUICK_CHIPS_ALIGNMENT],
            )
            assertEquals(
                QuickChipsDisplayMode.ICONS_ONLY.id,
                plan.prefValues[PrefsRepository.QUICK_CHIPS_DISPLAY_MODE],
            )
        }

        val unknown = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.QUICK_CHIPS_PLACEMENT.name to "floating",
                    PrefsRepository.QUICK_CHIPS_SHAPE.name to "hexagon",
                    PrefsRepository.QUICK_CHIPS_ALIGNMENT.name to "justify",
                    PrefsRepository.QUICK_CHIPS_DISPLAY_MODE.name to "emoji_only",
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val unknownPlan = planRestore(roundTrip(unknown), target(emptyList()))
        assertNull(unknownPlan.prefValues[PrefsRepository.QUICK_CHIPS_PLACEMENT])
        assertNull(unknownPlan.prefValues[PrefsRepository.QUICK_CHIPS_SHAPE])
        assertNull(unknownPlan.prefValues[PrefsRepository.QUICK_CHIPS_ALIGNMENT])
        assertNull(unknownPlan.prefValues[PrefsRepository.QUICK_CHIPS_DISPLAY_MODE])
    }

    @Test
    fun `weather preferences round-trip across profiles while cached snapshot is excluded`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.SHOW_WEATHER to true,
            PrefsRepository.WEATHER_TEMP_UNIT to WeatherTempUnit.CELSIUS.id,
            PrefsRepository.WEATHER_APP_KEY to "org.breezyweather|10",
            PrefsRepository.WEATHER_SNAPSHOT_RAW to """{"tempKelvin":291.15,"conditionCode":800,"receivedAtMillis":12345}""",
        )
        val exported = exportSettings(prefs, oldPhone)
        assertFalse(PrefsRepository.WEATHER_SNAPSHOT_RAW.name in exported.choices)
        assertFalse(PrefsRepository.WEATHER_SNAPSHOT_RAW.name in exported.flags)
        assertEquals(true, exported.flags[PrefsRepository.SHOW_WEATHER.name])
        assertEquals(WeatherTempUnit.CELSIUS.id, exported.choices[PrefsRepository.WEATHER_TEMP_UNIT.name])

        val decoded = roundTrip(
            LauncherBackup(appVersion = "1.8.0", language = "en", settings = exported, home = emptyList(), todos = null),
        )
        val plan = planRestore(decoded, target(listOf(app("org.breezyweather", serial = 13L))))
        assertEquals(true, plan.prefValues[PrefsRepository.SHOW_WEATHER])
        assertEquals(WeatherTempUnit.CELSIUS.id, plan.prefValues[PrefsRepository.WEATHER_TEMP_UNIT])
        assertEquals("org.breezyweather|13", plan.prefValues[PrefsRepository.WEATHER_APP_KEY])
        assertNull(plan.prefValues[PrefsRepository.WEATHER_SNAPSHOT_RAW])
    }

    @Test
    fun `searchWeb round-trips through backup codec and restore plan`() {
        val original = LauncherBackup(
            appVersion = null,
            language = null,
            settings = BackupSettingValues(
                flags = mapOf(
                    PrefsRepository.SEARCH_WEB.name to false,
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val decoded = roundTrip(original)
        assertEquals(
            false,
            decoded.settings.flags[PrefsRepository.SEARCH_WEB.name],
        )
        val plan = planRestore(decoded, target(emptyList()))
        assertEquals(
            false,
            plan.prefValues[PrefsRepository.SEARCH_WEB],
        )
    }

    @Test
    fun `drawer folder placement round-trips through backup codec and restore plan`() {
        val home = exportHome(
            favorites = emptyList(),
            folders = listOf(
                HomeFolder(id = 1, name = "Drawer", position = 0, placement = FolderPlacement.DRAWER.id),
                HomeFolder(id = 2, name = "Home", position = 1),
            ),
            folderApps = emptyList(),
            profiles = oldPhone,
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = null,
                language = null,
                settings = BackupSettingValues(),
                home = home,
                todos = null,
            ),
        )

        assertEquals(
            FolderPlacement.DRAWER.id,
            (decoded.home.filterIsInstance<BackupHomeEntry.Folder>().first { it.name == "Drawer" }).placement,
        )
        assertEquals(
            FolderPlacement.HOME.id,
            (decoded.home.filterIsInstance<BackupHomeEntry.Folder>().first { it.name == "Home" }).placement,
        )
        val plan = planRestore(decoded, target(emptyList()))
        assertEquals(
            FolderPlacement.DRAWER.id,
            plan.folders.first { it.name == "Drawer" }.placement,
        )
    }
    @Test
    fun `folder custom icon round-trips and invalid ids are dropped`() {
        val home = exportHome(
            favorites = emptyList(),
            folders = listOf(
                HomeFolder(id = 1, name = "Star", position = 0, customIcon = "outline:PHOTOS"),
                HomeFolder(id = 2, name = "Plain", position = 1),
            ),
            folderApps = emptyList(),
            profiles = oldPhone,
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = null,
                language = null,
                settings = BackupSettingValues(),
                home = home,
                todos = null,
            ),
        )
        val folders = decoded.home.filterIsInstance<BackupHomeEntry.Folder>()
        assertEquals("outline:PHOTOS", folders.first { it.name == "Star" }.customIcon)
        assertEquals(null, folders.first { it.name == "Plain" }.customIcon)

        val plan = planRestore(decoded, target(emptyList()))
        assertEquals("outline:PHOTOS", plan.folders.first { it.name == "Star" }.customIcon)
        assertEquals(null, plan.folders.first { it.name == "Plain" }.customIcon)

        val garbage = roundTrip(
            LauncherBackup(
                appVersion = null,
                language = null,
                settings = BackupSettingValues(),
                home = exportHome(
                    favorites = emptyList(),
                    folders = listOf(HomeFolder(id = 3, name = "Garbage", position = 2, customIcon = "original")),
                    folderApps = emptyList(),
                    profiles = oldPhone,
                ),
                todos = null,
            ),
        )
        assertEquals(
            null,
            garbage.home.filterIsInstance<BackupHomeEntry.Folder>().first { it.name == "Garbage" }.customIcon,
        )
    }

    @Test
    fun `Home swipes round-trip in all directions, remap Work apps and drop Private Space`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.SWIPE_UP_ACTION to "none",
            PrefsRepository.SWIPE_DOWN_ACTION to "app:com.mail.app|10",
            PrefsRepository.SWIPE_LEFT_ACTION to "timeline",
            PrefsRepository.SWIPE_RIGHT_ACTION to "app:com.secret.app|99",
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals("none", decoded.settings.swipeUp)
        assertEquals("app:com.mail.app|work", decoded.settings.swipeDown)
        assertEquals("timeline", decoded.settings.swipeLeft)
        assertNull(decoded.settings.swipeRight)

        val plan = planRestore(decoded, target(listOf(app("com.mail.app", serial = 13L))))
        assertEquals("none", plan.prefValues[PrefsRepository.SWIPE_UP_ACTION])
        assertEquals("app:com.mail.app|13", plan.prefValues[PrefsRepository.SWIPE_DOWN_ACTION])
        assertEquals("timeline", plan.prefValues[PrefsRepository.SWIPE_LEFT_ACTION])
        assertFalse(PrefsRepository.SWIPE_RIGHT_ACTION in plan.prefValues)
        assertEquals(0, plan.skippedApps)
    }

    @Test
    fun `backups without vertical swipes restore left and right and leave up and down on their defaults`() {
        val old = """
            {
              "format": "openlauncher-backup",
              "version": 1,
              "settings": {
                "swipe_right_action": "none",
                "swipe_left_action": "all_apps",
                "swipe_up_action": "edit_quick_button"
              }
            }
        """.trimIndent()
        val settings = (decodeLauncherBackup(old) as BackupDecodeResult.Success).backup.settings
        assertNull(settings.swipeUp)
        assertNull(settings.swipeDown)

        val plan = planRestore(
            LauncherBackup(appVersion = "1.7.0", language = null, settings = settings, home = emptyList(), todos = null),
            target(emptyList()),
        )
        assertEquals("none", plan.prefValues[PrefsRepository.SWIPE_RIGHT_ACTION])
        assertEquals("all_apps", plan.prefValues[PrefsRepository.SWIPE_LEFT_ACTION])
        // Restoring clears these keys first, so a missing value means the default gesture.
        for (key in listOf(PrefsRepository.SWIPE_UP_ACTION, PrefsRepository.SWIPE_DOWN_ACTION)) {
            assertFalse(key in plan.prefValues)
            assertTrue(key in RESTORED_PREF_KEYS)
        }
    }

    @Test
    fun `quick button flag and actions remap Work apps, drop Private Space and count missing apps`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.SHOW_QUICK_BUTTON to true,
            PrefsRepository.QUICK_BUTTON_TAP_ACTION to "app:com.mail.app|10",
            PrefsRepository.QUICK_BUTTON_SWIPE_UP_ACTION to "web_search",
            PrefsRepository.QUICK_BUTTON_LONG_PRESS_ACTION to "expand_notifications",
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = "1.7.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(true, decoded.settings.flags[PrefsRepository.SHOW_QUICK_BUTTON.name])
        assertEquals("app:com.mail.app|work", decoded.settings.quickButtonTap)
        assertEquals("web_search", decoded.settings.quickButtonSwipeUp)
        assertEquals("expand_notifications", decoded.settings.quickButtonLongPress)

        val remappedPlan = planRestore(decoded, target(listOf(app("com.mail.app", serial = 13L))))
        assertEquals(true, remappedPlan.prefValues[PrefsRepository.SHOW_QUICK_BUTTON])
        assertEquals("app:com.mail.app|13", remappedPlan.prefValues[PrefsRepository.QUICK_BUTTON_TAP_ACTION])
        assertEquals("web_search", remappedPlan.prefValues[PrefsRepository.QUICK_BUTTON_SWIPE_UP_ACTION])
        assertEquals("expand_notifications", remappedPlan.prefValues[PrefsRepository.QUICK_BUTTON_LONG_PRESS_ACTION])
        assertEquals(0, remappedPlan.skippedApps)

        val missingPlan = planRestore(decoded, target(emptyList()))
        assertNull(missingPlan.prefValues[PrefsRepository.QUICK_BUTTON_TAP_ACTION])
        assertEquals(1, missingPlan.skippedApps)

        val privatePrefs = mutablePreferencesOf(
            PrefsRepository.QUICK_BUTTON_TAP_ACTION to "app:com.secret.app|99",
        )
        assertNull(exportSettings(privatePrefs, oldPhone).quickButtonTap)
    }

    @Test
    fun `assistant and calendar default apps round-trip with profile remapping and skip missing apps`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.ASSISTANT_APP_KEY to "com.example.assistant|0",
            PrefsRepository.CALENDAR_APP_KEY to "org.fossify.calendar|10",
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(PortableAppKey("com.example.assistant", BackupProfile.PERSONAL), decoded.settings.assistantApp)
        assertEquals(PortableAppKey("org.fossify.calendar", BackupProfile.WORK), decoded.settings.calendarApp)

        val remapped = planRestore(
            decoded,
            target(
                listOf(
                    app("com.example.assistant", serial = 0L),
                    app("org.fossify.calendar", serial = 13L),
                ),
            ),
        )
        assertEquals("com.example.assistant|0", remapped.prefValues[PrefsRepository.ASSISTANT_APP_KEY])
        assertEquals("org.fossify.calendar|13", remapped.prefValues[PrefsRepository.CALENDAR_APP_KEY])
        assertEquals(0, remapped.skippedApps)

        val missing = planRestore(decoded, target(emptyList()))
        assertNull(missing.prefValues[PrefsRepository.ASSISTANT_APP_KEY])
        assertNull(missing.prefValues[PrefsRepository.CALENDAR_APP_KEY])
        assertEquals(2, missing.skippedApps)

        val privatePrefs = mutablePreferencesOf(
            PrefsRepository.ASSISTANT_APP_KEY to "com.secret.assistant|99",
            PrefsRepository.CALENDAR_APP_KEY to "com.secret.calendar|99",
        )
        val exportedPrivate = exportSettings(privatePrefs, oldPhone)
        assertNull(exportedPrivate.assistantApp)
        assertNull(exportedPrivate.calendarApp)
    }

    @Test
    fun `clock app round-trips with profile remapping and skips missing apps`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.CLOCK_APP_KEY to "com.google.android.deskclock|10",
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(PortableAppKey("com.google.android.deskclock", BackupProfile.WORK), decoded.settings.clockApp)

        val remapped = planRestore(
            decoded,
            target(listOf(app("com.google.android.deskclock", serial = 13L))),
        )
        assertEquals("com.google.android.deskclock|13", remapped.prefValues[PrefsRepository.CLOCK_APP_KEY])
        assertEquals(0, remapped.skippedApps)

        val missing = planRestore(decoded, target(emptyList()))
        assertNull(missing.prefValues[PrefsRepository.CLOCK_APP_KEY])
        assertEquals(1, missing.skippedApps)

        val noWork = planRestore(
            decoded,
            target(
                listOf(app("com.google.android.deskclock", serial = 13L)),
                profiles = ProfileSerials(personal = 0L, work = null),
            ),
        )
        assertNull(noWork.prefValues[PrefsRepository.CLOCK_APP_KEY])
        assertEquals(1, noWork.skippedApps)

        val withoutClock = planRestore(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = BackupSettingValues(),
                home = emptyList(),
                todos = null,
            ),
            target(emptyList()),
        )
        assertFalse(PrefsRepository.CLOCK_APP_KEY in withoutClock.prefValues)
        assertTrue(PrefsRepository.CLOCK_APP_KEY in RESTORED_PREF_KEYS)

        val privatePrefs = mutablePreferencesOf(
            PrefsRepository.CLOCK_APP_KEY to "com.secret.clock|99",
        )
        assertNull(exportSettings(privatePrefs, oldPhone).clockApp)
    }

    @Test
    fun `searchAssistant and assistantSearchEngine round-trip through backup`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.SEARCH_ASSISTANT to false,
            PrefsRepository.ASSISTANT_SEARCH_ENGINE to "claude",
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(false, decoded.settings.flags[PrefsRepository.SEARCH_ASSISTANT.name])
        assertEquals("claude", decoded.settings.choices[PrefsRepository.ASSISTANT_SEARCH_ENGINE.name])

        val plan = planRestore(decoded, target(emptyList()))
        assertEquals(false, plan.prefValues[PrefsRepository.SEARCH_ASSISTANT])
        assertEquals("claude", plan.prefValues[PrefsRepository.ASSISTANT_SEARCH_ENGINE])
    }

    @Test
    fun `folderOpenStyle backs up and restores, while folder widgets are never exported`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.FOLDER_OPEN_STYLE to "popup",
        )
        val folderWithWidget = HomeFolder(
            id = 1,
            name = "Weather",
            position = 0,
            widgetId = 55,
            widgetPackageName = "com.weather",
            widgetUserSerial = 0L,
            widgetHeight = "large",
        )
        val json = encodeLauncherBackup(
            LauncherBackup(
                appVersion = "1.7.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = exportHome(
                    favorites = emptyList(),
                    folders = listOf(folderWithWidget),
                    folderApps = emptyList(),
                    profiles = oldPhone,
                ),
                todos = null,
            )
        )
        assertTrue(!json.contains("55") && !json.contains("com.weather"))

        val decoded = (decodeLauncherBackup(json) as BackupDecodeResult.Success).backup
        assertEquals("popup", decoded.settings.choices[PrefsRepository.FOLDER_OPEN_STYLE.name])

        val plan = planRestore(decoded, target(emptyList()))
        assertEquals("popup", plan.prefValues[PrefsRepository.FOLDER_OPEN_STYLE])

        val fullPagePrefs = mutablePreferencesOf(
            PrefsRepository.FOLDER_OPEN_STYLE to "full_page",
        )
        val fullPageSettings = exportSettings(fullPagePrefs, oldPhone)
        assertEquals("full_page", fullPageSettings.choices[PrefsRepository.FOLDER_OPEN_STYLE.name])
        val fullPageJson = encodeLauncherBackup(
            LauncherBackup(
                appVersion = "1.7.0",
                language = null,
                settings = fullPageSettings,
                home = exportHome(
                    favorites = emptyList(),
                    folders = emptyList(),
                    folderApps = emptyList(),
                    profiles = oldPhone,
                ),
                todos = null,
            )
        )
        val fullPageDecoded = (decodeLauncherBackup(fullPageJson) as BackupDecodeResult.Success).backup
        assertEquals(
            "full_page",
            planRestore(fullPageDecoded, target(emptyList()))
                .prefValues[PrefsRepository.FOLDER_OPEN_STYLE],
        )

        val unknownPrefs = mutablePreferencesOf(PrefsRepository.FOLDER_OPEN_STYLE to "bogus")
        assertNull(exportSettings(unknownPrefs, oldPhone).choices[PrefsRepository.FOLDER_OPEN_STYLE.name])
    }

    @Test
    fun `clockFontWeight round-trips and legacy josefin_light backup restores light weight`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.CLOCK_FONT_PRESET to ClockFontPreset.DIGITAL.id,
            PrefsRepository.CLOCK_FONT_WEIGHT to ClockFontWeight.LIGHT.id,
        )
        val backup = roundTrip(
            LauncherBackup(
                appVersion = "1.7.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        val plan = planRestore(backup, target(emptyList()))
        assertEquals(ClockFontPreset.DIGITAL.id, plan.prefValues[PrefsRepository.CLOCK_FONT_PRESET])
        assertEquals(ClockFontWeight.LIGHT.id, plan.prefValues[PrefsRepository.CLOCK_FONT_WEIGHT])

        val legacyBackup = LauncherBackup(
            appVersion = "1.6.0",
            language = null,
            settings = BackupSettingValues(
                choices = mapOf(
                    PrefsRepository.CLOCK_FONT_PRESET.name to ClockFontPreset.LEGACY_JOSEFIN_LIGHT_ID,
                ),
            ),
            home = emptyList(),
            todos = null,
        )
        val legacyPlan = planRestore(legacyBackup, target(emptyList()))
        assertEquals(ClockFontPreset.JOSEFIN_SANS.id, legacyPlan.prefValues[PrefsRepository.CLOCK_FONT_PRESET])
        assertEquals(ClockFontWeight.LIGHT.id, legacyPlan.prefValues[PrefsRepository.CLOCK_FONT_WEIGHT])
    }

    @Test
    fun `hiddenCalendarIds is never exported or cleared during backup restore`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.HIDDEN_CALENDAR_IDS to setOf("4", "9"),
        )
        val json = encodeLauncherBackup(
            LauncherBackup(
                appVersion = "1.7.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertFalse(json.contains(PrefsRepository.HIDDEN_CALENDAR_IDS.name))
        assertFalse(RESTORED_PREF_KEYS.contains(PrefsRepository.HIDDEN_CALENDAR_IDS))
    }

    @Test
    fun `header system info preferences round-trip including none and drop unknown ids`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.HEADER_SYSTEM_METRICS to "storage,battery,unknown",
            PrefsRepository.HEADER_ACTIVE_SYSTEM_METRIC to "storage",
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(
            "battery,storage",
            decoded.settings.choices[PrefsRepository.HEADER_SYSTEM_METRICS.name],
        )
        assertEquals(
            "storage",
            decoded.settings.choices[PrefsRepository.HEADER_ACTIVE_SYSTEM_METRIC.name],
        )

        val nonePrefs = mutablePreferencesOf(
            PrefsRepository.HEADER_SYSTEM_METRICS to "none",
            PrefsRepository.HEADER_ACTIVE_SYSTEM_METRIC to "bogus",
        )
        val decodedNone = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(nonePrefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(
            "none",
            decodedNone.settings.choices[PrefsRepository.HEADER_SYSTEM_METRICS.name],
        )
        assertFalse(PrefsRepository.HEADER_ACTIVE_SYSTEM_METRIC.name in decodedNone.settings.choices)
    }

    @Test
    fun `list side padding round-trips and clamps out-of-range values`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.LIST_SIDE_PADDING_DP to 42,
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(42, decoded.settings.numbers[PrefsRepository.LIST_SIDE_PADDING_DP.name])

        val clamped = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = BackupSettingValues(
                    numbers = mapOf(PrefsRepository.LIST_SIDE_PADDING_DP.name to 120),
                ),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(64, clamped.settings.numbers[PrefsRepository.LIST_SIDE_PADDING_DP.name])
    }

    @Test
    fun `recent installs clear timestamp stays device-local and is excluded from backups`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.RECENT_INSTALLS_CLEARED_AT_MS to 1_700_000_000_000L,
        )
        val backup = LauncherBackup(
            appVersion = "1.8.0",
            language = null,
            settings = exportSettings(prefs, oldPhone),
            home = emptyList(),
            todos = null,
        )
        val json = encodeLauncherBackup(backup)
        assertFalse(json.contains(PrefsRepository.RECENT_INSTALLS_CLEARED_AT_MS.name))
        assertFalse(RESTORED_PREF_KEYS.contains(PrefsRepository.RECENT_INSTALLS_CLEARED_AT_MS))
    }

    @Test
    fun `mindful delay setting, clamped duration, and profile-remapped apps round-trip through backup`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.MINDFUL_DELAY_ENABLED to true,
            PrefsRepository.MINDFUL_DELAY_SECONDS to 6,
            PrefsRepository.MINDFUL_DELAY_APP_KEYS to setOf(
                "com.social.app|0",
                "com.work.chat|10",
                "com.private.vault|99",
            ),
        )
        val backup = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )

        assertEquals(true, backup.settings.flags[PrefsRepository.MINDFUL_DELAY_ENABLED.name])
        assertEquals(6, backup.settings.numbers[PrefsRepository.MINDFUL_DELAY_SECONDS.name])
        assertEquals(
            listOf(
                PortableAppKey("com.social.app", BackupProfile.PERSONAL),
                PortableAppKey("com.work.chat", BackupProfile.WORK),
            ),
            backup.settings.mindfulDelayApps.sortedBy { it.encode() },
        )

        val installed = listOf(
            app("com.social.app", serial = 0L),
            app("com.work.chat", serial = 13L),
        )
        val plan = planRestore(backup, target(installed))
        assertEquals(true, plan.prefValues[PrefsRepository.MINDFUL_DELAY_ENABLED])
        assertEquals(6, plan.prefValues[PrefsRepository.MINDFUL_DELAY_SECONDS])
        assertEquals(
            setOf("com.social.app|0", "com.work.chat|13"),
            plan.prefValues[PrefsRepository.MINDFUL_DELAY_APP_KEYS],
        )
        assertEquals(0, plan.skippedApps)

        val missingPlan = planRestore(
            backup,
            target(listOf(app("com.social.app", serial = 0L)), profiles = ProfileSerials(0L, work = null)),
        )
        assertEquals(setOf("com.social.app|0"), missingPlan.prefValues[PrefsRepository.MINDFUL_DELAY_APP_KEYS])
        assertEquals(1, missingPlan.skippedApps)

        val clampedLow = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = BackupSettingValues(
                    numbers = mapOf(PrefsRepository.MINDFUL_DELAY_SECONDS.name to 0),
                ),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(2, clampedLow.settings.numbers[PrefsRepository.MINDFUL_DELAY_SECONDS.name])

        val clampedHigh = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = BackupSettingValues(
                    numbers = mapOf(PrefsRepository.MINDFUL_DELAY_SECONDS.name to 99),
                ),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(15, clampedHigh.settings.numbers[PrefsRepository.MINDFUL_DELAY_SECONDS.name])
    }

    @Test
    fun `wallpaper night dim settings round-trip and clamp out-of-range values`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.WALLPAPER_NIGHT_DIM_ENABLED to true,
            PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT to 55,
            PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES to 22 * 60 + 15,
            PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES to 6 * 60 + 45,
        )
        val backup = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )

        assertEquals(true, backup.settings.flags[PrefsRepository.WALLPAPER_NIGHT_DIM_ENABLED.name])
        assertEquals(55, backup.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT.name])
        assertEquals(22 * 60 + 15, backup.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES.name])
        assertEquals(6 * 60 + 45, backup.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES.name])

        val plan = planRestore(backup, target(emptyList()))
        assertEquals(true, plan.prefValues[PrefsRepository.WALLPAPER_NIGHT_DIM_ENABLED])
        assertEquals(55, plan.prefValues[PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT])
        assertEquals(22 * 60 + 15, plan.prefValues[PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES])
        assertEquals(6 * 60 + 45, plan.prefValues[PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES])

        val clampedLow = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = BackupSettingValues(
                    numbers = mapOf(
                        PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT.name to 0,
                        PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES.name to -5,
                        PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES.name to -10,
                    ),
                ),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(5, clampedLow.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT.name])
        assertEquals(0, clampedLow.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES.name])
        assertEquals(0, clampedLow.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES.name])

        val clampedHigh = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = BackupSettingValues(
                    numbers = mapOf(
                        PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT.name to 99,
                        PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES.name to 2000,
                        PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES.name to 1500,
                    ),
                ),
                home = emptyList(),
                todos = null,
            ),
        )
        assertEquals(70, clampedHigh.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_PERCENT.name])
        assertEquals(23 * 60 + 59, clampedHigh.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_START_MINUTES.name])
        assertEquals(23 * 60 + 59, clampedHigh.settings.numbers[PrefsRepository.WALLPAPER_NIGHT_DIM_END_MINUTES.name])
    }

    @Test
    fun `standby preferences round-trip through backup codec and drop unknown night mode`() {
        val prefs = mutablePreferencesOf(
            PrefsRepository.SHOW_DATE to false,
            PrefsRepository.SHOW_NEXT_ALARM to false,
            PrefsRepository.STANDBY_SHOW_DATE to false,
            PrefsRepository.STANDBY_SHOW_NEXT_ALARM to false,
            PrefsRepository.STANDBY_SYSTEM_METRICS to "battery,ram",
            PrefsRepository.STANDBY_SHOW_TIMELINE to false,
            PrefsRepository.STANDBY_SHOW_MEDIA to false,
            PrefsRepository.STANDBY_HIDE_TIMELINE_WHEN_LOCKED to true,
            PrefsRepository.STANDBY_NIGHT_MODE to StandbyNightMode.ALWAYS.id,
        )
        val decoded = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = exportSettings(prefs, oldPhone),
                home = emptyList(),
                todos = null,
            ),
        )
        val plan = planRestore(decoded, target(emptyList()))
        assertEquals(false, plan.prefValues[PrefsRepository.SHOW_DATE])
        assertEquals(false, plan.prefValues[PrefsRepository.SHOW_NEXT_ALARM])
        assertEquals(false, plan.prefValues[PrefsRepository.STANDBY_SHOW_DATE])
        assertEquals(false, plan.prefValues[PrefsRepository.STANDBY_SHOW_NEXT_ALARM])
        assertEquals("battery,ram", plan.prefValues[PrefsRepository.STANDBY_SYSTEM_METRICS])
        assertEquals(false, plan.prefValues[PrefsRepository.STANDBY_SHOW_TIMELINE])
        assertEquals(false, plan.prefValues[PrefsRepository.STANDBY_SHOW_MEDIA])
        assertEquals(true, plan.prefValues[PrefsRepository.STANDBY_HIDE_TIMELINE_WHEN_LOCKED])
        assertEquals(StandbyNightMode.ALWAYS.id, plan.prefValues[PrefsRepository.STANDBY_NIGHT_MODE])

        val invalid = roundTrip(
            LauncherBackup(
                appVersion = "1.8.0",
                language = null,
                settings = BackupSettingValues(
                    choices = mapOf(PrefsRepository.STANDBY_NIGHT_MODE.name to "neon_mode"),
                ),
                home = emptyList(),
                todos = null,
            ),
        )
        assertNull(invalid.settings.choices[PrefsRepository.STANDBY_NIGHT_MODE.name])
    }

}
