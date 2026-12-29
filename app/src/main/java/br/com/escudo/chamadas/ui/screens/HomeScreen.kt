package br.com.escudo.chamadas.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.escudo.chamadas.data.BlockedCallEntry
import br.com.escudo.chamadas.data.EscudoConfig
import br.com.escudo.chamadas.data.EvaluationResult
import br.com.escudo.chamadas.ui.components.*
import br.com.escudo.chamadas.ui.theme.ShieldAmber
import br.com.escudo.chamadas.ui.theme.ShieldEmerald
import br.com.escudo.chamadas.ui.theme.ShieldRed
import br.com.escudo.chamadas.ui.theme.ShieldTeal
import br.com.escudo.chamadas.ui.theme.ShieldTealLight

@Composable
fun HomeScreen(
    config: EscudoConfig,
    history: List<BlockedCallEntry>,
    hasScreeningRole: Boolean,
    hasContactsPermission: Boolean,
    hasNotificationPermission: Boolean,
    onUpdateConfig: ((EscudoConfig) -> EscudoConfig) -> Unit,
    onRequestScreeningRole: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenRulesTab: () -> Unit,
    onOpenHistoryTab: () -> Unit,
    onSimulateBlock: (EvaluationResult) -> Unit
) {
    val haptics = LocalEscudoHaptics.current
    var showTestDialog by remember { mutableStateOf(false) }

    val blockedToday = remember(history) { history.count { isToday(it.timestamp) } }
    val activeRulesCount = remember(config) {
        config.blockedDdds.size +
            config.blockedDdis.size +
            config.blockedPrefixes.size +
            (if (config.blockUnknown) 1 else 0) +
            (if (config.blockPrivateNumbers) 1 else 0) +
            (if (config.blockAllInternational) 1 else 0) +
            (if (config.block0303) 1 else 0) +
            (if (config.block0800And4004) 1 else 0) +
            (if (config.blockShortNumbers) 1 else 0)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "CallZero",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Escudo inteligente contra spam",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalIconButton(onClick = { haptics?.tap(); showTestDialog = true }) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = "Testar número")
                }
            }
        }

        // Hero Shield Card
        item {
            val isReady = config.protectionEnabled && hasScreeningRole
            val startColor by animateColorAsState(
                targetValue = when {
                    !config.protectionEnabled -> Color(0xFF475569)
                    !hasScreeningRole -> Color(0xFFB45309)
                    else -> ShieldTeal
                },
                label = "heroStart"
            )
            val endColor by animateColorAsState(
                targetValue = when {
                    !config.protectionEnabled -> Color(0xFF334155)
                    !hasScreeningRole -> Color(0xFFD97706)
                    else -> ShieldTealLight
                },
                label = "heroEnd"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(startColor, endColor)))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    !config.protectionEnabled -> Icons.Rounded.GppMaybe
                                    !hasScreeningRole -> Icons.Rounded.Shield
                                    else -> Icons.Rounded.GppGood
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    !config.protectionEnabled -> "Proteção Pausada"
                                    !hasScreeningRole -> "Ativação Pendente"
                                    else -> "Proteção Ativa"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    !config.protectionEnabled -> "As chamadas não estão sendo filtradas."
                                    !hasScreeningRole -> "Defina o CallZero como filtro padrão."
                                    else -> "$activeRulesCount regras monitorando chamadas."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Switch(
                            checked = config.protectionEnabled,
                            onCheckedChange = { enabled ->
                                haptics?.confirm()
                                onUpdateConfig { it.copy(protectionEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ShieldTeal,
                                checkedTrackColor = Color.White,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.25f)
                            )
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { haptics?.tap(); showTestDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.20f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Testar número")
                        }
                        Button(
                            onClick = {
                                haptics?.tap()
                                if (!isReady && !hasScreeningRole) onRequestScreeningRole()
                                else onOpenRulesTab()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = startColor
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (!hasScreeningRole) Icons.Rounded.Security else Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (!hasScreeningRole) "Ativar agora" else "Regras")
                        }
                    }
                }
            }
        }

        // Permissions / Setup Checklist (only shown when something is missing)
        if (!hasScreeningRole || !hasContactsPermission || !hasNotificationPermission) {
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Checklist, contentDescription = null, tint = ShieldAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("Configuração recomendada", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))

                    PermissionCheckRow(
                        title = "App padrão de filtro de chamadas",
                        subtitle = "Necessário para bloquear chamadas automaticamente",
                        granted = hasScreeningRole,
                        onClick = onRequestScreeningRole
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    PermissionCheckRow(
                        title = "Acesso aos contatos",
                        subtitle = "Impede o bloqueio de pessoas salvas na agenda",
                        granted = hasContactsPermission,
                        onClick = onRequestPermissions
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    PermissionCheckRow(
                        title = "Notificações discretas",
                        subtitle = "Aviso leve quando uma chamada é bloqueada",
                        granted = hasNotificationPermission,
                        onClick = onRequestPermissions
                    )
                }
            }
        }

        // Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    label = "Bloqueadas hoje",
                    value = blockedToday.toString(),
                    icon = Icons.Rounded.Today,
                    tint = ShieldRed,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Total bloqueadas",
                    value = history.size.toString(),
                    icon = Icons.Rounded.Block,
                    tint = ShieldTeal,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    label = "DDDs bloqueados",
                    value = config.blockedDdds.size.toString(),
                    icon = Icons.Rounded.LocationOn,
                    tint = Color(0xFF7C3AED),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Lista Branca",
                    value = config.whitelist.size.toString(),
                    icon = Icons.Rounded.Verified,
                    tint = ShieldEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Filters
        item {
            SectionHeader(
                title = "Filtros rápidos",
                subtitle = "Ative ou desative com um toque"
            )
        }
        item {
            SectionCard {
                SwitchSettingRow(
                    icon = Icons.Rounded.PersonOff,
                    title = "Bloquear desconhecidos",
                    subtitle = if (config.protectContactsAlways)
                        "Contatos salvos continuam passando normalmente."
                    else
                        "Bloqueia qualquer número fora da agenda.",
                    checked = config.blockUnknown,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(blockUnknown = v) } },
                    iconTint = ShieldRed
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.Public,
                    title = "Bloquear internacionais",
                    subtitle = "Bloqueia chamadas vindas de fora do Brasil (+55).",
                    checked = config.blockAllInternational,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(blockAllInternational = v) } },
                    iconTint = Color(0xFF2563EB)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Bloquear número privado",
                    subtitle = "Rejeita chamadas ocultas, restritas ou sem ID.",
                    checked = config.blockPrivateNumbers,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(blockPrivateNumbers = v) } },
                    iconTint = Color(0xFF7C3AED)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.SupportAgent,
                    title = "Bloquear 0303 (Telemarketing)",
                    subtitle = "Rejeita números identificados como telemarketing ativo.",
                    checked = config.block0303,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(block0303 = v) } },
                    iconTint = ShieldAmber
                )
            }
        }

        // Recent Blocked Calls
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Últimos bloqueios", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (history.isNotEmpty()) {
                    TextButton(onClick = onOpenHistoryTab) {
                        Text("Ver todos")
                    }
                }
            }
        }

        item {
            SectionCard {
                if (history.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ShieldEmerald.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ShieldEmerald)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Nenhuma chamada bloqueada ainda", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Quando uma chamada for bloqueada, ela aparecerá aqui.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    history.take(3).forEachIndexed { idx, entry ->
                        if (idx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ShieldRed.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CallEnd, contentDescription = null, tint = ShieldRed, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.number, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    entry.reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                formatTimestampPtBr(entry.timestamp).substringAfter("às "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTestDialog) {
        TestCallDialog(
            config = config,
            onDismiss = { showTestDialog = false },
            onSimulateBlock = onSimulateBlock
        )
    }
}

@Composable
private fun PermissionCheckRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !granted, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = if (granted) ShieldEmerald else ShieldAmber,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!granted) {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    "Ativar",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
