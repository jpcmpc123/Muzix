# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.110`** (`versionCode = 210`).
- `jpcmpc123/core`: branch `fix/playback-three-layers` (atualizado na `v1.0.110`).

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.109`:** modo offline/cache-first, promoção `playerCache → downloadCache`, Room v29 (`isUnavailable`), reconciliação `LM` (`reconcileCollectionIfIdle`), diálogos sem `%1$s`/`\"` e short-circuit `age-restricted` (10/10 assets publicados na `v1.0.109`).
- **`v1.0.110` — Correção COPPA / "para crianças" (`web == OK`):** `DirectAudioFastPathState.isExplicitPrivateOrRemovedReason` diferencia recusa genérica (`"This video is not available"`) de vídeo privado/removido/copyright; `YouTube.kt` não pula `alt=true`, não chama `markDefinitiveUnavailable` e trata falha com `web == OK` como `EXTRACTOR_EXHAUSTED` transitório (nunca grava `isUnavailable = true`); `Extractor.android.kt` e `Extractor.jvm.kt` deixam de abortar tiers irmãos em recusa genérica; reset one-shot `isUnavailable = 0` (`resetAllUnavailable` + flag `unavailable_reset_v110_done` em `SharedViewModel`) antes de `reconcileOnStartup`.
- **`v1.0.110` — Deduplicação e serialização da paginação `LM`:** `PlaylistViewModel` serializa `getContinueTrack` com `paginationMutex`, rastreia `seenContinuationTokens`, cancela jobs concorrentes e deduplica por `videoId` ao acumular páginas, salvar no Room e montar fila; `CollectionDownloadCoordinator` normaliza `VLLM` ↔ `LM` em `downloadPlaylist`/`cancelCollectionDownload`/`removeCollectionDownload` e usa `distinct()` na reconciliação.
- **Release & testes (`v1.0.110`):** `gradle/libs.versions.toml`, `changelogs/1.0.110/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/210.txt`, `DirectAudioFastPathTest`, `StreamResolutionClassificationTest`, `CollectionDownloadCoordinatorTest`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Regra `web == OK`:** recusa genérica de extratores anônimos nunca pode bloquear `alt=true` nem gravar `isUnavailable = true` quando `WEB_REMIX` retorna `OK`.
- **Regra Biblioteca → Downloads:** manter deduplicação por `videoId`, match `VL`/`VLLM` ↔ `LM` e nunca promover `STATE_NOT_DOWNLOADED` com apenas 1 faixa avulsa baixada.
- **`Compose Multiplatform Resources`:** usar `"` simples (nunca `\"`) em `composeResources/values*/strings.xml`.
- **Gradle local (`/tmp/mb`):** manter `/tmp/mb-core` com `core-optimizations.patch` aplicado e `/home/antigravity/jpcmpc123/core` limpo.

## Bugs ou pendências em aberto
- Workflows **Muzix Android Release** e **Muzix Windows Release** disparados pela tag `v1.0.110`.

## Próximo passo exato
1. Validar publicação dos 10 assets da `v1.0.110` no GitHub Releases.
2. Confirmar no aparelho Android: músicas infantis tocando via `alt=true` após limpeza one-shot, `LM` deduplicada (~560 faixas) e fechando em `STATE_DOWNLOADED`.
