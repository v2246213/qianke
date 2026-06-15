package com.qianke.dialer

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.qianke.dialer.service.CallRotationService
import com.qianke.dialer.ui.DisclaimerDialog
import com.qianke.dialer.ui.DialPadSheet
import com.qianke.dialer.ui.HomeScreen
import com.qianke.dialer.ui.ImportScreen
import com.qianke.dialer.ui.RequestDialPermissions
import com.qianke.dialer.ui.SettingsScreen
import com.qianke.dialer.ui.hasAllDialPermissions
import com.qianke.dialer.dial.CallController
import com.qianke.dialer.sim.SimManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as DialerApp
        val dialUri = intent?.data
        val initialDialNumber = if (dialUri?.scheme == "tel") {
            dialUri.schemeSpecificPart.orEmpty()
        } else {
            ""
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    val dialStatus by CallRotationService.status.collectAsState()
                    val scope = rememberCoroutineScope()

                    var showDisclaimer by remember {
                        mutableStateOf(!app.settingsRepository.getSettings().disclaimerAccepted)
                    }
                    var showDialPad by remember {
                        mutableStateOf(initialDialNumber.isNotEmpty())
                    }
                    var dialNumber by remember { mutableStateOf(initialDialNumber) }

                    RequestDialPermissions()

                    if (showDialPad && !showDisclaimer) {
                        DialPadSheet(
                            initialNumber = dialNumber,
                            onDial = { number ->
                                if (hasAllDialPermissions(this@MainActivity)) {
                                    val simManager = SimManager(this@MainActivity)
                                    val handle = simManager.getPhoneAccountForSlot(0)
                                    CallController(this@MainActivity).dial(number, handle)
                                } else {
                                    Toast.makeText(this@MainActivity, "请先授予拨号权限", Toast.LENGTH_SHORT).show()
                                }
                                showDialPad = false
                            }
                        )
                    }

                    if (showDisclaimer) {
                        DisclaimerDialog(
                            onAccept = {
                                app.settingsRepository.acceptDisclaimer()
                                showDisclaimer = false
                            },
                            onDismiss = { finish() }
                        )
                    }

                    if (!showDisclaimer && !showDialPad) {
                        NavHost(
                        navController = navController,
                        startDestination = "home"
                    ) {
                        composable("home") {
                            HomeScreen(
                                dialRepository = app.dialRepository,
                                dialStatus = dialStatus,
                                onStart = {
                                    if (!hasAllDialPermissions(this@MainActivity)) {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "请先授予拨号相关权限",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        return@HomeScreen
                                    }
                                    scope.launch {
                                        val numbers = app.dialRepository.getAllNumbers()
                                        if (numbers.isEmpty()) {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "请先导入号码",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@launch
                                        }
                                        val settings = app.settingsRepository.getSettings()
                                        CallRotationService.start(
                                            this@MainActivity,
                                            numbers,
                                            settings
                                        )
                                    }
                                },
                                onPause = { CallRotationService.pause(this@MainActivity) },
                                onResume = { CallRotationService.resume(this@MainActivity) },
                                onStop = { CallRotationService.stop(this@MainActivity) },
                                onNavigateImport = { navController.navigate("import") },
                                onNavigateSettings = { navController.navigate("settings") }
                            )
                        }
                        composable("import") {
                            ImportScreen(
                                dialRepository = app.dialRepository,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                settingsRepository = app.settingsRepository,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}
