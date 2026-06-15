package com.qianke.dialer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.qianke.dialer.data.DialRepository
import com.qianke.dialer.data.PhoneNumber

@Composable
fun HomeScreen(
    dialRepository: DialRepository,
    dialStatus: com.qianke.dialer.service.DialStatus,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onNavigateImport: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    val numbers by dialRepository.observeNumbers().collectAsState(initial = emptyList())
    val isRunning = dialStatus.state == com.qianke.dialer.service.DialRunState.RUNNING
    val isPaused = dialStatus.state == com.qianke.dialer.service.DialRunState.PAUSED
    val isActive = isRunning || isPaused

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("双卡轮拨", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("号码数量：${numbers.size}")
                Spacer(modifier = Modifier.height(8.dp))
                Text("当前 SIM：${if (dialStatus.currentSimIndex == 0) "SIM1" else "SIM2"}")
                Text("本轮已拨：${dialStatus.callsOnCurrentSim} / ${dialStatus.callsPerSim}")
                Text("累计外呼：${dialStatus.totalCallsMade}")
                if (dialStatus.currentNumber.isNotEmpty()) {
                    Text("当前号码：${dialStatus.currentNumber}")
                }
                if (dialStatus.currentName.isNotEmpty()) {
                    Text("联系人：${dialStatus.currentName}")
                }
                if (dialStatus.message.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(dialStatus.message, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isActive) {
                Button(
                    onClick = onStart,
                    enabled = numbers.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("开始轮拨")
                }
            } else {
                if (isPaused) {
                    Button(onClick = onResume, modifier = Modifier.weight(1f)) {
                        Text("继续")
                    }
                } else {
                    OutlinedButton(onClick = onPause, modifier = Modifier.weight(1f)) {
                        Text("暂停")
                    }
                }
                Button(onClick = onStop, modifier = Modifier.weight(1f)) {
                    Text("停止")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onNavigateImport, modifier = Modifier.weight(1f)) {
                Text("导入号码")
            }
            OutlinedButton(onClick = onNavigateSettings, modifier = Modifier.weight(1f)) {
                Text("设置")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("号码预览", style = MaterialTheme.typography.titleMedium)

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(numbers.take(50), key = { it.id }) { item ->
                NumberPreviewItem(item)
            }
            if (numbers.size > 50) {
                item {
                    Text("... 还有 ${numbers.size - 50} 条", modifier = Modifier.padding(8.dp))
                }
            }
        }
    }
}

@Composable
private fun NumberPreviewItem(item: PhoneNumber) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                if (item.name.isNotEmpty()) {
                    Text(item.name, style = MaterialTheme.typography.bodyLarge)
                }
                Text(item.number, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
