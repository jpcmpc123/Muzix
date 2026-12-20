## Alinhamento do Carregamento da Home no Android (v1.0.103)

### Android
- **HomeShimmer espelhando a Home carregada (`AndroidHomeShimmer`):** o esqueleto de carregamento da tela inicial no Android agora compartilha as mesmas medidas de [`AdapterItems.kt`](composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/ui/component/AdapterItems.kt) e [`HomeScreen.kt`](composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/ui/screen/home/HomeScreen.kt) via `AndroidHomeLayoutMetrics`, eliminando saltos verticais e distorções no `Crossfade`.
- **Seção `Quick picks`:** altura exata de `224.dp` (`4 × 56.dp`), miniaturas de `44.dp` com cantos `ArtworkShape` (`4.dp`), cabeçalho com altura real das linhas `bodySmall`/`headlineMedium` + ação à direita e peek da 2ª coluna na borda direita.
- **Prateleiras horizontais:** uso de `horizontalScroll(enabled = false)` para não espremer os cards, capas quadradas `160×160.dp` com cantos `4.dp`, padding lateral de `8.dp` e altura mínima baseada em `cardTextBlockFloor()`.
- **Cabeçalhos, espaçamento e isolamento:** correção da ordem `.clip()` antes de `.background()` nos headers, espaçamento `Arrangement.spacedBy(8.dp)` entre seções e preservação integral do layout atual do Desktop (`DesktopHomeShimmer`).
