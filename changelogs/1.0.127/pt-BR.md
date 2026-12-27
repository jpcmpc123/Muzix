## Estabilização de Playback (`VISIONOS`/`BravePipe`), Quedas Silenciosas de Rede, `getSongInfo` e `InAppUpdater` (v1.0.127)

### Playback, Extratores & Rede (`core` — `fix/playback-three-layers`)
- **Paridade de probe (`itag` + `&cpn=` + `Range: bytes=0-1023`) e fim do `head=skip` pós-rejeição (`Config.kt`, `DirectAudioFastPath.kt`, `ExtractorTierPolicy.kt`, `Extractor.{android,jvm}.kt`, `BraveNewPipeUtils.kt`, `YouTube.kt`, `StreamRepositoryImpl.kt`):**
  - `ITAG.AUDIO_PROBE_ORDER` (`251 → 140 → 774 → 141 → 250 → 139`) e `preferredItag` alinham o probe do `VISIONOS`, `WEB_REMIX` e `BravePipe`/`PipePipe` ao `itag` efetivamente reproduzido pelo player, incluindo `&cpn=` e `GET Range: bytes=0-1023` com `USER_AGENT_WEB`.
  - `ExtractorTierPolicy.canSkipHead` nunca mais pula probe (`head=skip`) quando `priorStreamRejected == true`.
  - Curto-circuito pós-`headHttp403` corta `pipepipe.dev` no 1º `403` quando `VISIONOS` já está em cooldown e há fallback autenticado disponível (`hasLoginCookie`), e a busca de `currentSignatureTimestamp()` roda com timeout curto de `3,5 s`.
- **Fim do loop de `50 s` (`5× 10 s`) sob queda silenciosa de rede (`YouTube.kt`, `Media3ServiceModule.kt`, `CrossfadeExoPlayerAdapter.kt`):**
  - `isBackgroundPreResolve` agora classifica timeout/DNS como `OfflineStreamException` (`W/Stream`), evitando 4 erros no `error.log` e retries em cascata `1s → 2s → 4s → 8s`.
  - `precacheRetryListener` interrompe retries em `OfflineStreamException` ou erro DNS recente, enquanto o Play manual do usuário a partir do estado `ERROR` limpa `recentOfflineOrDnsError` para tentar imediatamente quando online.
  - `YouTube.player()` pula o fallback `ANDROID` quando o extrator ou `NetworkCoordinator` já confirmou queda oficial do YouTube (nunca por queda isolada do `pipepipe.dev`).
- **`getSongInfo` sem backfill infinito em uploads privados + `getLikeStatus` protegido (`MediaServiceHandlerImpl.kt`, `JvmMediaPlayerHandlerImpl.kt`, `SongRepositoryImpl.kt`, `YouTube.kt`):**
  - `updateCatalog` e `playNext` (Android e Desktop) consultam apenas cache local (`getSongInfoEntity`) para faixas sem artista, eliminando timeouts de `8 s` repetidos em uploads privados.
  - `SongInfoHealthGuard` adiciona cache negativo por `videoId` (`15 min`, limpo em `network_switched`/`network_restored`), deduplicação in-flight, limite de concorrência (`Semaphore(2)`), proteção em `getLikeStatus` e timeout de `6 s` em `YouTube.getLikedInfo`.
- **Ciclo de vida limpo do serviço (`MediaPlayerHandler.kt`, `SimpleMediaService.kt`, `MediaServiceHandlerImpl.kt`):**
  - `onServiceDestroyed()` cancela os jobs por faixa/sob demanda (`volumeNormalizationJob`, `restoreQueueJob`, `getFormatJob`, `getSkipSegmentsJob`, `songEntityJob`, `getDataOfNowPlayingTrackStateJob`) preservando os coletores permanentes do singleton, e `onServiceCreated()` reativa `mayBeNormalizeVolume()` com segurança.

### App (`Muzix`)
- **`InAppUpdater` com retomada HTTP `Range` (`InAppUpdateResume.kt`, `InAppUpdater.android.kt`):** downloads de APK (~45 MB) usam `.part` com hash da versão/URL (evitando colisão entre releases), até 4 tentativas automáticas com backoff (`1s → 2s → 4s`), `readTimeout` de `45 s` e retry limpo do zero caso um `.part` retomado falhe no SHA-256.
- **Sugestões de busca (`SearchViewModel.kt`):** falhas transitórias de rede/conexão em `getSuggestQuery` rebaixadas de `ERROR` para `DEBUG`/`WARNING` para não poluir `error.log`.
