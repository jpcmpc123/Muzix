## Downloads Inteligentes, Extratores Mais Rápidos & UI de Indisponíveis (v1.0.108)

### Reaproveitamento do `playerCache` nos Downloads
- **Promoção local sem rede:** faixas já completas no `playerCache` agora são promovidas diretamente para o `downloadCache` quando o `itag` salvo corresponde à qualidade de download (ou ao par equivalente `ITAG.highQualityTwinOf`). Se o registro `NewFormatEntity` não estiver no Room, a promoção ocorre apenas quando a qualidade de download coincide com a de reprodução.
- **Tolerância a pequenas variações de encode:** `StreamRepositoryImpl` evita despejar o cache em pequenas diferenças de `contentLength` (`<= max(16 KB, 1%)`) quando `itag` e duração (`< 2 s`) coincidem.
- **Despejo adiado durante reprodução:** remoções de `playerCache` para faixas em reprodução agora são adiadas e drenadas automaticamente quando `NetworkCoordinator.activeMediaId` muda (ou no `STATE_COMPLETED`).
- **Guarda de URI vazia:** `DownloadHttpErrorDataSource.open` falha rapidamente com `IOException` caso um span seja despejado no meio da cópia.

### Extratores, Cancelamento & Concorrência de Downloads
- **Política unificada (`ExtractorTierPolicy`):** unifica `HeadTrustPolicy` entre `local`, `pipepipe.dev` e `brave`, reiniciando a confiança mesmo quando uma faixa verificada por `HEAD` é rejeitada com 403, e espaçando sondagens de tiers pulados (`>= 60 s`).
- **Padrões de login & exceções tipadas (R8-safe):** adicionados padrões de `"please sign in"` / `"login_required"` / `"faça login"` e checagens tipadas (`is ContentNotAvailableException`, `PrivateContentException`, etc.) sem confundir desafios anti-bot com indisponibilidade definitiva.
- **Classificação correta (`REFUSED_BY_YOUTUBE`):** `ExtractRefusal` registra recusas definitivas de conteúdo dos extratores para evitar retries desnecessários (`alt=true`) e classificar `web=OK` + recusa como `REFUSED_BY_YOUTUBE`.
- **Cancelamento real e timeouts:** `extractFallbackStreams` passa a cancelar imediatamente o extrator em andamento; `FaradayJsDecoder` (Android/JVM) recebeu `HttpTimeout` (`5s/6s/8s`) e `withTimeoutOrNull(4s)`.
- **Concorrência reduzida:** `maxParallelDownloads` reduzido de `3` para `2` (Android e Desktop) com espaçamento de `250 ms` apenas na resolução de rede.

### Indisponíveis na UI, Retry & Auto-Skip (Room v29)
- **Nova coluna `isUnavailable` (`AutoMigration 28 → 29`):** adicionada em `SongEntity` (`DEFAULT 0`) e `Track`, preservando `isAvailable` legado sem falsos positivos.
- **Identificação visual:** faixas indisponíveis exibem overlay escuro com ícone `SimpIcons.ErrorOutline`, texto esmaecido e swipe bloqueado em `SongFullWidthItems` e `MiniPlayer` (mobile e desktop).
- **Toque, menu e retry:** tocar diretamente exibe o toast `"Música indisponível"` sem tentar tocar, buscar letras ou poluir a fila; o menu `⋮` continua acessível com a ação **"Tentar novamente"** (`Res.string.retry`), além de reset automático caso um stream volte a resolver.
- **Downloads de coleções & fila:** `CollectionDownloadCoordinator` ignora faixas indisponíveis (permitindo conclusão em `STATE_DOWNLOADED`), `SharedViewModel` pula busca de letras e o player faz auto-skip seguro de itens conhecidos como indisponíveis (pausando se todos os restantes estiverem indisponíveis).
- **Logs limpos:** falhas irrecuperáveis esperadas foram rebaixadas para `Logger.w`; esgotamento terminal de retries segue em `Logger.e`.
