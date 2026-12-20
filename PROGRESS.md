# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, reprodução e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main` @ `c7201f0`, tag **`v1.0.107`** (`versionCode = 207`), release publicada (10/10 assets).
- `jpcmpc123/core`: branch `fix/playback-three-layers` @ `8f56748`.

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.105`:** `HeadTrustPolicy` + backoff `VISIONOS`; `OfflineArtworkStore` (Android) + fallback offline no `NetworkFirstInterceptor`; `AndroidHomeShimmer` + `HomeHeaderClearanceSpacer`; fix da corrida no warmup do `SimpleMediaService` e telemetria `PlayTiming ... cancelled`.
- **`v1.0.106`:** eliminado flash (~1 s) de capa/fundo antigo ao abrir o player (`MediaServiceHandlerImpl.kt`, `SharedViewModel.kt`, `NowPlayingScreen.kt`, `ArtworkPagerLogic.kt`).
- **`v1.0.107` — Offline-first & Shuffle local:** Cache-First com revalidação silenciosa e short-circuit offline (`PlaylistViewModel.kt`, `AlbumViewModel.kt`, `PlaylistRepositoryImpl.kt`, `AlbumRepositoryImpl.kt`).
- **`v1.0.107` — Downloads avulsos & dedup `OMV↔ATV`:** persistência de `tracks`, vínculo seguro em download avulso, `albumId` preenchido em conflitos e leitura reativa (`OfflineCollectionMergeHelper.kt`, `DatabaseDao.kt`, `LocalDataSource.kt`, `PlaylistRepository.kt`, `SongRepository.kt`, `AlbumScreen.kt`, `PlaylistScreen.kt`, `ModalBottomSheet.kt`).
- **`v1.0.107` — Fim da tempestade de rede em background:** `updateFormat` removido do `downloadCache` e protegido no `playerCache`; cooldown de 5 min por `videoId` e guardas `!NetworkCoordinator.isOnline` / `OfflineError` (`Media3ServiceModule.kt`, `StreamRepositoryImpl.kt`, `LyricsResolver.kt`, `LyricsCanvasRepositoryImpl.kt`, `LetrasTranslationFetcher.kt`, `SongRepositoryImpl.kt`, `SharedViewModel.kt`).
- **`v1.0.107` — Timeouts e retry DNS:** `prettyPrint=false` duplicado removido em `nextCtoken`, timeouts `6s/10s` (`nextCtoken`) e `6s/12s` (`browse`), short-circuit offline em `Library` e fim do `attempt 2/2` em DNS (`Ytmusic.kt`, `PlaylistRepositoryImpl.kt`, `ArtistRepositoryImpl.kt`).
- **Release & testes:** `gradle/libs.versions.toml`, `changelogs/1.0.107/pt-BR.md`, `OfflineCollectionMergeHelperTest.kt`, `LyricsResolverTest.kt`, `LetrasOfflineAbortTest.kt`, `OfflineNetworkGuardsTest.kt`, `OfflineCollectionBehaviorTest.kt`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Regra Biblioteca → Downloads:** exibir apenas coleções 100% baixadas (`downloadState = 3`) ou baixadas explicitamente (`checkIsRestoring` limpa só se `tracks.none { it in downloadedCacheKeys }`). Download de 1 faixa avulsa nunca promove a coleção para Downloads.
- **`UpdateFormat`:** proibido disparar para faixas já presentes integralmente no `downloadCache`; no `playerCache` exigir `isOnline && !isRecentTransportFailure` + cooldown de 5 min por `videoId`.
- **Cache-First & dedup:** preservar cauda cacheada (`mergePlaylistTracksPreservingTail`) quando houver continuação e deduplicar `OMV↔ATV` priorizando a faixa baixada (`STATE_DOWNLOADED` > `MUSIC_VIDEO_TYPE_ATV`).
- **Gradle local (`/tmp/mb`):** módulos são flat (`:composeApp`, `:domain`, `:data`, `:media3`, etc.); em `:data:jvmTest` usar filtro `--tests "com.maxrave.data.mapping.*" --tests "com.maxrave.data.repository.*"`.

## Bugs ou pendências em aberto
- Nenhum bloqueador aberto no código após `v1.0.107` (734/734 testes locais verdes; builds Full, FOSS e Desktop OK; CI Android `50647131472` e Windows `50647131506` verdes).
- Pendente apenas validação em campo no aparelho Android com `v1.0.107` em 3G fraco / modo avião.

## Próximo passo exato
1. Instalar `Muzix-full-*-release.apk` (ou `foss`) da `v1.0.107` no Android.
2. Validar em 3G fraco/offline: abertura instantânea de playlists/álbuns baixados, aparição de faixas baixadas avulsas dentro do álbum/playlist offline e ausência de erros DNS/timeout em background.
3. Se surgir algum ajuste residual no novo `muzix-log-*.txt`, diagnosticar e planejar a `v1.0.108` (`versionCode = 208`).
