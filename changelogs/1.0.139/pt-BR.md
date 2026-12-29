# Muzix v1.0.139

## Novidades e Correções

### Capa Animada Apple Music Instantânea no Frame 1 (Temas Spotify, M3 Expressive e Apple Music)
- **Fim do flash da capa quadrada estática ao abrir/reabrir o player:** criado cache LRU leve em RAM (`AnimatedArtworkVisualCache`, últimas 6 capas) guardando `(aspect, still, mesh)` por URL de capa animada. `AppleMusicAnimatedArtworkPage`, `AppleMusicMainView` e `AnimatedArtworkFrame` agora inicializam sincronamente no Frame 1 (`pageAlpha = 1f`, `durationMillis = 0`), eliminando o fade de `420 ms` e impedindo que a capa quadrada apareça antes da capa animada full-bleed.
- **Pré-aquecimento do poster e mesh com o player fechado:** `NowPlayingScreen` pré-carrega `canvas.thumbUrl` no cache do Coil e pré-calcula o `AppleMusicMesh` em `Dispatchers.Default` enquanto o player ainda está minimizado, garantindo abertura instantânea desde a primeira vez em que a música é aberta.
- **Recuperação de URL expirada em todos os temas:** `onDefinitiveUrlFailure` agora também é repassado para `AppleMusicAnimatedArtworkPage` nos temas Spotify/Classic e Material 3 Expressive.
