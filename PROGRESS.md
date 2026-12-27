# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução, idioma e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.127`** (`versionCode = 227`).
- `jpcmpc123/core`: branch `fix/playback-three-layers` (atualizado na `v1.0.127`).

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.114`:** modo offline/cache-first, promoção `playerCache → downloadCache`, Room v29 (`isUnavailable`), deduplicação `LM` (`560 tracks`), COPPA via `IOS_PRODUCER`, `TVHTML5`/`WEB_CREATOR` em `www.youtube.com` + `Origin`/`SAPISIDHASH(1P/3P)`, `sts` real do Faraday no `WEB_REMIX`, Opção A (`web == OK`), anti-loop `STATE_FAILED` na `LM`, paleta dinâmica descongelada, preview de letra com contraste branco, limpeza/watchdog `> 60 min`, debounce cache-first `550 ms`, cooldown `HTTP 429` e correção de idioma misturado (`syncYouTubeLocale`, metadados localizados no Room preservando campos/downloads, `computeLibraryPlaylistsCacheHash`, `DesktopApp` BCP-47 + `key(selectedLanguage)`).
- **`v1.0.115` — P1 `VISIONOS` & Corte `headHttp403` (`core`):** `DirectAudioFastPathState` exige **2 rejeições em faixas distintas** em `5 min` para cooldown global com backoff **`3m → 10m → 30m`**; `YouTube.onStreamRejected` não encaminha mais `ytMusic.onStreamRejected` ao `BravePipe` quando o stream pertencia ao `VISIONOS`; `ExtractorTierPolicy` faz curto-circuito após `brave:headHttp403` direto para `IOS_PRODUCER`.
- **`v1.0.115` — P2 Sem Piscada em Álbuns e Playlists (`Muzix`):** `PlaylistScreen` usa enum estável `PlaylistLoadPhase`; `PlaylistViewModel.getData` e `AlbumViewModel.updateBrowseId` são idempotentes; Hero/paleta comparam por `artworkIdentityKey`; `effectiveArtworkCrossfadeMs` zera `crossfade` em hit de RAM; `launchSingleTop = true`.
- **`v1.0.115` — P3 Biblioteca Sem `W/Library: continuation` Repetido (`Muzix`):** `LibraryViewModel.youtubeLoggedIn` e `localTrackingEnabled` em `StateFlow`; removido `clearYouTubePlaylist()` de `LibraryScreen`; `syncExistingPlaylistSummaries` compara capas por `artworkIdentityKey`.
- **`v1.0.116`–`v1.0.124` — UX de Navegação, Player e Topo das Capas (`Muzix`):** transição fade pura YouTube Music em Álbuns/Playlists/Artistas (`AppNavigationGraph.kt`, `ListScreenGraph.kt`, `LibraryScreenGraph.kt`), draw-phase reveal curtain (`260 ms`), seta voltar unificada, `<N> músicas` via `Res.plurals.liked_songs_count`, duração estável em playlists longas, minimização suave sem flash da tela anterior (`suppressTransitions` + `onBeforeDismiss`), degradê escuro `artworkTopScrimBrush` no topo das capas e botões superiores transparentes sem fundo cinza/glass.
- **`v1.0.125`–`v1.0.126` — Estabilização de Playback (`core` + `Muzix`) e Pausa de `200 ms` no Fade (`Muzix`):** `DirectAudioFastPathState` + `confirmPlayback`, `TrackCachePreloader` sem loop 8×403 + `invalidateFormatIfUrlMatches`, `DirectFallbackClientHealth` anti-loop `WEB_CREATOR` + cooldown `90 s` no `BravePipe`, `NetworkCoordinator.recordOfflineOrDnsError`, upgrade `OMV → ATV` assíncrono em `YouTube.album()`, cache `5 min` + skip `LM` em `PlaylistExtras`, `onTrimMemory` (Media3 + Coil seletivo), deduplicação de `netscapeCookie`, e hold mínimo de `200 ms` na cortina preta em `PlaylistScreen`/`AlbumScreen`/`LocalPlaylistScreen`.
- **`v1.0.127` — Paridade de Probe, Corte de Cascata `403`/Offline, `getSongInfo`, `InAppUpdater` e `onDestroy` (`core` + `Muzix`):**
  - `ITAG.AUDIO_PROBE_ORDER` (`251/140` antes de `250`) + `preferredItag` + `&cpn=` + `GET Range: bytes=0-1023` (`USER_AGENT_WEB`) em `probeRandomStream`/`fetchVisionOsAudio`; `ExtractorTierPolicy.canSkipHead` bloqueado quando `priorStreamRejected`; `fastFailOnHead403` no 1º `403` apenas com `hasLoginCookie`; `currentSignatureTimestamp()` com timeout de `3,5 s`.
  - Curto-circuito offline/blackhole em `YouTube.player()` (nunca por `pipepipe.dev` isolado), `Media3ServiceModule.isBackgroundPreResolve` (`OfflineStreamException`), `CrossfadeExoPlayerAdapter.precacheRetryListener` e limpeza de `recentOfflineOrDnsError` no Play manual de `ERROR`.
  - `updateCatalog`/`playNext` (Android + JVM) usando apenas `getSongInfoEntity` local; `SongInfoHealthGuard` (cache negativo `15 min` limpo em `network_switched`, deduplicação in-flight, `Semaphore(2)`, `getLikeStatus` protegido + `getLikedInfo` `6 s`).
  - `InAppUpdater` com `.part` versionado por hash, retomada HTTP `Range` (`206`/`200`/`416`), 4 tentativas com backoff e retry limpo em falha de SHA-256; `SearchViewModel` rebaixa erros de rede em sugestões para `DEBUG`/`WARNING`; `MediaServiceHandlerImpl.onServiceDestroyed()` cancela jobs por faixa e `onServiceCreated()` reativa `mayBeNormalizeVolume()`.
  - Release: `gradle/libs.versions.toml`, `changelogs/1.0.127/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/227.txt`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Host/Origin web & TV:** `TVHTML5`, `WEB_CREATOR`, `WEB`, `WEB_EMBEDDED`, `TVHTML5_SIMPLY` e `MWEB` devem sempre usar `https://www.youtube.com/youtubei/v1/player` com `Origin`/`X-Origin` e `SAPISIDHASH`/`1P`/`3P` da mesma origem; nunca enviar cookies para `googlevideo.com`.
