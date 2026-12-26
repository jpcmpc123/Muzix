## Contagem em Músicas que Gostei, Duração Estável e Minimização Suave do Player (v1.0.122)

### Interface & Player (`Muzix`)
- **Subtítulo em "Músicas que gostei":** `LikedMusicPlaylistHeader` (`PlaylistScreen.kt`) passa a exibir a quantidade de faixas localizada (`<N> músicas` / `<N> songs` via `Res.plurals.n_song` usando `maxOf(data.trackCount, tracks.size)`), eliminando o flash inicial de `"Playlist automática • Playlist"`.
- **Duração estável nas playlists (`8 h 49 min`):** `PlaylistScreen.kt` centraliza o cálculo de `playlistDurationLabel` e preserva a última duração estável por `id` (`lastStableDurationLabel`) durante a revalidação de playlists com continuação (> 100 faixas), evitando que as horas desapareçam temporariamente.
- **Minimização suave do player (`NowPlayingScreen.kt` / `NowPlayingOverlayState.kt`):** troca o easing do sheet para `CubicBezierEasing(0.32f, 0.72f, 0f, 1f)` (`160–320 ms`), adia `sheetController.isExpanded = false` para o fim do `animateOffsetTo` (zero recomposição no 1º frame da descida) e usa `onDismissAndNavigate` ao clicar em Artista, Listen Together ou vídeo em tela cheia — fazendo o player descer liso sem disputar a UI thread com a navegação.
