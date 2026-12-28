# Launcher Multimídia

Tela inicial para a central multimídia do meu **HB20S 2014**: relógio, clima, o que está tocando, painel de instrumentos com os dados do carro via **OBD2** e um assistente de voz, na mesma identidade visual do meu portfólio.

A central é um aparelho modesto (Android 8.1, 2 GB de RAM, tela de 1024×600), então o app é nativo, desenhado direto em `Canvas` e sem bibliotecas de terceiros.

![Tela inicial](docs/inicio.png)

| Meu carro | Todos os apps |
| :-------: | :-----------: |
| ![Meu carro](docs/carro.png) | ![Todos os apps](docs/apps.png) |

_As imagens usam o perfil de exemplo e um carro simulado, rodando no emulador._

## Stack

- [Kotlin](https://kotlinlang.org/) com a API nativa do Android (`Activity`, `View` e `Canvas`)
- Bluetooth clássico (RFCOMM) com adaptador **ELM327**
- [Open-Meteo](https://open-meteo.com/) para o clima e [ipwho.is](https://ipwho.is/) como posição aproximada quando não há GPS
- Text-to-Speech do Android
- [JUnit 4](https://junit.org/junit4/) nos testes
- Gradle com Kotlin DSL

## Telas

- **Início** — perfil com foto, contatos e QR code, o carro com relógio e clima, controles de música, velocímetro, conta-giros, temperatura do motor e bateria, e os atalhos dos apps instalados.
- **Carro** — mostradores grandes, consumo estimado, acelerador, luz de injeção, leitura dos códigos de falha e escolha do scanner.
- **Apps** — todos os aplicativos instalados, com busca; segurar o dedo abre o menu para ver informações ou desinstalar.
- **Assistente de voz** — botão **Falar**, botão de voz do volante e palavra de ativação opcional (“ei, HB20”).

## Destaques técnicos

- **OBD2 resiliente** — reconecta sozinho, espera a ignição, descarta os parâmetros que o carro não responde e conecta mesmo quando a central não consegue parear com o adaptador.
- **Consumo sem sensor MAF** — quando o motor não tem o sensor, o fluxo de ar é estimado pela pressão do coletor, temperatura e RPM.
- **Desenho econômico** — a tela só é redesenhada quando algo muda, e o que quase nunca muda (menu, perfil e carro) fica em um bitmap reaproveitado.
- **Voz preparada com antecedência** — nesse hardware a fala ao vivo demora cerca de 40 segundos, então a saudação é sintetizada em arquivo enquanto a tela está ociosa.
- **Testável sem o carro** — o adaptador fica atrás de uma interface, e um simulador permite usar as telas e testar o cliente OBD na bancada.

## Arquitetura

Organização por funcionalidade, com a regra de negócio separada das telas. As dependências compartilhadas são criadas em um único ponto (`LauncherApp`), e as views avisam os toques por interfaces, sem conhecer as `Activity`.

```
app/src/main/java/dev/claralivia/launcher/
├── LauncherApp.kt   composição das dependências compartilhadas
├── core/            utilidades do sistema e registro de erros
├── profile/         dados de quem usa a central
├── obd/             transporte ELM327, cliente, decodificação e repositório
├── weather/         posição e previsão do tempo
├── music/           comunicação com o app de música
├── apps/            aplicativos instalados
├── voice/           saudação e assistente de voz
├── ui/              tema, ícones, mostradores e menu lateral
├── home/            tela inicial, um componente por bloco
├── car/             tela do carro e escolha do scanner
└── drawer/          tela com todos os apps
```

### App de música

Música e reconhecimento de voz ficam em um aplicativo separado, o [musica-multimidia](https://github.com/claralivia/musica-multimidia). A conversa entre os dois é por broadcasts explícitos e um serviço, descritos em [`CompanionApp.kt`](app/src/main/java/dev/claralivia/launcher/music/CompanionApp.kt). Sem ele, o launcher funciona normalmente e o bloco de música avisa que o app não está instalado.

## Pré-requisitos

- **JDK 17**
- **Android SDK** com a plataforma 34
- Um aparelho ou emulador com **Android 7.0 ou superior**

## Configuração

```bash
git clone https://github.com/claralivia/launcher-multimidia.git
cd launcher-multimidia
cp app/src/main/assets/profile.example.properties app/src/main/assets/profile.properties
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Preencha o `profile.properties` com os seus dados. Esse arquivo, a foto (`owner_photo.jpg`) e o QR code (`owner_qr.png`), todos em `app/src/main/assets`, ficam fora do Git.

| Campo        | Descrição                       |
| ------------ | ------------------------------- |
| `first_name` | Nome                            |
| `last_name`  | Sobrenome                       |
| `website`    | Site ou portfólio               |
| `instagram`  | Perfil no Instagram             |
| `email`      | E-mail de contato               |
| `car_model`  | Modelo mostrado no painel       |

Para usar as telas sem o carro, com um build de depuração:

```bash
adb shell am start -n com.android.launcher/dev.claralivia.launcher.home.HomeActivity --ez simulate_car true
```

> O identificador do pacote é `com.android.launcher` porque o gerenciador de inicialização rápida da central só mantém vivos os pacotes de uma lista fixa. Em outro aparelho, troque o `applicationId`.

## Scripts

| Comando                       | Descrição                 |
| ----------------------------- | ------------------------- |
| `./gradlew assembleDebug`     | Gera o APK de depuração   |
| `./gradlew assembleRelease`   | Gera o APK de uso         |
| `./gradlew testDebugUnitTest` | Roda os testes unitários  |
| `./gradlew lintDebug`         | Roda a análise do Android |

## Autor & Contato

Clara Lívia M. de Oliveira. 🧡

<div>
  <a href="https://www.linkedin.com/in/claralivia" target="_blank"><img src="https://img.shields.io/badge/-LinkedIn-FF4500?style=for-the-badge&logo=linkedin&logoColor=white"></a>
  <a href="https://github.com/claralivia" target="_blank"><img src="https://img.shields.io/badge/-GitHub-FF4500?style=for-the-badge&logo=github&logoColor=white"></a>
  <a href="https://www.instagram.com/cclaralivia/" target="_blank"><img src="https://img.shields.io/badge/-Instagram-FF4500?style=for-the-badge&logo=instagram&logoColor=white"></a>
</div>

## Licença

Código sob a licença [MIT](LICENSE). A fonte Schibsted Grotesk segue a [SIL Open Font License](app/src/main/assets/fonts/OFL.txt). A foto do carro não é coberta pela licença do código.

###### © Clara Lívia, 2026
