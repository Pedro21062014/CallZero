package br.com.escudo.chamadas.data

import java.util.UUID

enum class BlockAction(val label: String, val description: String) {
    REJECT("Rejeitar chamada", "Encerra a chamada automaticamente sem tocar."),
    SILENCE("Apenas silenciar", "Não toca o som nem vibra, mas deixa tocar na operadora.")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Seguir sistema"),
    LIGHT("Claro"),
    DARK("Escuro")
}

enum class RuleCategory(val label: String) {
    EMERGENCY("Emergência"),
    WHITELIST("Lista Branca"),
    CONTACT("Contato"),
    REPEATED("Chamada Repetida"),
    PRIVATE("Número Privado"),
    INTERNATIONAL("Internacional"),
    DDI("País / DDI"),
    DDD("DDD"),
    PREFIX("Prefixo / Padrão"),
    SHORT_NUMBER("Número Curto"),
    UNKNOWN("Desconhecido"),
    SCHEDULE("Horário Silencioso"),
    ALLOWED("Permitida")
}

data class EscudoConfig(
    val protectionEnabled: Boolean = true,
    val blockUnknown: Boolean = false,
    val blockPrivateNumbers: Boolean = true,
    val blockAllInternational: Boolean = false,
    val block0303: Boolean = true,
    val block0800And4004: Boolean = false,
    val blockShortNumbers: Boolean = false,
    val shortNumberMaxDigits: Int = 5,
    val protectContactsAlways: Boolean = true,
    val allowRepeatedCalls: Boolean = true,
    val repeatedCallCount: Int = 2,
    val repeatedCallWindowMinutes: Int = 3,
    val blockAction: BlockAction = BlockAction.REJECT,
    val skipSystemCallLog: Boolean = false,
    val skipSystemNotification: Boolean = true,
    val showEscudoNotification: Boolean = true,
    val scheduleEnabled: Boolean = false,
    val scheduleStartHour: Int = 22,
    val scheduleStartMinute: Int = 0,
    val scheduleEndHour: Int = 7,
    val scheduleEndMinute: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hapticFeedbackEnabled: Boolean = true,
    val blockedDdds: Set<String> = emptySet(),
    val blockedDdis: Set<String> = emptySet(),
    val blockedPrefixes: Set<String> = emptySet(),
    val whitelist: Set<String> = emptySet()
)

data class BlockedCallEntry(
    val id: String = UUID.randomUUID().toString(),
    val number: String,
    val reason: String,
    val category: RuleCategory,
    val action: BlockAction,
    val timestamp: Long = System.currentTimeMillis(),
    val isSimulated: Boolean = false
)

data class EvaluationResult(
    val shouldBlock: Boolean,
    val reason: String,
    val category: RuleCategory,
    val formattedNumber: String
)

data class BrazilDddInfo(
    val ddd: String,
    val state: String,
    val region: String,
    val cityHint: String
)

data class CountryCodeInfo(
    val ddi: String,
    val name: String,
    val flag: String
)

object EscudoCatalog {
    val emergencyNumbers = setOf(
        "100", "128", "180", "181", "190", "191", "192", "193", "194", "197", "198", "199", "911", "112"
    )

    val regions = listOf("Sudeste", "Sul", "Nordeste", "Centro-Oeste", "Norte")

