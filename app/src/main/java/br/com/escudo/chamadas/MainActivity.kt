package br.com.escudo.chamadas

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import br.com.escudo.chamadas.data.BlockedCallEntry
import br.com.escudo.chamadas.ui.components.LocalEscudoHaptics
import br.com.escudo.chamadas.ui.components.rememberEscudoHaptics
import br.com.escudo.chamadas.ui.screens.HistoryScreen
import br.com.escudo.chamadas.ui.screens.HomeScreen
import br.com.escudo.chamadas.ui.screens.RulesScreen
import br.com.escudo.chamadas.ui.screens.SettingsScreen
import br.com.escudo.chamadas.ui.theme.EscudoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialTab = intent?.getIntExtra("open_tab", 0) ?: 0
        val app = application as EscudoApp

        setContent {
            val config by app.prefs.config.collectAsState()
            val history by app.prefs.history.collectAsState()
            val haptics = rememberEscudoHaptics(enabled = config.hapticFeedbackEnabled)

            EscudoTheme(themeMode = config.themeMode) {
                CompositionLocalProvider(LocalEscudoHaptics provides haptics) {
                    EscudoMainScaffold(
                        app = app,
                        initialTab = initialTab,
                        config = config,
                        history = history
                    )
                }
            }
        }
    }
}

@Composable
private fun EscudoMainScaffold(
    app: EscudoApp,
    initialTab: Int,
    config: br.com.escudo.chamadas.data.EscudoConfig,
    history: List<BlockedCallEntry>
) {
    val context = LocalContext.current
    val haptics = LocalEscudoHaptics.current
    var currentTab by remember { mutableIntStateOf(initialTab) }
    var permissionRefreshKey by remember { mutableIntStateOf(0) }

    val hasScreeningRole = remember(permissionRefreshKey) { checkCallScreeningRole(context) }
    val hasContactsPermission = remember(permissionRefreshKey) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }
    val hasNotificationPermission = remember(permissionRefreshKey) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        permissionRefreshKey++
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionRefreshKey++
    }

    fun requestScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                val intent = rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                roleLauncher.launch(intent)
                return
            }
        }
        try {
            roleLauncher.launch(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        } catch (_: Exception) {
            // Fallback silently if device has no default apps screen
        }
    }

    fun requestPermissions() {
        val list = buildList {
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_CALL_LOG)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(list.toTypedArray())
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { haptics?.tap(); currentTab = 0 },
                    icon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
                    label = { Text("Início") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { haptics?.tap(); currentTab = 1 },
                    icon = { Icon(Icons.Rounded.FilterList, contentDescription = null) },
                    label = { Text("Regras") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { haptics?.tap(); currentTab = 2 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (history.isNotEmpty()) {
                                    Badge { Text(history.size.coerceAtMost(99).toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null)
                        }
                    },
                    label = { Text("Histórico") }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { haptics?.tap(); currentTab = 3 },
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                    label = { Text("Ajustes") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            Crossfade(targetState = currentTab, label = "tabTransition") { tab ->
                when (tab) {
                    0 -> HomeScreen(
                        config = config,
                        history = history,
                        hasScreeningRole = hasScreeningRole,
                        hasContactsPermission = hasContactsPermission,
                        hasNotificationPermission = hasNotificationPermission,
                        onUpdateConfig = { app.prefs.updateConfig(it) },
                        onRequestScreeningRole = ::requestScreeningRole,
                        onRequestPermissions = ::requestPermissions,
                        onOpenRulesTab = { currentTab = 1 },
                        onOpenHistoryTab = { currentTab = 2 },
                        onSimulateBlock = { res ->
                            app.prefs.addBlockedCall(
                                BlockedCallEntry(
                                    number = res.formattedNumber,
                                    reason = res.reason,
                                    category = res.category,
                                    action = config.blockAction,
                                    isSimulated = true
                                )
                            )
                            currentTab = 2
                        }
                    )
                    1 -> RulesScreen(
                        config = config,
                        onUpdateConfig = { app.prefs.updateConfig(it) }
                    )
                    2 -> HistoryScreen(
                        history = history,
                        onAllowNumber = { num ->
                            val clean = num.filter { it.isDigit() || it == '+' }
                            if (clean.isNotEmpty()) {
                                app.prefs.updateConfig { it.copy(whitelist = it.whitelist + clean) }
                            }
                        },
                        onRemoveEntry = { app.prefs.removeHistoryEntry(it) },
                        onClearAll = { app.prefs.clearHistory() }
                    )
                    3 -> SettingsScreen(
                        config = config,
                        hasScreeningRole = hasScreeningRole,
                        onUpdateConfig = { app.prefs.updateConfig(it) },
                        onRequestScreeningRole = ::requestScreeningRole,
                        onExportJson = { app.prefs.exportConfigJson() },
                        onImportJson = { app.prefs.importConfigJson(it) },
                        onResetAll = { app.prefs.resetAll() }
                    )
                }
            }
        }
    }
}

private fun checkCallScreeningRole(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val rm = context.getSystemService(RoleManager::class.java)
        return rm?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
    }
    return false
}
