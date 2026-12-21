## Reconciliação de Coleções (`LM`), Diálogos de Download & Curto-Circuito `age-restricted` (v1.0.109)

### Reconciliação e Fechamento de Coleções (`LM` / Playlists / Álbuns)
- **Desconto de `isUnavailable` e `isLive` na reconciliação:** `CollectionDownloadCoordinator.reconcileCollection` e o novo `reconcileCollectionIfIdle` passam a excluir faixas indisponíveis e lives ao verificar se todos os itens reproduzíveis já foram baixados, destravando coleções presas em `STATE_DOWNLOADING` (como a **Liked Music `LM`**).
- **Segurança para playlists paginadas:** `reconcileCollectionIfIdle` mescla a lista completa de `tracks` salva no Room (suportando prefixo `VL` / `VLLM`) para nunca avaliar o fechamento com apenas a primeira página de 100 faixas.
- **Preservação da regra Biblioteca → Downloads:** coleções em `STATE_NOT_DOWNLOADED` com apenas 1 faixa baixada avulsa continuam fora de Downloads.
- **ViewModels alinhados:** `PlaylistViewModel` (cache e refresh com atualização imediata da UI via `onStateResolved`, além de só gravar `STATE_DOWNLOADING` após `getFullTracks`), `AlbumViewModel` e `LocalPlaylistViewModel` (sem re-enfileirar indisponíveis/lives).

### Diálogos de Confirmação & Formatação de Strings
- **Título real exibido:** `PlaylistScreen`, `AlbumScreen` e `LocalPlaylistScreen` agora passam o título da coleção aos diálogos `cancel_download_confirm_body` e `remove_collection_download_confirm_body` em vez de mostrar `%1$s`.
- **Aspas corrigidas:** removido o escape literal `\"` em todas as 14 entradas afetadas de `values/strings.xml` e `values-pt/strings.xml` no Compose Multiplatform Resources (com teste de regressão automático).

### Curto-Circuito de `age-restricted` e `UNPLAYABLE`
- **Restrição de idade confirmada (`VISIONOS` + `WEB_REMIX`):** `DirectAudioFastPathState.isAgeRestricted` e `isCombinedAgeRestricted` encerram imediatamente (sem disparar/aguardar extratores nem `alt=true`), inclusive quando `VISIONOS` está em cooldown e o `WEB_REMIX` autenticado recusa por idade. Mantida a compatibilidade com os testes existentes de `isDefinitiveContentUnavailable`.
- **Detecção tipada nos extratores:** `AgeRestrictedContentException` e `"cannot be watched anonymously"` agora são reconhecidos em `Extractor.android.kt` e `Extractor.jvm.kt` como recusa definitiva (excluindo `bot check`), marcando `isUnavailable = true` no Room com opção **"Tentar novamente"** no menu `⋮`.
- **Aborto rápido do fallback `PipePipe`:** `HedgedStreamRace` (`shouldAbortFallback`) e `Extractor.android.kt` (`onDefinitiveRefusal` + guarda antes de `pipepipe.dev`/`local`) abortam os tiers restantes assim que `BravePipe` confirma recusa definitiva (`UNPLAYABLE` / privada / `age-restricted`), economizando ~1,6–2,3 s por faixa.
