### 🏠 Quick Picks Sempre Presente na Home
- **Garantia em 5 camadas:** mesmo quando o YouTube Music omite a prateleira **Quick picks** ou a envia em páginas mais profundas do feed, o Muzix agora busca até 6 continuações (com retry automático) e, se ainda não vier, gera sugestões de rádio personalizadas em tempo real, aproveita faixas da própria Home, restaura o último cache salvo da conta ou recorre ao histórico/curtidas locais — mantendo **Quick picks** sempre no topo da Home principal.
- **Parser & Detecção blindados:** corrigido o descarte silencioso de músicas em carrosséis quando a 3ª coluna não possui link de álbum (ex.: contagem de reproduções), adicionado reconhecimento por subtítulo (*"Start radio from a song"* / *"Inicie um rádio..."*) e estrutura da prateleira, e removida a exclusão indevida do 2º artista em colaborações no Quick picks.

### ⚙️ Estabilidade de Reprodução
- **Auto-recuperação de decoder (`4006` / `MediaCodec`):** se o Android reclamar os recursos do decoder Opus em segundo plano por pressão de memória (`ERROR_CODE_DECODING_RESOURCES_RECLAIMED`), o player agora recria o codec automaticamente na posição atual em vez de travar em estado de erro.
- **Diagnóstico em Release:** adicionada linha compacta `I/Home` nos logs informando quantas prateleiras carregaram e a origem do Quick picks.
