## Correção do Salto Vertical no Primeiro Carregamento da Home (v1.0.104)

### Home
- **Espaçamento determinístico do cabeçalho desde o 1º frame:** substituída a medição pós-layout (`topAppBarHeightPx` inicializado em `0` + `onGloballyPositioned`) por `WindowInsets.statusBars` + `AndroidHomeLayoutMetrics.HeaderRowHeight` (`56.dp`) através de `HomeHeaderClearanceSpacer`.
- **Fim do salto de `177 px` (`88.5 dp`) na primeira abertura:** `HomeShimmer` e o primeiro item da `LazyColumn` já nascem posicionados exatamente abaixo da barra de status e dos chips `All`/`Mood`, evitando aparecer atrás do cabeçalho e descer após a recomposição inicial.
- **Indicador de pull-to-refresh e barra de rolagem alinhados:** `PullToRefreshDefaults.Indicator` e `VerticalScrollBar` agora usam o mesmo offset determinístico (`statusBars` + `56.dp`).
- **Desempenho e isolamento:** elimina uma recomposição completa da `HomeScreen` no cold start e mantém o Desktop (`DesktopHomeShimmer`) preservado com `WindowInsets.statusBars = 0.dp` (`64.dp` finais).
