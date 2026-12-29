package br.com.escudo.chamadas.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.escudo.chamadas.data.BrazilDddInfo
import br.com.escudo.chamadas.data.EscudoCatalog
import br.com.escudo.chamadas.data.EscudoConfig
import br.com.escudo.chamadas.ui.components.SectionCard
import br.com.escudo.chamadas.ui.components.SwitchSettingRow
import br.com.escudo.chamadas.ui.theme.ShieldEmerald
import br.com.escudo.chamadas.ui.theme.ShieldRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(
    config: EscudoConfig,
    onUpdateConfig: ((EscudoConfig) -> EscudoConfig) -> Unit
) {
    val haptics = br.com.escudo.chamadas.ui.components.LocalEscudoHaptics.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("DDDs", "Países", "Prefixos", "Permitidos")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)) {
            Text("Regras", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Personalize DDDs, países, prefixos e exceções",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { haptics?.tap(); selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        label = {
                            Text(
                                label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> DddRulesTab(config = config, onUpdateConfig = onUpdateConfig)
            1 -> CountryRulesTab(config = config, onUpdateConfig = onUpdateConfig)
            2 -> PrefixRulesTab(config = config, onUpdateConfig = onUpdateConfig)
            3 -> WhitelistTab(config = config, onUpdateConfig = onUpdateConfig)
        }
    }
}

@Composable
private fun DddRulesTab(
    config: EscudoConfig,
    onUpdateConfig: ((EscudoConfig) -> EscudoConfig) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("Todas") }
    var customDdd by remember { mutableStateOf("") }

    val regions = remember { listOf("Todas") + EscudoCatalog.regions }
    val filteredDdds = remember(search, selectedRegion) {
        val q = search.trim().lowercase()
        EscudoCatalog.brazilDdds.filter { info ->
            val regionOk = selectedRegion == "Todas" || info.region == selectedRegion
            val queryOk = q.isEmpty() ||
                info.ddd.contains(q) ||
                info.state.lowercase().contains(q) ||
                info.cityHint.lowercase().contains(q) ||
                info.region.lowercase().contains(q)
            regionOk && queryOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar DDD, estado ou cidade (ex: 11, RJ, Recife)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(regions) { reg ->
                    FilterChip(
                        selected = selectedRegion == reg,
                        onClick = { selectedRegion = reg },
                        label = { Text(reg) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${config.blockedDdds.size} DDD(s) bloqueado(s)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        val toAdd = filteredDdds.map { it.ddd }.toSet()
                        onUpdateConfig { it.copy(blockedDdds = it.blockedDdds + toAdd) }
                    }
                ) {
                    Text("Bloquear visíveis")
                }
                if (config.blockedDdds.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            onUpdateConfig { it.copy(blockedDdds = emptySet()) }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = ShieldRed)
                    ) {
                        Text("Limpar")
                    }
                }
            }
        }

        item {
            SectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customDdd,
                        onValueChange = { if (it.length <= 2) customDdd = it.filter(Char::isDigit) },
                        label = { Text("Outro DDD (2 dígitos)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            if (customDdd.length == 2) {
                                onUpdateConfig { it.copy(blockedDdds = it.blockedDdds + customDdd) }
                                customDdd = ""
                            }
                        },
                        enabled = customDdd.length == 2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Adicionar")
                    }
                }
            }
        }

        items(filteredDdds, key = { it.ddd }) { info ->
            val isBlocked = info.ddd in config.blockedDdds
            DddRowCard(
                info = info,
                isBlocked = isBlocked,
                onToggle = {
                    onUpdateConfig { c ->
                        val next = if (isBlocked) c.blockedDdds - info.ddd else c.blockedDdds + info.ddd
                        c.copy(blockedDdds = next)
                    }
                }
            )
        }
    }
}

