# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.109`** (`versionCode = 209`), release em andamento via GitHub Actions.
- `jpcmpc123/core`: branch `fix/playback-three-layers` @ `055427b`.

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.107`:** `HeadTrustPolicy`, `OfflineArtworkStore`, Cache-First em playlists/álbuns, shuffle local offline, dedup `OMV↔ATV`, cooldown `UpdateFormat` e short-circuits offline/DNS.
- **`v1.0.108`:** promoção direta `playerCache → downloadCache` com despejo adiado, `ExtractorTierPolicy` unificada, detecção tipada de indisponibilidade, `FaradayJsDecoder` timeouts, `maxParallelDownloads = 2`, Room v29 (`SongEntity.isUnavailable`, `29.json`), UI/toast/retry (`SimpIcons.ErrorOutline`), auto-skip seguro e `error.log` zerado (10/10 assets publicados).
- **`v1.0.109` — Reconciliação de coleções (`LM` / Playlists / Álbuns / Local):** `CollectionDownloadCoordinator.reconcileCollection` e novo `reconcileCollectionIfIdle` descontam `isUnavailable` e `isLive` usando `resolveCollectionWithKey` (resolve `VL`/`VLLM` → `LM`) e a lista completa de `tracks` salva no Room (evita falso fechamento em playlists paginadas); `PlaylistViewModel` (cache/refresh + `onStateResolved`, `STATE_DOWNLOADING` apenas após `getFullTracks`), `AlbumViewModel` e `LocalPlaylistViewModel` alinhados (sem re-enfileirar indisponíveis/lives).
- **`v1.0.109` — Diálogos e strings:** passado o título real (`data.title` / `uiState.title`) nos 6 diálogos de `PlaylistScreen`, `AlbumScreen` e `LocalPlaylistScreen`; removido `\"` literal nas 14 linhas de `values/strings.xml` e `values-pt/strings.xml`.
- **`v1.0.109` — Curto-circuito `age-restricted` e `UNPLAYABLE` (`core` @ `055427b`):** `DirectAudioFastPathState.isAgeRestricted` / `isCombinedAgeRestricted` + `"cannot be watched anonymously"` (preservando `DirectAudioFastPathTest.kt:538,561,597`); `YouTube.kt` encerra imediatamente antes de extratores ou quando `VISIONOS` está em cooldown e `WEB_REMIX` recusa por idade (marcando `isUnavailable = true` no Room, com retry no menu `⋮`); `HedgedStreamRace` (`shouldAbortFallback`) e `Extractor.android.kt` (`onDefinitiveRefusal` + guarda antes de `pipepipe.dev`/`local`) abortam fallbacks após recusa definitiva do `BravePipe`; `AgeRestrictedContentException` espelhado em `Extractor.android.kt` e `Extractor.jvm.kt`.
- **Release & testes (`v1.0.109`):** `gradle/libs.versions.toml`, `changelogs/1.0.109/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/209.txt`, `CollectionDownloadCoordinatorTest.kt`, `StringResourcesFormattingTest.kt`, `DirectAudioFastPathTest.kt`, `HedgedStreamRaceTest.kt`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Armadilha do `isAvailable` legado:** nunca bloquear UI/playback/downloads em `!isAvailable`; usar exclusivamente `isUnavailable`.
- **Regra Biblioteca → Downloads:** exibir apenas coleções 100% baixadas (sobre faixas elegíveis não-indisponíveis/não-live) ou baixadas explicitamente; `reconcileCollectionIfIdle` nunca promove `STATE_NOT_DOWNLOADED` parcial e sempre consulta a lista completa do Room.
- **`Compose Multiplatform Resources`:** usar `"` simples (nunca `\"`) em `composeResources/values*/strings.xml` — protegido por `StringResourcesFormattingTest`.
- **Gradle local (`/tmp/mb`):** manter `/tmp/mb-core` com `core-optimizations.patch` aplicado e `/tmp/mb/androidApp` como cópia real; manter `/home/antigravity/jpcmpc123/core` limpo sem o patch.

## Bugs ou pendências em aberto
- Aguardando conclusão dos workflows **Muzix Android Release** e **Muzix Windows Release** para a tag `v1.0.109`.
- Verificações locais verdes: **668/668 testes unitários** (0 falhas), `core-optimizations.patch` → `PATCH_OK`, compilações Android Full, Android FOSS e Desktop OK.

## Próximo passo exato
1. Acompanhar os workflows Android e Windows da `v1.0.109` e confirmar os 10 assets publicados no GitHub Release `v1.0.109`.
2. Validar no aparelho Android: fechamento imediato da `LM` para `STATE_DOWNLOADED`, diálogo `"Stop downloading \"Liked Music\"?"` formatado sem `%1$s` nem `\"` e descarte imediato em faixas `age-restricted`/`UNPLAYABLE`.
