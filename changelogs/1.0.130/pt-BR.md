## Abertura Fria Mais Ágil em Álbuns e Playlists (v1.0.130)

### Interface & Desempenho (`Muzix`)
- **Remoção do `withFrameNanos` redundante (`CollectionRevealCurtain.kt`):** reduzido o aquecimento de 3 frames (`2 + 1`) para 2 frames (`1` frame completo do conteúdo atrás da cortina opaca + `1` alinhamento de vsync no início do fade), mantendo exatamente os `200 ms` de tela preta com a seta voltar e deixando a primeira abertura fria bem mais próxima do ritmo suave das aberturas seguintes.