@Composable
private fun DddRowCard(
    info: BrazilDddInfo,
    isBlocked: Boolean,
    onToggle: () -> Unit
) {
    val haptics = br.com.escudo.chamadas.ui.components.LocalEscudoHaptics.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { haptics?.tap(); onToggle() },
        shape = RoundedCornerShape(16.dp),
        color = if (isBlocked) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isBlocked) ShieldRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isBlocked) ShieldRed else MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = info.ddd,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isBlocked) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("${info.state} • ${info.region}", style = MaterialTheme.typography.titleSmall)
                Text(info.cityHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = if (isBlocked) Icons.Rounded.Block else Icons.Rounded.AddCircleOutline,
                contentDescription = null,
                tint = if (isBlocked) ShieldRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CountryRulesTab(
    config: EscudoConfig,
    onUpdateConfig: ((EscudoConfig) -> EscudoConfig) -> Unit
) {
    var customDdi by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                SwitchSettingRow(
                    icon = Icons.Rounded.PublicOff,
                    title = "Bloquear todos os países",
                    subtitle = "Bloqueia automaticamente qualquer chamada internacional (fora do Brasil +55).",
                    checked = config.blockAllInternational,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(blockAllInternational = v) } },
                    iconTint = ShieldRed
                )
            }
        }

        item {
            SectionCard {
                Text("Adicionar DDI específico", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customDdi,
                        onValueChange = { if (it.length <= 4) customDdi = it.filter(Char::isDigit) },
                        label = { Text("Código do país") },
                        prefix = { Text("+") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            if (customDdi.isNotEmpty() && customDdi != "55") {
                                onUpdateConfig { it.copy(blockedDdis = it.blockedDdis + customDdi) }
                                customDdi = ""
                            }
                        },
                        enabled = customDdi.isNotEmpty() && customDdi != "55",
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Bloquear")
                    }
                }
            }
        }

        // Custom DDIs not in the preset list
        val customAdded = config.blockedDdis.filter { ddi ->
            EscudoCatalog.commonCountries.none { it.ddi == ddi }
        }
        if (customAdded.isNotEmpty()) {
            item {
                SectionCard {
                    Text("DDIs personalizados bloqueados", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(customAdded) { ddi ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    onUpdateConfig { it.copy(blockedDdis = it.blockedDdis - ddi) }
                                },
                                label = { Text("+$ddi") },
                                trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remover", modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Ou escolha países específicos (${config.blockedDdis.size} bloqueados)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        items(EscudoCatalog.commonCountries, key = { it.ddi }) { country ->
            val isBlocked = country.ddi in config.blockedDdis
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onUpdateConfig { c ->
                            val next = if (isBlocked) c.blockedDdis - country.ddi else c.blockedDdis + country.ddi
                            c.copy(blockedDdis = next)
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                color = if (isBlocked) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isBlocked) ShieldRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(country.flag, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(country.name, style = MaterialTheme.typography.titleSmall)
                        Text("DDI +${country.ddi}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Checkbox(
                        checked = isBlocked,
                        onCheckedChange = {
                            onUpdateConfig { c ->
                                val next = if (isBlocked) c.blockedDdis - country.ddi else c.blockedDdis + country.ddi
                                c.copy(blockedDdis = next)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PrefixRulesTab(
    config: EscudoConfig,
    onUpdateConfig: ((EscudoConfig) -> EscudoConfig) -> Unit
) {
    var input by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                SwitchSettingRow(
                    icon = Icons.Rounded.SupportAgent,
                    title = "Bloquear prefixo 0303",
                    subtitle = "Telemarketing ativo regulamentado pela Anatel.",
                    checked = config.block0303,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(block0303 = v) } }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.Business,
                    title = "Bloquear 0800, 4004, 3003",
                    subtitle = "Bloqueia centrais comerciais e cobranças automáticas.",
                    checked = config.block0800And4004,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(block0800And4004 = v) } }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchSettingRow(
                    icon = Icons.Rounded.ShortText,
                    title = "Bloquear números curtos",
                    subtitle = "Rejeita números com até ${config.shortNumberMaxDigits} dígitos (exceto emergência).",
                    checked = config.blockShortNumbers,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(blockShortNumbers = v) } }
                )
            }
        }

        item {
            SectionCard {
                Text("Adicionar prefixo, número ou curinga", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Exemplos: 0303, 11999, 11987654321 ou 1198* (com asterisco).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("Prefixo ou número") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            val clean = input.trim()
                            if (clean.isNotEmpty()) {
                                onUpdateConfig { it.copy(blockedPrefixes = it.blockedPrefixes + clean) }
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Adicionar")
                    }
                }
            }
        }

        if (config.blockedPrefixes.isEmpty()) {
            item {
                SectionCard {
                    Text(
                        "Nenhum prefixo personalizado cadastrado ainda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(config.blockedPrefixes.sorted(), key = { it }) { rule ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.FilterAlt, contentDescription = null, tint = ShieldRed, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(rule, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            onUpdateConfig { it.copy(blockedPrefixes = it.blockedPrefixes - rule) }
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WhitelistTab(
    config: EscudoConfig,
    onUpdateConfig: ((EscudoConfig) -> EscudoConfig) -> Unit
) {
    var input by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = ShieldEmerald)
                    Spacer(Modifier.width(8.dp))
                    Text("Sempre Permitidos (Lista Branca)", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Números e prefixos nesta lista NUNCA serão bloqueados, mesmo se pertencerem a um DDD bloqueado ou forem desconhecidos. Números de emergência (190, 192, 193...) já são permitidos automaticamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("Número ou prefixo") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            val clean = input.trim()
                            if (clean.isNotEmpty()) {
                                onUpdateConfig { it.copy(whitelist = it.whitelist + clean) }
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Permitir")
                    }
                }
            }
        }

        if (config.whitelist.isEmpty()) {
            item {
                SectionCard {
                    Text(
                        "Sua Lista Branca está vazia.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(config.whitelist.sorted(), key = { it }) { rule ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ShieldEmerald, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(rule, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            onUpdateConfig { it.copy(whitelist = it.whitelist - rule) }
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
