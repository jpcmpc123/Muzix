## Estabilidade do Serviço de Mídia, Classificação de 403 e Telemetria de Timeout (v1.0.105)

### Android / Core
- **Fim do ciclo `Created → Destroyed → Warmup failed → Created` no `SimpleMediaService`:** removido o hack de auto-conexão `MediaController.Builder(...).buildAsync()` em `onCreate()`, registrada a `MediaLibrarySession` diretamente via `addSession(session)` e alterado `Media3ServiceModule.startService()` para bind-only (`BIND_AUTO_CREATE`).
- **Proteção contra destruição indevida no `onDestroy()` e ao minimizar:** `release()` agora roda apenas em `onTaskRemoved()` (e não em `onDestroy()` transitório), e `MainActivity` passou a manter o serviço vinculado em `onStop()` (desvinculando somente em `onDestroy()`), garantindo reprodução contínua ao minimizar durante o buffering inicial de faixas sem cache.
- **Fim do falso "offline" em `HTTP 403` nos 3 extratores:** adicionado `StreamResolutionException.Reason.EXTRACTOR_EXHAUSTED` (online com `playability=OK`, mas extratores/fallbacks esgotados). Isso evita marcar `lastOfflineErrors` ou `lastUnrecoverableErrors`, preserva mapeamentos `OMV → ATV`, e permite `evictAllPools()` + second chance imediato.
- **Telemetria `PlayTiming` em timeouts de 10 s:** `ExtractTiming` agora publica progresso incremental (`tier:in_flight`) e `YouTube.player()` registra uma única linha `PlayTiming ... cancelled stage=...` ao ser cancelado por `CancellationException`.
- **`VISIONOS`:** mantido o backoff `15m→30m→60m` + `bot_cooldown` como está.
