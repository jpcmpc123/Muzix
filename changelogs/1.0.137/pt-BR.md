# Muzix v1.0.137

## Novidades e Correções

### Capas Animadas Instantâneas (Apple Music + Spotify Canvas)
- **Host único reutilizável de vídeo (`AnimatedArtworkPlayerHost`):** elimina até 6 recriações do `ExoPlayer` na mesma faixa, sobrevive à troca de abas no tema Apple Music (`MAIN ↔ LYRICS ↔ QUEUE`) sem novo buffering e entra em `STATE_IDLE` (zero decodificação `MediaCodec`, GPU e bateria) assim que o `NowPlayingScreen` é fechado ou o app vai para segundo plano (`ON_STOP`), com liberação segura sob pressão de memória (`onTrimMemory`).
- **Abertura instantânea e revelação limpa:** pré-aquecimento (`warmup`) sem decodificação no vazio ao tocar na `MiniPlayer`, remoção do atraso artificial de `350 ms`, preservação de `canvasData` em atualizações da mesma faixa (eliminando a dupla inicialização de ~1s) e fade suave (`150 ms`) sobre a capa estática somente em `onFirstFrame` (sem flash preto nem frame congelado da faixa anterior).
- **Cache em disco limitado (`64 MB` LRU) + preloader em `Dispatchers.IO`:** `CANVAS_CACHE` migrado de ilimitado para `64 MB` LRU aberto fora da Main Thread; alinhamento 100% entre rendition HLS (`.m3u8`) pré-carregada e `ExoPlayer`; cache positivo em Room para Spotify Canvas (`.mp4`) + cache negativo com TTL para evitar buscas repetidas; respeito estrito às preferências de fonte; invalidação única em caso de URL expirada (`HTTP 403/404/410`); e prefetch opcional em baixa prioridade da próxima faixa somente em Wi-Fi.

### Autenticação Spotify (Single-Flight)
- **`SpotifyTokenManager` unificado:** elimina renovações múltiplas do token do Spotify em poucos segundos usando cache em RAM, `Mutex` single-flight, renovação independente (`clientToken` vs `personalToken`) com margem de segurança de `60s` e gravação atômica no DataStore sob `NonCancellable`.

### Telemetria do Pipeline de Áudio
- **`I/AudioVolume` fiel ao estado real:** o log agora exibe o modo efetivo do pipeline (`offload`, `dsp-bypass` ou `software float32`) após aplicar o ganho de ReplayGain, confirmando o bypass de DSP e o `AudioOffload` introduzidos na `v1.0.136`.
