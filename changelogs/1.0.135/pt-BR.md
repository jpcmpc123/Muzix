## Ajuste de Espaçamento na Tela Inicial (v1.0.135)

### Interface & Tela Inicial (`Muzix`)
- **Respiro inferior no carrossel hero (`HomeDiscoverSection`):** adicionado `bottom = 12.dp` no Android em `HomeSectionStyles.kt` (totalizando 20dp com o espaçamento da `LazyColumn`), evitando que a prateleira logo abaixo de "Suas descobertas diárias" — como **"ESTAÇÃO / Para ouvir junto"** — fique colada na borda inferior do carrossel.
- **Cabeçalho com subtítulo/strapline (`HomeSectionHeader`):** adicionado `top = 4.dp` na linha do cabeçalho e `bottom = 2.dp` no subtítulo em `AdapterItems.kt` quando `data.subtitle` estiver presente, equilibrando o espaçamento entre a strapline e o título em todas as prateleiras da Home.
