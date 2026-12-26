## Fade Ultra-Suave na Abertura de Álbuns e Playlists (v1.0.118)

### Interface & Performance de Renderização (`Muzix`)
- **Zero camadas offscreen extras durante o fade:** `PlaylistScreen.kt`, `AlbumScreen.kt` e `LocalPlaylistScreen.kt` substituem o conjunto `Crossfade` + `LazyColumn.graphicsLayer { alpha }` (que alocava múltiplas texturas RGBA full-screen na GPU e multiplicava 3 curvas de opacidade simultâneas) por um **curtain scrim único** (`drawRect` preto de `1f → 0f` apenas na fase de draw, sem recomposição por frame via `showRevealCurtain`).
- **Sem engasgo no primeiro frame:** o reveal aguarda **2 frames estáveis** (`withFrameNanos`) para concluir a medição inicial do `LazyColumn`, upload da capa e aquecimento dos shaders de `LiquidGlass`/`Haze` antes de deslizar a opacidade por `260 ms` com `LinearOutSlowInEasing`.
- **Curva de navegação mais fluida:** `AppNavigationGraph.kt` usa `LinearOutSlowInEasing` no `fadeIn` (`220 ms`, delay `40 ms`) em conjunto com `fadeOut` (`150 ms`, `FastOutLinearInEasing`), eliminando a zona morta inicial.
- **Menos disputa de CPU/IO na abertura:** `enqueueTrackArtworkPrefetch` nas telas de Playlist, Álbum e Playlist Local é adiado em `320 ms` para não competir com os frames do fade de entrada.