- **Regra `web == OK` (Opção A):** nunca marcar `isUnavailable = true` quando `WEB_REMIX` retornar `OK`.
- **Política `VISIONOS` & `headHttp403`:** manter 2 strikes em faixas distintas em `5 min` (`3m → 10m → 30m`) resetados apenas em playback ativo confirmado (`confirmPlayback`), não punir `BravePipe` por stream do `VISIONOS` nem do `WEB_CREATOR`, nunca aplicar cooldown global em `TVHTML5`/`TVHTML5_DOWNGRADED`, e nunca usar `head=skip` quando `priorStreamRejected == true`.
- **Cabeçalho de Álbuns/Playlists/Artistas:** manter scrim inferior intocado e scrim superior `artworkTopScrimBrush` (`statusBars + 92dp`) com botões superiores transparentes (sem fundo cinza/glass).
- **Regra Biblioteca → Downloads:** manter deduplicação por `videoId`, sincronização `VL`/`VLLM` ↔ `LM`, anti-loop de `STATE_FAILED`, limite de `60 min` apenas em lotes e nunca promover `STATE_NOT_DOWNLOADED` com apenas 1 faixa avulsa baixada.
- **`Compose Multiplatform Resources`:** usar `"` simples (nunca `\"`) em `composeResources/values*/strings.xml`; preferir placeholders posicionais (`%1$d`) como em `liked_songs_count`.
- **Gradle local (`/tmp/mb`):** manter `/tmp/mb-core` com `core-optimizations.patch` aplicado e `/home/antigravity/jpcmpc123/core` limpo.

## Bugs ou pendências em aberto
- Workflows **Muzix Android Release** e **Muzix Windows Release** disparados pela tag `v1.0.127`.
- Falha pré-existente não relacionada em `:data:jvmTest`: `BrowserCookieTest.selectsHeaderCookiesByHostPathAndExpiry`.

## Próximo passo exato
1. Validar publicação dos assets da `v1.0.125` no GitHub Releases.
2. Confirmar em uso real no Android e Desktop: cooldown do `VISIONOS`, fim dos loops `403` no `TrackCachePreloader` e no `WEB_CREATOR`, abertura rápida de álbuns com OMV e comportamento de `TrimMemory`.
