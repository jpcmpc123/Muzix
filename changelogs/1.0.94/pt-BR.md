## Sistema de Downloads Renovado (v1.0.94)

### Resolução de streams e extratores (`core`)
- **Proteção contra falso positivo no PipePipe:** erros por faixa específica (`UNPLAYABLE`, `LOGIN_REQUIRED`, vídeo privado/removido, idade ou região) deixam de colocar o extrator `local`/`remote` em cooldown global para o restante da playlist.
- **Corte imediato de vídeos removidos/indisponíveis:** `YouTube.player` e `newPipePlayer` encerram em ~300 ms quando `WEB_REMIX` + `VISIONOS` confirmam indisponibilidade definitiva do conteúdo (em vez de cascatear ~14 s por todos os clientes).
- **Remoção do cliente aposentado `TVHTML5_SIMPLY`** dos fallbacks diretos e respeito rigoroso à qualidade configurada em `YouTube.download()` sem disparar tracking de playback ou requisições extras ao Tidal (`429`).
- **Downloads atômicos em `.part`:** escrita segura em arquivo temporário `.part` com movimentação atômica na conclusão, falha rápida em HTTP `403`/`404`/`410` e correção do loop de retentativas em `singleThreadedDownload`.

### Motor de downloads Android (`Media3`) e Desktop (`Windows JVM`)
- **Reutilização de `sharedMediaOkHttpClient`** no Media3 e remoção do `HEAD` síncrono de 403 antes do download.
- **Invalidação e renovação automática de URLs expiradas (`403`/`404`/`410`)** dentro do `DownloadHttpErrorDataSource` durante retentativas, mais timeout explícito de 25 s e erro terminal imediato (`UnrecoverableDownloadException`) para lives/faixas indisponíveis com limpeza automática de tombstones `STATE_FAILED`.
- **Concorrência otimizada e notificações consolidadas:** até 3 downloads paralelos, persistência incremental no Room (`O(1)` por transição) e uma única notificação resumo ao final do lote (`dl`/`falha`).
- **Desktop Windows (`media-jvm`):** sincronização de `_downloads`, semáforo com limite de 3 downloads simultâneos, cancelamento real de jobs, limpeza de `.part`/chunks órfãos, `isFullyDownloaded` e `permanentFailures`.

### Coordenador Global e UX (`Muzix`)
- **Novo `CollectionDownloadCoordinator`:** singleton global que persiste as faixas no Room antes de enfileirar, acompanha playlists/álbuns/playlists locais mesmo após sair da tela, conclui a coleção mesmo que 1–2 faixas sejam indisponíveis (emitindo aviso de resumo) e reconcilia estados ao iniciar o app.
- **Confirmação de cancelamento/remoção sem travar a UI:** removidos os `runBlocking { getString(...) }` das telas de Playlist, Álbum e Playlist Local; tocar no ícone durante/após o download agora abre diálogos de confirmação com proteção de faixas compartilhadas com outras coleções baixadas.
