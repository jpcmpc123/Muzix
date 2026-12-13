# PROGRESS

## Objetivo atual
Validar em dispositivo real a release v1.0.95 (estabilidade de rede, resolução de streams, modo offline, TIDAL desativado e logs limpos) e atuar sobre eventuais novos logs.

## O que foi feito
- `core` (`fix/playback-three-layers`, `f5216c7`): criado `NetworkCoordinator` + `SharedHttpControl`, com `pingInterval` 15s e `evictAll()` em `SharedOkHttp` e `sharedMediaOkHttpClient`.
- `core/media/media3/.../Media3ServiceModule.kt`: `STREAM_RESOLVE_TIMEOUT_MS` 25s com segunda chance pós-evict, serialização em falha de transporte e checagem offline; `TrackCachePreloader.kt` respeita offline/irrecuperável.
- `core/service/kotlinYtmusicScraper/.../{YouTube.kt,Ytmusic.kt,DirectAudioFastPath.kt}`: timeouts por cliente (6s/5s), `Reason.BOT_CHECK`, `StreamHealthRegistry`, cache LRU OMV→ATV e TIDAL desabilitado sem remoção.
- `core/data/.../{StreamRepositoryImpl.kt,CommonRepositoryImpl.kt,LyricsCanvasRepositoryImpl.kt}` e demais repositórios: `BOT_CHECK` recuperável, fila de reenvio `initPlayback` (3 pings/10m), `AMArtwork` com timeout + circuit breaker (10m) e rethrow de `CancellationException`.
- `core/data/.../MediaServiceHandlerImpl.kt`, `MergingMediaSourceFactory.kt`, `Muzix/.../{SharedViewModel.kt,BaseViewModel.kt}`: `ConnectivityManager` integrado ao `NetworkCoordinator` e `Logger.w` rotineiros rebaixados para `Logger.d`.
- `Muzix` (`main`, `60aa49e`, tag `v1.0.95`, `versionCode 195`): `.github/patches/core-optimizations.patch` regenerado, `changelogs/1.0.95/pt-BR.md` adicionado e GitHub Release publicada (APKs Android + Windows `.msi`/`.zip`).

## Decisões e travas
- Responder sempre em `pt-BR`, de forma concisa; UX limpa estilo YouTube Music.
- TIDAL: manter código/chaves/esquema, porém inutilizável (`TIDAL_DISABLED = true`, zero chamadas HTTP).
- Mini player: NÃO exibir mensagem "Conectando…".
- Nunca encerrar executores de `SharedOkHttp`/`sharedMediaOkHttpClient` (apenas `connectionPool.evictAll()`).
- Manter `Muzix/core/` vazio nos commits; CI clona `jpcmpc123/core` (`fix/playback-three-layers`) e aplica `.github/patches/core-optimizations.patch` (validar com `git apply --check`).
- Evitar editar `CrossfadeExoPlayerAdapter.kt`; não usar `runBlocking { getString(...) }` em handlers de clique.

## Pendências e bugs conhecidos
- `BrowserCookieTest.kt:171` (`:data:jvmTest` sem filtro): falha pré-existente por timestamp fixo de expiração (fora do filtro `mapping.*`/`repository.*` da CI).
- Pendente validação em aparelho real da `v1.0.95` (troca Wi-Fi ↔ dados móveis, cold start offline/Android Auto e inspeção do novo log).

## Próximo passo exato
- Instalar e testar a `v1.0.95` no dispositivo; ao receber um novo log ou relato, analisar os eventos remanescentes e iniciar o ciclo da `v1.0.96`.
