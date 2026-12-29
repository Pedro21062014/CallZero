package br.com.escudo.chamadas.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import br.com.escudo.chamadas.data.BlockedCallEntry
import br.com.escudo.chamadas.data.RuleCategory
import br.com.escudo.chamadas.ui.components.CategoryBadge
import br.com.escudo.chamadas.ui.components.formatTimestampPtBr
import br.com.escudo.chamadas.ui.components.isToday
import br.com.escudo.chamadas.ui.theme.ShieldEmerald
import br.com.escudo.chamadas.ui.theme.ShieldRed

@Composable
fun HistoryScreen(
    history: List<BlockedCallEntry>,
    onAllowNumber: (String) -> Unit,
    onRemoveEntry: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptics = br.com.escudo.chamadas.ui.components.LocalEscudoHaptics.current
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Todas") }
    var showClearDialog by remember { mutableStateOf(false) }

    val filters = listOf("Todas", "Hoje", "DDD", "Internacional", "Desconhecidos", "Privados", "Prefixos")

    val filtered = remember(history, search, selectedFilter) {
        val q = search.trim().lowercase()
        history.filter { entry ->
            val filterOk = when (selectedFilter) {
                "Hoje" -> isToday(entry.timestamp)
                "DDD" -> entry.category == RuleCategory.DDD
                "Internacional" -> entry.category == RuleCategory.INTERNATIONAL || entry.category == RuleCategory.DDI
                "Desconhecidos" -> entry.category == RuleCategory.UNKNOWN || entry.category == RuleCategory.SCHEDULE
                "Privados" -> entry.category == RuleCategory.PRIVATE
                "Prefixos" -> entry.category == RuleCategory.PREFIX || entry.category == RuleCategory.SHORT_NUMBER
                else -> true
            }
            val searchOk = q.isEmpty() ||
                entry.number.lowercase().contains(q) ||
                entry.reason.lowercase().contains(q)
            filterOk && searchOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Histórico", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${history.size} chamada(s) bloqueada(s)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (history.isNotEmpty()) {
                IconButton(onClick = { haptics?.tap(); showClearDialog = true }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Limpar histórico", tint = ShieldRed)
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar número ou motivo") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { haptics?.tap(); search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(
                        selected = selectedFilter == f,
                        onClick = { haptics?.tap(); selectedFilter = f },
                        label = { Text(f) }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(ShieldEmerald.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            tint = ShieldEmerald,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        if (history.isEmpty()) "Sem chamadas bloqueadas" else "Nenhum resultado",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (history.isEmpty())
                            "O registro completo das chamadas interceptadas aparecerá aqui."
                        else
                            "Tente mudar o filtro ou o termo de busca.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ShieldRed.copy(alpha = 0.10f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.CallEnd, contentDescription = null, tint = ShieldRed, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.number, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        formatTimestampPtBr(entry.timestamp) + if (entry.isSimulated) " • Teste" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                CategoryBadge(category = entry.category, isBlocked = true)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                entry.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (entry.category != RuleCategory.PRIVATE) {
                                    AssistChip(
                                        onClick = { onAllowNumber(entry.number) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp), tint = ShieldEmerald)
                                        },
                                        label = { Text("Permitir", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    AssistChip(
                                        onClick = { clipboard.setText(AnnotatedString(entry.number)) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Copiar", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = { onRemoveEntry(entry.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = ShieldRed) },
            title = { Text("Limpar todo o histórico?") },
            text = { Text("Todos os registros de chamadas bloqueadas serão removidos. Suas regras continuarão salvas.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShieldRed)
                ) {
                    Text("Limpar tudo")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
