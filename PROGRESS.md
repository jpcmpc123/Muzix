# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.108`** (`versionCode = 208`), release em andamento via GitHub Actions.
- `jpcmpc123/core`: branch `fix/playback-three-layers` @ `a78efec`.

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.105`:** `HeadTrustPolicy` + backoff `VISIONOS`; `OfflineArtworkStore` (Android) + fallback offline no `NetworkFirstInterceptor`; `AndroidHomeShimmer` + `HomeHeaderClearanceSpacer`; fix da corrida no warmup do `SimpleMediaService` e telemetria `PlayTiming ... cancelled`.
- **`v1.0.106`:** eliminado flash (~1 s) de capa/fundo antigo ao abrir o player (`MediaServiceHandlerImpl.kt`, `SharedViewModel.kt`, `NowPlayingScreen.kt`, `ArtworkPagerLogic.kt`).
- **`v1.0.107`:** Cache-First em playlists/álbuns, shuffle local offline, persistência de `tracks` / dedup `OMV↔ATV`, cooldown `UpdateFormat` e short-circuits offline/DNS (662/662 testes após `v1.0.108`, CI Android & Windows 10/10 assets publicados).
- **`v1.0.108` — Reaproveitamento do `playerCache` & despejo adiado:** promoção direta `playerCache → downloadCache` quando `itag` (ou `highQualityTwinOf`) bate com qualidade de download (ou `downloadQuality == quality` sem `NewFormatEntity`); tolerância `max(16 KB, 1%)` em `shouldEvictForEncodeChange`; despejo adiado até troca de `NetworkCoordinator.activeMediaId` ou `STATE_COMPLETED`; guarda de URI vazia em `DownloadHttpErrorDataSource.open`.
- **`v1.0.108` — Extratores, cancelamento & concorrência:** `ExtractorTierPolicy` unificando `HeadTrustPolicy` (reiniciando streak mesmo em 403 pós-`HEAD`) e sondagem espaçada (`>= 60 s`); padrões de login + exceções tipadas R8-safe; `ExtractRefusal` classificando `web=OK` + recusa como `REFUSED_BY_YOUTUBE` e pulando `alt=true`; cancelamento imediato em `extractFallbackStreams`; `HttpTimeout` (`5s/6s/8s`) + `withTimeoutOrNull(4s)` no `FaradayJsDecoder`; `maxParallelDownloads = 2` (Android/Desktop) + espaçamento de `250 ms` apenas em resolução de rede.
- **`v1.0.108` — Room v29 (`isUnavailable`), UI, Retry & Auto-Skip:** `SongEntity.isUnavailable` (`DEFAULT 0`, `AutoMigration 28 → 29`, `schemas/.../29.json`) e `Track.isUnavailable`; `SimpIcons.ErrorOutline` + scrim escuro e texto esmaecido em `SongFullWidthItems` e `MiniPlayer` (mobile/desktop); toque direto exibe toast `"Música indisponível"` sem tentar tocar/buscar letras/poluir fila; menu `⋮` mantém ação **"Tentar novamente"** (`RetryUnavailable`); `CollectionDownloadCoordinator` ignora indisponíveis concluindo em `STATE_DOWNLOADED`; `MediaServiceHandlerImpl`/`JvmMediaPlayerHandlerImpl` fazem auto-skip limitado (pausando se todas restantes estiverem indisponíveis); logs esperados rebaixados para `Logger.w`.
- **Release & testes (`v1.0.108`):** `gradle/libs.versions.toml`, `changelogs/1.0.108/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/208.txt`, `ExtractorTierPolicyTest.kt`, `StreamResolutionClassificationTest.kt`, `StreamRepositoryEncodeEvictionTest.kt`, `DownloadPlayerCacheReuseTest.kt`, `RoomMigration28To29Test.kt`, `PlaylistParserUnavailableTest.kt`, `CollectionDownloadCoordinatorTest.kt`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Armadilha do `isAvailable` legado:** `SongEntity.isAvailable` e `Track.isAvailable` são hardcoded `false` em parsers antigos — nunca bloquear UI/playback/downloads em `!isAvailable`; usar exclusivamente `isUnavailable`.
- **Regra Biblioteca → Downloads:** exibir apenas coleções 100% baixadas (`downloadState = 3`) ou baixadas explicitamente; faixas indisponíveis puladas em `CollectionDownloadCoordinator` permitem conclusão limpa em `STATE_DOWNLOADED`.
- **`UpdateFormat`:** proibido disparar para faixas já presentes integralmente no `downloadCache`; no `playerCache` exigir `isOnline && !isRecentTransportFailure` + cooldown de 5 min por `videoId`.
- **Gradle local (`/tmp/mb`):** copiar `core` para `/tmp/mb-core` com `core-optimizations.patch` aplicado e `androidApp` como cópia real (evita erro de symlink no `MergeResources`); manter `/home/antigravity/jpcmpc123/core` sem o patch.

## Bugs ou pendências em aberto
- Aguardando conclusão dos workflows **Muzix Android Release** e **Muzix Windows Release** para a tag `v1.0.108`.
- Verificações locais verdes: **662/662 testes unitários** (0 falhas), `core-optimizations.patch` → `PATCH_OK`, compilações Android Full, Android FOSS e Desktop OK.

## Próximo passo exato
1. Acompanhar os workflows Android e Windows da `v1.0.108` e confirmar os assets publicados no GitHub Release `v1.0.108`.
2. Validar em aparelho Android real: promoção instantânea `playerCache → downloadCache`, comportamento visual/toast/retry em faixas indisponíveis e conclusão de playlists com faixas indisponíveis.
