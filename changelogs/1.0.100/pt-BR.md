## Reprodução Mais Rápida e Resiliente, Menos Travamentos (v1.0.100)

### Reprodução
- **Tetos de tempo:** 15 s no playback interativo, 12 s na atualização de formato em segundo plano e 10 s no extrator; sem internet, a falha é imediata (sem esperas longas).
- **Cache de áudio OMV → ATV:** formatos em cache passam a respeitar a duração da versão de áudio (ATV), evitando descartes indevidos e novas resoluções desnecessárias.
- **Pulo automático de faixas irrecuperáveis:** ao falhar, o player avança para a próxima faixa, limitado a 3 pulos consecutivos (Android e Desktop).
- **Bot-check e cifra:** o caminho rápido de áudio respeita o período de bot-check, e falhas de build da cifra têm cooldown de 5 minutos.

### Rede
- **Compressão HTTP:** corrigida a corrida no fechamento do `BrotliEncoder`; a prioridade agora é gzip > deflate > brotli.

### Interface
- Tocar novamente na aba atual volta à raiz dela, sem empilhar telas Home duplicadas.
- Nome do idioma nas Configurações atualiza ao trocar de idioma; logs de busca de idioma reduzidos.
