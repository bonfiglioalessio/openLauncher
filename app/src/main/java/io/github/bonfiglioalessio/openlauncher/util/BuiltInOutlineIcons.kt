package io.github.bonfiglioalessio.openlauncher.util

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

const val BUILTIN_OUTLINE_ICON_PACK = "builtin:outline"
const val BUILTIN_OUTLINE_ICON_PACK_LABEL = "Outline (integrato)"

enum class OutlineGlyph {
    WHATSAPP,
    INSTAGRAM,
    SPOTIFY,
    REDDIT,
    FOOD_FORK_KNIFE,
    TELEGRAM,
    YOUTUBE,
    YOUTUBE_MUSIC,
    BROWSER_GLOBE,
    MAIL,
    MAPS_PIN,
    PHONE,
    MESSAGES,
    CAMERA,
    PHOTOS,
    CALENDAR,
    CLOCK,
    CONTACTS,
    SETTINGS,
    FOLDER_FILES,
    CLOUD_DRIVE,
    PLAY_STORE,
    CALCULATOR,
    NOTES,
    SOCIAL_X,
    MUSIC_NOTE,
    HEADPHONES,
    GAME_DISCORD,
    CAR,
    VIDEO_STREAM,
    SHOPPING,
    WALLET_BANK,
    AI_SPARKLE,
    CODE_DEV,
    SHIELD_VPN,
    HEART_FITNESS,
    WEATHER,
    HOME_LAUNCHER,
}

private val PACKAGE_GLYPH_MAP: Map<String, OutlineGlyph> = mapOf(
    "com.whatsapp" to OutlineGlyph.WHATSAPP,
    "com.whatsapp.w4b" to OutlineGlyph.WHATSAPP,
    "com.instagram.android" to OutlineGlyph.INSTAGRAM,
    "com.instagram.lite" to OutlineGlyph.INSTAGRAM,
    "com.spotify.music" to OutlineGlyph.SPOTIFY,
    "com.spotify.lite" to OutlineGlyph.SPOTIFY,
    "com.reddit.frontpage" to OutlineGlyph.REDDIT,
    "org.telegram.messenger" to OutlineGlyph.TELEGRAM,
    "org.telegram.messenger.web" to OutlineGlyph.TELEGRAM,
    "org.thunderdog.challegram" to OutlineGlyph.TELEGRAM,
    "com.google.android.youtube" to OutlineGlyph.YOUTUBE,
    "app.revanced.android.youtube" to OutlineGlyph.YOUTUBE,
    "com.google.android.apps.youtube.music" to OutlineGlyph.YOUTUBE_MUSIC,
    "com.android.chrome" to OutlineGlyph.BROWSER_GLOBE,
    "com.chrome.beta" to OutlineGlyph.BROWSER_GLOBE,
    "org.mozilla.firefox" to OutlineGlyph.BROWSER_GLOBE,
    "com.brave.browser" to OutlineGlyph.BROWSER_GLOBE,
    "com.microsoft.emmx" to OutlineGlyph.BROWSER_GLOBE,
    "com.opera.browser" to OutlineGlyph.BROWSER_GLOBE,
    "com.duckduckgo.mobile.android" to OutlineGlyph.BROWSER_GLOBE,
    "com.google.android.gm" to OutlineGlyph.MAIL,
    "com.microsoft.office.outlook" to OutlineGlyph.MAIL,
    "ch.protonmail.android" to OutlineGlyph.MAIL,
    "com.google.android.apps.maps" to OutlineGlyph.MAPS_PIN,
    "com.waze" to OutlineGlyph.MAPS_PIN,
    "com.google.android.dialer" to OutlineGlyph.PHONE,
    "com.android.dialer" to OutlineGlyph.PHONE,
    "com.google.android.apps.messaging" to OutlineGlyph.MESSAGES,
    "com.android.messaging" to OutlineGlyph.MESSAGES,
    "org.thoughtcrime.securesms" to OutlineGlyph.MESSAGES,
    "com.google.android.GoogleCamera" to OutlineGlyph.CAMERA,
    "com.android.camera2" to OutlineGlyph.CAMERA,
    "com.android.camera" to OutlineGlyph.CAMERA,
    "com.google.android.apps.photos" to OutlineGlyph.PHOTOS,
    "com.google.android.apps.photosgo" to OutlineGlyph.PHOTOS,
    "com.android.gallery3d" to OutlineGlyph.PHOTOS,
    "com.google.android.calendar" to OutlineGlyph.CALENDAR,
    "com.android.calendar" to OutlineGlyph.CALENDAR,
    "com.google.android.deskclock" to OutlineGlyph.CLOCK,
    "com.android.deskclock" to OutlineGlyph.CLOCK,
    "com.google.android.contacts" to OutlineGlyph.CONTACTS,
    "com.android.contacts" to OutlineGlyph.CONTACTS,
    "com.android.settings" to OutlineGlyph.SETTINGS,
    "com.google.android.apps.nbu.files" to OutlineGlyph.FOLDER_FILES,
    "com.google.android.documentsui" to OutlineGlyph.FOLDER_FILES,
    "com.android.documentsui" to OutlineGlyph.FOLDER_FILES,
    "com.google.android.apps.docs" to OutlineGlyph.CLOUD_DRIVE,
    "com.dropbox.android" to OutlineGlyph.CLOUD_DRIVE,
    "com.microsoft.skydrive" to OutlineGlyph.CLOUD_DRIVE,
    "com.android.vending" to OutlineGlyph.PLAY_STORE,
    "com.google.android.calculator" to OutlineGlyph.CALCULATOR,
    "com.android.calculator2" to OutlineGlyph.CALCULATOR,
    "com.google.android.keep" to OutlineGlyph.NOTES,
    "md.obsidian" to OutlineGlyph.NOTES,
    "notion.id" to OutlineGlyph.NOTES,
    "com.twitter.android" to OutlineGlyph.SOCIAL_X,
    "com.zhiliaoapp.musically" to OutlineGlyph.MUSIC_NOTE,
    "com.discord" to OutlineGlyph.GAME_DISCORD,
    "com.valvesoftware.android.steam.community" to OutlineGlyph.GAME_DISCORD,
    "ca.subaru.telematics.remote" to OutlineGlyph.CAR,
    "com.subaru.oneapp" to OutlineGlyph.CAR,
    "tv.twitch.android.app" to OutlineGlyph.VIDEO_STREAM,
    "com.netflix.mediaclient" to OutlineGlyph.VIDEO_STREAM,
    "com.amazon.avod.thirdpartyclient" to OutlineGlyph.VIDEO_STREAM,
    "com.disney.disneyplus" to OutlineGlyph.VIDEO_STREAM,
    "com.amazon.mShop.android.shopping" to OutlineGlyph.SHOPPING,
    "com.ebay.mobile" to OutlineGlyph.SHOPPING,
    "fr.vinted" to OutlineGlyph.SHOPPING,
    "com.subito" to OutlineGlyph.SHOPPING,
    "com.google.android.apps.walletnfcrel" to OutlineGlyph.WALLET_BANK,
    "com.paypal.android.p2pmobile" to OutlineGlyph.WALLET_BANK,
    "com.revolut.revolut" to OutlineGlyph.WALLET_BANK,
    "com.satispay.customer" to OutlineGlyph.WALLET_BANK,
    "com.google.android.apps.bard" to OutlineGlyph.AI_SPARKLE,
    "com.openai.chatgpt" to OutlineGlyph.AI_SPARKLE,
    "com.anthropic.claude" to OutlineGlyph.AI_SPARKLE,
    "ai.perplexity.app.android" to OutlineGlyph.AI_SPARKLE,
    "com.github.android" to OutlineGlyph.CODE_DEV,
    "com.termux" to OutlineGlyph.CODE_DEV,
    "host.exp.exponent" to OutlineGlyph.CODE_DEV,
    "com.strava" to OutlineGlyph.HEART_FITNESS,
    "com.google.android.apps.fitness" to OutlineGlyph.HEART_FITNESS,
    "io.github.bonfiglioalessio.openlauncher" to OutlineGlyph.HOME_LAUNCHER,
)

