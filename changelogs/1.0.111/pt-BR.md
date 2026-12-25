## Suporte a Músicas Infantis (COPPA), Privado/`age-restricted` e Fail-Fast Offline (v1.0.111)

### Reprodução & Classificação (Android + Desktop/JVM)
- **COPPA / "para crianças":** atualizado `TVHTML5` (`7`) para o perfil Samsung Tizen `5.20260707` com decifração local via `FaradayCipherEngine` (`sts=20802`), adicionado `IOS_PRODUCER` (`92`, sem cipher/PO token) como fallback anônimo, adicionado `WEB_CREATOR` (`62`) autenticado, trocado `probeStreamUrl` de `HEAD` para `GET Range: bytes=0-0` (evitando falso `HTTP 403` do `googlevideo.com` em `IOS_PRODUCER`), ocultado `visitorData` da conta em clientes anônimos, ampliado `DIRECT_FALLBACK_BUDGET_MS` para `16 s`, corrigido `embedUrl` (`reddit.com`) em clientes embedded e estendido `SignatureCipher` para decifrar `n=` em URLs diretas.
- **Vídeos privados e com restrição de idade (`web == OK`):** adicionado `"inappropriate for some users"` e `isAuthenticatedPermanentLoginRefusal`; quando cliente autenticado confirma `LOGIN_REQUIRED` privado ou de idade (nunca em cookie expirado ou `BOT_CHECK`), classifica como `REFUSED_BY_YOUTUBE` e marca `isUnavailable = true` sem retries.

### Loop Offline & Coalescência *in-flight*
- **Zero loops offline:** adicionada `OfflineStreamException` com fail-fast (`C.TIME_UNSET`) em `LiveStreamAwareLoadErrorHandlingPolicy`; `CrossfadeExoPlayerAdapter`, `MediaServiceHandlerImpl` (sem apagar cache offline) e `MpvPlayerAdapter` pausam retries offline e aguardam reconexão; `WaveformReader` pula download offline se não estiver em cache; `SimpleMediaService.onDestroy()` chama `onServiceDestroyed()` para cancelar loaders/preloaders/resolves preservando a fila do Android Auto.
- **Menos requisições duplicadas:** coalescência *in-flight* com contagem de assinantes em `StreamRepositoryImpl.getStream()` e duplo-check de `getNewFormat()` dentro de `networkResolveMutex` em `DownloadUtils`.

### Sugestões & Logs
- `GetSearchSuggestionsResponse.Content.searchSuggestionsSectionRenderer` agora é opcional (varrendo todas as seções sem depender do índice); erros offline/`UnknownHostException` em comentários caem para `Logger.w`.
