## Pausa Consistente de `300 ms` no Preto ao Abrir Álbuns e Playlists (v1.0.128)

### Interface & Animações (`Muzix`)
- **Ritmo idêntico na 1ª e nas aberturas em cache (`PlaylistScreen.kt`, `AlbumScreen.kt`, `LocalPlaylistScreen.kt`):** a cortina preta com a seta voltar agora segura `450 ms` desde a entrada na tela (`150 ms` do `fadeOut` da tela anterior + **`300 ms` reais** só no fundo preto com a seta), eliminando a abertura rápida demais quando o álbum ou playlist já está em cache na RAM.
- **Sem piscada do spinner:** o spinner de carregamento também aguarda `450 ms` antes de aparecer, mantendo os `300 ms` iniciais limpos (somente preto + seta voltar).
