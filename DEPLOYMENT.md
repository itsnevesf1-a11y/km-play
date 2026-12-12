# KM Play — preparação Android e alojamento

## Arquitetura

- A interface React/Vite é empacotada numa APK através do Capacitor.
- Android TV é o modo principal; tablets com largura mínima de 600 dp são bloqueados em horizontal.
- A API Express e o processamento de torrents ficam num servidor Linux remoto. Não são incluídos na APK.
- A APK recebe o endereço da API através de `VITE_API_BASE_URL`.

## Servidor recomendado

Usar um VPS Linux numa região da União Europeia, com Docker e HTTPS. Como ponto de partida para testes, escolher pelo menos 4 vCPU, 8 GB de RAM e SSD/NVMe com espaço suficiente para cache temporária. A capacidade final depende do número de reproduções simultâneas e do tráfego de vídeo.

O serviço deve ficar atrás de um reverse proxy HTTPS (por exemplo, Caddy ou Nginx). Não expor diretamente a porta 3000 à Internet.

O `Dockerfile` incluído cria uma imagem de staging com a aplicação web e a API Express. **Não colocar esta imagem diretamente em produção pública ainda**: a auditoria identificou trabalho pendente na validação SSRF de URLs e redirecionamentos, autenticação/limites de utilização e isolamento do motor de torrents. O motor de torrents ainda corre no mesmo processo da API; antes de produção deve passar para um serviço/worker isolado.

## Variáveis de ambiente

No servidor, criar um ficheiro `.env` privado a partir de `.env.example` e definir pelo menos:

- `PORT=3000`
- `APP_URL=https://app.seudominio.pt`
- `CORS_ORIGINS=https://app.seudominio.pt,https://localhost`
- `GEMINI_API_KEY`, apenas se as funções Gemini forem utilizadas.

Não guardar o ficheiro `.env` no GitHub. Configurar HTTPS e encaminhar o domínio da API para a porta local 3000.

## APK Android

No GitHub, criar o secret de repositório `VITE_API_BASE_URL` com o endereço HTTPS público da API, por exemplo `https://api.seudominio.pt`.

O workflow `.github/workflows/android-apk.yml` é manual (`workflow_dispatch`). Quando for autorizado gerar a APK, o workflow instala as dependências, cria a plataforma Android Capacitor, aplica as configurações de Android TV/tablet, gera a aplicação e disponibiliza o APK como artefacto. O workflow ainda não foi executado.

## Plataforma Android

A plataforma `android/` é criada pelo Capacitor no workflow. O script `npm run cap:prepare` configura:

- categoria de lançamento Android TV (Leanback);
- ecrã horizontal em Android TV;
- ecrã horizontal em tablets com largura mínima de 600 dp.

A aplicação mantém a navegação D-pad no React e encaminha o botão físico Voltar Android através do plugin Capacitor App.
