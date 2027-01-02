### Novidades da v1.0.150

- **Modo Vídeo corrigido de ponta a ponta (descoberta, troca instantânea e renderização):**
  - A busca de clipes oficiais via `FILTER_VIDEO` agora lê tanto `SongItem` quanto `VideoItem` (como a API `WEB_REMIX` realmente retorna), rejeitando automaticamente *Lyric Video*, *Official Audio*, *Visualizer*, *Karaoke*, *Shorts*, *Remix* e *Live* e aceitando introduções estendidas de clipes oficiais.
  - Eliminada a condição de corrida assíncrona no `CrossfadeExoPlayerAdapter` que revertia o modo vídeo imediatamente após clicar em **Mudar para vídeo**, além do bypass do áudio promovido (`OMV → ATV`) durante o vídeo sob demanda para evitar desincronia e travamento.
  - O player de vídeo no `NowPlayingScreen` agora usa `TextureView` sempre montado com liberação de superfície limpa e transição imediata no 1º frame, além de aviso discreto em caso de vídeo indisponível ou offline.
- **Capa oficial quadrada (`1:1`) em faixas de vídeo (OMV) sem bordas pretas:**
  - Faixas de vídeo com miniatura `ytimg.com` agora resolvem a capa oficial quadrada (`lh3.googleusercontent.com`) em primeiro plano tanto no modo Áudio quanto na miniatura do modo Vídeo (com fallback seguro e corte exclusivo das faixas pretas de `hqdefault.jpg`).
