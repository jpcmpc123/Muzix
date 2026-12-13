## Melhorias no Pipeline de Recomendações, Fila Contínua & Paridade Desktop (v1.0.99)

### Rádios e Recomendações Mais Rápidos e Consistentes
- **`SONG_CLICK` em 1 único round-trip:** `getRelatedData` passa a consultar `RDAMVM<videoId>` diretamente em 1 requisição (reduzindo a latência ao clicar em uma faixa), mantendo fallback automático para o endpoint `automixPreviewVideoRenderer` quando necessário.
- **Filtro `preferAudioVariant` desde o início nas telas de Rádio:** `PlaylistRepositoryImpl.getRadio` agora aplica a preferência de áudio e deduplicação já nas ~50 primeiras faixas (em vez de filtrar apenas nas páginas seguintes).
- **Filtro de conteúdo explícito na origem:** quando bloqueado nas configurações, faixas explícitas deixam de entrar previamente nas filas geradas pela API (incluindo correção no parser de continuações de playlist), mantendo o bloqueio reativo como rede de segurança.

### Fila Contínua (`Endless Queue`) Previsível e Segura
- **Destravada para listas dinâmicas online:** **Favoritas**, **Em Cache**, **Mais Tocadas**, **Recap Mensal**, **Curtidas do Artista**, **Top Tracks**, **Analytics**, **Sugestões de Playlists** e **Artista → Músicas Populares** agora estendem normalmente com rádio contínua quando a função está ativada e há internet.
- **Sempre finita onde você espera:** **Baixadas** (mesmo online), **Áudio Local (On-Device)** e **Podcasts** agora permanecem estritamente finitos via `allowEndlessQueue = false` e `EndlessQueuePolicy`, evitando consumo inesperado de dados móveis ou rádios musicais após episódios.

### Correções de Fila & Paridade Desktop/JVM
- **Artista → Músicas Populares:** clicar em uma faixa popular agora enfileira todas as populares do artista em sequência antes de entrar na rádio contínua.
- **Sugestões de Playlists (Locais e Online):** corrigido o bug que tocava o índice `0` ao clicar em sugestões de playlists locais e liberado **Adicionar à fila** quando a fila contínua está desativada.
- **Desktop/JVM (`JvmMediaPlayerHandlerImpl`):** alinhamento com o Android em `loadMore`, proteção `try/finally` contra travamento em `STATE_INITIALIZING`, remoção de chamadas `runBlocking`, suporte a `continuation != null` em listas curtas e `toggleRadio()` sem reiniciar a música atual do segundo `0:00`.
