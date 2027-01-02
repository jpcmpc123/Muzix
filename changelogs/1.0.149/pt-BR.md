### Novidades da v1.0.149

- **Descoberta confiável de clipes oficiais em músicas (fallback `FILTER_VIDEO`):**
  - Contas não-Premium/anônimas do YouTube Music não recebiam o campo `counterpart` na API `next`. Adicionado fallback inteligente via busca `FILTER_VIDEO` com filtro estrito por título, artista e duração (`VideoCounterpartMatcher`), liberando o botão **Mudar para vídeo** para músicas com clipe oficial.
- **Layout do vídeo borda a borda e capa quadrada `1:1` no modo áudio:**
  - No modo **Vídeo**, o player agora ocupa **100% da largura de borda a borda** logo abaixo da barra superior (sem margens laterais nem cantos arredondados), mantendo 100% a identidade visual do Muzix abaixo (pílula `Mudar para áudio`, miniatura `48.dp`, controles e cards).
  - No modo **Áudio**, a capa volta sempre ao formato quadrado `1:1` com `ArtworkShape` e `ContentScale.Crop`, inclusive em faixas de vídeo direto.
