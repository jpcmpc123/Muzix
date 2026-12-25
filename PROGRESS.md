# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.112`** (`versionCode = 212`).
- `jpcmpc123/core`: branch `fix/playback-three-layers` (atualizado na `v1.0.112`).

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.111`:** modo offline/cache-first, promoção `playerCache → downloadCache`, Room v29 (`isUnavailable`), deduplicação `LM` (`560 tracks`), COPPA via `IOS_PRODUCER` (`yYPA7Ve3_kg` OK em `3034 ms`), `TVHTML5` Samsung `5.20260707`, `OfflineStreamException` / `onServiceDestroyed()`, coalescência em `StreamRepositoryImpl`/`DownloadUtils`, `GetSearchSuggestionsResponse` opcional.
- **`v1.0.112` — P1 Host/Origin/`SAPISIDHASH` & Envios (`WEB_REMIX`):** `resolvePlayerEndpointConfig` em `Ytmusic.kt` roteia `WEB`/`WEB_CREATOR`/`WEB_EMBEDDED`/`TVHTML5`/`TVHTML5_SIMPLY`/`MWEB` para `https://www.youtube.com/youtubei/v1/player` com `Origin`/`X-Origin: https://www.youtube.com` (corrigindo `HTTP 400 Origin doesn't match Host for XD3` no `WEB_CREATOR` e perda de login no `TVHTML5`), mantendo clientes móveis em `youtubei.googleapis.com` sem `Origin`; `buildSapisidAuthorizationHeader` gera `SAPISIDHASH`/`SAPISID1PHASH`/`SAPISID3PHASH` com a origem exata do host; `FaradayJsDecoder` expõe `cachedSignatureTimestamp()` (evitando `sts` sintético no `WEB_REMIX`) com 1 retry autenticado de `WEB_REMIX` quando `web == OK` leva `HTTP 403` e `sts` real difere; `probeStreamUrl` envia `User-Agent` web (sem cookies para `googlevideo.com`); log diagnóstico conciso (`nDecoded`, `sts`, `itag`).
- **`v1.0.112` — P2 Opção A (`web == OK`):** nenhuma recusa de extrator ou cliente alternativo (`"This video is private"`, `age-restricted`) marca `REFUSED_BY_YOUTUBE` / `isUnavailable = true` quando `WEB_REMIX` responde `OK`.
- **`v1.0.112` — P3 Ordem COPPA vs Uploads:** `buildDirectFallbackClients` prioriza `IOS_PRODUCER` antes de `TVHTML5` em `visionos:unplayable` e pula anônimos indo direto para `TVHTML5 (true) → WEB_CREATOR (true)` quando `VISIONOS` responde `login_required` ou em bot-check.
- **`v1.0.112` — P4 Anti-loop `LM`:** `DownloadUtils` registra falha terminal de sessão em `permanentFailures` (sem `isUnavailable`) e remove entrada zumbi `STATE_FAILED` do `DownloadManager`; `CollectionDownloadCoordinator` fecha coleções `STATE_DOWNLOADING` quando o restante já falhou na sessão (preservando a invariante de `STATE_NOT_DOWNLOADED`), evita reinício redundante e sincroniza `LM` ↔ `VLLM`; `PlaylistViewModel` usa `getPlaylistNormalized` e ignora cliques duplicados em `downloadFullPlaylist()`.
- **Release & testes (`v1.0.112`):** `gradle/libs.versions.toml`, `changelogs/1.0.112/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/212.txt`, `YtmusicPlayerEndpointTest`, `DirectFallbackClientsTest`, `StreamResolutionClassificationTest`, `CollectionDownloadCoordinatorTest`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Host/Origin web & TV:** `TVHTML5`, `WEB_CREATOR`, `WEB`, `WEB_EMBEDDED`, `TVHTML5_SIMPLY` e `MWEB` devem sempre usar `https://www.youtube.com/youtubei/v1/player` com `Origin`/`X-Origin` e `SAPISIDHASH`/`1P`/`3P` da mesma origem; nunca enviar cookies para `googlevideo.com`.
- **Regra `web == OK` (Opção A):** nunca marcar `isUnavailable = true` quando `WEB_REMIX` retornar `OK` (protege Uploads pessoais como `CsRO0Yqe7Ic`).
- **Probe `GET Range: bytes=0-0`:** manter `GET` com `Range: bytes=0-0` e `User-Agent` web (`googlevideo.com` rejeita `HEAD` com `HTTP 403` em `IOS_PRODUCER`).
- **Regra Biblioteca → Downloads:** manter deduplicação por `videoId`, sincronização `VL`/`VLLM` ↔ `LM`, anti-loop de `STATE_FAILED` e nunca promover `STATE_NOT_DOWNLOADED` com apenas 1 faixa avulsa baixada.
- **`Compose Multiplatform Resources`:** usar `"` simples (nunca `\"`) em `composeResources/values*/strings.xml`.
- **Gradle local (`/tmp/mb`):** manter `/tmp/mb-core` com `core-optimizations.patch` aplicado e `/home/antigravity/jpcmpc123/core` limpo.

## Bugs ou pendências em aberto
- Workflows **Muzix Android Release** e **Muzix Windows Release** disparados pela tag `v1.0.112`.
- Falha pré-existente não relacionada em `:data:jvmTest`: `BrowserCookieTest.selectsHeaderCookiesByHostPathAndExpiry` (ordem de cookies).

## Próximo passo exato
1. Validar publicação dos assets da `v1.0.112` no GitHub Releases.
2. Confirmar no aparelho Android: reprodução/download de Upload pessoal (`CsRO0Yqe7Ic`), `WEB_CREATOR`/`TVHTML5` autenticados sem `HTTP 400`, `IOS_PRODUCER` primeiro em COPPA e `LM` fechando limpa sem loop.
