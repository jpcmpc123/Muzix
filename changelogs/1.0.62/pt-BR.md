### 🎨 Tema Preto Puro sem flash na abertura
- Espelhamento síncrono do tema (`ThemeSnapshot`) antes do primeiro frame: quem usa **Preto Puro** não vê mais o flash rápido do fundo cinza/azulado ao abrir o app (incluindo fundo da janela inicial e splash dinâmico no Android 13+).
- Usuários dos modos **Claro** ou **Sistema** também passam a abrir diretamente com a cor e o contraste corretos das barras.

### 🎶 Letras no Player
- Tocar diretamente em uma linha sincronizada dentro do card de letra do player (estilos Spotify e Expressive) agora **pula a música para aquele trecho**, mantendo o card aberto. O botão **"Show"** e toques fora das linhas continuam abrindo a letra em tela cheia.

### ⚙️ Estabilidade e Rede
- **Capa animada (AMArtwork):** cancelamentos ao pular faixas não geram mais erros falsos nem disparam buscas extras em segundo plano.
- **Botão Próxima:** corrigida a piscada rápida em estado desabilitado (~70 ms) durante a troca de fila/faixa para não ignorar toques rápidos.
- **Tidal (AutoMix):** o intervalo de espera após erro 429 agora é salvo entre reinícios do app.
- **Logs:** redução de ruído e registro claro do motivo de re-extração em trocas de rede.
