## Experiência Offline-First em Playlists/Álbuns & Menos Rede em Background (v1.0.107)

### Abertura Instantânea Offline-First (Playlists e Álbuns)
- **Cache-First com revalidação silenciosa:** `PlaylistViewModel` e `AlbumViewModel` agora exibem imediatamente o snapshot salvo no Room (sem spinner de carregamento), encerram sem requisições quando offline e só revalidam silenciosamente em background quando há rede disponível.
- **Shuffle local offline:** playlists abertas offline (ou sem `shuffleEndpoint`) agora embaralham e tocam as faixas locais imediatamente.
- **Short-circuit nos repositórios:** `getPlaylistData`, `getAlbumData` e `getLibraryPlaylist` evitam tentativas de rede quando `!NetworkCoordinator.isOnline` e rebaixam erros DNS/offline de `Logger.e` para `Logger.d`/`Logger.w`.

### Músicas Baixadas Avulsas em Álbuns e Playlists Offline
- **Persistência contínua de vínculos:** `PlaylistEntity.tracks` passa a ser atualizado preservando `downloadState`, `liked` e `inLibrary` em aberturas online, continuações, adição de faixas e downloads avulsos (`ensureTrackLinkedInPlaylist`), além de preenchimento automático de `song.albumId` em conflitos.
- **Mesclagem offline sem duplicatas (`OMV ↔ ATV`):** ao abrir álbuns offline, o app une `AlbumEntity.tracks` com faixas salvas com o mesmo `albumId` / `audioPlaylistId`, deduplicando pares `OMV`/`ATV` e priorizando a versão baixada.
- **Estado reativo de downloads:** `PlaylistViewModel` e `AlbumScreen` agora observam mudanças de download via Room `Flow` (`getSongsByListVideoIdAsFlow`).
- **Biblioteca → Downloads consistente:** coleções baixadas explicitamente continuam visíveis mesmo se novas músicas não baixadas entrarem depois; baixar 1 faixa avulsa nunca inclui a coleção inteira na aba Downloads.

### Menos Tempestade de Rede em Background
- **`UpdateFormat`:** removido completamente para faixas já baixadas no `downloadCache`, condicionado a `isOnline && !isRecentTransportFailure` no `playerCache`, e protegido com cooldown de 5 minutos por `videoId` + registro de falha de transporte em timeout.
- **Letras, traduções, Canvas e metadados:** adicionadas guardas `!NetworkCoordinator.isOnline` em `LyricsResolver`, `LyricsCanvasRepositoryImpl` (`SimpMusic`, `Canvas`, traduções e `AMArtwork`), `SharedViewModel.loadLyricsTranslation` e `SongRepositoryImpl` (`getSongInfo`, `getLikeStatus`), além de aborto imediato (`OfflineError`) no `LetrasTranslationFetcher`.

### Timeouts de Biblioteca & Retry DNS de Artistas
- **`Ytmusic.nextCtoken` / `browse`:** removido o parâmetro `prettyPrint=false` duplicado em `nextCtoken`, adicionado timeout explícito (`6 s / 10 s`) e ajustado `browse` para `6 s / 12 s`.
- **`ArtistRepositoryImpl`:** adicionado short-circuit offline e interrupção imediata no primeiro erro de DNS/offline (sem `attempt 2/2`).
