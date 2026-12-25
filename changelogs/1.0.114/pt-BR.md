## Correção de Idioma Misturado após Troca de Idioma (v1.0.114)

### Sincronização de Locale & Cache (Android + Desktop/JVM)
- **Locale sincronizado imediatamente (`core` + `Muzix`):** `SettingsViewModel.changeLanguage` agora chama `commonRepository.syncYouTubeLocale(code)` antes de `changeLanguageNative(code)`. Os repositórios `PlaylistRepositoryImpl`, `AlbumRepositoryImpl`, `ArtistRepositoryImpl` e `HomeRepositoryImpl` (`getMoodData`, `getGenreData`) também garantem `ensureYouTubeAuthReady` antes das chamadas à API.
- **Metadados localizados no Room sem apagar dados:** `PlaylistViewModel` e `AlbumViewModel` atualizam `title`, `author`, `description` e `thumbnails` de registros já existentes (incluindo aliases `LM`/`VLLM`) preservando `tracks`, `downloadState`, `liked` e datas. `LibraryViewModel` também atualiza resumos existentes (`title`, `author`, `thumbnails` não vazios) ao carregar `getLibraryPlaylist()`.
- **ViewModels singleton e cache de biblioteca sensíveis ao idioma:** `LibraryViewModel` inclui `language` no hash de `YT_PLAYLISTS_CACHE_KEY` (`computeLibraryPlaylistsCacheHash`), invalida o cache e recarrega seções ao trocar idioma; `SearchViewModel` limpa o cache de humores/gêneros e consultas em cache e refaz o carregamento; `SharedViewModel` recompõe o `playlistName` do player a partir do Room quando o idioma muda.

### Desktop/JVM & Recursos `pt-BR`
- **BCP-47 completo e recomposição imediata no Desktop:** `DesktopApp.kt` passa o código `resolvedCode` completo (ex.: `pt-BR`) para `changeLanguageNative`, observa `dataStoreManager.language` e envolve `App(...)` em `key(selectedLanguage)` para refletir a troca sem reiniciar (sem recriar o `ImageLoader`).
- **Strings `pt-BR` faltantes:** adicionadas `notification_channel_name` e `lt_default_server_location` em `composeResources/values-pt/strings.xml`.
