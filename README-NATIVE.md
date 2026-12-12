# KM Play — Android nativo

A aplicação Android é construída integralmente em **Kotlin + Jetpack Compose**. Não utiliza React, WebView nem Capacitor na APK.

## Objetivo de produto

- Android TV como plataforma principal, com navegação por D-pad/OK/Back e foco sempre visível.
- Tablet como segundo formato, em orientação horizontal e com interação tátil.
- Experiência cinematográfica premium, inspirada na organização visual de serviços como Nuvio e HBO Max.
- Filmes, Séries, TV, Rádio e Música numa única aplicação.

## Arquitetura

- UI: Jetpack Compose, com componentes e padrões de foco próprios para TV.
- Vídeo/áudio: AndroidX Media3 (ExoPlayer), HLS, DASH e MediaSession.
- Dados locais: DataStore; credenciais sensíveis em armazenamento seguro.
- Rede: Retrofit/OkHttp para a API KM Play.
- Backend: serviço Node atual permanece remoto nesta fase; nunca é empacotado na APK.
- A interface React original é apenas referência funcional para a migração de ecrãs, regras e contratos de API.

## Estado

O módulo Android nativo e a primeira estrutura Compose foram criados na branch `km-native-compose-tv-tablet`. A interface atual é um esqueleto visual inicial: os catálogos reais, pesquisa, detalhes, reprodução, legendas, música e persistência ainda têm de ser migrados e ligados. Nenhuma compilação ou APK foi executada.
