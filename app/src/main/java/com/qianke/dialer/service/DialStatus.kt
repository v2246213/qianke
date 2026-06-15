package com.qianke.dialer.service

enum class DialRunState {
    IDLE,
    RUNNING,
    PAUSED,
    STOPPING
}

data class DialStatus(
    val state: DialRunState = DialRunState.IDLE,
    val currentSimIndex: Int = 0,
    val callsOnCurrentSim: Int = 0,
    val callsPerSim: Int = 10,
    val totalCallsMade: Int = 0,
    val currentNumber: String = "",
    val currentName: String = "",
    val message: String = ""
)
