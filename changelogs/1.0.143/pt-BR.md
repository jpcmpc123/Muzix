### Correções
- **Spotify Canvas sem pausas inesperadas**: adicionada proteção de sessão no `attach`/`detach` do player compartilhado de capas animadas para evitar que saídas atrasadas de páginas anteriores pausem o Canvas da faixa atual, eliminação da corrida do `warmup` enquanto o player está aberto, reconexão automática da superfície caso o `ExoPlayer` seja recriado sob pressão de memória (`onTrimMemory`) e recuperação automática em `STATE_ENDED` ou erros transitórios de reprodução.

### Melhorias visuais
- **Refinamento do Canvas minimizado**: degradê inferior mais suave e gradual sem faixa preta dupla, scrim sutil no topo para legibilidade do cabeçalho sobre Canvas claros, miniatura quadrada nítida (`48dp` preservando o recorte característico do Muzix), barra de progresso mais fina (`2.5dp`) e espaçamento vertical mais equilibrado — mantendo intactos os botões e a identidade visual do Muzix.
