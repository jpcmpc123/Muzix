## Correção em Músicas que Gostei e Transição Limpa ao Sair do Player (v1.0.123)

### Interface & Player (`Muzix`)
- **Contagem em "Músicas que gostei":** substitui `Res.plurals.n_song` (formato legado `%d`) por `Res.plurals.liked_songs_count` (`%1$d música` / `%1$d músicas` / `%1$d song` / `%1$d songs`) em `LikedMusicPlaylistHeader` (`PlaylistScreen.kt`), corrigindo o texto literal `%d músicas`.
- **Sem flash da tela anterior ao abrir Artista/Listen Together/Vídeo/Login pelo player:** enquanto o `NowPlayingScreen` opaco cobre a tela inteira (`isShowNowPlaylistScreen && !isTabletLandscape`), o `NavHost` suprime transições (`EnterTransition.None` / `ExitTransition.None` via `suppressTransitions` em `AppNavigationGraph.kt`, `ListScreenGraph.kt` e `LibraryScreenGraph.kt`), e `animateDismiss` em `NowPlayingScreen.kt` navega e aguarda 2 frames (`withFrameNanos`) **antes** de deslizar o player para baixo — revelando diretamente a nova tela já pronta.
