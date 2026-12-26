# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução, idioma e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.119`** (`versionCode = 219`).
- `jpcmpc123/core`: branch `fix/playback-three-layers` (atualizado na `v1.0.115`).

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.114`:** modo offline/cache-first, promoção `playerCache → downloadCache`, Room v29 (`isUnavailable`), deduplicação `LM` (`560 tracks`), COPPA via `IOS_PRODUCER`, `TVHTML5`/`WEB_CREATOR` em `www.youtube.com` + `Origin`/`SAPISIDHASH(1P/3P)`, `sts` real do Faraday no `WEB_REMIX`, Opção A (`web == OK`), anti-loop `STATE_FAILED` na `LM`, paleta dinâmica descongelada, preview de letra com contraste branco, limpeza/watchdog `> 60 min`, debounce cache-first `550 ms`, cooldown `HTTP 429` e correção de idioma misturado (`syncYouTubeLocale`, metadados localizados no Room preservando campos/downloads, `computeLibraryPlaylistsCacheHash`, `DesktopApp` BCP-47 + `key(selectedLanguage)`).
- **`v1.0.115` — P1 `VISIONOS` & Corte `headHttp403` (`core`):** `DirectAudioFastPathState` exige **2 rejeições em faixas distintas** em `5 min` (sem `markTrusted` intermediário) para cooldown global com backoff **`3m → 10m → 30m`** (1ª faixa apenas revoga `trustedUntilMs`); `YouTube.onStreamRejected` não encaminha mais `ytMusic.onStreamRejected` ao `BravePipe` quando o stream pertencia ao `VISIONOS`; `YouTube.fetchVisionOsAudio` usa `recordHeadRejected`; `Extractor` (`expect`/`actual` + `Ytmusic`) recebe `priorStreamRejected` e `Extractor.android.kt` / `ExtractorTierPolicy` fazem curto-circuito após `brave:headHttp403` (ou 2 tiers `403`) direto para `IOS_PRODUCER` sem marcar `pipepipe.dev`/`local` como quebrados nem invalidar o `Faraday`.
- **`v1.0.115` — P2 Sem Piscada em Álbuns e Playlists (`Muzix`):** `PlaylistScreen` usa enum estável `PlaylistLoadPhase` (sem remontar `LazyColumn`/Hero/Backdrop quando a rede atualiza o cache do Room); `PlaylistViewModel.getData` e `AlbumViewModel.updateBrowseId` são idempotentes para ID já carregado/em andamento; Hero/paleta comparam por `artworkIdentityKey` (keyed no ID); `ImageUrlUtils.rememberOptimizedImageRequest` usa URL normalizada (`sizedArtworkUrl`) como chave e `effectiveArtworkCrossfadeMs` zera `crossfade` em hit de RAM; spinner de `Loading` atrasado em `150 ms`; `launchSingleTop = true` em navegações para `PlaylistDestination` e `AlbumDestination`. Scrim/visual do cabeçalho inalterados.
- **`v1.0.115` — P3 Biblioteca Sem `W/Library: continuation` Repetido (`Muzix`):** `LibraryViewModel.youtubeLoggedIn` e `localTrackingEnabled` convertidos para `StateFlow` (`SharingStarted.Eagerly`); removido `clearYouTubePlaylist()` de `LibraryScreen`; `syncExistingPlaylistSummaries` compara capas por `artworkIdentityKey`; `NowPlayingBottomSheetViewModel` remove fetch no `init` e reaproveita o cache da biblioteca em memória.
- **`v1.0.116`–`v1.0.119` — Fade Ultra-Suave e Seta Alinhada em Álbuns e Playlists (`Muzix`):** `AppNavigationGraph.kt`, `ListScreenGraph.kt` e `LibraryScreenGraph.kt` usam transição pura de `fadeOut(150 ms, FastOutLinearInEasing)` → `fadeIn(220 ms, delay = 40 ms, LinearOutSlowInEasing)` estilo YouTube Music em `AlbumDestination`, `PlaylistDestination`, `LocalPlaylistDestination` e `LibraryDynamicPlaylistDestination` (inclusive na tela de origem); `PlaylistScreen.kt`, `AlbumScreen.kt` e `LocalPlaylistScreen.kt` usam curtain scrim único na fase de draw (`revealScrimAlpha` `1f → 0f` em `260 ms` com `LinearOutSlowInEasing` após 2 `withFrameNanos`, controlado por `showRevealCurtain` para zero recomposição por frame), adiam `enqueueTrackArtworkPrefetch` em `320 ms`, alinham a seta `<` do `Loading` (`horizontal = 12.dp, vertical = 4.dp` em Playlists/Playlists Locais; `12.dp` em Álbuns) e aplicam `AnimatedVisibility(fadeIn(180)/fadeOut(120))` com atraso de `150 ms` na seta e spinner. Release: `gradle/libs.versions.toml`, `changelogs/1.0.119/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/219.txt`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Host/Origin web & TV:** `TVHTML5`, `WEB_CREATOR`, `WEB`, `WEB_EMBEDDED`, `TVHTML5_SIMPLY` e `MWEB` devem sempre usar `https://www.youtube.com/youtubei/v1/player` com `Origin`/`X-Origin` e `SAPISIDHASH`/`1P`/`3P` da mesma origem; nunca enviar cookies para `googlevideo.com`.
- **Regra `web == OK` (Opção A):** nunca marcar `isUnavailable = true` quando `WEB_REMIX` retornar `OK`.
- **Política `VISIONOS` & `headHttp403`:** manter 2 strikes em faixas distintas em `5 min` (`3m → 10m → 30m`), não punir `BravePipe` por stream do `VISIONOS`, e curto-circuito de `headHttp403` direto para `IOS_PRODUCER` sem quebrar PipePipe/Faraday.
- **Cabeçalho de Álbuns/Playlists:** nunca alterar o scrim nem o visual da capa no topo atrás da barra de status.
- **Regra Biblioteca → Downloads:** manter deduplicação por `videoId`, sincronização `VL`/`VLLM` ↔ `LM`, anti-loop de `STATE_FAILED`, limite de `60 min` apenas em lotes e nunca promover `STATE_NOT_DOWNLOADED` com apenas 1 faixa avulsa baixada.
- **`Compose Multiplatform Resources`:** usar `"` simples (nunca `\"`) em `composeResources/values*/strings.xml`.
- **Gradle local (`/tmp/mb`):** manter `/tmp/mb-core` com `core-optimizations.patch` aplicado e `/home/antigravity/jpcmpc123/core` limpo.

## Bugs ou pendências em aberto
- Workflows **Muzix Android Release** e **Muzix Windows Release** disparados pela tag `v1.0.119`.
- Falha pré-existente não relacionada em `:data:jvmTest`: `BrowserCookieTest.selectsHeaderCookiesByHostPathAndExpiry`.

## Próximo passo exato
1. Validar publicação dos assets da `v1.0.119` no GitHub Releases.
2. Confirmar no Android e Desktop: abertura/fechamento de Álbuns e Playlists com fade liso e seta `<` alinhada sem aparição brusca, carregamento rápido (`~350 ms`) via `VISIONOS` e fim do `W/Library: continuation` repetido ao navegar.
