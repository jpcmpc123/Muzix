## O que mudou na 1.0.142

- **Spotify Canvas contínuo sem voltar para a capa quadrada:** o pôster/1º frame de faixas com Spotify Canvas agora é pré-aquecido em RAM (a partir do `CANVAS_CACHE` local ou da miniatura) para a faixa atual e as faixas vizinhas, evitando que o Canvas volte para a capa normal ao deslizar pro lado ou abrir o player.
- **Modo minimizado do Canvas estilo Spotify com os botões do Muzix:** ao tocar no Canvas para minimizar os controles, a faixa agora aparece ancorada acima da barra de navegação (sem cortar o artista nem vazar o card de letra abaixo), com a linha da letra, miniatura, título, artista, os botões do Muzix (`+` e `♡`) e uma barra de progresso fina interativa logo abaixo.
- **Log de erros mais limpo:** cancelamentos de busca do Spotify Canvas durante trocas rápidas de faixa não registram mais erro em `error.log`.
