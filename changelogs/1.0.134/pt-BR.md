## Correção do Carrossel Hero na Tela Inicial (v1.0.134)

### Interface & Tela Inicial (`Muzix`)
- **Carrossel hero restrito a "Suas descobertas diárias":** corrigido `HomeItem.isDiscoverCarouselShelf()` em `HomeScreen.kt` para exigir estritamente `isDailyDiscoverShelf()`, impedindo que outras prateleiras de músicas com capas quadradas sem `moreEndpoint` — como **"Apresentações ao vivo" / "Live performances"** — fossem renderizadas como carrossel hero gigante (`HomeDiscoverSection`).
- **Testes unitários atualizados:** `HomeDiscoverShelfTest.kt` validando a manutenção do carrossel hero nas prateleiras nativas de descobertas diárias e a rejeição de "Apresentações ao vivo" / "Live performances" e prateleiras genéricas de músicas.
