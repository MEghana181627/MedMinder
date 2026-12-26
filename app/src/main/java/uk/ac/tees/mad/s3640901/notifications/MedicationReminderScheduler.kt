package uk.ac.tees.mad.s3640901.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import uk.ac.tees.mad.s3640901.data.MedicationEntity

object MedicationReminderScheduler {

    const val ACTION_EARLY_REMINDER =
        "uk.ac.tees.mad.s3640901.action.EARLY_REMINDER"

    const val ACTION_DOSE_DUE =
        "uk.ac.tees.mad.s3640901.action.DOSE_DUE"

    const val ACTION_MISSED_CHECK =
        "uk.ac.tees.mad.s3640901.action.MISSED_CHECK"

    const val EXTRA_MEDICATION_ID =
        "extra_medication_id"

    const val EXTRA_MEDICATION_NAME =
        "extra_medication_name"

    const val EXTRA_SCHEDULED_AT =
        "extra_scheduled_at"

    private const val ONE_HOUR_MILLIS =
        60L * 60L * 1000L

    fun scheduleForMedication(
        context: Context,
        medication: MedicationEntity,
        afterMillis: Long = System.currentTimeMillis()
    ) {
        if (!medication.isActive) {
            return
        }

        val nextDose =
            MedicationScheduleCalculator.nextDoseTime(
                medication = medication,
                afterMillis = afterMillis
            ) ?: return

        scheduleDose(
            context = context,
            medication = medication,
            scheduledAt = nextDose,
            nowMillis = afterMillis
        )
    }

    fun scheduleNextForMedication(
        context: Context,
        medication: MedicationEntity,
        afterMillis: Long
    ) {
        scheduleForMedication(
            context = context,
            medication = medication,
            afterMillis = afterMillis
        )
    }

    fun rescheduleAll(
        context: Context,
        medications: List<MedicationEntity>
    ) {
        medications
            .filter { it.isActive }
            .forEach { medication ->
                scheduleForMedication(
                    context = context,
                    medication = medication
                )
            }
    }

    fun cancelAllForMedication(
        context: Context,
        medication: MedicationEntity
    ) {
        val alarmManager =
            context.getSystemService(
                AlarmManager::class.java
            ) ?: return

        listOf(
            ACTION_EARLY_REMINDER,
            ACTION_DOSE_DUE,
            ACTION_MISSED_CHECK
        ).forEach { action ->
            alarmManager.cancel(
                createPendingIntent(
                    context = context,
                    medication = medication,
                    scheduledAt = 0L,
                    action = action
                )
            )
        }
    }

    fun cancelForMedication(
        context: Context,
        medication: MedicationEntity,
        scheduledAt: Long
    ) {
        cancelAllForMedication(
            context = context,
            medication = medication
        )
    }

    private fun scheduleDose(
        context: Context,
        medication: MedicationEntity,
        scheduledAt: Long,
        nowMillis: Long
    ) {
        val earlyReminderTime =
            scheduledAt - ONE_HOUR_MILLIS

        if (earlyReminderTime > nowMillis) {
            scheduleAlarm(
                context = context,
                triggerAtMillis = earlyReminderTime,
                pendingIntent = createPendingIntent(
                    context = context,
                    medication = medication,
                    scheduledAt = scheduledAt,
                    action = ACTION_EARLY_REMINDER
                )
            )
        }

        if (scheduledAt > nowMillis) {
            scheduleAlarm(
                context = context,
                triggerAtMillis = scheduledAt,
                pendingIntent = createPendingIntent(
                    context = context,
                    medication = medication,
                    scheduledAt = scheduledAt,
                    action = ACTION_DOSE_DUE
                )
            )
        }

        val missedCheckTime =
            scheduledAt + ONE_HOUR_MILLIS

        if (missedCheckTime > nowMillis) {
            scheduleAlarm(
                context = context,
                triggerAtMillis = missedCheckTime,
                pendingIntent = createPendingIntent(
                    context = context,
                    medication = medication,
                    scheduledAt = scheduledAt,
                    action = ACTION_MISSED_CHECK
                )
            )
        }
    }

    private fun scheduleAlarm(
        context: Context,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val alarmManager =
            context.getSystemService(
                AlarmManager::class.java
            ) ?: return

        val canUseExactAlarm =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    canUseExactAlarm -> {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }

            else -> {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    private fun createPendingIntent(
        context: Context,
        medication: MedicationEntity,
        scheduledAt: Long,
        action: String
    ): PendingIntent {
        val intent = Intent(
            context,
            MedicationReminderReceiver::class.java
        ).apply {
            this.action = action

            putExtra(
                EXTRA_MEDICATION_ID,
                medication.id
            )

            putExtra(
                EXTRA_MEDICATION_NAME,
                medication.name
            )

            putExtra(
                EXTRA_SCHEDULED_AT,
                scheduledAt
            )
        }

        return PendingIntent.getBroadcast(
            context,
            requestCode(
                medicationId = medication.id,
                action = action
            ),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCode(
        medicationId: Long,
        action: String
    ): Int {
        return "${medicationId}_$action"
            .hashCode()
            .and(0xFFFF)
    }
}