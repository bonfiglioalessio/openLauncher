package io.github.bonfiglioalessio.openlauncher.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.database.Cursor
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.util.ScheduleTime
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
import kotlin.math.abs

@Singleton
class CalendarRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _hasPermission = MutableStateFlow(checkPermission())
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _events = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()

    private val _calendars = MutableStateFlow<List<DeviceCalendar>>(emptyList())
    val calendars: StateFlow<List<DeviceCalendar>> = _calendars.asStateFlow()

    @Volatile
    private var windowStartMillis: Long = 0L

    @Volatile
    private var windowEndMillis: Long = 0L

    private val activeOwners = HashSet<Any>()
    private val defaultOwner = Any()
    private var observerRegistered = false
    private val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            scope.launch { refreshInternal() }
        }
    }

    fun checkPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun acquireObserver(owner: Any) {
        val granted = checkPermission()
        _hasPermission.value = granted
        synchronized(activeOwners) {
            activeOwners.add(owner)
            if (granted && !observerRegistered) {
                runCatching {
                    context.contentResolver.registerContentObserver(
                        CalendarContract.CONTENT_URI,
                        true,
                        contentObserver,
                    )
                    observerRegistered = true
                }
            }
        }
        scope.launch { refreshInternal() }
    }

    fun releaseObserver(owner: Any) {
        synchronized(activeOwners) {
            activeOwners.remove(owner)
            if (activeOwners.isEmpty() && observerRegistered) {
                runCatching { context.contentResolver.unregisterContentObserver(contentObserver) }
                observerRegistered = false
            }
        }
    }

    fun startObserving() = acquireObserver(defaultOwner)

    fun stopObserving() = releaseObserver(defaultOwner)

    suspend fun refresh() = withContext(Dispatchers.IO) {
        refreshInternal()
    }

    suspend fun ensureWindowCovers(startMillis: Long, endMillis: Long) = withContext(Dispatchers.IO) {
        if (!checkPermission()) {
            _hasPermission.value = false
            _calendars.value = emptyList()
            _events.value = emptyList()
            return@withContext
        }
        if (windowStartMillis == 0L || startMillis < windowStartMillis || endMillis > windowEndMillis) {
            val todayStart = ScheduleTime.startOfDayMillis(System.currentTimeMillis())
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
            _calendars.value = emptyList()
            _events.value = emptyList()
            return
        }

        if (windowStartMillis == 0L || windowEndMillis <= windowStartMillis) {
            val todayStart = ScheduleTime.startOfDayMillis(System.currentTimeMillis())
            windowStartMillis = todayStart - DEFAULT_DAYS_BACK * DAY_MS
            windowEndMillis = todayStart + DEFAULT_DAYS_AHEAD * DAY_MS
        }

        val loaded = queryInstances(windowStartMillis, windowEndMillis)
        _events.value = loaded
    }

    private fun queryInstances(rangeStartMillis: Long, rangeEndMillis: Long): List<CalendarEvent> {
        val activeCalendars = queryActiveCalendars()
        if (activeCalendars != null) {
            _calendars.value = activeCalendars
        }
        val activeCalendarIds = activeCalendars?.mapTo(HashSet()) { it.id }
        if (activeCalendarIds != null && activeCalendarIds.isEmpty()) {
            return emptyList()
        }

        // Expand query slightly in UTC so all-day events near timezone boundaries are never missed.
        val queryStart = rangeStartMillis - DAY_MS
        val queryEnd = rangeEndMillis + DAY_MS

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, queryStart)
        ContentUris.appendId(builder, queryEnd)

        val projection = arrayOf(
            CalendarContract.Instances._ID,
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.VISIBLE,
            CalendarContract.Events.DELETED,
            CalendarContract.Instances.STATUS,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS,
        )

        val candidates = ArrayList<RawInstanceRow>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                INSTANCES_SELECTION,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex(CalendarContract.Instances._ID)
                val idxEventId = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val idxCalendarId = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
                val idxTitle = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val idxBegin = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val idxEnd = cursor.getColumnIndex(CalendarContract.Instances.END)
                val idxAllDay = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val idxColor = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                val idxCalName = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val idxDeleted = cursor.getColumnIndex(CalendarContract.Events.DELETED)
                val idxStatus = cursor.getColumnIndex(CalendarContract.Instances.STATUS)
                val idxSelfStatus = cursor.getColumnIndex(CalendarContract.Instances.SELF_ATTENDEE_STATUS)

                while (cursor.moveToNext()) {
                    val deleted = cursor.getIntOrNull(idxDeleted)
                    val status = cursor.getIntOrNull(idxStatus)
                    val selfStatus = cursor.getIntOrNull(idxSelfStatus)
                    if (!isActiveCalendarInstance(deleted = deleted, status = status, selfAttendeeStatus = selfStatus)) {
                        continue
                    }
                    val calendarId = cursor.getLongOrNull(idxCalendarId)
                    if (activeCalendarIds != null && calendarId != null && calendarId !in activeCalendarIds) {
                        continue
                    }
                    val instanceId = if (idxId >= 0) cursor.getLong(idxId) else 0L
                    val eventId = if (idxEventId >= 0) cursor.getLong(idxEventId) else 0L
                    val title = (if (idxTitle >= 0) cursor.getString(idxTitle) else null).orEmpty().trim()
                    if (title.isEmpty()) continue
                    val rawBegin = if (idxBegin >= 0) cursor.getLong(idxBegin) else continue
                    val rawEnd = if (idxEnd >= 0) cursor.getLong(idxEnd) else rawBegin
                    val allDay = idxAllDay >= 0 && cursor.getInt(idxAllDay) == 1
                    val color = cursor.getIntOrNull(idxColor)
                    val calName = if (idxCalName >= 0) cursor.getString(idxCalName) else null

                    candidates.add(
                        RawInstanceRow(
                            instanceId = instanceId,
                            eventId = eventId,
                            calendarId = calendarId,
                            title = title,
                            rawBegin = rawBegin,
                            rawEnd = rawEnd,
                            allDay = allDay,
                            color = color,
                            calName = calName,
                        )
                    )
                }
            }
        }

        if (candidates.isEmpty()) {
            return emptyList()
        }

        val eventsById = queryEventsByIds(candidates.mapTo(HashSet()) { it.eventId })
        val hasRecurring = eventsById?.values?.any { !it.rrule.isNullOrBlank() || !it.rdate.isNullOrBlank() } == true
        val canceledExceptions = if (hasRecurring) {
            queryCanceledExceptions(queryStart, queryEnd)
        } else {
            emptyList()
        }
        val hasExceptions = eventsById?.values?.any { it.originalId != null || !it.originalSyncId.isNullOrBlank() } == true
        val masterLookup = if (eventsById != null && hasExceptions) {
            queryMasterEvents(eventsById)
        } else {
            null
        }

        val result = ArrayList<CalendarEvent>(candidates.size)
        for (raw in candidates) {
            if (!isInstanceConsistentWithEvent(raw, activeCalendarIds, eventsById, canceledExceptions, masterLookup)) {
                continue
            }
            val (startMillis, endMillis) = if (raw.allDay) {
                normalizeAllDayBoundsToLocal(raw.rawBegin, raw.rawEnd)
            } else {
                raw.rawBegin to maxOf(raw.rawBegin, raw.rawEnd)
            }

            if (endMillis >= rangeStartMillis && startMillis <= rangeEndMillis) {
                result.add(
                    CalendarEvent(
                        instanceId = raw.instanceId,
                        eventId = raw.eventId,
                        title = raw.title,
                        startMillis = startMillis,
                        endMillis = endMillis,
                        allDay = raw.allDay,
                        displayColor = raw.color,
                        calendarName = raw.calName,
                        calendarId = raw.calendarId ?: eventsById?.get(raw.eventId)?.calendarId,
                    )
                )
            }
        }
        return result
    }

    private fun queryActiveCalendars(): List<DeviceCalendar>? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.DELETED,
            CalendarContract.Calendars.SYNC_EVENTS,
        )
        return runCatching {
            val cursor = context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                null,
            ) ?: return null
            cursor.use {
                val idxId = it.getColumnIndex(CalendarContract.Calendars._ID)
                val idxDisplayName = it.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val idxName = it.getColumnIndex(CalendarContract.Calendars.NAME)
                val idxAccountName = it.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
                val idxColor = it.getColumnIndex(CalendarContract.Calendars.CALENDAR_COLOR)
                val idxIsPrimary = it.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
                val idxVisible = it.getColumnIndex(CalendarContract.Calendars.VISIBLE)
                val idxDeleted = it.getColumnIndex(CalendarContract.Calendars.DELETED)
                val idxSyncEvents = it.getColumnIndex(CalendarContract.Calendars.SYNC_EVENTS)
                val list = ArrayList<DeviceCalendar>()
                while (it.moveToNext()) {
                    val id = it.getLongOrNull(idxId) ?: continue
                    val visible = it.getIntOrNull(idxVisible)
                    val deleted = it.getIntOrNull(idxDeleted)
                    val syncEvents = it.getIntOrNull(idxSyncEvents)
                    if (isActiveCalendar(visible = visible, deleted = deleted, syncEvents = syncEvents)) {
                        val rawDisplayName = it.getStringOrNull(idxDisplayName)
                        val rawName = it.getStringOrNull(idxName)
                        val accountName = it.getStringOrNull(idxAccountName)?.trim()?.takeIf { s -> s.isNotEmpty() }
                        list.add(
                            DeviceCalendar(
                                id = id,
                                displayName = resolveCalendarDisplayName(rawDisplayName, rawName, accountName, id),
                                accountName = accountName,
                                color = it.getIntOrNull(idxColor),
                                isPrimary = it.getIntOrNull(idxIsPrimary) == 1,
                            ),
                        )
                    }
                }
                sortDeviceCalendars(list)
            }
        }.getOrNull()
    }

    private fun queryEventsByIds(eventIds: Set<Long>): Map<Long, EventRecord>? {
        if (eventIds.isEmpty()) return emptyMap()
        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.CALENDAR_ID,
            CalendarContract.Events._SYNC_ID,
            CalendarContract.Events.DELETED,
            CalendarContract.Events.STATUS,
            CalendarContract.Events.LAST_SYNCED,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.LAST_DATE,
            CalendarContract.Events.RRULE,
            CalendarContract.Events.RDATE,
            CalendarContract.Events.EXDATE,
            CalendarContract.Events.EVENT_TIMEZONE,
            CalendarContract.Events.ORIGINAL_ID,
            CalendarContract.Events.ORIGINAL_SYNC_ID,
        )
        val result = HashMap<Long, EventRecord>(eventIds.size)
        return runCatching {
            for (chunk in eventIds.toList().chunked(EVENT_ID_CHUNK_SIZE)) {
                val placeholders = chunk.joinToString(",") { "?" }
                val selection = "${CalendarContract.Events._ID} IN ($placeholders)"
                val selectionArgs = Array(chunk.size) { i -> chunk[i].toString() }
                val cursor = context.contentResolver.query(
                    CalendarContract.Events.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    null,
                ) ?: return null
                cursor.use {
                    val idxId = it.getColumnIndex(CalendarContract.Events._ID)
                    val idxCalendarId = it.getColumnIndex(CalendarContract.Events.CALENDAR_ID)
                    val idxSyncId = it.getColumnIndex(CalendarContract.Events._SYNC_ID)
                    val idxDeleted = it.getColumnIndex(CalendarContract.Events.DELETED)
                    val idxStatus = it.getColumnIndex(CalendarContract.Events.STATUS)
                    val idxLastSynced = it.getColumnIndex(CalendarContract.Events.LAST_SYNCED)
                    val idxDtstart = it.getColumnIndex(CalendarContract.Events.DTSTART)
                    val idxDtend = it.getColumnIndex(CalendarContract.Events.DTEND)
                    val idxLastDate = it.getColumnIndex(CalendarContract.Events.LAST_DATE)
                    val idxRrule = it.getColumnIndex(CalendarContract.Events.RRULE)
                    val idxRdate = it.getColumnIndex(CalendarContract.Events.RDATE)
                    val idxExdate = it.getColumnIndex(CalendarContract.Events.EXDATE)
                    val idxTimezone = it.getColumnIndex(CalendarContract.Events.EVENT_TIMEZONE)
                    val idxOriginalId = it.getColumnIndex(CalendarContract.Events.ORIGINAL_ID)
                    val idxOriginalSyncId = it.getColumnIndex(CalendarContract.Events.ORIGINAL_SYNC_ID)
                    while (it.moveToNext()) {
                        val id = it.getLongOrNull(idxId) ?: continue
                        result[id] = EventRecord(
                            id = id,
                            calendarId = it.getLongOrNull(idxCalendarId),
                            syncId = it.getStringOrNull(idxSyncId),
                            deleted = it.getIntOrNull(idxDeleted),
                            status = it.getIntOrNull(idxStatus),
                            lastSynced = it.getIntOrNull(idxLastSynced),
                            dtstart = it.getLongOrNull(idxDtstart),
                            dtend = it.getLongOrNull(idxDtend),
                            lastDate = it.getLongOrNull(idxLastDate),
                            rrule = it.getStringOrNull(idxRrule),
                            rdate = it.getStringOrNull(idxRdate),
                            exdate = it.getStringOrNull(idxExdate),
                            eventTimezone = it.getStringOrNull(idxTimezone),
                            originalId = it.getLongOrNull(idxOriginalId),
                            originalSyncId = it.getStringOrNull(idxOriginalSyncId),
                        )
                    }
                }
            }
            result
        }.getOrNull()
    }

    private fun queryCanceledExceptions(queryStart: Long, queryEnd: Long): List<CanceledExceptionRecord> {
        val projection = arrayOf(
            CalendarContract.Events.CALENDAR_ID,
            CalendarContract.Events.ORIGINAL_ID,
            CalendarContract.Events.ORIGINAL_SYNC_ID,
            CalendarContract.Events.ORIGINAL_INSTANCE_TIME,
            CalendarContract.Events.ORIGINAL_ALL_DAY,
            CalendarContract.Events.ALL_DAY,
        )
        val selection = "${CalendarContract.Events.ORIGINAL_INSTANCE_TIME} >= ?" +
            " AND ${CalendarContract.Events.ORIGINAL_INSTANCE_TIME} <= ?" +
            " AND (${CalendarContract.Events.STATUS} = ${CalendarContract.Events.STATUS_CANCELED}" +
            " OR ${CalendarContract.Events.DELETED} = 1)"
        val selectionArgs = arrayOf(
            (queryStart - DAY_MS).toString(),
            (queryEnd + DAY_MS).toString(),
        )
        return runCatching {
            val cursor = context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null,
            ) ?: return emptyList()
            cursor.use {
                val idxCalendarId = it.getColumnIndex(CalendarContract.Events.CALENDAR_ID)
                val idxOriginalId = it.getColumnIndex(CalendarContract.Events.ORIGINAL_ID)
                val idxOriginalSyncId = it.getColumnIndex(CalendarContract.Events.ORIGINAL_SYNC_ID)
                val idxOriginalTime = it.getColumnIndex(CalendarContract.Events.ORIGINAL_INSTANCE_TIME)
                val idxOriginalAllDay = it.getColumnIndex(CalendarContract.Events.ORIGINAL_ALL_DAY)
                val idxAllDay = it.getColumnIndex(CalendarContract.Events.ALL_DAY)
                val list = ArrayList<CanceledExceptionRecord>()
                while (it.moveToNext()) {
                    val originalTime = it.getLongOrNull(idxOriginalTime) ?: continue
                    val originalId = it.getLongOrNull(idxOriginalId)
                    val originalSyncId = it.getStringOrNull(idxOriginalSyncId)
                    if (originalId == null && originalSyncId.isNullOrBlank()) continue
                    val origAllDayInt = it.getIntOrNull(idxOriginalAllDay)
                    val originalAllDay = if (origAllDayInt != null) {
                        origAllDayInt == 1
                    } else {
                        it.getIntOrNull(idxAllDay) == 1
                    }
                    list.add(
                        CanceledExceptionRecord(
                            calendarId = it.getLongOrNull(idxCalendarId),
                            originalId = originalId,
                            originalSyncId = originalSyncId,
                            originalInstanceTime = originalTime,
                            originalAllDay = originalAllDay,
                        )
                    )
                }
                list
            }
        }.getOrElse { emptyList() }
    }

    private fun queryMasterEvents(eventsById: Map<Long, EventRecord>): MasterLookup? {
        val byId = HashMap<Long, MasterState>()
        val byCalendarAndSyncId = HashMap<Pair<Long, String>, MasterState>()

        for (event in eventsById.values) {
            val state = MasterState(
                deleted = event.deleted,
                status = event.status,
                lastSynced = event.lastSynced,
            )
            byId[event.id] = state
            if (event.calendarId != null && !event.syncId.isNullOrBlank()) {
                byCalendarAndSyncId[event.calendarId to event.syncId] = state
            }
        }

        val missingIds = HashSet<Long>()
        val missingSyncIds = HashSet<String>()
        for (event in eventsById.values) {
            val origId = event.originalId
            val origSyncId = event.originalSyncId
            if (origId != null && origId !in byId) {
                missingIds.add(origId)
            }
            if (!origSyncId.isNullOrBlank()) {
                val calId = event.calendarId
                if (calId == null || (calId to origSyncId) !in byCalendarAndSyncId) {
                    missingSyncIds.add(origSyncId)
                }
            }
        }

        if (missingIds.isEmpty() && missingSyncIds.isEmpty()) {
            return MasterLookup(byId = byId, byCalendarAndSyncId = byCalendarAndSyncId)
        }

        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.CALENDAR_ID,
            CalendarContract.Events._SYNC_ID,
            CalendarContract.Events.DELETED,
            CalendarContract.Events.STATUS,
            CalendarContract.Events.LAST_SYNCED,
        )

        return runCatching {
            fun readIntoMaps(cursor: Cursor) {
                cursor.use {
                    val idxId = it.getColumnIndex(CalendarContract.Events._ID)
                    val idxCalendarId = it.getColumnIndex(CalendarContract.Events.CALENDAR_ID)
                    val idxSyncId = it.getColumnIndex(CalendarContract.Events._SYNC_ID)
                    val idxDeleted = it.getColumnIndex(CalendarContract.Events.DELETED)
                    val idxStatus = it.getColumnIndex(CalendarContract.Events.STATUS)
                    val idxLastSynced = it.getColumnIndex(CalendarContract.Events.LAST_SYNCED)
                    while (it.moveToNext()) {
                        val id = it.getLongOrNull(idxId) ?: continue
                        val calId = it.getLongOrNull(idxCalendarId)
                        val syncId = it.getStringOrNull(idxSyncId)
                        val state = MasterState(
                            deleted = it.getIntOrNull(idxDeleted),
                            status = it.getIntOrNull(idxStatus),
                            lastSynced = it.getIntOrNull(idxLastSynced),
                        )
                        byId[id] = state
                        if (calId != null && !syncId.isNullOrBlank()) {
                            byCalendarAndSyncId[calId to syncId] = state
                        }
                    }
                }
            }

            for (chunk in missingIds.toList().chunked(EVENT_ID_CHUNK_SIZE)) {
                val placeholders = chunk.joinToString(",") { "?" }
                val cursor = context.contentResolver.query(
                    CalendarContract.Events.CONTENT_URI,
                    projection,
                    "${CalendarContract.Events._ID} IN ($placeholders)",
                    Array(chunk.size) { i -> chunk[i].toString() },
                    null,
                ) ?: return null
                readIntoMaps(cursor)
            }

            for (chunk in missingSyncIds.toList().chunked(EVENT_ID_CHUNK_SIZE)) {
                val placeholders = chunk.joinToString(",") { "?" }
                val cursor = context.contentResolver.query(
                    CalendarContract.Events.CONTENT_URI,
                    projection,
                    "${CalendarContract.Events._SYNC_ID} IN ($placeholders)",
                    Array(chunk.size) { i -> chunk[i] },
                    null,
                ) ?: return null
                readIntoMaps(cursor)
            }

            MasterLookup(byId = byId, byCalendarAndSyncId = byCalendarAndSyncId)
        }.getOrNull()
    }

    private fun Cursor.getIntOrNull(columnIndex: Int): Int? =
        if (columnIndex >= 0 && !isNull(columnIndex)) getInt(columnIndex) else null

    private fun Cursor.getLongOrNull(columnIndex: Int): Long? =
        if (columnIndex >= 0 && !isNull(columnIndex)) getLong(columnIndex) else null

    private fun Cursor.getStringOrNull(columnIndex: Int): String? =
        if (columnIndex >= 0 && !isNull(columnIndex)) getString(columnIndex) else null

    internal data class RawInstanceRow(
        val instanceId: Long,
        val eventId: Long,
        val calendarId: Long?,
        val title: String,
        val rawBegin: Long,
        val rawEnd: Long,
        val allDay: Boolean,
        val color: Int?,
        val calName: String?,
    )

    internal data class EventRecord(
        val id: Long,
        val calendarId: Long?,
        val syncId: String?,
        val deleted: Int?,
        val status: Int?,
        val lastSynced: Int?,
        val dtstart: Long?,
        val dtend: Long?,
        val lastDate: Long?,
        val rrule: String?,
        val rdate: String?,
        val exdate: String?,
        val eventTimezone: String?,
        val originalId: Long?,
        val originalSyncId: String?,
    )

    internal data class CanceledExceptionRecord(
        val calendarId: Long?,
        val originalId: Long?,
        val originalSyncId: String?,
        val originalInstanceTime: Long,
        val originalAllDay: Boolean,
    )

    internal data class MasterState(
        val deleted: Int?,
        val status: Int?,
        val lastSynced: Int?,
    )

    internal data class MasterLookup(
        val byId: Map<Long, MasterState>,
        val byCalendarAndSyncId: Map<Pair<Long, String>, MasterState>,
    )

    companion object {
        private const val DAY_MS = 86_400_000L
        private const val DEFAULT_DAYS_BACK = 35L
        private const val DEFAULT_DAYS_AHEAD = 65L
        private const val EVENT_ID_CHUNK_SIZE = 400

        internal val INSTANCES_SELECTION = buildString {
            append("${CalendarContract.Instances.VISIBLE} = 1")
            append(" AND (${CalendarContract.Events.DELETED} IS NULL OR ${CalendarContract.Events.DELETED} = 0)")
            append(
                " AND (${CalendarContract.Instances.STATUS} IS NULL" +
                    " OR ${CalendarContract.Instances.STATUS} != ${CalendarContract.Events.STATUS_CANCELED})",
            )
            append(
                " AND (${CalendarContract.Instances.SELF_ATTENDEE_STATUS} IS NULL" +
                    " OR ${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED})",
            )
        }

        internal fun isActiveCalendar(
            visible: Int?,
            deleted: Int?,
            syncEvents: Int?,
        ): Boolean =
            visible == 1 &&
                (deleted == null || deleted == 0) &&
                (syncEvents == null || syncEvents != 0)

        internal fun isActiveCalendarInstance(
            deleted: Int?,
            status: Int?,
            selfAttendeeStatus: Int?,
        ): Boolean =
            (deleted == null || deleted == 0) &&
                status != CalendarContract.Events.STATUS_CANCELED &&
                selfAttendeeStatus != CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED

        internal fun isInstanceConsistentWithEvent(
            raw: RawInstanceRow,
            activeCalendarIds: Set<Long>?,
            eventsById: Map<Long, EventRecord>?,
            canceledExceptions: List<CanceledExceptionRecord>,
            masterLookup: MasterLookup?,
        ): Boolean {
            if (activeCalendarIds != null && raw.calendarId != null && raw.calendarId !in activeCalendarIds) {
                return false
            }

            if (eventsById != null) {
                val event = eventsById[raw.eventId] ?: return false
                if (activeCalendarIds != null && event.calendarId != null && event.calendarId !in activeCalendarIds) {
                    return false
                }
                if ((event.deleted != null && event.deleted != 0) ||
                    event.status == CalendarContract.Events.STATUS_CANCELED ||
                    (event.lastSynced != null && event.lastSynced != 0)
                ) {
                    return false
                }

                if (event.lastDate != null && event.lastDate > 0L) {
                    val tolerance = if (raw.allDay) DAY_MS else 0L
                    if (raw.rawBegin > event.lastDate + tolerance) {
                        return false
                    }
                }

                val untilUpperBound = parseRruleUntilUpperBoundMillis(
                    rrule = event.rrule,
                    eventTimezone = event.eventTimezone,
                    allDay = raw.allDay,
                )
                if (untilUpperBound != null && raw.rawBegin > untilUpperBound) {
                    return false
                }

                val isRecurring = !event.rrule.isNullOrBlank() || !event.rdate.isNullOrBlank()
                if (!isRecurring && event.dtstart != null) {
                    if (raw.allDay) {
                        if (abs(raw.rawBegin - event.dtstart) >= DAY_MS) return false
                    } else {
                        if (raw.rawBegin != event.dtstart) return false
                    }
                }

                if (matchesExdate(event.exdate, raw.rawBegin, raw.allDay, event.eventTimezone)) {
                    return false
                }

                if (isRecurring && canceledExceptions.isNotEmpty()) {
                    for (ex in canceledExceptions) {
                        val matchesMaster = (ex.originalId != null && ex.originalId == raw.eventId) ||
                            (
                                !ex.originalSyncId.isNullOrBlank() &&
                                    ex.originalSyncId == event.syncId &&
                                    (ex.calendarId == null || event.calendarId == null || ex.calendarId == event.calendarId)
                                )
                        if (!matchesMaster) continue
                        val timeMatches = if (raw.allDay || ex.originalAllDay) {
                            isSameUtcCalendarDay(ex.originalInstanceTime, raw.rawBegin)
                        } else {
                            ex.originalInstanceTime == raw.rawBegin
                        }
                        if (timeMatches) return false
                    }
                }

                if (masterLookup != null) {
                    if (event.originalId != null) {
                        val master = masterLookup.byId[event.originalId] ?: return false
                        if ((master.deleted != null && master.deleted != 0) ||
                            master.status == CalendarContract.Events.STATUS_CANCELED ||
                            (master.lastSynced != null && master.lastSynced != 0)
                        ) {
                            return false
                        }
                    } else if (!event.originalSyncId.isNullOrBlank() && event.calendarId != null) {
                        val master = masterLookup.byCalendarAndSyncId[event.calendarId to event.originalSyncId]
                        if (master != null &&
                            ((master.deleted != null && master.deleted != 0) ||
                                master.status == CalendarContract.Events.STATUS_CANCELED)
                        ) {
                            return false
                        }
                    }
                }
            }

            return true
        }

        internal fun parseRruleUntilUpperBoundMillis(
            rrule: String?,
            eventTimezone: String?,
            allDay: Boolean,
        ): Long? {
            if (rrule.isNullOrBlank()) return null
            val untilValue = rrule.split(';')
                .firstOrNull { it.startsWith("UNTIL=", ignoreCase = true) }
                ?.substringAfter('=')
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return null

            val allDayTolerance = if (allDay) DAY_MS else 0L
            return when {
                isUtcDateTimeToken(untilValue) -> {
                    parseDateTimeTokenMillis(untilValue.dropLast(1), UTC_TZ)
                        ?.let { it + allDayTolerance }
                }
                isFloatingDateTimeToken(untilValue) -> {
                    val tz = resolveValidTimeZone(eventTimezone)
                    if (tz != null) {
                        parseDateTimeTokenMillis(untilValue, tz)?.let { it + allDayTolerance }
                    } else {
                        parseDateTimeTokenMillis(untilValue, UTC_TZ)?.let { it + DAY_MS }
                    }
                }
                isDateOnlyToken(untilValue) -> {
                    parseDateOnlyEndOfDayUtcMillis(untilValue)?.let { it + DAY_MS }
                }
                else -> null
            }
        }

        internal fun matchesExdate(
            exdate: String?,
            rawBegin: Long,
            allDay: Boolean,
            eventTimezone: String?,
        ): Boolean {
            if (exdate.isNullOrBlank()) return false
            val utcRawCal = if (allDay) {
                Calendar.getInstance(UTC_TZ).apply { timeInMillis = rawBegin }
            } else {
                null
            }
            val eventTz = resolveValidTimeZone(eventTimezone)

            for (rawLine in exdate.split('\n', '\r')) {
                var line = rawLine.trim()
                if (line.isEmpty()) continue
                if (line.startsWith("EXDATE;", ignoreCase = true)) {
                    line = line.substring(7)
                } else if (line.startsWith("EXDATE:", ignoreCase = true)) {
                    line = line.substring(7)
                }

                var lineTz: TimeZone? = null
                var datesPart = line
                var skipLine = false

                val colonIndex = line.indexOf(':')
                if (colonIndex >= 0) {
                    val params = line.substring(0, colonIndex)
                    datesPart = line.substring(colonIndex + 1)
                    for (param in params.split(';')) {
                        if (param.startsWith("TZID=", ignoreCase = true)) {
                            lineTz = resolveValidTimeZone(param.substring(5))
                            if (lineTz == null) skipLine = true
                        }
                    }
                } else {
                    val semiIndex = line.indexOf(';')
                    if (semiIndex >= 0) {
                        val prefix = line.substring(0, semiIndex).trim()
                        val rest = line.substring(semiIndex + 1).trim()
                        val firstPrefixToken = prefix.substringBefore(',').trim()
                        if (!isAnyDateOrDateTimeToken(firstPrefixToken)) {
                            val tzId = if (prefix.startsWith("TZID=", ignoreCase = true)) {
                                prefix.substring(5)
                            } else {
                                prefix
                            }
                            lineTz = resolveValidTimeZone(tzId)
                            if (lineTz == null) skipLine = true
                            datesPart = rest
                        }
                    }
                }

                if (skipLine) continue

                for (rawToken in datesPart.split(',')) {
                    val token = rawToken.trim()
                    if (token.isEmpty()) continue
                    if (allDay && utcRawCal != null) {
                        val dateYmd = parseDateYmd(token) ?: continue
                        if (utcRawCal.get(Calendar.YEAR) == dateYmd.first &&
                            utcRawCal.get(Calendar.MONTH) == dateYmd.second &&
                            utcRawCal.get(Calendar.DAY_OF_MONTH) == dateYmd.third
                        ) {
                            return true
                        }
                    } else {
                        val tokenMillis = when {
                            isUtcDateTimeToken(token) ->
                                parseDateTimeTokenMillis(token.dropLast(1), UTC_TZ)
                            isFloatingDateTimeToken(token) -> {
                                val tz = lineTz ?: eventTz ?: continue
                                parseDateTimeTokenMillis(token, tz)
                            }
                            else -> null
                        } ?: continue
                        if (tokenMillis == rawBegin) {
                            return true
                        }
                    }
                }
            }
            return false
        }

        private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")

        private fun resolveValidTimeZone(rawId: String?): TimeZone? {
            val id = rawId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val tz = TimeZone.getTimeZone(id)
            val isExplicitGmtOrUtc = id.equals("GMT", ignoreCase = true) ||
                id.equals("UTC", ignoreCase = true) ||
                id.startsWith("GMT+", ignoreCase = true) ||
                id.startsWith("GMT-", ignoreCase = true) ||
                id.startsWith("UTC+", ignoreCase = true) ||
                id.startsWith("UTC-", ignoreCase = true)
            return if (isExplicitGmtOrUtc || !tz.id.equals("GMT", ignoreCase = true)) tz else null
        }

        private fun isSameUtcCalendarDay(firstMillis: Long, secondMillis: Long): Boolean {
            val c1 = Calendar.getInstance(UTC_TZ).apply { timeInMillis = firstMillis }
            val c2 = Calendar.getInstance(UTC_TZ).apply { timeInMillis = secondMillis }
            return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
        }

        private fun isDateOnlyToken(token: String): Boolean =
            token.length == 8 && token.all { it.isDigit() }

        private fun isFloatingDateTimeToken(token: String): Boolean =
            token.length == 15 &&
                token[8] == 'T' &&
                token.indices.all { it == 8 || token[it].isDigit() }

        private fun isUtcDateTimeToken(token: String): Boolean =
            token.length == 16 &&
                token[8] == 'T' &&
                (token[15] == 'Z' || token[15] == 'z') &&
                (0 until 15).all { it == 8 || token[it].isDigit() }

        private fun isAnyDateOrDateTimeToken(token: String): Boolean =
            isDateOnlyToken(token) || isFloatingDateTimeToken(token) || isUtcDateTimeToken(token)

        private fun parseDateYmd(token: String): Triple<Int, Int, Int>? {
            val datePart = when {
                isDateOnlyToken(token) -> token
                isFloatingDateTimeToken(token) || isUtcDateTimeToken(token) -> token.substring(0, 8)
                else -> return null
            }
            val year = datePart.substring(0, 4).toIntOrNull() ?: return null
            val month = datePart.substring(4, 6).toIntOrNull() ?: return null
            val day = datePart.substring(6, 8).toIntOrNull() ?: return null
            if (month !in 1..12 || day !in 1..31) return null
            return Triple(year, month - 1, day)
        }

        private fun parseDateOnlyEndOfDayUtcMillis(token: String): Long? {
            val (year, monthZero, day) = parseDateYmd(token) ?: return null
            return runCatching {
                Calendar.getInstance(UTC_TZ).apply {
                    isLenient = false
                    clear()
                    set(year, monthZero, day, 23, 59, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis
            }.getOrNull()
        }

        private fun parseDateTimeTokenMillis(dateTime15: String, timeZone: TimeZone): Long? {
            val year = dateTime15.substring(0, 4).toIntOrNull() ?: return null
            val month = dateTime15.substring(4, 6).toIntOrNull() ?: return null
            val day = dateTime15.substring(6, 8).toIntOrNull() ?: return null
            val hour = dateTime15.substring(9, 11).toIntOrNull() ?: return null
            val minute = dateTime15.substring(11, 13).toIntOrNull() ?: return null
            val second = dateTime15.substring(13, 15).toIntOrNull() ?: return null
            if (month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59 || second !in 0..60) {
                return null
            }
            return runCatching {
                Calendar.getInstance(timeZone).apply {
                    isLenient = false
                    clear()
                    set(year, month - 1, day, hour, minute, second.coerceAtMost(59))
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }.getOrNull()
        }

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
