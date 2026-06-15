package com.qianke.dialer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun DisclaimerDialog(
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    var checked by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("使用声明") },
        text = {
            Column {
                Text(
                    "本应用仅供合法场景使用（如企业内部测试、已获授权的客户回访）。\n\n" +
                        "批量外呼可能违反运营商规定及《反电信网络诈骗法》等相关法规。继续使用即表示您已了解相关风险，并承诺仅用于合法用途。",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(checked = checked, onCheckedChange = { checked = it })
                    Text("我已阅读并同意上述声明", modifier = Modifier.padding(start = 4.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = onAccept, enabled = checked) {
                Text("同意并继续")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("退出")
            }
        }
    )
}
