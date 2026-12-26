## Degradê Escuro no Topo e Botões Limpos em Playlists, Álbuns e Artistas (v1.0.124)

### Interface (`Muzix`)
- **Degradê escuro desvanecido no topo (`artworkTopScrimBrush` em `UIExt.kt`):** adiciona um fade suave em curva smoothstep (`62% → 0%` preto) no topo das capas em tela cheia de `PlaylistScreen.kt`, `AlbumScreen.kt`, `LocalPlaylistScreen.kt` e `ArtistScreen.kt` (`statusBars + 92dp`), garantindo leitura nítida da hora/ícones da barra de status e dos botões superiores mesmo em capas claras (estilo YouTube Music), preservando intacto o scrim inferior da capa.
- **Botões superiores sem fundo cinza/vidro:** substitui o botão voltar `LiquidGlassIconButton` e as pílulas `.liquidGlass(...)` do topo por `IconButton` transparentes com ícones brancos limpos nas telas de Playlists (incluindo "Músicas que gostei"), Álbuns, Playlists Locais e Artistas.
