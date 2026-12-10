package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.provider.CalendarContract
import com.example.core.DateTimeUtils
import com.example.core.SimpleDateKey
import com.example.data.local.dao.CalendarEventDao
import com.example.data.local.entity.CalendarEventEntity
import com.example.system.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CalendarRepository(
    private val context: Context,
    private val eventDao: CalendarEventDao
) {
    val allEvents: Flow<List<CalendarEventEntity>> = eventDao.observeAllEvents()

    suspend fun saveEvent(event: CalendarEventEntity): Long {
        val id = if (event.id == 0L) {
            eventDao.insertEvent(event)
        } else {
            eventDao.updateEvent(event)
            event.id
        }
        val saved = event.copy(id = id)
        if (saved.reminderMinutesBefore >= 0) {
            ReminderScheduler.scheduleEventReminder(context, saved)
        } else {
            ReminderScheduler.cancelEventReminder(context, saved.id)
        }
        return id
    }

    suspend fun deleteEvent(event: CalendarEventEntity) {
        ReminderScheduler.cancelEventReminder(context, event.id)
        eventDao.deleteEvent(event)
    }

    @SuppressLint("Range")
    suspend fun importDeviceGoogleCalendarEvents(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val windowStart = now - 7L * 24 * 60 * 60 * 1000
            val windowEnd = now + 60L * 24 * 60 * 60 * 1000

            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DESCRIPTION,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.ALL_DAY
            )
            val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ? AND ${CalendarContract.Events.DELETED} = 0"
            val selectionArgs = arrayOf(windowStart.toString(), windowEnd.toString())

            val imported = mutableListOf<CalendarEventEntity>()
            val timeFmt = SimpleDateFormat("HH:mm", Locale.US)

            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext() && imported.size < 100) {
                    val title = cursor.getString(cursor.getColumnIndex(CalendarContract.Events.TITLE))
                        ?.takeIf { it.isNotBlank() } ?: continue
                    val desc = cursor.getString(cursor.getColumnIndex(CalendarContract.Events.DESCRIPTION)).orEmpty()
                    val dtStart = cursor.getLong(cursor.getColumnIndex(CalendarContract.Events.DTSTART))
                    val dtEnd = cursor.getLong(cursor.getColumnIndex(CalendarContract.Events.DTEND))
                    val allDay = cursor.getInt(cursor.getColumnIndex(CalendarContract.Events.ALL_DAY)) == 1

                    val dayKey = SimpleDateKey.fromMillis(dtStart)
                    val startStr = if (allDay) "00:00" else timeFmt.format(Date(dtStart))
                    val endStr = if (allDay) "23:59" else if (dtEnd > dtStart) timeFmt.format(Date(dtEnd)) else startStr

                    imported += CalendarEventEntity(
                        title = title,
                        description = desc.take(200),
                        dateMillis = dayKey.toEpochDayStartMillis(),
                        startTime = startStr,
                        endTime = endStr,
                        reminderMinutesBefore = -1,
                        colorHex = 0xFF10B981L,
                        source = "ANDROID_CALENDAR"
                    )
                }
            }

            eventDao.deleteBySource("ANDROID_CALENDAR")
            if (imported.isNotEmpty()) {
                eventDao.insertAll(imported)
            }
            imported.size
        }
    }

    fun getEventsForDay(events: List<CalendarEventEntity>, day: SimpleDateKey): List<CalendarEventEntity> {
        return events.filter { SimpleDateKey.fromMillis(it.dateMillis) == day }
            .sortedBy { it.startTime }
    }

    fun getUpcomingEvents(events: List<CalendarEventEntity>, limit: Int = 5): List<CalendarEventEntity> {
        val todayStart = SimpleDateKey.today().toEpochDayStartMillis()
        return events.filter {
            DateTimeUtils.parseTimeToMillisOnDate(it.dateMillis, it.endTime) >= todayStart
        }.sortedWith(compareBy({ it.dateMillis }, { it.startTime })).take(limit)
    }
}
