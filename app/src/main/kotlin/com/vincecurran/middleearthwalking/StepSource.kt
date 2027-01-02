package com.vincecurran.middleearthwalking

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId

/** Reads step totals from Health Connect, which merges the phone's own count with any watch or fitness app. */
class StepSource(private val context: Context) {
    val available: Boolean
        get() = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun hasPermission(): Boolean =
        client.permissionController.getGrantedPermissions().containsAll(PERMISSIONS)

    /** Whether this phone's Health Connect lets an app read steps while it is closed. */
    val backgroundPossible: Boolean
        get() = client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND) ==
            HealthConnectFeatures.FEATURE_STATUS_AVAILABLE

    suspend fun canReadInBackground(): Boolean =
        backgroundPossible && client.permissionController.getGrantedPermissions().containsAll(BACKGROUND_PERMISSIONS)

    /** Steps from [start] until [now]. */
    suspend fun stepsSince(start: Instant, now: Instant = Instant.now()): Long {
        if (!start.isBefore(now)) return 0
        val response = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(start, now),
            ),
        )
        return response[StepsRecord.COUNT_TOTAL] ?: 0
    }

    /** Steps on each day from [start] until [now], including days without any. The first day counts only from [start]. */
    suspend fun stepsByDay(start: Instant, now: Instant): List<DaySteps> {
        val zone = ZoneId.systemDefault()
        val first = start.atZone(zone).toLocalDate()
        val end = LocalDateTime.ofInstant(now, zone)
        // Whole days are read together, and from midnight, so the first day is read on its own.
        val second = first.plusDays(1)
        val counts = mutableMapOf(first to stepsSince(start, minOf(now, second.atStartOfDay(zone).toInstant())))
        if (second.atStartOfDay() < end) {
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(second.atStartOfDay(), end),
                    timeRangeSlicer = Period.ofDays(1),
                ),
            ).forEach { counts[it.startTime.toLocalDate()] = it.result[StepsRecord.COUNT_TOTAL] ?: 0 }
        }
        return generateSequence(first) { it.plusDays(1) }.takeWhile { it <= end.toLocalDate() }
            .map { DaySteps(it, counts[it] ?: 0) }.toList()
    }

    /** A reading for a journey that counts from [from]. */
    suspend fun latest(from: Instant): Latest {
        val now = Instant.ofEpochMilli(System.currentTimeMillis())
        val midnight = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        return Latest(from, stepsSince(from, now), stepsSince(midnight, now), now)
    }

    companion object {
        val PERMISSIONS = setOf(HealthPermission.getReadPermission(StepsRecord::class))
        val BACKGROUND_PERMISSIONS = PERMISSIONS + HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
    }
}
