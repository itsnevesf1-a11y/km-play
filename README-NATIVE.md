# KM Play — Android nativo

A aplicação Android está a ser migrada para **Kotlin + Jetpack Compose**, sem React, WebView ou Capacitor na APK.

## Objetivo

- Android TV como plataforma principal, com navegação por D-pad/OK/Back e foco visível.
- Tablet como segundo formato, em orientação horizontal e com interação tátil.
- Experiência premium para filmes/séries, música, televisão e rádio.

## Arquitetura

- UI: Jetpack Compose.
- Reprodução: AndroidX Media3 / ExoPlayer.
- Rede: Retrofit/OkHttp para a API KM Play.
- Preferências: DataStore.
- Imagens: Coil 3.
- Backend Node: serviço remoto; não é empacotado na APK.

## Implementado nesta branch

- Navegação Compose entre Início, Filmes, Séries, TV & Rádio, Música e Definições.
- Catálogos de filmes e séries, detalhe de conteúdo e pesquisa musical ligados ao repositório Retrofit.
- Configuração persistente do endereço base do servidor, exigindo HTTPS.
- Componente de reprodução Media3 com suporte a legendas WebVTT.
- Seleção de canais de TV e rádio ligada ao leitor Media3 quando a API devolve um URL HTTPS.
- Seleção de faixas musicais ligada ao endpoint de resolução de áudio; quando o servidor não devolve um URL direto, a interface comunica que o fallback ainda não está integrado.

## Trabalho ainda necessário — não considerar concluído

- Seleção de fontes para filmes e episódios, incluindo addons Stremio/Torrentio.
- Temporadas/episódios e reprodução efetiva de filmes/séries.
- Pesquisa e seleção de legendas OpenSubtitles, com preferência PT-PT.
- Fallback de reprodução YouTube Music quando não existe URL de áudio direto, letras sincronizadas e controlos de música completos.
- Layout final de TV e tablet, foco D-pad em todos os controlos e validação de orientação.
- Testes de compilação, testes em Android TV/tablet e validação do backend HTTPS público.

## Estado de validação

**Ainda não foi executada qualquer compilação ou gerada APK.** Esta branch está em desenvolvimento. A configuração da API requer o endereço HTTPS público do servidor KM Play. A branch `main` não deve ser alterada durante este trabalho.
