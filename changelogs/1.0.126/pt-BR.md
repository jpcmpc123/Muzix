## Pausa Suave de 200 ms no Fade de Álbuns e Playlists (v1.0.126)

### Interface & Animações (`Muzix`)
- **Respiro de `200 ms` no fundo preto com a seta voltar (`PlaylistScreen.kt`, `AlbumScreen.kt`, `LocalPlaylistScreen.kt`):** ao abrir Álbuns, Playlists do YouTube e Playlists Locais, a cortina preta com a seta unificada permanece visível por no mínimo `200 ms` desde a entrada na tela (via `TimeSource.Monotonic`), reproduzindo o ritmo de transição fade-through do YouTube Music sem adicionar atraso extra quando o carregamento de rede já levou ≥200 ms.
