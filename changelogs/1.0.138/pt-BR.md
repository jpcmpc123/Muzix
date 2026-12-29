# Muzix v1.0.138

## Novidades e Correções

### Capas Animadas Instantâneas (Apple Music + Spotify Canvas)
- **Abertura instantânea ao reabrir o player na mesma música:** ao fechar o `NowPlayingScreen` em primeiro plano, o `AnimatedArtworkPlayerHost` agora usa `pauseAndDetach()` (mantém `STATE_READY` pausado em RAM com **0 FPS decodificados** e 0 impacto no scroll da Home/bateria), retomando o 1º frame em `~16–50 ms` sem destruir o `MediaCodec`. Em segundo plano ou tela apagada (`ON_STOP`), `suspendToIdle()` continua parando o player (`STATE_IDLE`) e `onTrimMemory` libera totalmente sob pressão de memória.
- **Troca limpa sem fade atrasado nem flash preto:** mantém a capa estática visível por baixo até o `onRenderedFirstFrame` da nova `Surface` e revela instantaneamente (`0 ms`) quando o host já está em `STATE_READY` (reservando o fade de `150 ms` apenas para o 1º carregamento de rede), removendo o `Crossfade` residual de `300 ms`.
- **Pré-armamento em cache + pool HTTP compartilhado + telemetria:** pré-arma em `STATE_READY` (`playWhenReady = false`) somente quando o vídeo já está no `CANVAS_CACHE` após `450 ms` da troca de faixa (sem competir com o início do áudio), reutiliza `sharedMediaOkHttpClient` e registra 1 linha deduplicada `I/AnimatedArtwork` com `firstFrameMs`.

### Escalonamento Rápido contra Erro `2004 / HTTP 403`
- **Escalonamento direto para `IOS_PRODUCER`:** com conta logada, quando o `VISIONOS` está em cooldown ou o `brave` falha com `403` após passar no `HEAD`, pula `pipepipe.dev` e `local` já na 1ª rejeição anônima (ou na 2ª nos demais casos) e vai direto ao fallback autenticado (`IOS_PRODUCER`), evitando esgotar `Max retries (2)` e exibindo a faixa sem erro `2004`.
- **Registro de rejeição na falha final:** `onStreamRejected` e `invalidateFormat` agora também rodam quando o limite de retries se esgota (tanto na reprodução ativa quanto no precache), impedindo repetir um tier recém-falho ao apertar Play manualmente.

### Limpeza de Logs
- **`AMArtwork: Not found` rebaixado para `Logger.d`:** misses normais de faixas da fila ainda não gravadas no Room não poluem mais o `error.log`.