private val KEYWORD_RULES: List<Pair<List<String>, OutlineGlyph>> = listOf(
    listOf("whatsapp") to OutlineGlyph.WHATSAPP,
    listOf("instagram") to OutlineGlyph.INSTAGRAM,
    listOf("spotify") to OutlineGlyph.SPOTIFY,
    listOf("reddit") to OutlineGlyph.REDDIT,
    listOf("telegram") to OutlineGlyph.TELEGRAM,
    listOf("foody", "food", "deliveroo", "glovo", "justeat", "ubereats", "yazio", "myfitnesspal") to OutlineGlyph.FOOD_FORK_KNIFE,
    listOf("meteo", "weather") to OutlineGlyph.WEATHER,
    listOf("banca", "bank", "wallet", "poste", "intesa", "unicredit", "fineco", "hype") to OutlineGlyph.WALLET_BANK,
    listOf("vpn", "authenticator", "bitwarden", "1password", "keepass") to OutlineGlyph.SHIELD_VPN,
    listOf("podcast", "audible") to OutlineGlyph.HEADPHONES,
    listOf("music", "shazam", "soundcloud") to OutlineGlyph.MUSIC_NOTE,
    listOf("note", "todo", "keep") to OutlineGlyph.NOTES,
    listOf("calc") to OutlineGlyph.CALCULATOR,
    listOf("camera", "fotocamera") to OutlineGlyph.CAMERA,
    listOf("photo", "foto", "gallery", "galleria") to OutlineGlyph.PHOTOS,
    listOf("mail", "posta") to OutlineGlyph.MAIL,
    listOf("map", "maps") to OutlineGlyph.MAPS_PIN,
    listOf("clock", "orologio") to OutlineGlyph.CLOCK,
    listOf("calendar", "calendario") to OutlineGlyph.CALENDAR,
    listOf("browser") to OutlineGlyph.BROWSER_GLOBE,
    listOf("subaru") to OutlineGlyph.CAR,
)

fun resolveOutlineGlyph(packageName: String, appLabel: String? = null): OutlineGlyph? {
    val normalizedPkg = packageName.trim().lowercase()
    PACKAGE_GLYPH_MAP[normalizedPkg]?.let { return it }

    val labelLower = appLabel?.trim()?.lowercase().orEmpty()
    val compactLabel = labelLower.filter { it.isLetterOrDigit() }
    val compactPkg = normalizedPkg.filter { it.isLetterOrDigit() || it == '.' }

    for ((keywords, glyph) in KEYWORD_RULES) {
        if (keywords.any { kw ->
                normalizedPkg.contains(kw) ||
                    compactPkg.contains(kw) ||
                    labelLower.contains(kw) ||
                    compactLabel.contains(kw)
            }
        ) {
            return glyph
        }
    }
    return null
}

