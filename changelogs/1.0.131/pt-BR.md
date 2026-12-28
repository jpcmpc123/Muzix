## Barra Superior Fixa Estilo YouTube Music em Álbuns e Playlists (v1.0.131)

### Interface (`Muzix`)
- **Barra fixa unificada ao rolar (`CollectionPinnedTopBar.kt`, `PlaylistScreen.kt`, `AlbumScreen.kt`, `LocalPlaylistScreen.kt`):** os ícones do topo (voltar `<`, pesquisar `🔍` e mais `⋮`) agora ficam sempre fixos na mesma posição enquanto a página rola — sem sumir nem mudar de lugar.
- **Transição para preto sólido + título ao subir a página:** assim que o cabeçalho rola para cima, a barra superior transita suavemente para preto sólido (`Color.Black`) com linha divisória sutil e revela o nome do álbum ou playlist ao lado da seta voltar.
- **Remoção do coração no topo:** removido o botão de coração (`HeartCheckBox`) do topo tanto dos álbuns quanto das playlists (retrato e paisagem).
- **Topo das capas mais escuro estilo YouTube Music (`UIExt.kt`):** `artworkTopScrimBrush` reforçado (`topAlpha = 0.82f`, `holdFraction = 0.28f`) e fixado no topo da tela sobre a arte em rolagem, mantendo horas, ícones da barra de status e botões superiores sempre legíveis mesmo sobre capas claras.
