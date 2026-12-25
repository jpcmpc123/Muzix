# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.113`** (`versionCode = 213`).
- `jpcmpc123/core`: branch `fix/playback-three-layers` (atualizado na `v1.0.113`).

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.112`:** modo offline/cache-first, promoção `playerCache → downloadCache`, Room v29 (`isUnavailable`), deduplicação `LM` (`560 tracks`), COPPA via `IOS_PRODUCER`, `TVHTML5`/`WEB_CREATOR` em `www.youtube.com` + `Origin`/`SAPISIDHASH(1P/3P)`, `sts` real do Faraday no `WEB_REMIX`, Opção A (`web == OK`), anti-loop `STATE_FAILED` na `LM`.
- **`v1.0.113` — P1 Paleta Dinâmica & Preview de Letra (`Muzix`):** `NowPlayingScreen.kt` lê `latestPaletteKey`/`latestEffectiveBitmap` (`rememberUpdatedState`) dentro do `snapshotFlow`, converte via `toReadableBitmap(128, 128)` antes de gerar paleta e mantém a cor anterior sem flash preto até resolver; `NowPlayingContentSpotify.kt` aplica `toReadableLyricsBackdrop` nas páginas adjacentes; `LyricText.kt` grava `color` explícito no `TextStyle`; linhas de preview acima do título (`NowPlayingContentSpotify.kt` e `NowPlayingContentM3Expressive.kt`) usam `SmoothMarqueeText` branco com sombra sutil e direção RTL.
- **`v1.0.113` — P2 Downloads, Zumbis & Faixas `> 60 min` (`core` + `Muzix`):** `DownloadUtils.kt` (Android) remove `STATE_STOPPED` e tarefas incompletas `> 60 min` no startup (preservando sempre `STATE_COMPLETED`), loga resumo diagnóstico (e em `MusicDownloadService.onTimeout`) e inclui `DownloadStallTracker` (`3` ciclos × `60 s`); `CollectionDownloadCoordinator.kt` pula faixas `> 60 min` em lotes sem `isUnavailable`, desconta-as em `resolveIdleCollectionState`, remove `STATE_STOPPED` de `ACTIVE_STATES` e evicta entradas órfãs de `_activeCollections` ao clicar novamente.
- **`v1.0.113` — P3 Debounce Cache-First & Cooldown `HTTP 429` (`core` + `Muzix`):** `LyricsLookupRequest.networkFetchDelayMs` + `LyricsResolver` aplicam atraso só após o cache local (`0 ms`); `SharedViewModel` usa `550 ms` em trocas automáticas (`0 ms` em retry manual/troca de provedor); `SimpMusicLyricsClient` usa `RateLimitCooldown` temporal (`45 s` padrão / `Retry-After` `10 s .. 120 s`) em leituras e escritas com `Logger.w`.
- **Release & testes (`v1.0.113`):** `gradle/libs.versions.toml`, `changelogs/1.0.113/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/213.txt`, `LyricsResolverTest`, `SimpMusicLyricsRateLimitTest`, `DownloadStateCombineTest`, `CollectionDownloadCoordinatorTest`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Host/Origin web & TV:** `TVHTML5`, `WEB_CREATOR`, `WEB`, `WEB_EMBEDDED`, `TVHTML5_SIMPLY` e `MWEB` devem sempre usar `https://www.youtube.com/youtubei/v1/player` com `Origin`/`X-Origin` e `SAPISIDHASH`/`1P`/`3P` da mesma origem; nunca enviar cookies para `googlevideo.com`.
- **Regra `web == OK` (Opção A):** nunca marcar `isUnavailable = true` quando `WEB_REMIX` retornar `OK` (protege Uploads pessoais como `CsRO0Yqe7Ic`).
- **Probe `GET Range: bytes=0-0`:** manter `GET` com `Range: bytes=0-0` e `User-Agent` web (`googlevideo.com` rejeita `HEAD` com `HTTP 403` em `IOS_PRODUCER`).
- **Regra Biblioteca → Downloads:** manter deduplicação por `videoId`, sincronização `VL`/`VLLM` ↔ `LM`, anti-loop de `STATE_FAILED`, limite de `60 min` apenas em lotes (nunca apagar `STATE_COMPLETED`) e nunca promover `STATE_NOT_DOWNLOADED` com apenas 1 faixa avulsa baixada.
- **`Compose Multiplatform Resources`:** usar `"` simples (nunca `\"`) em `composeResources/values*/strings.xml`.
- **Gradle local (`/tmp/mb`):** manter `/tmp/mb-core` com `core-optimizations.patch` aplicado e `/home/antigravity/jpcmpc123/core` limpo.

## Bugs ou pendências em aberto
- Workflows **Muzix Android Release** e **Muzix Windows Release** disparados pela tag `v1.0.113`.
- Falha pré-existente não relacionada em `:data:jvmTest`: `BrowserCookieTest.selectsHeaderCookiesByHostPathAndExpiry` (ordem de cookies).

## Próximo passo exato
1. Validar publicação dos assets da `v1.0.113` no GitHub Releases.
2. Confirmar no aparelho Android: troca de cores no player e tela de letras após a 1ª música, contraste branco legível no preview de letra acima do título, limpeza da notificação presa / fechamento da `LM` ignorando `ta2fO9EeoJ0` (> 60 min) e ausência de spam `HTTP 429` em skips rápidos.
