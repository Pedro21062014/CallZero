<p align="center">
  <img src="docs/logo.jpg" alt="CallZero Logo" width="128" style="border-radius: 28px;" />
</p>

<h1 align="center">CallZero</h1>
<p align="center">
  <strong>Bloqueador inteligente e open-source de chamadas spam para Android</strong><br/>
  Desenvolvido em Kotlin + Jetpack Compose (Material 3) com a API nativa <code>CallScreeningService</code>.
</p>

---

## Principais Recursos

- **Bloqueio por DDD (Brasil)** — Todos os 67 DDDs organizados por região (Sudeste, Sul, Nordeste, Centro-Oeste e Norte), com busca, seleção rápida por região e adição manual.
- **Bloqueio Internacional / DDI** — Bloqueie todas as chamadas de fora do Brasil (`+55`) ou escolha países/DDIs específicos.
- **Filtro de Desconhecidos e Privados** — Bloqueia números desconhecidos e privados automaticamente, mantendo **contatos salvos na agenda protegidos**.
- **Bloqueio de Números Personalizados** — Bloqueie qualquer número exato (ex.: `(11) 98765-4321`), prefixo ou padrão com curingas (`*` e `?`, ex.: `1199*`).
- **Prefixos e Padrões** — Bloqueio de `0303` (telemarketing), `0800/4004/3003` e números curtos.
- **Lista Branca (Permitidos)** — Números e prefixos sempre permitidos; números de emergência (`190`, `192`, `193`, `199`, `180`, `181`, `911`, `112`...) nunca são bloqueados.
- **Testador de Número (Simulador)** — Verifique na hora se qualquer número seria bloqueado ou permitido e qual regra seria acionada.
- **Histórico Completo** — Pesquisa, filtros por categoria e ações rápidas (*Permitir*, *Copiar*, *Remover*).
- **Configurações Avançadas**:
  - Exceção de chamada repetida (urgências).
  - Rejeitar ou apenas silenciar chamadas; ocultar do registro/notificação nativa do sistema.
  - Horário silencioso (bloqueio de desconhecidos à noite).
  - **Vibração tátil suave** (*haptic feedback*) ao tocar nos controles.
  - Tema **Claro**, **Escuro** ou **Seguir sistema**.
  - Exportação e importação de backup em **JSON**.
- **100% offline** — Seus contatos e regras nunca saem do aparelho.

---

## Como compilar

Requisitos: **Android SDK** (API 35), **Java 17/21** e **Gradle 8.8+**.

```bash
# Clonar o repositório
git clone https://github.com/Pedro21062014/CallZero.git
cd CallZero

# Criar local.properties apontando para o seu Android SDK
echo "sdk.dir=/caminho/para/android-sdk" > local.properties

# Compilar APK de depuração
gradle assembleDebug
```

O APK será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

---

## Créditos

Criado por **Pedro Berbis Freire**.
