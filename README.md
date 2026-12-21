# Meus Widgets

Widgets personalizáveis para a tela inicial do Android, feitos em Kotlin com **Jetpack Glance**.

Cada widget pode ser redimensionado livremente, ocupa todo o espaço que recebe e tem a sua própria tela de configuração: cores, fonte, cantos arredondados e foto de fundo da galeria.

## Widgets

| Widget | O que mostra | Ao tocar |
| --- | --- | --- |
| **Relógio digital** | Hora e data em números. Em formato estreito, empilha horas e minutos. | Abre o app Relógio |
| **Relógio analógico** | Ponteiros de verdade, com mostrador e ponteiro dos segundos opcionais. | Abre o app Relógio |
| **Calendário** | O mês atual, com o dia de hoje em destaque. | Abre a Agenda |
| **Clima** | Temperatura e condição do tempo na cidade escolhida. | Abre as configurações |
| **Evangelho do dia** | A referência do Evangelho do dia, a cor litúrgica e o começo do texto, a partir da Liturgia Diária da Canção Nova. | Abre o Evangelho completo |
| **Marcar um dia** | Quantos dias faltam para uma data. No dia, mostra "É hoje!", com horário opcional. | Abre a Agenda na data |

## Personalização

- Cor do texto e do fundo, com seletor HSV e código hexadecimal
- Fonte: Roboto, Light, Condensada, Serifada, Mono, Cursiva e Cutive Mono
- Arredondamento dos cantos
- Foto de fundo da galeria, com controle de escurecimento
- Toque longo no widget reabre as configurações

## Tecnologias

- **Kotlin** 2.1 e **Jetpack Compose** (Material 3) nas telas do app
- **Jetpack Glance** 1.1 nos widgets
- **WorkManager** para atualizar o clima e o Evangelho em segundo plano
- **AlarmManager** para virar o dia no calendário e no contador à meia-noite
- **OkHttp** para as requisições de rede
- [Open-Meteo](https://open-meteo.com/) para os dados do clima

## Requisitos

- Android 8.0 (API 26) ou mais recente
- JDK 17 e Android SDK 35 para compilar

## Como compilar

Versão de teste (debug), instalando direto no celular conectado por USB:

```bash
./gradlew installDebug
```

Versão final (release):

```bash
./gradlew assembleRelease
```

O release é assinado com uma chave própria. Para gerar o seu, crie um arquivo `keystore.properties` na raiz do projeto (ele não vai para o repositório):

```properties
storeFile=../keystore/sua-chave.jks
storePassword=...
keyAlias=...
keyPassword=...
```

O APK fica em `app/build/outputs/apk/release/`.

## Estrutura

```
app/src/main/java/com/alex/widgets/
├── MainActivity.kt          tela inicial do app
├── PermissionsActivity.kt   permissões e ajustes do sistema
├── analog/                  relógio analógico
├── calendar/                calendário
├── clock/                   relógio digital
├── event/                   Marcar um dia
├── gospel/                  Evangelho do dia
├── weather/                 clima
├── common/                  fontes, cores, fotos e controles compartilhados
└── ui/                      tema do app
```

## Licença

Veja o arquivo [LICENSE](LICENSE).
