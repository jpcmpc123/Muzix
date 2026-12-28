## Pausa Determinística de `200 ms` no Preto ao Abrir Álbuns e Playlists (v1.0.129)

### Interface & Animações (`Muzix`)
- **Sincronização real com a transição do `NavHost` (`CollectionRevealCurtain.kt`, `ListScreenGraph.kt`, `AppNavigationGraph.kt`):** a montagem da lista (`LazyColumn`), capas e shaders agora só começa depois que a transição de entrada do `NavHost` (`fadeOut` de `140 ms` + `fadeIn` de `30 + 130 ms` = `160 ms`) realmente termina (`AnimatedContentScope.transition`), eliminando travamentos durante o fade-out da tela anterior e impedindo que aberturas em cache pulem ou encurtem a pausa preta.
- **Exatamente `200 ms` de tela preta + seta voltar em toda abertura (`PlaylistScreen.kt`, `AlbumScreen.kt`, `LocalPlaylistScreen.kt`):** o relógio monotônico de `200 ms` só começa quando o preto puro + seta com brilho total já estão visíveis, enquanto o conteúdo pré-aquecido carrega invisível atrás da cortina preta opaca e depois faz o fade suave (`240 ms`) apenas na fase de desenho.
- **Saída limpa ao voltar (`PostExit` latch):** o estado de conclusão da entrada fica travado após assentar, evitando qualquer piscada preta ao pressionar Voltar.
- **Spinner sem piscada:** o indicador de carregamento só aparece `280 ms` após o preto puro assentar (apenas em carregamentos realmente lentos de rede).
