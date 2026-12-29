## O que mudou na 1.0.141

- **Capa animada sem tela preta ao sair e voltar do app:** `MediaPlayerView` agora usa `TextureView` (respeitando transparência, recorte e transições do pager) e remonta a superfície de vídeo de forma limpa entre `ON_STOP` e `ON_START`, exibindo o pôster estático até o primeiro frame novo ser renderizado.
- **Capa animada instantânea ao trocar de música:** faixas que já possuem capa animada salva em cache agora carregam `canvasData` sincronamente no primeiro frame, eliminando o primeiro segundo sem capa.
- **Swipe lateral contínuo sem capa quadrada pequena:** o `HorizontalPager` pré-aquece e mantém o pôster full-bleed das faixas vizinhas com capa animada, evitando que a capa encolha para o formato pequeno ao passar pro lado.
