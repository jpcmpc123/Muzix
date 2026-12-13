## Restauração e Otimização de Descobertas Diárias na Home (v1.0.97)

### Home & Carrossel Hero Nativo (`core` + `Muzix`)
- **Carrossel "Suas descobertas diárias" restaurado sem perder a posição original do YouTube:** prateleiras nativas retornadas pelo YouTube Music agora ativam o `HomeDiscoverSection` (`HorizontalCenteredHeroCarousel`) mesmo quando o feed mistura clipes `16:9` ou varia o cabeçalho (`moreEndpoint` / `itemsPerColumn`), exibindo apenas o conteúdo nativo enviado pelo YouTube (sem fallback sintético) e mantendo a proteção contra colisão com *Escolhas rápidas* (`Quick picks`).
- **Otimização completa de CPU, RAM e Main Thread preservando 100% do design:**
  - Pré-computação imutável dos cards (`DiscoverCardUi`) e elevação de tipografia escura/cores, forma (`28.dp`) e placeholder para fora do loop de cards (removendo instanciações repetidas de tema por card).
  - Isolamento de hover, zoom (`hoverZoom`), botão flutuante (`HoverPlayButton`) e barra horizontal exclusivamente para **Desktop** (zero alocações/animações de hover no Android touch).
  - Capas do carrossel otimizadas para `600 px` (`THUMB_HEADER_HERO_PX`) com `rememberRamFirstTransform` e *prefetch* deslizante leve apenas dos cards adjacentes `[atual - 1 .. atual + 2]`.
  - Remoção de `runBlocking` na Main Thread ao tocar no card para iniciar a rádio (`radioLabel` pré-resolvido em composição).
