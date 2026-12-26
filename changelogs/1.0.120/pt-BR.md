## Artistas sem Slide (com Loading Central) e Seta de Voltar Visível (v1.0.120)

### Interface & Navegação (`Muzix`)
- **Página de Artistas sem deslize lateral (`ArtistDestination` / `ArtistScreen.kt`):** `AppNavigationGraph.kt` e `ListScreenGraph.kt` aplicam a mesma transição pura de **fade-out → fade-in** (`150 ms` / `220 ms`, delay `40 ms`) ao abrir e fechar páginas de artistas, inclusive na tela de origem.
- **Loading central e reveal suave em Artistas:** `ArtistScreen.kt` exibe imediatamente o indicador de carregamento (`CenterLoadingBox`) no centro sobre fundo preto durante `ArtistScreenState.Loading` e revela a página carregada suavemente via curtain scrim na fase de draw (`260 ms`, `LinearOutSlowInEasing` após 2 frames estáveis, sem recomposição por frame).
- **Seta `<` sempre visível no `Loading`:** removido o atraso/fade (`AnimatedVisibility`) da seta de voltar em `PlaylistScreen.kt`, `AlbumScreen.kt` e `LocalPlaylistScreen.kt`, mantendo o alinhamento corrigido (`horizontal = 12.dp, vertical = 4.dp` nas playlists e `12.dp` nos álbuns).