fun renderOutlineGlyphBitmap(glyph: OutlineGlyph, sizePx: Int): Bitmap {
    val safeSize = sizePx.coerceAtLeast(16)
    val bitmap = createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val inset = safeSize * 0.09f
    val scale = (safeSize - 2f * inset) / 24f

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    // Subtle dark drop shadow pass
    canvas.save()
    canvas.translate(inset, inset + 0.45f * scale)
    canvas.scale(scale, scale)
    strokePaint.color = Color.argb(110, 0, 0, 0)
    strokePaint.strokeWidth = 2.25f
    fillPaint.color = Color.argb(110, 0, 0, 0)
    drawGlyph(canvas, glyph, strokePaint, fillPaint)
    canvas.restore()

    // Crisp pure white foreground pass
    canvas.save()
    canvas.translate(inset, inset)
    canvas.scale(scale, scale)
    strokePaint.color = Color.WHITE
    strokePaint.strokeWidth = 1.65f
    fillPaint.color = Color.WHITE
    drawGlyph(canvas, glyph, strokePaint, fillPaint)
    canvas.restore()

    return bitmap
}

private fun drawGlyph(
    canvas: Canvas,
    glyph: OutlineGlyph,
    stroke: Paint,
    fill: Paint,
) {
    when (glyph) {
        OutlineGlyph.WHATSAPP -> {
            val bubble = Path().apply {
                moveTo(12f, 2.8f)
                cubicTo(17.1f, 2.8f, 21.2f, 6.9f, 21.2f, 12f)
                cubicTo(21.2f, 17.1f, 17.1f, 21.2f, 12f, 21.2f)
                cubicTo(10.3f, 21.2f, 8.7f, 20.7f, 7.3f, 19.9f)
                lineTo(3.4f, 20.8f)
                lineTo(4.3f, 17.0f)
                cubicTo(3.4f, 15.5f, 2.8f, 13.8f, 2.8f, 12f)
                cubicTo(2.8f, 6.9f, 6.9f, 2.8f, 12f, 2.8f)
                close()
            }
            canvas.drawPath(bubble, stroke)
            val handset = Path().apply {
                moveTo(9.1f, 8.3f)
                cubicTo(8.5f, 8.8f, 8.2f, 9.7f, 8.7f, 10.9f)
                cubicTo(9.5f, 12.8f, 11.2f, 14.5f, 13.1f, 15.3f)
                cubicTo(14.3f, 15.8f, 15.2f, 15.5f, 15.7f, 14.9f)
                lineTo(14.3f, 13.5f)
                lineTo(13.2f, 14.0f)
                cubicTo(11.9f, 13.3f, 10.7f, 12.1f, 10.0f, 10.8f)
                lineTo(10.5f, 9.7f)
                close()
            }
            canvas.drawPath(handset, stroke)
        }

        OutlineGlyph.INSTAGRAM -> {
            canvas.drawRoundRect(RectF(3.2f, 3.2f, 20.8f, 20.8f), 5.2f, 5.2f, stroke)
            canvas.drawCircle(12f, 12f, 4.1f, stroke)
            canvas.drawCircle(17.1f, 6.9f, 0.9f, fill)
        }

        OutlineGlyph.SPOTIFY -> {
            canvas.drawCircle(12f, 12f, 9.2f, stroke)
            canvas.drawArc(RectF(5.5f, 7.2f, 18.5f, 16.5f), -135f, 92f, false, stroke)
            canvas.drawArc(RectF(6.5f, 10.0f, 17.5f, 18.0f), -132f, 86f, false, stroke)
            canvas.drawArc(RectF(7.6f, 12.8f, 16.4f, 19.6f), -128f, 78f, false, stroke)
        }

        OutlineGlyph.REDDIT -> {
            // Ears
            canvas.drawCircle(5.1f, 12.0f, 1.9f, stroke)
            canvas.drawCircle(18.9f, 12.0f, 1.9f, stroke)
            // Face oval
            canvas.drawOval(RectF(5.3f, 8.6f, 18.7f, 19.4f), stroke)
            // Antenna + bulb
            val antenna = Path().apply {
                moveTo(12f, 8.6f)
                lineTo(13.3f, 4.2f)
                lineTo(16.8f, 5.0f)
            }
            canvas.drawPath(antenna, stroke)
            canvas.drawCircle(18.1f, 5.3f, 1.3f, stroke)
            // Eyes + smile
            canvas.drawCircle(9.3f, 13.0f, 0.95f, fill)
            canvas.drawCircle(14.7f, 13.0f, 0.95f, fill)
            canvas.drawArc(RectF(8.8f, 13.8f, 15.2f, 17.3f), 20f, 140f, false, stroke)
        }

        OutlineGlyph.FOOD_FORK_KNIFE -> {
            // Fork (left)
            canvas.drawLine(6.2f, 3.6f, 6.2f, 9.2f, stroke)
            canvas.drawLine(8.2f, 3.6f, 8.2f, 9.2f, stroke)
            canvas.drawLine(10.2f, 3.6f, 10.2f, 9.2f, stroke)
            canvas.drawArc(RectF(6.2f, 7.2f, 10.2f, 11.4f), 0f, 180f, false, stroke)
            canvas.drawLine(8.2f, 11.4f, 8.2f, 20.4f, stroke)
            // Knife (right)
            val knife = Path().apply {
                moveTo(16.4f, 20.4f)
                lineTo(16.4f, 3.6f)
                cubicTo(14.0f, 5.2f, 13.6f, 9.6f, 14.1f, 13.4f)
                lineTo(16.4f, 13.4f)
            }
            canvas.drawPath(knife, stroke)
        }

        OutlineGlyph.TELEGRAM -> {
            val plane = Path().apply {
                moveTo(20.8f, 4.2f)
                lineTo(3.2f, 11.2f)
                lineTo(9.4f, 13.6f)
                lineTo(17.2f, 7.6f)
                lineTo(11.6f, 14.8f)
                lineTo(17.8f, 19.6f)
                close()
            }
            canvas.drawPath(plane, stroke)
        }

        OutlineGlyph.YOUTUBE -> {
            canvas.drawRoundRect(RectF(2.8f, 5.4f, 21.2f, 18.6f), 4.0f, 4.0f, stroke)
            val play = Path().apply {
                moveTo(10.1f, 9.1f)
                lineTo(15.6f, 12f)
                lineTo(10.1f, 14.9f)
                close()
            }
            canvas.drawPath(play, stroke)
        }

        OutlineGlyph.YOUTUBE_MUSIC -> {
            canvas.drawCircle(12f, 12f, 9.2f, stroke)
            canvas.drawCircle(12f, 12f, 5.6f, stroke)
            val play = Path().apply {
                moveTo(10.5f, 9.6f)
                lineTo(14.8f, 12f)
                lineTo(10.5f, 14.4f)
                close()
            }
            canvas.drawPath(play, stroke)
        }

        OutlineGlyph.BROWSER_GLOBE -> {
            canvas.drawCircle(12f, 12f, 9.1f, stroke)
            canvas.drawOval(RectF(7.8f, 2.9f, 16.2f, 21.1f), stroke)
            canvas.drawLine(3.3f, 9.2f, 20.7f, 9.2f, stroke)
            canvas.drawLine(3.3f, 14.8f, 20.7f, 14.8f, stroke)
        }

        OutlineGlyph.MAIL -> {
            canvas.drawRoundRect(RectF(2.8f, 5.2f, 21.2f, 18.8f), 2.4f, 2.4f, stroke)
            val flap = Path().apply {
                moveTo(3.4f, 6.2f)
                lineTo(12f, 12.8f)
                lineTo(20.6f, 6.2f)
            }
            canvas.drawPath(flap, stroke)
        }

        OutlineGlyph.MAPS_PIN -> {
            val pin = Path().apply {
                moveTo(12f, 21.1f)
                cubicTo(15.8f, 16.5f, 18.6f, 13.0f, 18.6f, 9.6f)
                cubicTo(18.6f, 5.9f, 15.6f, 2.9f, 12f, 2.9f)
                cubicTo(8.4f, 2.9f, 5.4f, 5.9f, 5.4f, 9.6f)
                cubicTo(5.4f, 13.0f, 8.2f, 16.5f, 12f, 21.1f)
                close()
            }
            canvas.drawPath(pin, stroke)
            canvas.drawCircle(12f, 9.5f, 2.5f, stroke)
        }

        OutlineGlyph.PHONE -> {
            val receiver = Path().apply {
                moveTo(6.2f, 3.6f)
                lineTo(9.4f, 4.4f)
                lineTo(10.5f, 8.2f)
                lineTo(8.5f, 9.9f)
                cubicTo(9.7f, 12.2f, 11.8f, 14.3f, 14.1f, 15.5f)
                lineTo(15.8f, 13.5f)
                lineTo(19.6f, 14.6f)
                lineTo(20.4f, 17.8f)
                cubicTo(19.2f, 19.6f, 16.9f, 20.6f, 14.2f, 19.7f)
                cubicTo(9.2f, 18.1f, 5.9f, 14.8f, 4.3f, 9.8f)
                cubicTo(3.4f, 7.1f, 4.4f, 4.8f, 6.2f, 3.6f)
                close()
            }
            canvas.drawPath(receiver, stroke)
        }

        OutlineGlyph.MESSAGES -> {
            val bubble = Path().apply {
                moveTo(4.6f, 4.4f)
                lineTo(19.4f, 4.4f)
                cubicTo(20.4f, 4.4f, 21.2f, 5.2f, 21.2f, 6.2f)
                lineTo(21.2f, 15.2f)
                cubicTo(21.2f, 16.2f, 20.4f, 17.0f, 19.4f, 17.0f)
                lineTo(9.0f, 17.0f)
                lineTo(4.4f, 20.4f)
                lineTo(4.4f, 17.0f)
                cubicTo(3.5f, 16.8f, 2.8f, 16.1f, 2.8f, 15.2f)
                lineTo(2.8f, 6.2f)
                cubicTo(2.8f, 5.2f, 3.6f, 4.4f, 4.6f, 4.4f)
                close()
            }
            canvas.drawPath(bubble, stroke)
            canvas.drawLine(7.4f, 9.2f, 16.6f, 9.2f, stroke)
            canvas.drawLine(7.4f, 12.6f, 13.6f, 12.6f, stroke)
        }

        OutlineGlyph.CAMERA -> {
            val body = Path().apply {
                moveTo(3.2f, 8.2f)
                lineTo(6.8f, 8.2f)
                lineTo(8.4f, 5.2f)
                lineTo(15.6f, 5.2f)
                lineTo(17.2f, 8.2f)
                lineTo(20.8f, 8.2f)
                lineTo(20.8f, 19.0f)
                lineTo(3.2f, 19.0f)
                close()
            }
            canvas.drawPath(body, stroke)
            canvas.drawCircle(12f, 13.4f, 3.4f, stroke)
        }

        OutlineGlyph.PHOTOS -> {
            canvas.drawRoundRect(RectF(3.2f, 3.8f, 20.8f, 20.2f), 2.8f, 2.8f, stroke)
            val hills = Path().apply {
                moveTo(3.8f, 17.0f)
                lineTo(8.8f, 11.8f)
                lineTo(13.2f, 15.6f)
                lineTo(16.2f, 12.6f)
                lineTo(20.2f, 17.0f)
            }
            canvas.drawPath(hills, stroke)
            canvas.drawCircle(15.8f, 8.3f, 1.3f, stroke)
        }

        OutlineGlyph.CALENDAR -> {
            canvas.drawRoundRect(RectF(3.4f, 5.2f, 20.6f, 20.4f), 2.4f, 2.4f, stroke)
            canvas.drawLine(3.4f, 9.8f, 20.6f, 9.8f, stroke)
            canvas.drawLine(8.0f, 3.2f, 8.0f, 6.6f, stroke)
            canvas.drawLine(16.0f, 3.2f, 16.0f, 6.6f, stroke)
            canvas.drawCircle(8.4f, 13.8f, 0.9f, fill)
            canvas.drawCircle(12.0f, 13.8f, 0.9f, fill)
            canvas.drawCircle(15.6f, 13.8f, 0.9f, fill)
            canvas.drawCircle(8.4f, 17.0f, 0.9f, fill)
            canvas.drawCircle(12.0f, 17.0f, 0.9f, fill)
        }

        OutlineGlyph.CLOCK -> {
            canvas.drawCircle(12f, 12f, 9.1f, stroke)
            canvas.drawLine(12f, 6.8f, 12f, 12f, stroke)
            canvas.drawLine(12f, 12f, 15.8f, 14.3f, stroke)
        }

        OutlineGlyph.CONTACTS -> {
            canvas.drawCircle(12f, 8.0f, 3.6f, stroke)
            val shoulders = Path().apply {
                moveTo(4.6f, 20.2f)
                cubicTo(4.6f, 16.2f, 7.8f, 14.2f, 12f, 14.2f)
                cubicTo(16.2f, 14.2f, 19.4f, 16.2f, 19.4f, 20.2f)
            }
            canvas.drawPath(shoulders, stroke)
        }

        OutlineGlyph.SETTINGS -> {
            canvas.drawCircle(12f, 12f, 3.1f, stroke)
            canvas.drawCircle(12f, 12f, 7.1f, stroke)
            for (angle in 0 until 360 step 45) {
                val rad = Math.toRadians(angle.toDouble())
                val x1 = 12f + (7.1f * kotlin.math.cos(rad)).toFloat()
                val y1 = 12f + (7.1f * kotlin.math.sin(rad)).toFloat()
                val x2 = 12f + (9.6f * kotlin.math.cos(rad)).toFloat()
                val y2 = 12f + (9.6f * kotlin.math.sin(rad)).toFloat()
                canvas.drawLine(x1, y1, x2, y2, stroke)
            }
        }

        OutlineGlyph.FOLDER_FILES -> {
            val folder = Path().apply {
                moveTo(3.0f, 6.2f)
                cubicTo(3.0f, 5.1f, 3.8f, 4.4f, 4.9f, 4.4f)
                lineTo(9.4f, 4.4f)
                lineTo(11.6f, 6.8f)
                lineTo(19.2f, 6.8f)
                cubicTo(20.2f, 6.8f, 21.0f, 7.6f, 21.0f, 8.6f)
                lineTo(21.0f, 18.0f)
                cubicTo(21.0f, 19.0f, 20.2f, 19.8f, 19.2f, 19.8f)
                lineTo(4.8f, 19.8f)
                cubicTo(3.8f, 19.8f, 3.0f, 19.0f, 3.0f, 18.0f)
                close()
            }
            canvas.drawPath(folder, stroke)
        }

        OutlineGlyph.CLOUD_DRIVE -> {
            val cloud = Path().apply {
                moveTo(7.0f, 18.4f)
                lineTo(17.6f, 18.4f)
                cubicTo(19.9f, 18.4f, 21.4f, 16.8f, 21.4f, 14.7f)
                cubicTo(21.4f, 12.8f, 20.0f, 11.2f, 18.1f, 11.0f)
                cubicTo(17.5f, 7.8f, 14.8f, 5.6f, 11.6f, 5.6f)
                cubicTo(8.4f, 5.6f, 5.8f, 8.0f, 5.6f, 11.2f)
                cubicTo(3.8f, 11.6f, 2.6f, 13.1f, 2.6f, 14.9f)
                cubicTo(2.6f, 16.9f, 4.4f, 18.4f, 7.0f, 18.4f)
                close()
            }
            canvas.drawPath(cloud, stroke)
        }

        OutlineGlyph.PLAY_STORE -> {
            val triangle = Path().apply {
                moveTo(5.2f, 3.4f)
                lineTo(19.8f, 12f)
                lineTo(5.2f, 20.6f)
                close()
            }
            canvas.drawPath(triangle, stroke)
            canvas.drawLine(5.4f, 3.7f, 15.2f, 14.7f, stroke)
            canvas.drawLine(5.4f, 20.3f, 15.2f, 9.3f, stroke)
        }

        OutlineGlyph.CALCULATOR -> {
            canvas.drawRoundRect(RectF(4.4f, 2.8f, 19.6f, 21.2f), 2.4f, 2.4f, stroke)
            canvas.drawRoundRect(RectF(7.0f, 5.4f, 17.0f, 9.0f), 0.8f, 0.8f, stroke)
            for (rowY in listOf(12.2f, 15.3f, 18.4f)) {
                for (colX in listOf(7.8f, 12.0f, 16.2f)) {
                    canvas.drawCircle(colX, rowY, 0.9f, fill)
                }
            }
        }

        OutlineGlyph.NOTES -> {
            canvas.drawRoundRect(RectF(4.6f, 3.0f, 19.4f, 21.0f), 2.2f, 2.2f, stroke)
            canvas.drawLine(8.0f, 8.2f, 16.0f, 8.2f, stroke)
            canvas.drawLine(8.0f, 12.0f, 16.0f, 12.0f, stroke)
            canvas.drawLine(8.0f, 15.8f, 13.2f, 15.8f, stroke)
        }

        OutlineGlyph.SOCIAL_X -> {
            canvas.drawLine(4.4f, 4.4f, 19.6f, 19.6f, stroke)
            canvas.drawLine(19.6f, 4.4f, 4.4f, 19.6f, stroke)
        }

        OutlineGlyph.MUSIC_NOTE -> {
            val stem = Path().apply {
                moveTo(9.6f, 17.6f)
                lineTo(9.6f, 5.4f)
                lineTo(18.6f, 3.8f)
                lineTo(18.6f, 15.6f)
            }
            canvas.drawPath(stem, stroke)
            canvas.drawCircle(7.4f, 17.8f, 2.4f, stroke)
            canvas.drawCircle(16.4f, 15.8f, 2.4f, stroke)
        }

        OutlineGlyph.HEADPHONES -> {
            canvas.drawArc(RectF(3.6f, 4.0f, 20.4f, 20.8f), 180f, 180f, false, stroke)
            canvas.drawRoundRect(RectF(3.4f, 12.2f, 7.2f, 19.4f), 1.8f, 1.8f, stroke)
            canvas.drawRoundRect(RectF(16.8f, 12.2f, 20.6f, 19.4f), 1.8f, 1.8f, stroke)
        }

        OutlineGlyph.GAME_DISCORD -> {
            canvas.drawRoundRect(RectF(2.8f, 6.8f, 21.2f, 17.6f), 4.6f, 4.6f, stroke)
            canvas.drawLine(6.4f, 12.2f, 9.8f, 12.2f, stroke)
            canvas.drawLine(8.1f, 10.5f, 8.1f, 13.9f, stroke)
            canvas.drawCircle(15.0f, 11.4f, 0.9f, fill)
            canvas.drawCircle(17.4f, 13.2f, 0.9f, fill)
        }

        OutlineGlyph.CAR -> {
            canvas.drawRoundRect(RectF(2.6f, 12.4f, 21.4f, 17.0f), 2.2f, 2.2f, stroke)
            val cabin = Path().apply {
                moveTo(6.0f, 12.4f)
                lineTo(7.8f, 8.2f)
                lineTo(14.6f, 8.2f)
                lineTo(17.2f, 12.4f)
            }
            canvas.drawPath(cabin, stroke)
            canvas.drawCircle(7.4f, 17.4f, 1.9f, stroke)
            canvas.drawCircle(16.6f, 17.4f, 1.9f, stroke)
        }

        OutlineGlyph.VIDEO_STREAM -> {
            canvas.drawRoundRect(RectF(2.8f, 4.8f, 21.2f, 19.2f), 2.8f, 2.8f, stroke)
            val play = Path().apply {
                moveTo(10.0f, 8.8f)
                lineTo(15.6f, 12.0f)
                lineTo(10.0f, 15.2f)
                close()
            }
            canvas.drawPath(play, stroke)
        }

        OutlineGlyph.SHOPPING -> {
            val bag = Path().apply {
                moveTo(5.2f, 8.2f)
                lineTo(18.8f, 8.2f)
                lineTo(19.8f, 20.4f)
                lineTo(4.2f, 20.4f)
                close()
            }
            canvas.drawPath(bag, stroke)
            canvas.drawArc(RectF(8.2f, 3.6f, 15.8f, 11.0f), 180f, 180f, false, stroke)
        }

        OutlineGlyph.WALLET_BANK -> {
            canvas.drawRoundRect(RectF(3.0f, 5.2f, 21.0f, 18.8f), 2.4f, 2.4f, stroke)
            canvas.drawLine(3.0f, 9.6f, 21.0f, 9.6f, stroke)
            canvas.drawLine(6.6f, 14.6f, 10.8f, 14.6f, stroke)
        }

        OutlineGlyph.AI_SPARKLE -> {
            val star = Path().apply {
                moveTo(12f, 3.0f)
                quadTo(12.6f, 11.4f, 21.0f, 12.0f)
                quadTo(12.6f, 12.6f, 12.0f, 21.0f)
                quadTo(11.4f, 12.6f, 3.0f, 12.0f)
                quadTo(11.4f, 11.4f, 12.0f, 3.0f)
                close()
            }
            canvas.drawPath(star, stroke)
        }

        OutlineGlyph.CODE_DEV -> {
            val left = Path().apply {
                moveTo(8.4f, 7.2f)
                lineTo(3.4f, 12f)
                lineTo(8.4f, 16.8f)
            }
            val right = Path().apply {
                moveTo(15.6f, 7.2f)
                lineTo(20.6f, 12f)
                lineTo(15.6f, 16.8f)
            }
            canvas.drawPath(left, stroke)
            canvas.drawPath(right, stroke)
            canvas.drawLine(13.4f, 5.6f, 10.6f, 18.4f, stroke)
        }

        OutlineGlyph.SHIELD_VPN -> {
            val shield = Path().apply {
                moveTo(12f, 2.8f)
                lineTo(19.4f, 5.8f)
                lineTo(19.4f, 11.6f)
                cubicTo(19.4f, 16.2f, 16.2f, 19.6f, 12f, 21.2f)
                cubicTo(7.8f, 19.6f, 4.6f, 16.2f, 4.6f, 11.6f)
                lineTo(4.6f, 5.8f)
                close()
            }
            canvas.drawPath(shield, stroke)
        }

        OutlineGlyph.HEART_FITNESS -> {
            val heart = Path().apply {
                moveTo(12f, 20.2f)
                cubicTo(7.2f, 17.0f, 3.2f, 13.6f, 3.2f, 9.0f)
                cubicTo(3.2f, 6.2f, 5.4f, 4.2f, 8.0f, 4.2f)
                cubicTo(9.8f, 4.2f, 11.2f, 5.2f, 12.0f, 6.6f)
                cubicTo(12.8f, 5.2f, 14.2f, 4.2f, 16.0f, 4.2f)
                cubicTo(18.6f, 4.2f, 20.8f, 6.2f, 20.8f, 9.0f)
                cubicTo(20.8f, 13.6f, 16.8f, 17.0f, 12f, 20.2f)
                close()
            }
            canvas.drawPath(heart, stroke)
        }

        OutlineGlyph.WEATHER -> {
            canvas.drawArc(RectF(4.2f, 4.2f, 11.4f, 11.4f), 120f, 250f, false, stroke)
            val cloud = Path().apply {
                moveTo(8.2f, 19.2f)
                lineTo(17.8f, 19.2f)
                cubicTo(19.8f, 19.2f, 21.2f, 17.7f, 21.2f, 15.8f)
                cubicTo(21.2f, 14.0f, 19.9f, 12.6f, 18.2f, 12.4f)
                cubicTo(17.6f, 9.6f, 15.1f, 7.8f, 12.4f, 7.8f)
                cubicTo(9.5f, 7.8f, 7.2f, 9.9f, 7.0f, 12.8f)
                cubicTo(5.3f, 13.2f, 4.2f, 14.5f, 4.2f, 16.1f)
                cubicTo(4.2f, 17.8f, 5.8f, 19.2f, 8.2f, 19.2f)
                close()
            }
            canvas.drawPath(cloud, stroke)
        }

        OutlineGlyph.HOME_LAUNCHER -> {
            val house = Path().apply {
                moveTo(3.4f, 11.2f)
                lineTo(12f, 4.0f)
                lineTo(20.6f, 11.2f)
                moveTo(5.8f, 9.6f)
                lineTo(5.8f, 20.0f)
                lineTo(18.2f, 20.0f)
                lineTo(18.2f, 9.6f)
            }
            canvas.drawPath(house, stroke)
        }
    }
}

