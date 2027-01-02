### Novidades da v1.0.148

- **Modo Áudio ↔ Vídeo sob demanda no player (100% identidade Muzix):**
  - Removida a opção global antiga de vídeo nas Configurações — toda música começa sempre em modo áudio puro (zero download ou decodificação de vídeo automática, economizando bateria e dados).
  - Novo botão discreto em vidro translúcido **Mudar para vídeo / Mudar para áudio** acima do título da faixa quando houver vídeo direto ou clipe oficial (counterpart do YouTube Music), mantendo a posição de reprodução, a fila e a identidade visual do Muzix (paleta dinâmica, `ArtworkShape`, miniatura `48.dp` e controles originais).
  - Player de vídeo `16:9` com seletor de qualidade (engrenagem no topo direito) e botão de tela cheia horizontal (canto inferior direito).
  - Proteção estrita de bateria e `MediaCodec`: pausa imediatamente o host de capas animadas ao entrar em vídeo (retomando limpo ao voltar para áudio), desativa a trilha de vídeo e libera a superfície em `ON_STOP` (mantendo o áudio e preservando a rotação para tela cheia), volta automaticamente para áudio se ficar offline ou se o stream de vídeo falhar, e reseta para áudio em trocas de faixa/crossfade.
- **Refinamentos de letras:**
  - Bloqueio total de vazamento de letras estáticas (`UNSYNCED`) em remixes/versões derivadas e faixas instrumentais (`YTM_OFFICIAL`, `SIMPMUSIC`, `UNISON`, `LETRAS`, `YOUTUBE` e cache Room antigo mesmo offline), com revalidação única `lyrics_v8_revalidated_ids`.
  - Remoção confiável do título da música na linha 0 (janela `<= 10 s`, sem depender de intervalo artificial entre linhas) e persistência automática da letra limpa no cache Room.
  - Supressão da legenda sincronizada desalinhada quando o clipe oficial (counterpart) tiver duração diferente da faixa do álbum (`> 6 s`), sem sobrescrever o cache da música original.
