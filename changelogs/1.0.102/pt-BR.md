## Capas Offline para Músicas Baixadas e Em Cache (v1.0.102)

### Android
- **Armazenamento persistente de capas (`OfflineArtworkStore`):** músicas baixadas e em cache completo agora salvam a capa em `800px` no armazenamento persistente do app (`filesDir/offline_artwork`), deduplicada por álbum e com índice em memória `O(1)`.
- **Exibição instantânea offline no Player e MiniPlayer:** o `NetworkFirstInterceptor` serve capas persistidas diretamente (0 ms de rede, mesmo online), ignora timeouts quando offline e faz fallback automático entre resoluções disponíveis no `DiskCache` (`800px` ↔ `544px` ↔ `240px` ↔ `128px`).
- **Backfill automático pós-inicialização:** capas de músicas já baixadas ou em cache são promovidas do cache local (ou baixadas em segundo plano com concorrência limitada a 2) 15 s após abrir o app quando online.
- **Correções de URL e metadados:** fallbacks `http://i.ytimg.com` migrados para `https://`, correção de `artworkUri` `"null"` literal no `ExoPlayerAdapter` e fallback de `artworkUri` no `MiniPlayer`.
- **Contabilização e limpeza:** capas offline entram na categoria de downloads nas Configurações, não são apagadas por *Limpar cache de miniaturas* e arquivos órfãos são removidos automaticamente ao apagar downloads/cache.