internal fun extractAlphaOutline(
    alphas: IntArray,
    width: Int,
    height: Int,
    radius: Int,
): IntArray {
    val size = width * height
    val result = IntArray(size)
    if (size == 0 || alphas.size < size) return result

    val r = radius.coerceAtLeast(1)
    val offsets = buildList {
        for (dy in -r..r) {
            for (dx in -r..r) {
                if (dx * dx + dy * dy <= r * r) add(dx to dy)
            }
        }
    }

    for (y in 0 until height) {
        val rowOffset = y * width
        for (x in 0 until width) {
            val idx = rowOffset + x
            val a = alphas[idx].coerceIn(0, 255)
            if (a == 0) continue
            var minNeighbor = 255
            for ((dx, dy) in offsets) {
                val nx = x + dx
                val ny = y + dy
                val na = if (nx in 0 until width && ny in 0 until height) {
                    alphas[ny * width + nx].coerceIn(0, 255)
                } else {
                    0
                }
                if (na < minNeighbor) {
                    minNeighbor = na
                    if (minNeighbor == 0) break
                }
            }
            result[idx] = (a - minNeighbor).coerceIn(0, 255)
        }
    }
    return result
}

fun synthesizeOutlineBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    val safeSize = sizePx.coerceAtLeast(16)
    val monochromeDrawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        drawable is AdaptiveIconDrawable
    ) {
        drawable.monochrome
    } else {
        null
    }

    val radius = maxOf(2, (safeSize * 0.028f).roundToInt())
    if (monochromeDrawable != null) {
        val src = rasterizeDrawableForSynthesis(monochromeDrawable, safeSize, zoomFactor = 1.42f)
        val alphas = extractAlphaChannel(src)
        val outline = extractAlphaOutline(alphas, safeSize, safeSize, radius)
        src.recycle()
        return composeOutlineWithShadow(outline, safeSize)
    }

    val isAdaptiveForeground = drawable is AdaptiveIconDrawable && drawable.foreground != null
    val srcDrawable = if (drawable is AdaptiveIconDrawable && drawable.foreground != null) {
        drawable.foreground
    } else {
        drawable
    }
    val zoom = if (isAdaptiveForeground) 1.38f else 0.82f
    val src = rasterizeDrawableForSynthesis(srcDrawable, safeSize, zoomFactor = zoom)
    val pixels = IntArray(safeSize * safeSize)
    src.getPixels(pixels, 0, safeSize, 0, 0, safeSize, safeSize)
    src.recycle()

    val alphas = IntArray(pixels.size)
    val lums = IntArray(pixels.size)
    var opaqueCount = 0
    for (i in pixels.indices) {
        val c = pixels[i]
        val a = Color.alpha(c)
        alphas[i] = a
        if (a > 128) opaqueCount++
        val lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
        lums[i] = (lum * a) / 255
    }

    val opaqueFraction = opaqueCount.toFloat() / pixels.size.toFloat()
    val outline = if (opaqueFraction < 0.72f) {
        val alphaOutline = extractAlphaOutline(alphas, safeSize, safeSize, radius)
        val sobel = computeInternalSobel(lums, alphas, safeSize, safeSize, threshold = 48)
        IntArray(pixels.size) { i -> maxOf(alphaOutline[i], sobel[i]) }
    } else {
        val sobel = computeInternalSobel(lums, alphas, safeSize, safeSize, threshold = 42)
        val ringR = safeSize * 0.40f
        val ringHalf = maxOf(1.2f, safeSize * 0.017f)
        val center = (safeSize - 1) / 2f
        val combined = IntArray(pixels.size)
        for (y in 0 until safeSize) {
            for (x in 0 until safeSize) {
                val dist = hypot(x - center, y - center)
                val idx = y * safeSize + x
                val ringDist = abs(dist - ringR)
                val ringAlpha = if (ringDist <= ringHalf) {
                    (255f * (1f - ringDist / (ringHalf + 0.5f))).roundToInt().coerceIn(0, 255)
                } else {
                    0
                }
                combined[idx] = if (dist <= ringR + ringHalf) {
                    maxOf(sobel[idx], ringAlpha)
                } else {
                    0
                }
            }
        }
        combined
    }

    return composeOutlineWithShadow(outline, safeSize)
}

