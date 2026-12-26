# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução, idioma e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.115`** (`versionCode = 215`).
- `jpcmpc123/core`: branch `fix/playback-three-layers` (atualizado na `v1.0.115`).

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.114`:** modo offline/cache-first, promoção `playerCache → downloadCache`, Room v29 (`isUnavailable`), deduplicação `LM` (`560 tracks`), COPPA via `IOS_PRODUCER`, `TVHTML5`/`WEB_CREATOR` em `www.youtube.com` + `Origin`/`SAPISIDHASH(1P/3P)`, `sts` real do Faraday no `WEB_REMIX`, Opção A (`web == OK`), anti-loop `STATE_FAILED` na `LM`, paleta dinâmica descongelada, preview de letra com contraste branco, limpeza/watchdog `> 60 min`, debounce cache-first `550 ms`, cooldown `HTTP 429` e correção de idioma misturado (`syncYouTubeLocale`, metadados localizados no Room preservando campos/downloads, `computeLibraryPlaylistsCacheHash`, `DesktopApp` BCP-47 + `key(selectedLanguage)`).
- **`v1.0.115` — P1 `VISIONOS` & Corte `headHttp403` (`core`):** `DirectAudioFastPathState` exige **2 rejeições em faixas distintas** em `5 min` (sem `markTrusted` intermediário) para cooldown global com backoff **`3m → 10m → 30m`** (1ª faixa apenas revoga `trustedUntilMs`); `YouTube.onStreamRejected` não encaminha mais `ytMusic.onStreamRejected` ao `BravePipe` quando o stream pertencia ao `VISIONOS`; `YouTube.fetchVisionOsAudio` usa `recordHeadRejected`; `Extractor` (`expect`/`actual` + `Ytmusic`) recebe `priorStreamRejected` e `Extractor.android.kt` / `ExtractorTierPolicy` fazem curto-circuito após `brave:headHttp403` (ou 2 tiers `403`) direto para `IOS_PRODUCER` sem marcar `pipepipe.dev`/`local` como quebrados nem invalidar o `Faraday`.
- **`v1.0.115` — P2 Sem Piscada em Álbuns e Playlists (`Muzix`):** `PlaylistScreen` usa enum estável `PlaylistLoadPhase` no `Crossfade` (sem remontar `LazyColumn`/Hero/Backdrop quando a rede atualiza o cache do Room); `PlaylistViewModel.getData` e `AlbumViewModel.updateBrowseId` são idempotentes para ID já carregado/em andamento; Hero/paleta comparam por `artworkIdentityKey` (keyed no ID); `ImageUrlUtils.rememberOptimizedImageRequest` usa URL normalizada (`sizedArtworkUrl`) como chave e `effectiveArtworkCrossfadeMs` zera `crossfade` em hit de RAM; spinner de `Loading` atrasado em `150 ms`; `launchSingleTop = true` em navegações para `PlaylistDestination` e `AlbumDestination`. Scrim/visual do cabeçalho inalterados.
- **`v1.0.115` — P3 Biblioteca Sem `W/Library: continuation` Repetido (`Muzix`):** `LibraryViewModel.youtubeLoggedIn` e `localTrackingEnabled` convertidos para `StateFlow` (`SharingStarted.Eagerly`); removido `clearYouTubePlaylist()` de `LibraryScreen`; `syncExistingPlaylistSummaries` compara capas por `artworkIdentityKey`; `NowPlayingBottomSheetViewModel` remove fetch no `init` e reaproveita o cache da biblioteca em memória.
- **Release & testes (`v1.0.115`):** `gradle/libs.versions.toml`, `changelogs/1.0.115/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/215.txt`, `DirectAudioFastPathTest`, `ExtractorTierPolicyTest`, `ImageUrlUtilsIdentityTest`, `LibraryLanguageCacheTest`, `CollectionDownloadCoordinatorTest`.
- **Pós-`v1.0.115` — Animação de entrada suave em Playlists e Álbuns (`Muzix`):** `ListScreenGraph.kt` define transições explícitas de navegação (`fade` + `slide` com `CubicBezierEasing(0.22f, 1f, 0.36f, 1f)`, entrada `380 ms`/`340 ms`, saída `340 ms`/`260 ms`) em `AlbumDestination`, `LocalPlaylistDestination` e `PlaylistDestination`; `PlaylistScreen.kt`, `AlbumScreen.kt` e `LocalPlaylistScreen.kt` usam `Crossfade` com fundo preto (`240 ms`, `FastOutSlowInEasing`) e reveal pós-primeiro-frame (`Animatable` keyed no ID + `withFrameNanos` + `alpha` em `graphicsLayer` de `340 ms`, sem `scale`/`translationY`), preservando o scrim e a eliminação de piscada; spinner de `Loading` em `PlaylistScreen` e `AlbumScreen` suavizado com `AnimatedVisibility` (`fadeIn(180)`/`fadeOut(120)`).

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
- Workflows **Muzix Android Release** e **Muzix Windows Release** disparados pela tag `v1.0.115`.
- Falha pré-existente não relacionada em `:data:jvmTest`: `BrowserCookieTest.selectsHeaderCookiesByHostPathAndExpiry`.

## Próximo passo exato
1. Validar publicação dos assets da `v1.0.115` no GitHub Releases.
2. Confirmar no Android e Desktop: carregamento rápido (`~350 ms`) mantido via `VISIONOS` mesmo após 1 faixa problemática, corte rápido para `IOS_PRODUCER` em `403`, ausência de piscada em Álbuns/Playlists e fim do `W/Library: continuation` repetido ao navegar.
