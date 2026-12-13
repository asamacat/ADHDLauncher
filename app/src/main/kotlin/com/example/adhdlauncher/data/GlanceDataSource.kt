package com.example.adhdlauncher.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.util.Calendar

data class GlanceConfig(
    val envTriggersEnabled: Boolean = true,
    val calendarEnabled: Boolean = false,
    val countdownEnabled: Boolean = true,
    val overuseEnabled: Boolean = true,
    val transitionEnabled: Boolean = true,
    val calendarLookaheadMinutes: Int = 120,
    val countdownThresholdMinutes: Int = 30,
    val overuseThresholdMinutes: Int = 45,
    val homeWifiSsid: String = ""
)

data class GlanceUiState(
    val headline: GlanceHeadline,
    val chip: GlanceChip?,
    val nextEventStartMillis: Long? = null,
    val currentWifiSsid: String? = null,
    val isOnWifi: Boolean = false
)

class GlanceDataSource(private val context: Context) {

    fun build(
        config: GlanceConfig,
        candidates: GlanceAppCandidates,
        allApps: List<AppInfo>,
        nowMillis: Long = System.currentTimeMillis()
    ): GlanceUiState {
        val (batteryPercent, isCharging) = readBatteryStatus()
        val nextAlarmMillis = readNextAlarmTriggerMillis()
        val onWifi = isOnWifi()
        val currentSsid = if (config.envTriggersEnabled && config.homeWifiSsid.isNotBlank()) {
            readCurrentWifiSsid()
        } else {
            null
        }
        val isAway = if (!onWifi) {
            true
        } else if (config.homeWifiSsid.isNotBlank() && !currentSsid.isNullOrBlank()) {
            !currentSsid.equals(config.homeWifiSsid.trim(), ignoreCase = true)
        } else {
            false
        }
        val audioConnected = if (config.envTriggersEnabled) isAudioOutputConnected() else false
        val nextEvent = if (config.calendarEnabled) {
            readNextCalendarEvent(nowMillis, config.calendarLookaheadMinutes)
        } else {
            null
        }
        val overuse = if (config.overuseEnabled) {
            readTopOveruseAppToday(nowMillis, allApps)
        } else {
            null
        }

        val inputs = GlanceInputs(
            nowMillis = nowMillis,
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            nextAlarmTriggerMillis = nextAlarmMillis,
            nextEventTitle = nextEvent?.first,
            nextEventStartMillis = nextEvent?.second,
            isAwayFromHome = isAway,
            isAudioOutputConnected = audioConnected,
            overuseTopAppLabel = overuse?.first,
            overuseMinutesToday = overuse?.second ?: 0,
            envTriggersEnabled = config.envTriggersEnabled,
            calendarEnabled = config.calendarEnabled,
            countdownEnabled = config.countdownEnabled,
            overuseEnabled = config.overuseEnabled,
            transitionEnabled = config.transitionEnabled,
            calendarLookaheadMinutes = config.calendarLookaheadMinutes,
            countdownThresholdMinutes = config.countdownThresholdMinutes,
            overuseThresholdMinutes = config.overuseThresholdMinutes
        )

        return GlanceUiState(
            headline = GlanceEngine.selectHeadline(inputs),
            chip = GlanceEngine.selectChip(inputs, candidates),
            nextEventStartMillis = nextEvent?.second,
            currentWifiSsid = currentSsid,
            isOnWifi = onWifi
        )
    }

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun readCurrentWifiSsid(): String? {
        if (!hasFineLocationPermission()) return null
        return try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                ?: return null
            val raw = wifiManager.connectionInfo?.ssid ?: return null
            val cleaned = raw.removeSurrounding("\"").trim()
            if (cleaned.isEmpty() || cleaned.equals("<unknown ssid>", ignoreCase = true)) {
                null
            } else {
                cleaned
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isOnWifi(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } catch (_: Exception) {
            false
        }
    }

    private fun readBatteryStatus(): Pair<Int?, Boolean> {
        return try {
            val statusIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?: return null to false
            val level = statusIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = statusIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val pct = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else null
            val status = statusIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            pct to charging
        } catch (_: Exception) {
            null to false
        }
    }

    private fun readNextAlarmTriggerMillis(): Long? {
        return try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
            am.nextAlarmClock?.triggerTime
        } catch (_: Exception) {
            null
        }
    }

    private fun isAudioOutputConnected(): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            devices.any { info ->
                when (info.type) {
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_USB_HEADSET,
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
                    else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        info.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                    } else {
                        false
                    }
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun readNextCalendarEvent(nowMillis: Long, lookaheadMinutes: Int): Pair<String, Long>? {
        if (!hasCalendarPermission()) return null
        return try {
            val endMillis = nowMillis + lookaheadMinutes.coerceIn(15, 480) * 60_000L
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, nowMillis)
            ContentUris.appendId(builder, endMillis)
            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN
            )
            val selection = "${CalendarContract.Instances.ALL_DAY} = 0 AND ${CalendarContract.Instances.BEGIN} >= ?"
            val selectionArgs = arrayOf(nowMillis.toString())
            val sortOrder = "${CalendarContract.Instances.BEGIN} ASC"
            context.contentResolver.query(builder.build(), projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                while (cursor.moveToNext()) {
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx)?.trim() else null
                    val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else 0L
                    if (!title.isNullOrBlank() && begin >= nowMillis) {
                        return title to begin
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun readTopOveruseAppToday(nowMillis: Long, allApps: List<AppInfo>): Pair<String, Int>? {
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return null
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfDay = cal.timeInMillis
            val candidateLabels = allApps
                .asSequence()
                .filter { !it.isHidden && it.category in OVERUSE_TARGET_CATEGORIES }
                .associate { it.packageName to it.label }
            if (candidateLabels.isEmpty()) return null

            val usageEvents = usm.queryEvents(startOfDay, nowMillis) ?: return null
            val samples = mutableListOf<UsageEventSample>()
            val event = UsageEvents.Event()
            val isQPlus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg !in candidateLabels) continue

                val isStart = if (isQPlus) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
                val isEnd = if (isQPlus) {
                    event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                        event.eventType == UsageEvents.Event.ACTIVITY_STOPPED
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
                }

                if (isStart) {
                    samples.add(UsageEventSample(pkg, isForegroundStart = true, timestampMillis = event.timeStamp))
                } else if (isEnd) {
                    samples.add(UsageEventSample(pkg, isForegroundStart = false, timestampMillis = event.timeStamp))
                }
            }

            val minutesMap = GlanceEngine.computeForegroundMinutesByPackage(samples, startOfDay, nowMillis)
            val topEntry = minutesMap.maxByOrNull { it.value } ?: return null
            val label = candidateLabels[topEntry.key] ?: return null
            if (topEntry.value > 0) label to topEntry.value else null
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private val OVERUSE_TARGET_CATEGORIES = setOf(
            AppCategory.MEDIA,
            AppCategory.GAMES,
            AppCategory.COMMUNICATION,
            AppCategory.INTERNET
        )
    }
}