private fun rasterizeDrawableForSynthesis(
    drawable: Drawable,
    sizePx: Int,
    zoomFactor: Float,
): Bitmap {
    val bmp = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val span = (sizePx * zoomFactor).roundToInt()
    val offset = (sizePx - span) / 2
    val target = drawable.constantState?.newDrawable()?.mutate() ?: drawable
    target.setBounds(offset, offset, offset + span, offset + span)
    target.draw(canvas)
    return bmp
}

private fun extractAlphaChannel(bitmap: Bitmap): IntArray {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    return IntArray(pixels.size) { Color.alpha(pixels[it]) }
}

private fun computeInternalSobel(
    lums: IntArray,
    alphas: IntArray,
    width: Int,
    height: Int,
    threshold: Int,
): IntArray {
    val out = IntArray(width * height)
    for (y in 1 until height - 1) {
        for (x in 1 until width - 1) {
            val idx = y * width + x
            if (alphas[idx] <= 64) continue
            val tl = lums[(y - 1) * width + (x - 1)]
            val tc = lums[(y - 1) * width + x]
            val tr = lums[(y - 1) * width + (x + 1)]
            val ml = lums[y * width + (x - 1)]
            val mr = lums[y * width + (x + 1)]
            val bl = lums[(y + 1) * width + (x - 1)]
            val bc = lums[(y + 1) * width + x]
            val br = lums[(y + 1) * width + (x + 1)]

            val gx = -tl + tr - 2 * ml + 2 * mr - bl + br
            val gy = -tl - 2 * tc - tr + bl + 2 * bc + br
            val mag = (abs(gx) + abs(gy)) / 3
            if (mag >= threshold) {
                out[idx] = ((mag - threshold) * 2).coerceIn(0, 255)
            }
        }
    }
    return out
}

