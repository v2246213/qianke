package com.qianke.dialer.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.qianke.dialer.data.DialSettings
import com.qianke.dialer.data.SettingsRepository
import com.qianke.dialer.sim.SimManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val simManager = remember { SimManager(context) }
    val sims = remember { simManager.getActiveSims() }

    var settings by remember { mutableStateOf(settingsRepository.getSettings()) }
    var callsPerSimText by remember { mutableStateOf(settings.callsPerSim.toString()) }
    var dialIntervalText by remember { mutableStateOf(settings.dialIntervalSec.toString()) }
    var minGapText by remember { mutableStateOf(settings.minGapSec.toString()) }

    var sim1Expanded by remember { mutableStateOf(false) }
    var sim2Expanded by remember { mutableStateOf(false) }

    fun saveSettings(updated: DialSettings) {
        settings = updated
        settingsRepository.saveSettings(updated)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = callsPerSimText,
                onValueChange = { callsPerSimText = it.filter { c -> c.isDigit() } },
                label = { Text("每卡拨号次数 N") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = dialIntervalText,
                onValueChange = { dialIntervalText = it.filter { c -> c.isDigit() } },
                label = { Text("拨号间隔（秒）") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = minGapText,
                onValueChange = { minGapText = it.filter { c -> c.isDigit() } },
                label = { Text("SIM 切换间隔（秒）") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(24.dp))
            Text("SIM 卡映射", style = MaterialTheme.typography.titleMedium)
            Text(
                "若自动识别不准，可手动指定每张卡对应的 subscriptionId",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (sims.isEmpty()) {
                Text("未检测到 SIM 卡", color = MaterialTheme.colorScheme.error)
            } else {
                sims.forEach { sim ->
                    Text("检测到：${sim.displayName} (${sim.carrierName}) · subId=${sim.subscriptionId}")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SimDropdown(
                label = "SIM1 对应卡",
                sims = sims,
                selectedSubId = settings.sim1SubscriptionId,
                expanded = sim1Expanded,
                onExpandedChange = { sim1Expanded = it },
                onSelected = { subId ->
                    saveSettings(settings.copy(sim1SubscriptionId = subId))
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SimDropdown(
                label = "SIM2 对应卡",
                sims = sims,
                selectedSubId = settings.sim2SubscriptionId,
                expanded = sim2Expanded,
                onExpandedChange = { sim2Expanded = it },
                onSelected = { subId ->
                    saveSettings(settings.copy(sim2SubscriptionId = subId))
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
            Text("兼容性", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { requestDefaultDialerRole(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("设为默认拨号器（提升挂断成功率）")
            }
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { openBatteryOptimizationSettings(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("关闭电池优化")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val updated = settings.copy(
                        callsPerSim = callsPerSimText.toIntOrNull()?.coerceAtLeast(1) ?: 10,
                        dialIntervalSec = dialIntervalText.toIntOrNull()?.coerceAtLeast(1) ?: 3,
                        minGapSec = minGapText.toIntOrNull()?.coerceAtLeast(0) ?: 1
                    )
                    callsPerSimText = updated.callsPerSim.toString()
                    dialIntervalText = updated.dialIntervalSec.toString()
                    minGapText = updated.minGapSec.toString()
                    saveSettings(updated)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存并返回")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimDropdown(
    label: String,
    sims: List<com.qianke.dialer.sim.SimInfo>,
    selectedSubId: Int,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelected: (Int) -> Unit
) {
    val selectedLabel = when {
        selectedSubId == -1 -> "自动（按卡槽顺序）"
        else -> sims.firstOrNull { it.subscriptionId == selectedSubId }?.let {
            "${it.displayName} (subId=${it.subscriptionId})"
        } ?: "subId=$selectedSubId"
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            DropdownMenuItem(
                text = { Text("自动（按卡槽顺序）") },
                onClick = {
                    onSelected(-1)
                    onExpandedChange(false)
                }
            )
            sims.forEach { sim ->
                DropdownMenuItem(
                    text = { Text("${sim.displayName} · ${sim.carrierName} · subId=${sim.subscriptionId}") },
                    onClick = {
                        onSelected(sim.subscriptionId)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}
