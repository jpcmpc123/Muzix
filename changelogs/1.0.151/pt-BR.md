### Novidades da v1.0.151

- **Videoclipes abrem diretamente no modo Vídeo:**
  - Ao clicar em um videoclipe (`isVideo == true`) em primeiro plano e online, o player agora inicia diretamente no modo **Vídeo** (mantendo músicas normais no modo **Áudio** e preservando economia de bateria em segundo plano ou offline). Ao tocar em **Mudar para áudio**, permanece no modo áudio sem reiniciar o vídeo.
- **Capa oficial quadrada (`1:1`) corrigida no modo Áudio para videoclipes (OMV):**
  - Corrigida a busca da capa oficial do álbum (`lh3.googleusercontent.com`) quando o videoclipe tem duração diferente da faixa de estúdio (ex.: introdução/encerramento de clipe) ou quando o resultado de `FILTER_SONG` vem sem `musicVideoType`, exibindo a capa real do álbum no modo Áudio em vez de um recorte do clipe.
  - Adicionado recorte automático de faixas pretas também para `sddefault.jpg` quando não houver capa de álbum disponível.
