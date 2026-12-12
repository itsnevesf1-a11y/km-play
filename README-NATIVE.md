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
- Ecrã de seleção de fontes para filmes e episódios, com ordenação de fontes diretas e preferência 1080p/720p.
- Gestão de addons Stremio na área Definições: validação do manifest pelo backend, persistência local e remoção de addons personalizados; os providers integrados permanecem ativos.
- Consulta de legendas do endpoint OpenSubtitles, com seleção e pré-seleção de Português (PT) ou Português (BR).
- Temporadas e episódios apresentados individualmente e ligados à pesquisa de fontes.
- Seleção de canais de TV e rádio ligada ao Media3, incluindo resolução dos caminhos relativos de proxy para o domínio HTTPS configurado.
- Seleção de faixas musicais ligada ao endpoint de resolução e encaminhamento do URL de proxy relativo para o Media3.
- Consulta LRCLIB ligada ao início da reprodução, com apresentação de letras sincronizadas e realce aproximado pela posição do Media3; letras simples também são apresentadas.
- Navegação Android Back para fechar leitor, seletor de fontes e detalhe.

## Trabalho ainda necessário — não considerar concluído

- Fallback de reprodução YouTube Music quando não existe URL de áudio direto e controlos completos de música.
- Verificar compatibilidade dos manifests dos addons personalizados e testar a agregação de fontes em execução.
- Layout final de TV e tablet, foco D-pad em todos os controlos e validação de orientação.
- Testes de compilação, testes em Android TV/tablet e validação do backend HTTPS público.
- Verificação de compatibilidade de cada fonte (incluindo torrents, HLS e DASH) no dispositivo real.

## Estado de validação

**Ainda não foi executada qualquer compilação ou gerada APK.** As alterações foram registadas na branch de desenvolvimento, mas ainda não foram validadas por Gradle nem em dispositivos. A configuração da API requer o endereço HTTPS público do servidor KM Play. A branch `main` não deve ser alterada durante este trabalho.
