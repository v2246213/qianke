package com.qianke.dialer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.qianke.dialer.MainActivity
import com.qianke.dialer.R
import com.qianke.dialer.data.DialSettings
import com.qianke.dialer.data.PhoneNumber
import com.qianke.dialer.dial.CallController
import com.qianke.dialer.sim.SimManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CallRotationService : Service() {

    private val serviceJob = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + serviceJob)
    private var dialJob: Job? = null

    private lateinit var callController: CallController
    private lateinit var simManager: SimManager

    override fun onCreate() {
        super.onCreate()
        callController = CallController(this)
        simManager = SimManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val numbers = intent.getParcelableArrayListExtraCompat<PhoneNumberParcelable>(EXTRA_NUMBERS)
                    ?.map { it.toPhoneNumber() }.orEmpty()
                val settings = intent.getParcelableExtraCompat<DialSettingsParcelable>(EXTRA_SETTINGS)
                    ?.toDialSettings() ?: DialSettings()
                startRotation(numbers, settings)
            }
            ACTION_PAUSE -> pauseRotation()
            ACTION_RESUME -> resumeRotation()
            ACTION_STOP -> stopRotation()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        dialJob?.cancel()
        scope.cancel()
        _status.value = DialStatus(state = DialRunState.IDLE)
        super.onDestroy()
    }

    private fun startRotation(numbers: List<PhoneNumber>, settings: DialSettings) {
        if (numbers.isEmpty()) {
            updateStatus(DialStatus(state = DialRunState.IDLE, message = "号码列表为空"))
            stopSelf()
            return
        }

        if (!simManager.hasDualSim()) {
            updateStatus(DialStatus(state = DialRunState.IDLE, message = "未检测到双卡，请插入两张 SIM 卡"))
            stopSelf()
            return
        }

        cachedNumbers = numbers
        cachedSettings = settings
        isPaused = false
        shouldStop = false

        startForeground(NOTIFICATION_ID, buildNotification(DialStatus(
            state = DialRunState.RUNNING,
            callsPerSim = settings.callsPerSim,
            message = "准备开始轮拨..."
        )))

        dialJob?.cancel()
        dialJob = scope.launch {
            runRotationLoop(numbers, settings)
        }
    }

    private suspend fun runRotationLoop(numbers: List<PhoneNumber>, settings: DialSettings) {
        var currentSimIndex = 0
        var callsOnCurrentSim = 0
        var numberIndex = 0
        var totalCallsMade = 0

        updateStatus(
            DialStatus(
                state = DialRunState.RUNNING,
                currentSimIndex = currentSimIndex,
                callsOnCurrentSim = callsOnCurrentSim,
                callsPerSim = settings.callsPerSim,
                totalCallsMade = totalCallsMade,
                message = "轮拨已开始"
            )
        )

        while (scope.isActive && !shouldStop) {
            while (isPaused && scope.isActive && !shouldStop) {
                updateStatus(
                    _status.value.copy(state = DialRunState.PAUSED, message = "已暂停")
                )
                delay(500)
            }

            if (shouldStop) break

            val entry = numbers[numberIndex % numbers.size]
            val phoneAccount = simManager.getPhoneAccountForSlot(
                currentSimIndex,
                settings.sim1SubscriptionId,
                settings.sim2SubscriptionId
            )

            if (phoneAccount == null) {
                updateStatus(
                    _status.value.copy(
                        state = DialRunState.IDLE,
                        message = "SIM${currentSimIndex + 1} 映射失败，请检查设置"
                    )
                )
                break
            }

            updateStatus(
                DialStatus(
                    state = DialRunState.RUNNING,
                    currentSimIndex = currentSimIndex,
                    callsOnCurrentSim = callsOnCurrentSim,
                    callsPerSim = settings.callsPerSim,
                    totalCallsMade = totalCallsMade,
                    currentNumber = entry.number,
                    currentName = entry.name,
                    message = "正在拨号..."
                )
            )

            callController.dial(entry.number, phoneAccount)
            delay(settings.dialIntervalSec * 1000L)
            callController.hangUp()
            callController.awaitIdle()

            callsOnCurrentSim++
            totalCallsMade++
            numberIndex++

            if (callsOnCurrentSim >= settings.callsPerSim) {
                currentSimIndex = if (currentSimIndex == 0) 1 else 0
                callsOnCurrentSim = 0
                updateStatus(
                    _status.value.copy(
                        currentSimIndex = currentSimIndex,
                        callsOnCurrentSim = callsOnCurrentSim,
                        totalCallsMade = totalCallsMade,
                        message = "已切换到 SIM${currentSimIndex + 1}"
                    )
                )
            }

            updateStatus(
                _status.value.copy(
                    callsOnCurrentSim = callsOnCurrentSim,
                    totalCallsMade = totalCallsMade,
                    message = "等待下一轮..."
                )
            )

            delay(settings.minGapSec * 1000L)
        }

        shouldStop = false
        isPaused = false
        updateStatus(DialStatus(state = DialRunState.IDLE, totalCallsMade = totalCallsMade, message = "轮拨已停止"))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun pauseRotation() {
        isPaused = true
    }

    private fun resumeRotation() {
        isPaused = false
        updateStatus(_status.value.copy(state = DialRunState.RUNNING, message = "继续轮拨"))
    }

    private fun stopRotation() {
        shouldStop = true
        isPaused = false
        dialJob?.cancel()
        updateStatus(_status.value.copy(state = DialRunState.STOPPING, message = "正在停止..."))
    }

    private fun updateStatus(status: DialStatus) {
        _status.value = status
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(status))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(status: DialStatus): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, CallRotationService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val text = when (status.state) {
            DialRunState.IDLE -> status.message.ifEmpty { "空闲" }
            else -> getString(
                R.string.notification_text,
                status.currentSimIndex + 1,
                status.callsOnCurrentSim,
                status.callsPerSim,
                status.currentNumber.ifEmpty { status.message }
            )
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(text)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "停止", stopIntent)
            .setOngoing(status.state == DialRunState.RUNNING || status.state == DialRunState.PAUSED)
            .build()
    }

    companion object {
        const val ACTION_START = "com.qianke.dialer.START"
        const val ACTION_PAUSE = "com.qianke.dialer.PAUSE"
        const val ACTION_RESUME = "com.qianke.dialer.RESUME"
        const val ACTION_STOP = "com.qianke.dialer.STOP"
        const val EXTRA_NUMBERS = "extra_numbers"
        const val EXTRA_SETTINGS = "extra_settings"

        private const val CHANNEL_ID = "call_rotation"
        private const val NOTIFICATION_ID = 1001

        private val _status = MutableStateFlow(DialStatus())
        val status: StateFlow<DialStatus> = _status.asStateFlow()

        @Volatile
        private var shouldStop = false

        @Volatile
        private var isPaused = false

        private var cachedNumbers: List<PhoneNumber> = emptyList()
        private var cachedSettings: DialSettings = DialSettings()

        fun start(context: Context, numbers: List<PhoneNumber>, settings: DialSettings) {
            val intent = Intent(context, CallRotationService::class.java).apply {
                action = ACTION_START
                putParcelableArrayListExtra(
                    EXTRA_NUMBERS,
                    ArrayList(numbers.map { PhoneNumberParcelable.from(it) })
                )
                putExtra(EXTRA_SETTINGS, DialSettingsParcelable.from(settings))
            }
            context.startForegroundService(intent)
        }

        fun pause(context: Context) {
            context.startService(
                Intent(context, CallRotationService::class.java).setAction(ACTION_PAUSE)
            )
        }

        fun resume(context: Context) {
            context.startService(
                Intent(context, CallRotationService::class.java).setAction(ACTION_RESUME)
            )
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, CallRotationService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
