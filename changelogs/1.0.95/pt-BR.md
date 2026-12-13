## Estabilidade de Rede, Reprodução e Limpeza de Logs (v1.0.95)

### Rede, reconexão e resolução de streams (`core`)
- **Novo `NetworkCoordinator` com limpeza imediata de pools HTTP:** detecção ativa de troca/perda de rede no `ConnectivityManager`, `pingInterval` de 15 s e `evictAll()` nos pools compartilhados (`SharedOkHttp` e `sharedMediaOkHttpClient`) ao trocar de Wi-Fi para dados móveis.
- **Orçamento escalonado e segunda chance na resolução:** `STREAM_RESOLVE_TIMEOUT_MS` ajustado para 25 s com segunda tentativa após limpeza de sockets, limites individuais em `WEB_REMIX` (6 s) e fallbacks `ANDROID`/`TVHTML5` (5 s), e serialização de pré-resoluções em segundo plano durante falhas de transporte.
- **Proteção contra falso bloqueio definitivo (`BOT_CHECK`):** respostas temporárias `"Sign in to confirm you're not a bot"` / `"confirme que você não é um robô"` agora entram em cooldown temporário sem envenenar a faixa como irrecuperável; já faixas confirmadamente removidas/privadas são marcadas no `StreamHealthRegistry` e falham rápido.
- **Reenvio de tracking (`initPlayback`) e tratamento offline:** fila de até 3 pings pendentes (10 min de validade) reenviados ao voltar a conexão, checagem offline antes de requisições no cold start (incluindo Android Auto) com rebaixamento de logs offline de erro para aviso/debug.
- **Cancelamentos silenciosos:** propagação consistente de `CancellationException` nos repositórios (evitando falsos `E/Playlist Data: Job was cancelled` ao navegar/pular faixas) e cache LRU (200 entradas / 6 h) para upgrades OMV → ATV em álbuns.

### Serviços auxiliares e redução de ruído
- **TIDAL desativado sem remoção de código:** buscas na API do TIDAL e propagação de credenciais remotas foram desabilitadas por configuração interna (`429` permanente), mantendo classes, chaves e esquema preservados.
- **AMArtwork (Apple Music):** timeouts explícitos (5 s conexão / 8 s requisição), salto da segunda busca em caso de erro de transporte e circuit breaker de 10 min após 2 falhas seguidas.
- **Logs mais limpos em produção:** rebaixamento de dezenas de logs rotineiros de `W/` para `D/` no `MediaServiceHandlerImpl`, `MergingMediaSourceFactory`, `StreamRepositoryImpl`, `SharedViewModel` e `BaseViewModel`.