private fun composeOutlineWithShadow(outlineAlphas: IntArray, sizePx: Int): Bitmap {
    val outPixels = IntArray(sizePx * sizePx)
    val shadowShiftY = maxOf(1, (sizePx * 0.015f).roundToInt())

    for (y in 0 until sizePx) {
        for (x in 0 until sizePx) {
            val idx = y * sizePx + x
            val fgA = outlineAlphas[idx].coerceIn(0, 255)
            val srcY = y - shadowShiftY
            val rawShadowA = if (srcY in 0 until sizePx) {
                (outlineAlphas[srcY * sizePx + x] * 110) / 255
            } else {
                0
            }
            if (fgA == 0 && rawShadowA == 0) continue

            // Alpha-over blend of white (255,255,255,fgA) over black shadow (0,0,0,rawShadowA)
            val outA = fgA + (rawShadowA * (255 - fgA)) / 255
            if (outA <= 0) continue
            val premulRgb = (fgA * 255) / outA
            outPixels[idx] = Color.argb(outA.coerceIn(0, 255), premulRgb, premulRgb, premulRgb)
        }
    }

    val bmp = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    bmp.setPixels(outPixels, 0, sizePx, 0, 0, sizePx, sizePx)
    return bmp
}

/**
 * Renders the built-in outline icon. Work/Private profile badges are not baked in: the system
 * badge gets mis-scaled on these synthetic bitmaps, so `AppIcon` overlays a monochrome badge.
 */
fun renderBuiltInOutlineIcon(
    packageName: String,
    appLabel: String?,
    fallbackDrawableProvider: () -> Drawable?,
    sizePx: Int,
): ImageBitmap? {
    val baseBitmap = resolveOutlineGlyph(packageName, appLabel)
        ?.let { glyph -> renderOutlineGlyphBitmap(glyph, sizePx) }
        ?: fallbackDrawableProvider()?.let { drawable -> synthesizeOutlineBitmap(drawable, sizePx) }
        ?: return null
    return baseBitmap.asImageBitmap()
}
