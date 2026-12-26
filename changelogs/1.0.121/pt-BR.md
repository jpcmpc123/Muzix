## Seta de Voltar Unificada sem Piscada em Álbuns e Playlists (v1.0.121)

### Interface (`Muzix`)
- **Uma única seta `LiquidGlassIconButton` compartilhada entre `Loading` e `Success`:** em `PlaylistScreen.kt`, `AlbumScreen.kt` e `LocalPlaylistScreen.kt`, o `headerBackdrop` foi elevado para o `Box` externo e todas as setas duplicadas (`Loading`, retrato, paisagem e `LikedMusicPlaylistHeader`) foram substituídas por uma única seta `LiquidGlassIconButton` posicionada acima do curtain de reveal.
- **Zero piscada e mesmo brilho durante todo o fade:** a seta já entra com o círculo e brilho definitivos no fade de navegação, permanece montada durante a transição `Loading → Success` e nunca some atrás do curtain nem muda de posição.
