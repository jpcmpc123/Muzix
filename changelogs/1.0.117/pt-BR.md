## Abertura com Fade-Out / Fade-In em Álbuns e Playlists (v1.0.117)

### Interface & Navegação (`Muzix`)
- **Fade-out → fade-in estilo YouTube Music (Android + Desktop/JVM):** removido o deslize horizontal na entrada e saída de `AlbumDestination`, `PlaylistDestination`, `LocalPlaylistDestination` e `LibraryDynamicPlaylistDestination`. `AppNavigationGraph.kt`, `ListScreenGraph.kt` e `LibraryScreenGraph.kt` agora aplicam `fadeOut(150 ms, FastOutLinearInEasing)` na tela de saída e `fadeIn(240 ms, delay = 50 ms, FastOutSlowInEasing)` na tela de entrada, inclusive na Biblioteca/Início/Busca durante a ida e volta — eliminando o custo de translação horizontal em tela cheia e otimizando a abertura.
- **Reveal calibrado:** `PlaylistScreen.kt`, `AlbumScreen.kt` e `LocalPlaylistScreen.kt` ajustam o `Crossfade` para `200 ms` e o reveal pós-primeiro-frame (`withFrameNanos` + `alpha`) para `220 ms` (`FastOutSlowInEasing`), preservando o scrim do cabeçalho e a eliminação de piscada.
