### 🏠 Quick Picks Único na Home
- **Fim da duplicação do Quick picks:** removida a heurística estrutural que confundia a prateleira **Song mixes** com o **Quick picks** nativo e exibia dois blocos de Quick picks na Home. Agora o **Song mixes** preserva seu próprio lugar, o prefetch busca automaticamente o Quick picks verdadeiro em continuações e há trava dupla de unicidade (no domínio e na UI, permitindo no máximo 1 bloco no topo).
- **Cache atualizado:** migrado o cache local para `v2`, descartando snapshots antigos salvos com **Song mixes**.

### 🎤 Tela de Artista Mais Resiliente
- **Sem expulsão automática:** em falhas de rede ou trocas rápidas Wi-Fi/4G, a tela de Artista não fecha mais sozinha nem volta para a Home — agora exibe um botão claro **"Tentar novamente"** e botão de voltar.
- **Retry e parser seguro:** adicionada nova tentativa automática em `getArtistData`, log `W/Artist` visível em Release e remoção de asserções nulas (`!!` / `[0]`) para abrir corretamente artistas/canais com `musicHeaderRenderer` ou sem capa de fundo.