    val brazilDdds = listOf(
        // Sudeste
        BrazilDddInfo("11", "SP", "Sudeste", "São Paulo e região"),
        BrazilDddInfo("12", "SP", "Sudeste", "São José dos Campos"),
        BrazilDddInfo("13", "SP", "Sudeste", "Santos e litoral"),
        BrazilDddInfo("14", "SP", "Sudeste", "Bauru / Marília"),
        BrazilDddInfo("15", "SP", "Sudeste", "Sorocaba"),
        BrazilDddInfo("16", "SP", "Sudeste", "Ribeirão Preto"),
        BrazilDddInfo("17", "SP", "Sudeste", "São José do Rio Preto"),
        BrazilDddInfo("18", "SP", "Sudeste", "Presidente Prudente"),
        BrazilDddInfo("19", "SP", "Sudeste", "Campinas"),
        BrazilDddInfo("21", "RJ", "Sudeste", "Rio de Janeiro"),
        BrazilDddInfo("22", "RJ", "Sudeste", "Campos / Cabo Frio"),
        BrazilDddInfo("24", "RJ", "Sudeste", "Volta Redonda / Petrópolis"),
        BrazilDddInfo("27", "ES", "Sudeste", "Vitória"),
        BrazilDddInfo("28", "ES", "Sudeste", "Cachoeiro de Itapemirim"),
        BrazilDddInfo("31", "MG", "Sudeste", "Belo Horizonte"),
        BrazilDddInfo("32", "MG", "Sudeste", "Juiz de Fora"),
        BrazilDddInfo("33", "MG", "Sudeste", "Governador Valadares"),
        BrazilDddInfo("34", "MG", "Sudeste", "Uberlândia"),
        BrazilDddInfo("35", "MG", "Sudeste", "Poços de Caldas"),
        BrazilDddInfo("37", "MG", "Sudeste", "Divinópolis"),
        BrazilDddInfo("38", "MG", "Sudeste", "Montes Claros"),
        // Sul
        BrazilDddInfo("41", "PR", "Sul", "Curitiba"),
        BrazilDddInfo("42", "PR", "Sul", "Ponta Grossa"),
        BrazilDddInfo("43", "PR", "Sul", "Londrina"),
        BrazilDddInfo("44", "PR", "Sul", "Maringá"),
        BrazilDddInfo("45", "PR", "Sul", "Foz do Iguaçu"),
        BrazilDddInfo("46", "PR", "Sul", "Francisco Beltrão"),
        BrazilDddInfo("47", "SC", "Sul", "Joinville / Balneário"),
        BrazilDddInfo("48", "SC", "Sul", "Florianópolis"),
        BrazilDddInfo("49", "SC", "Sul", "Chapecó"),
        BrazilDddInfo("51", "RS", "Sul", "Porto Alegre"),
        BrazilDddInfo("53", "RS", "Sul", "Pelotas"),
        BrazilDddInfo("54", "RS", "Sul", "Caxias do Sul"),
        BrazilDddInfo("55", "RS", "Sul", "Santa Maria"),
        // Centro-Oeste
        BrazilDddInfo("61", "DF", "Centro-Oeste", "Brasília / DF"),
        BrazilDddInfo("62", "GO", "Centro-Oeste", "Goiânia"),
        BrazilDddInfo("64", "GO", "Centro-Oeste", "Rio Verde"),
        BrazilDddInfo("65", "MT", "Centro-Oeste", "Cuiabá"),
        BrazilDddInfo("66", "MT", "Centro-Oeste", "Rondonópolis"),
        BrazilDddInfo("67", "MS", "Centro-Oeste", "Campo Grande"),
        // Nordeste
        BrazilDddInfo("71", "BA", "Nordeste", "Salvador"),
        BrazilDddInfo("73", "BA", "Nordeste", "Ilhéus / Itabuna"),
        BrazilDddInfo("74", "BA", "Nordeste", "Juazeiro"),
        BrazilDddInfo("75", "BA", "Nordeste", "Feira de Santana"),
        BrazilDddInfo("77", "BA", "Nordeste", "Vitória da Conquista"),
        BrazilDddInfo("79", "SE", "Nordeste", "Aracaju"),
        BrazilDddInfo("81", "PE", "Nordeste", "Recife"),
        BrazilDddInfo("82", "AL", "Nordeste", "Maceió"),
        BrazilDddInfo("83", "PB", "Nordeste", "João Pessoa"),
        BrazilDddInfo("84", "RN", "Nordeste", "Natal"),
        BrazilDddInfo("85", "CE", "Nordeste", "Fortaleza"),
        BrazilDddInfo("86", "PI", "Nordeste", "Teresina"),
        BrazilDddInfo("87", "PE", "Nordeste", "Petrolina"),
        BrazilDddInfo("88", "CE", "Nordeste", "Juazeiro do Norte"),
        BrazilDddInfo("89", "PI", "Nordeste", "Picos"),
        BrazilDddInfo("98", "MA", "Nordeste", "São Luís"),
        BrazilDddInfo("99", "MA", "Nordeste", "Imperatriz"),
        // Norte
        BrazilDddInfo("63", "TO", "Norte", "Palmas"),
        BrazilDddInfo("68", "AC", "Norte", "Rio Branco"),
        BrazilDddInfo("69", "RO", "Norte", "Porto Velho"),
        BrazilDddInfo("91", "PA", "Norte", "Belém"),
        BrazilDddInfo("92", "AM", "Norte", "Manaus"),
        BrazilDddInfo("93", "PA", "Norte", "Santarém"),
        BrazilDddInfo("94", "PA", "Norte", "Marabá"),
        BrazilDddInfo("95", "RR", "Norte", "Boa Vista"),
        BrazilDddInfo("96", "AP", "Norte", "Macapá"),
        BrazilDddInfo("97", "AM", "Norte", "Interior do AM")
    )

    val commonCountries = listOf(
        CountryCodeInfo("1", "EUA / Canadá", "🇺🇸"),
        CountryCodeInfo("351", "Portugal", "🇵🇹"),
        CountryCodeInfo("44", "Reino Unido", "🇬🇧"),
        CountryCodeInfo("54", "Argentina", "🇦🇷"),
        CountryCodeInfo("595", "Paraguai", "🇵🇾"),
        CountryCodeInfo("598", "Uruguai", "🇺🇾"),
        CountryCodeInfo("56", "Chile", "🇨🇱"),
        CountryCodeInfo("57", "Colômbia", "🇨🇴"),
        CountryCodeInfo("52", "México", "🇲🇽"),
        CountryCodeInfo("34", "Espanha", "🇪🇸"),
        CountryCodeInfo("39", "Itália", "🇮🇹"),
        CountryCodeInfo("33", "França", "🇫🇷"),
        CountryCodeInfo("49", "Alemanha", "🇩🇪"),
        CountryCodeInfo("7", "Rússia", "🇷🇺"),
        CountryCodeInfo("86", "China", "🇨🇳"),
        CountryCodeInfo("91", "Índia", "🇮🇳"),
        CountryCodeInfo("234", "Nigéria", "🇳🇬"),
        CountryCodeInfo("212", "Marrocos", "🇲🇦"),
        CountryCodeInfo("27", "África do Sul", "🇿🇦"),
        CountryCodeInfo("62", "Indonésia", "🇮🇩"),
        CountryCodeInfo("63", "Filipinas", "🇵🇭"),
        CountryCodeInfo("92", "Paquistão", "🇵🇰"),
        CountryCodeInfo("81", "Japão", "🇯🇵"),
        CountryCodeInfo("61", "Austrália", "🇦🇺")
    )
}
