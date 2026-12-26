## Alinhamento e Fade-In da Seta de Voltar no Carregamento (v1.0.119)

### Interface (`Muzix`)
- **Seta de voltar alinhada no `Loading`:** em `PlaylistScreen.kt` e `LocalPlaylistScreen.kt`, o botão `<` do estado `Loading` agora usa `padding(horizontal = 12.dp, vertical = 4.dp)` (idêntico ao cabeçalho carregado), eliminando o deslocamento de `8 dp` para baixo durante a transição.
- **Fade-in suave em vez de aparição brusca:** a seta `<` do estado `Loading` em `PlaylistScreen.kt`, `AlbumScreen.kt` e `LocalPlaylistScreen.kt` agora compartilha o atraso de `150 ms` (`showSpinner`) com `AnimatedVisibility(fadeIn(180 ms) / fadeOut(120 ms))`. Em aberturas rápidas do cache (`< 150 ms`), a seta não aparece prematuramente sobre a Biblioteca e entra junto com toda a tela no fade; em carregamentos mais lentos, entra suavemente na posição exata final.
