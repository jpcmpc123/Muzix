# PROGRESS — Muzix

## Objetivo atual e branch/versão
- Estabilização de modo offline, downloads, extratores, reprodução, idioma e UX do Muzix (Android Full/FOSS + Windows Desktop).
- `jpcmpc123/Muzix`: branch `main`, tag **`v1.0.114`** (`versionCode = 214`).
- `jpcmpc123/core`: branch `fix/playback-three-layers` (atualizado na `v1.0.114`).

## O que foi concluído e arquivos modificados
- **`v1.0.101`–`v1.0.113`:** modo offline/cache-first, promoção `playerCache → downloadCache`, Room v29 (`isUnavailable`), deduplicação `LM` (`560 tracks`), COPPA via `IOS_PRODUCER`, `TVHTML5`/`WEB_CREATOR` em `www.youtube.com` + `Origin`/`SAPISIDHASH(1P/3P)`, `sts` real do Faraday no `WEB_REMIX`, Opção A (`web == OK`), anti-loop `STATE_FAILED` na `LM`, paleta dinâmica descongelada, preview de letra com contraste branco, limpeza/watchdog `> 60 min`, debounce cache-first `550 ms` e cooldown `HTTP 429`.
- **`v1.0.114` — P1 Locale Imediato & Repositórios (`core` + `Muzix`):** `CommonRepository.syncYouTubeLocale` + `CommonRepositoryImpl`; `SettingsViewModel.changeLanguage` chama `syncYouTubeLocale(code)` antes de `changeLanguageNative(code)`; `ensureYouTubeAuthReady` adicionado em `PlaylistRepositoryImpl.getPlaylistData`, `AlbumRepositoryImpl.getAlbumData`, `ArtistRepositoryImpl.getArtistData`, `HomeRepositoryImpl.getMoodData` e `HomeRepositoryImpl.getGenreData`.
- **`v1.0.114` — P2 Room Metadata Localizado & ViewModels Singleton (`core` + `Muzix`):** `DatabaseDao`/`LocalDataSource`/`PlaylistRepository`/`AlbumRepository` ganharam `updatePlaylistMetadata`, `updatePlaylistSummary` e `updateAlbumMetadata` com `CASE WHEN :campo != ''` (preservando `tracks`, `downloadState`, `liked`, datas e campos vazios); `PlaylistViewModel` (incluindo aliases `LM`/`VLLM`) e `AlbumViewModel` atualizam metadados existentes; `LibraryViewModel` inclui `language` em `computeLibraryPlaylistsCacheHash`, invalida cache/seções na troca de idioma e sincroniza resumos via `syncExistingPlaylistSummaries`; `SearchViewModel` limpa cache/estado de humores e refaz busca na troca de idioma; `SharedViewModel.playlistNameJob` recompõe `playlistName` localizado a partir do Room.
- **`v1.0.114` — P3 Desktop/JVM & Strings `pt-BR` (`Muzix`):** `DesktopApp.kt` mantém código BCP-47 completo (`resolvedCode`), observa `dataStoreManager.language`, chama `changeLanguageNative(selectedLanguage)` e envolve `App(...)` em `key(selectedLanguage)` (sem recriar `ImageLoader`); `composeResources/values-pt/strings.xml` completa `notification_channel_name` e `lt_default_server_location`.
- **Release & testes (`v1.0.114`):** `gradle/libs.versions.toml`, `changelogs/1.0.114/pt-BR.md`, `fastlane/metadata/android/{pt-BR,en-US}/changelogs/214.txt`, `YouTubeAuthSyncTest`, `LibraryLanguageCacheTest`.

## Decisões técnicas importantes (NÃO desfazer)
- **Submódulo `core`:** nunca alterar o ponteiro do submódulo `core` em `Muzix`; o CI troca pelo fork `fix/playback-three-layers` e aplica `.github/patches/core-optimizations.patch` (sempre validar `git apply --check`).
- **Host/Origin web & TV:** `TVHTML5`, `WEB_CREATOR`, `WEB`, `WEB_EMBEDDED`, `TVHTML5_SIMPLY` e `MWEB` devem sempre usar `https://www.youtube.com/youtubei/v1/player` com `Origin`/`X-Origin` e `SAPISIDHASH`/`1P`/`3P` da mesma origem; nunca enviar cookies para `googlevideo.com`.
- **Regra `web == OK` (Opção A):** nunca marcar `isUnavailable = true` quando `WEB_REMIX` retornar `OK` (protege Uploads pessoais como `CsRO0Yqe7Ic`).
- **Probe `GET Range: bytes=0-0`:** manter `GET` com `Range: bytes=0-0` e `User-Agent` web (`googlevideo.com` rejeita `HEAD` com `HTTP 403` em `IOS_PRODUCER`).
- **Regra Biblioteca → Downloads:** manter deduplicação por `videoId`, sincronização `VL`/`VLLM` ↔ `LM`, anti-loop de `STATE_FAILED`, limite de `60 min` apenas em lotes (nunca apagar `STATE_COMPLETED`) e nunca promover `STATE_NOT_DOWNLOADED` com apenas 1 faixa avulsa baixada.
- **Locale & Room:** `YT_PLAYLISTS_CACHE_KEY` sempre inclui `language` via `computeLibraryPlaylistsCacheHash`; `updatePlaylistMetadata`/`updatePlaylistSummary`/`updateAlbumMetadata` nunca sobrescrevem com string vazia nem zeram `downloadState`/`liked`/`tracks`.
- **`Compose Multiplatform Resources`:** usar `"` simples (nunca `\"`) em `composeResources/values*/strings.xml`.
- **Gradle local (`/tmp/mb`):** manter `/tmp/mb-core` com `core-optimizations.patch` aplicado e `/home/antigravity/jpcmpc123/core` limpo.

## Bugs ou pendências em aberto
- Workflows **Muzix Android Release** e **Muzix Windows Release** disparados pela tag `v1.0.114`.
- Falha pré-existente não relacionada em `:data:jvmTest`: `BrowserCookieTest.selectsHeaderCookiesByHostPathAndExpiry` (ordem de cookies).

## Próximo passo exato
1. Validar publicação dos assets da `v1.0.114` no GitHub Releases.
2. Confirmar no Android e Desktop: após trocar idioma (`en-US` ↔ `pt-BR`), Biblioteca, `LM` ("Músicas marcadas com Gostei"), header do player, álbuns, artistas e humores/gêneros aparecem imediatamente no novo idioma sem flash inglês → português e sem reiniciar o Desktop.
