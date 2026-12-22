## Correção de Músicas Infantis (COPPA) & Deduplicação da Paginação `LM` (v1.0.110)

### Reprodução & Classificação (`web == OK`)
- **Faixas "para crianças" (COPPA) desbloqueadas:** quando o `WEB_REMIX` retorna `status == OK`, recusas genéricas `"This video is not available"` de extratores anônimos (`VISIONOS` / `BravePipe`) deixam de pular `alt=true`, deixam de chamar `markDefinitiveUnavailable` e não são classificadas como `REFUSED_BY_YOUTUBE`. Falha após fallback com `web == OK` agora é tratada como transitória (`EXTRACTOR_EXHAUSTED`, sem gravar `isUnavailable = true`); apenas `web != OK` ou recusa explícita de vídeo privado/removido/copyright marca indisponibilidade definitiva.
- **Limpeza one-shot no startup:** na primeira abertura da `v1.0.110`, executa reset único `isUnavailable = 0` no Room (protegido por flag no `DataStoreManager`) antes de `reconcileOnStartup`, destravando faixas marcadas por engano na `1.0.109`.

### Paginação & Fechamento da Playlist `LM`
- **Sem paginação concorrente:** `PlaylistViewModel` serializa `getContinueTrack` com `paginationMutex`, cancela cadeias antigas ao iniciar nova busca/scroll, rastreia tokens já vistos e deduplica faixas por `videoId` ao acumular páginas, salvar no Room e montar fila.
- **Reconciliação com IDs únicos e match `LM`/`VLLM`:** `CollectionDownloadCoordinator` normaliza a chave canônica (`VLLM` → `LM`) também em `downloadPlaylist`, `cancelCollectionDownload` e `removeCollectionDownload`, e usa `distinct()` em todas as etapas de reconciliação (mantendo a regra de 1 faixa avulsa não promover a coleção).
