# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.111`** (`versionCode = 211`).
- `jpcmpc123/core`: branch `fix/playback-three-layers` (atualizado na `v1.0.111`).

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.110`:** modo offline/cache-first, promoção `playerCache → downloadCache`, Room v29 (`isUnavailable`), reconciliação `LM` (`reconcileCollectionIfIdle`), deduplicação da paginação `LM` (`560 tracks`), reset one-shot `isUnavailable = 0` na `v1.0.110` e regra `web == OK`.
- **`v1.0.111` — P1 COPPA / "para crianças":** probe real com `FaradayJsDecoder` (`sts=20802`) confirmou que `WEB_EMBEDDED_PLAYER` retorna `Error 152-18` (com `embedUrl = youtube.com`) e `HTTP 403` sem PO token mesmo após `encryptedHostFlags` + `n=` decode; atualizado `TVHTML5` (`7`) para Samsung Tizen `5.20260707` (`HTTP 206` real decifrado localmente em ~9 ms), adicionado `IOS_PRODUCER` (`92`, `HTTP 206` real via `GET Range: bytes=0-0`), adicionado `WEB_CREATOR` (`62`) autenticado, trocado `probeStreamUrl` de `HEAD` para `GET Range: bytes=0-0` (Android + JVM), ocultado `visitorData` da conta em chamadas anônimas, `embedUrl = "https://www.reddit.com/"`, `DIRECT_FALLBACK_BUDGET_MS = 16_000L` e decifração `n=` para URLs diretas em `SignatureCipher`.
- **`v1.0.111` — P2 Privado/`age-restricted` com `web == OK`:** adicionado `"inappropriate for some users"` e `isAuthenticatedPermanentLoginRefusal` em `DirectAudioFastPath.kt`; `YouTube.kt` só marca `REFUSED_BY_YOUTUBE` / `isUnavailable = true` quando `withLogin && hasLoginCookie` confirmar recusa permanente (nunca em cookie expirado ou `BOT_CHECK`).
- **`v1.0.111` — P3 Loop offline & `onDestroy()`:** `OfflineStreamException` com fail-fast `C.TIME_UNSET` em `LiveStreamAwareLoadErrorHandlingPolicy`; guardas offline em `CrossfadeExoPlayerAdapter`, `MediaServiceHandlerImpl`, `MpvPlayerAdapter`, `Media3ServiceModule` e `WaveformReader`; `onServiceDestroyed()` em `SimpleMediaService.onDestroy()` cancela loaders/preloaders/resolves sem limpar a fila.
- **`v1.0.111` — P4 Coalescência & P5 Sugestões/Comentários:** `InFlightStreamCoalescer` com `refCount` em `StreamRepositoryImpl.getStream()`, duplo-check de `getNewFormat()` dentro de `networkResolveMutex` em `DownloadUtils.kt`, `searchSuggestionsSectionRenderer` opcional em `GetSearchSuggestionsResponse` (varrendo todas as seções) e `Logger.w` para erros offline/`UnknownHostException` em comentários.
- **Release & testes (`v1.0.111`):** `gradle/libs.versions.toml`, `changelogs/1.0.111/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/211.txt`, `DirectFallbackClientsTest`, `SignatureCipherTest`, `DirectAudioFastPathTest`, `StreamResolutionClassificationTest`, `GetSearchSuggestionsResponseTest`, `LiveStreamAwareLoadErrorHandlingPolicyTest`, `StreamRepositoryCoalescingTest`, `SongRepositoryCommentsTest`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Regra `web == OK`:** recusa genérica de extratores anônimos nunca pode bloquear `alt=true` nem gravar `isUnavailable = true` quando `WEB_REMIX` retorna `OK`; apenas `isAuthenticatedPermanentLoginRefusal` com `withLogin && hasLoginCookie` confirma privado/idade.
- **Probe `GET Range: bytes=0-0`:** `googlevideo.com` rejeita `HEAD` com `HTTP 403` em streams válidos do `IOS_PRODUCER`; manter `GET` com `Range: bytes=0-0`.
- **Regra Biblioteca → Downloads:** manter deduplicação por `videoId`, match `VL`/`VLLM` ↔ `LM` e nunca promover `STATE_NOT_DOWNLOADED` com apenas 1 faixa avulsa baixada.
- **`Compose Multiplatform Resources`:** usar `"` simples (nunca `\"`) em `composeResources/values*/strings.xml`.
- **Gradle local (`/tmp/mb`):** manter `/tmp/mb-core` com `core-optimizations.patch` aplicado e `/home/antigravity/jpcmpc123/core` limpo.

## Bugs ou pendências em aberto
- Workflows **Muzix Android Release** e **Muzix Windows Release** disparados pela tag `v1.0.111`.
- Falha pré-existente não relacionada em `:data:jvmTest`: `BrowserCookieTest.selectsHeaderCookiesByHostPathAndExpiry` (ordem de cookies).

## Próximo passo exato
1. Validar publicação dos assets da `v1.0.111` no GitHub Releases.
2. Confirmar no aparelho Android: músicas infantis (incluindo `PpBMAmZHo2I` logado via `TVHTML5` Samsung 5.x / `IOS_PRODUCER` / `WEB_CREATOR`), privados/idade marcando `isUnavailable` sem loop, ausência de loop offline após fechar o serviço e redução de resoluções duplicadas.
