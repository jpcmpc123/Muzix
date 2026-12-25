## Cores do Player/Letras, Downloads (`LM`/Faixas Gigantes) e Letras `HTTP 429` (v1.0.113)

### Interface do Player & Letras (Android + Desktop/JVM)
- **Paleta dinâmica descongelada (`NowPlayingScreen.kt`):** `snapshotFlow` agora lê `latestPaletteKey` e `latestEffectiveBitmap` (`rememberUpdatedState`) dentro do `LaunchedEffect(Unit)` para recalcular gradiente do player e fundo das letras em toda troca de faixa, com conversão segura via `toReadableBitmap` (evitando falha silenciosa de `HARDWARE` bitmap) e transição suave sem flash preto. Páginas adjacentes do pager também respeitam `toReadableLyricsBackdrop`.
- **Contraste do preview de letra acima do título:** `LyricText` grava explicitamente a cor no `TextStyle`, e a linha de preview acima do título (estilos Spotify/Clássico e M3 Expressive) troca `Crossfade + basicMarquee` por `SmoothMarqueeText` em branco puro com sombra sutil e direção RTL correta.

### Downloads & Playlist `LM`
- **Limpeza de zumbis e watchdog de estagnação (`core` Android):** no startup, `DownloadUtils` remove entradas zumbis em `STATE_STOPPED` e tarefas incompletas acima de `60 min` (preservando sempre downloads já em `STATE_COMPLETED`), registra resumo diagnóstico no log (e no `MusicDownloadService.onTimeout`) e aborta na sessão downloads travados sem progresso por 3 ciclos consecutivos (`~3 min`), sem marcar `isUnavailable = true`.
- **Limite de lote de `60 min` e destravamento da `LM` (`Muzix`):** `CollectionDownloadCoordinator` pula faixas acima de `60 min` (`3600 s`, lendo `durationSeconds` ou parsing de `duration`) nos downloads em lote sem marcar `isUnavailable = true`, desconta essas faixas no fechamento de `resolveIdleCollectionState` (evitando que `ta2fO9EeoJ0` derrube a `LM`), remove `STATE_STOPPED` de `ACTIVE_STATES` e evicta entradas órfãs de `_activeCollections` ao clicar novamente em baixar.

### Letras & Proteção `HTTP 429`
- **Debounce cache-first de `550 ms`:** `LyricsResolver` aplica `networkFetchDelayMs` após emitir o cache local (`0 ms`) e antes de consultar provedores online; `SharedViewModel` usa `550 ms` em trocas automáticas de faixa (`0 ms` em retry manual / troca de provedor).
- **Cooldown temporal no `SimpMusicLyricsClient`:** substitui a flag booleana por cooldown baseado em relógio (`45 s` padrão, respeitando `Retry-After` entre `10 s` e `120 s`), bloqueando leituras (`getLyrics`/`getTranslatedLyrics`) e escritas durante a janela com log em `Logger.w`.
