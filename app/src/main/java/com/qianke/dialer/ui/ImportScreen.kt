package com.qianke.dialer.ui

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.qianke.dialer.data.DialRepository
import com.qianke.dialer.importing.ContactImporter
import com.qianke.dialer.importing.CsvImporter
import com.qianke.dialer.importing.XlsxImporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    dialRepository: DialRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val numbers by dialRepository.observeNumbers().collectAsState(initial = emptyList())

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val imported = CsvImporter.import(context, uri)
            if (imported.isEmpty()) {
                Toast.makeText(context, "未解析到有效号码", Toast.LENGTH_SHORT).show()
            } else {
                dialRepository.importNumbers(imported)
                Toast.makeText(context, "已导入 ${imported.size} 条", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val xlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val imported = XlsxImporter.import(context, uri)
            if (imported.isEmpty()) {
                Toast.makeText(context, "未解析到有效号码", Toast.LENGTH_SHORT).show()
            } else {
                dialRepository.importNumbers(imported)
                Toast.makeText(context, "已导入 ${imported.size} 条", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val contactPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val imported = ContactImporter.importAll(context)
                if (imported.isEmpty()) {
                    Toast.makeText(context, "通讯录无可用号码", Toast.LENGTH_SHORT).show()
                } else {
                    dialRepository.importNumbers(imported)
                    Toast.makeText(context, "已导入 ${imported.size} 条", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("导入号码") },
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
        ) {
            Text("当前共 ${numbers.size} 条号码", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { csvLauncher.launch(arrayOf("text/*", "text/csv", "application/csv", "*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("从 CSV 导入")
            }
            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    xlsxLauncher.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/vnd.ms-excel",
                            "*/*"
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("从 Excel (.xlsx) 导入")
            }
            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("从通讯录导入")
            }
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    scope.launch {
                        dialRepository.clearAll()
                        Toast.makeText(context, "已清空号码列表", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("清空全部号码")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("格式说明", style = MaterialTheme.typography.titleSmall)
            Text(
                "CSV/Excel 支持表头：姓名、号码（或 name、phone）。无表头时默认第一列为号码、第二列为姓名。",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(numbers, key = { it.id }) { item ->
                    Text(
                        text = if (item.name.isNotEmpty()) "${item.name} · ${item.number}" else item.number,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
