package io.github.bonfiglioalessio.openlauncher.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.util.ScheduleParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _hasPermission = MutableStateFlow(checkPermission())
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _events = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()

    @Volatile
    private var windowStartMillis: Long = 0L

    @Volatile
    private var windowEndMillis: Long = 0L

    private var observerRegistered = false
    private val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            scope.launch { refreshInternal() }
        }
    }

    fun checkPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun startObserving() {
        val granted = checkPermission()
        _hasPermission.value = granted
        if (granted && !observerRegistered) {
            runCatching {
                context.contentResolver.registerContentObserver(
                    CalendarContract.Events.CONTENT_URI,
                    true,
                    contentObserver,
                )
                observerRegistered = true
            }
        }
        scope.launch { refreshInternal() }
    }

    fun stopObserving() {
        if (observerRegistered) {
            runCatching { context.contentResolver.unregisterContentObserver(contentObserver) }
            observerRegistered = false
        }
    }

    suspend fun refresh() = withContext(Dispatchers.IO) {
        refreshInternal()
    }

    suspend fun ensureWindowCovers(startMillis: Long, endMillis: Long) = withContext(Dispatchers.IO) {
        if (!checkPermission()) {
            _hasPermission.value = false
            _events.value = emptyList()
            return@withContext
        }
        if (windowStartMillis == 0L || startMillis < windowStartMillis || endMillis > windowEndMillis) {
            val todayStart = ScheduleParser.startOfDayMillis(System.currentTimeMillis())
            val defaultStart = todayStart - DEFAULT_DAYS_BACK * DAY_MS
            val defaultEnd = todayStart + DEFAULT_DAYS_AHEAD * DAY_MS
            windowStartMillis = minOf(defaultStart, startMillis - 15 * DAY_MS)
            windowEndMillis = maxOf(defaultEnd, endMillis + 15 * DAY_MS)
            refreshInternal()
        }
    }

    private fun refreshInternal() {
        val granted = checkPermission()
        _hasPermission.value = granted
        if (!granted) {
            _events.value = emptyList()
            return
        }

        if (windowStartMillis == 0L || windowEndMillis <= windowStartMillis) {
            val todayStart = ScheduleParser.startOfDayMillis(System.currentTimeMillis())
            windowStartMillis = todayStart - DEFAULT_DAYS_BACK * DAY_MS
            windowEndMillis = todayStart + DEFAULT_DAYS_AHEAD * DAY_MS
        }

        val loaded = queryInstances(windowStartMillis, windowEndMillis)
        _events.value = loaded
    }

    private fun queryInstances(rangeStartMillis: Long, rangeEndMillis: Long): List<CalendarEvent> {
        // Expand query slightly in UTC so all-day events near timezone boundaries are never missed.
        val queryStart = rangeStartMillis - DAY_MS
        val queryEnd = rangeEndMillis + DAY_MS

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, queryStart)
        ContentUris.appendId(builder, queryEnd)

        val projection = arrayOf(
            CalendarContract.Instances._ID,
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.VISIBLE,
        )

        val result = ArrayList<CalendarEvent>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                "${CalendarContract.Instances.VISIBLE} = 1",
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex(CalendarContract.Instances._ID)
                val idxEventId = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val idxTitle = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val idxBegin = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val idxEnd = cursor.getColumnIndex(CalendarContract.Instances.END)
                val idxAllDay = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val idxColor = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                val idxCalName = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val instanceId = if (idxId >= 0) cursor.getLong(idxId) else 0L
                    val eventId = if (idxEventId >= 0) cursor.getLong(idxEventId) else 0L
                    val title = (if (idxTitle >= 0) cursor.getString(idxTitle) else null).orEmpty().trim()
                    if (title.isEmpty()) continue
                    val rawBegin = if (idxBegin >= 0) cursor.getLong(idxBegin) else continue
                    val rawEnd = if (idxEnd >= 0) cursor.getLong(idxEnd) else rawBegin
                    val allDay = idxAllDay >= 0 && cursor.getInt(idxAllDay) == 1
                    val color = if (idxColor >= 0 && !cursor.isNull(idxColor)) cursor.getInt(idxColor) else null
                    val calName = if (idxCalName >= 0) cursor.getString(idxCalName) else null

                    val (startMillis, endMillis) = if (allDay) {
                        normalizeAllDayBoundsToLocal(rawBegin, rawEnd)
                    } else {
                        rawBegin to maxOf(rawBegin, rawEnd)
                    }

                    if (endMillis >= rangeStartMillis && startMillis <= rangeEndMillis) {
                        result.add(
                            CalendarEvent(
                                instanceId = instanceId,
                                eventId = eventId,
                                title = title,
                                startMillis = startMillis,
                                endMillis = endMillis,
                                allDay = allDay,
                                displayColor = color,
                                calendarName = calName,
                            )
                        )
                    }
                }
            }
        }
        return result
    }

    companion object {
        private const val DAY_MS = 86_400_000L
        private const val DEFAULT_DAYS_BACK = 35L
        private const val DEFAULT_DAYS_AHEAD = 65L

        /**
         * CalendarContract stores all-day event BEGIN/END in UTC midnight.
         * Convert the UTC calendar dates into local start-of-day timestamps so events
         * stay on the exact calendar date regardless of device timezone.
         */
        fun normalizeAllDayBoundsToLocal(
            utcBeginMillis: Long,
            utcEndMillis: Long,
            localTimeZone: TimeZone = TimeZone.getDefault(),
        ): Pair<Long, Long> {
            val utcTz = TimeZone.getTimeZone("UTC")
            val utcStartCal = Calendar.getInstance(utcTz).apply { timeInMillis = utcBeginMillis }
            val localStartCal = Calendar.getInstance(localTimeZone).apply {
                clear()
                set(
                    utcStartCal.get(Calendar.YEAR),
                    utcStartCal.get(Calendar.MONTH),
                    utcStartCal.get(Calendar.DAY_OF_MONTH),
                    0,
                    0,
                    0,
                )
                set(Calendar.MILLISECOND, 0)
            }

            val daySpan = (((utcEndMillis - utcBeginMillis) + DAY_MS / 2) / DAY_MS).toInt().coerceAtLeast(1)
            val localEndCal = (localStartCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, daySpan)
            }
            return localStartCal.timeInMillis to localEndCal.timeInMillis
        }
    }
}
