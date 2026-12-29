package br.com.escudo.chamadas.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import br.com.escudo.chamadas.data.BlockAction
import br.com.escudo.chamadas.data.EscudoConfig
import br.com.escudo.chamadas.data.ThemeMode
import br.com.escudo.chamadas.ui.components.SectionCard
import br.com.escudo.chamadas.ui.components.SectionHeader
import br.com.escudo.chamadas.ui.components.SwitchSettingRow
import br.com.escudo.chamadas.ui.theme.ShieldAmber
import br.com.escudo.chamadas.ui.theme.ShieldEmerald
import br.com.escudo.chamadas.ui.theme.ShieldRed

@Composable
fun SettingsScreen(
    config: EscudoConfig,
    hasScreeningRole: Boolean,
    onUpdateConfig: ((EscudoConfig) -> EscudoConfig) -> Unit,
    onRequestScreeningRole: () -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Result<Unit>,
    onResetAll: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showImportDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Ajustes", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Configurações avançadas de bloqueio e sistema",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (statusMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text(statusMessage.orEmpty(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { statusMessage = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Contacts & Safety
        item { SectionHeader("Contatos e segurança") }
        item {
            SectionCard {
                SwitchSettingRow(
                    icon = Icons.Rounded.Contacts,
                    title = "Sempre proteger contatos",
                    subtitle = "Nunca bloqueia pessoas salvas na sua agenda, mesmo se o DDD estiver bloqueado.",
                    checked = config.protectContactsAlways,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(protectContactsAlways = v) } },
                    iconTint = ShieldEmerald
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.Repeat,
                    title = "Permitir chamadas repetidas",
                    subtitle = "Libera se o mesmo número ligar ${config.repeatedCallCount}× em ${config.repeatedCallWindowMinutes} min (urgências).",
                    checked = config.allowRepeatedCalls,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(allowRepeatedCalls = v) } },
                    iconTint = ShieldAmber
                )
                if (config.allowRepeatedCalls) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tentativas: ${config.repeatedCallCount}×", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(105.dp))
                        Slider(
                            value = config.repeatedCallCount.toFloat(),
                            onValueChange = { v -> onUpdateConfig { it.copy(repeatedCallCount = v.toInt()) } },
                            valueRange = 2f..5f,
                            steps = 2,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Janela: ${config.repeatedCallWindowMinutes} min", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(105.dp))
                        Slider(
                            value = config.repeatedCallWindowMinutes.toFloat(),
                            onValueChange = { v -> onUpdateConfig { it.copy(repeatedCallWindowMinutes = v.toInt()) } },
                            valueRange = 1f..10f,
                            steps = 8,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Behavior on Block
        item { SectionHeader("Comportamento ao bloquear") }
        item {
            SectionCard {
                BlockAction.entries.forEachIndexed { idx, action ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateConfig { it.copy(blockAction = action) } }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = config.blockAction == action,
                            onClick = { onUpdateConfig { it.copy(blockAction = action) } }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(action.label, style = MaterialTheme.typography.titleSmall)
                            Text(action.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notificação do CallZero",
                    subtitle = "Mostra um aviso discreto quando uma chamada for bloqueada.",
                    checked = config.showEscudoNotification,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(showEscudoNotification = v) } }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.NotificationsOff,
                    title = "Ocultar chamada perdida nativa",
                    subtitle = "Suprime a notificação padrão de chamada perdida do Android.",
                    checked = config.skipSystemNotification,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(skipSystemNotification = v) } }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.SpeakerNotesOff,
                    title = "Ocultar do registro do sistema",
                    subtitle = "Mantém o bloqueio apenas dentro do histórico do CallZero.",
                    checked = config.skipSystemCallLog,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(skipSystemCallLog = v) } }
                )
            }
        }

        // Schedule / Quiet Hours
        item { SectionHeader("Agendamento (Horário silencioso)") }
        item {
            SectionCard {
                val startStr = "%02d:%02d".format(config.scheduleStartHour, config.scheduleStartMinute)
                val endStr = "%02d:%02d".format(config.scheduleEndHour, config.scheduleEndMinute)
                SwitchSettingRow(
                    icon = Icons.Rounded.Bedtime,
                    title = "Bloquear desconhecidos à noite",
                    subtitle = "Das $startStr às $endStr, apenas contatos e Lista Branca tocam.",
                    checked = config.scheduleEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(scheduleEnabled = v) } }
                )
                if (config.scheduleEnabled) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Início: $startStr", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(105.dp))
                        Slider(
                            value = config.scheduleStartHour.toFloat(),
                            onValueChange = { v -> onUpdateConfig { it.copy(scheduleStartHour = v.toInt()) } },
                            valueRange = 0f..23f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Fim: $endStr", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(105.dp))
                        Slider(
                            value = config.scheduleEndHour.toFloat(),
                            onValueChange = { v -> onUpdateConfig { it.copy(scheduleEndHour = v.toInt()) } },
                            valueRange = 0f..23f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Appearance & Feedback
        item { SectionHeader("Aparência e toque") }
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val haptics = br.com.escudo.chamadas.ui.components.LocalEscudoHaptics.current
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.themeMode == mode,
                            onClick = {
                                haptics?.tap()
                                onUpdateConfig { it.copy(themeMode = mode) }
                            },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Vibração ao tocar",
                    subtitle = "Vibração tátil suave ao clicar em botões, abas e chaves.",
                    checked = config.hapticFeedbackEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(hapticFeedbackEnabled = v) } }
                )
            }
        }

        // System & Backup
        item { SectionHeader("Sistema e backup") }
        item {
            SectionCard {
                SettingsActionRow(
                    icon = Icons.Rounded.Security,
                    title = "Papel de Filtro de Chamadas",
                    subtitle = if (hasScreeningRole) "CallZero está ativo como filtro padrão" else "Toque para definir como padrão",
                    onClick = onRequestScreeningRole
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Rounded.Upload,
                    title = "Exportar backup (JSON)",
                    subtitle = "Copia e compartilha todas as suas regras",
                    onClick = {
                        val json = onExportJson()
                        clipboard.setText(AnnotatedString(json))
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Backup CallZero")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(share, "Exportar regras do CallZero"))
                        statusMessage = "Backup copiado para a área de transferência."
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Rounded.Download,
                    title = "Importar backup (JSON)",
                    subtitle = "Restaure suas regras colando um backup salvo",
                    onClick = { showImportDialog = true }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "Restaurar padrões",
                    subtitle = "Apaga todas as regras e o histórico local",
                    iconTint = ShieldRed,
                    onClick = { showResetDialog = true }
                )
            }
        }

        // About & Credits
        item { SectionHeader("Sobre e créditos") }
        item {
            val haptics = br.com.escudo.chamadas.ui.components.LocalEscudoHaptics.current
            var easterEggTaps by remember { mutableIntStateOf(0) }
            var showEasterEgg by remember { mutableStateOf(false) }

            SectionCard(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        easterEggTaps++
                        if (easterEggTaps >= 7) {
                            easterEggTaps = 0
                            haptics?.confirm()
                            showEasterEgg = true
                        } else {
                            haptics?.tap()
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CallZero • v1.0.0", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Criado por Pedro Berbis Freire",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "100% offline • Seus contatos nunca saem do aparelho",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (showEasterEgg) {
                AlertDialog(
                    onDismissRequest = { showEasterEgg = false },
                    icon = {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    title = { Text("Créditos Secretos") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Desenvolvido em parceria com Google Anti Gravity.",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                "CallZero • Idealizado por Pedro Berbis Freire • Kotlin, Jetpack Compose & Material 3.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { haptics?.tap(); showEasterEgg = false }) {
                            Text("Legal!")
                        }
                    }
                )
            }
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Importar backup JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Cole o JSON aqui") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val res = onImportJson(jsonInput)
                    statusMessage = if (res.isSuccess) "Backup restaurado com sucesso!" else "JSON inválido. Verifique o conteúdo."
                    showImportDialog = false
                }) {
                    Text("Importar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = ShieldRed) },
            title = { Text("Restaurar configurações?") },
            text = { Text("Todas as regras de DDD, DDI, prefixos, Lista Branca e histórico serão apagados.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        statusMessage = "Configurações restauradas para o padrão."
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShieldRed)
                ) {
                    Text("Restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    val haptics = br.com.escudo.chamadas.ui.components.LocalEscudoHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { haptics?.tap(); onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
