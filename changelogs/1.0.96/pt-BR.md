## Equalizador Android de Estúdio (Fases 1 e 2) (v1.0.96)

### Motor DSP, Limiter e Normalização (`core`)
- **Limiter True-Peak 4x mais limpo e transparente (`-1,0 dBTP`):** teto linear ajustado para `-1,0 dBTP` (`0.891`), envelope *dual-release* (`0,25 ms / 75 ms` rápido + `30 ms / 240 ms` lento) sem bombear subgraves e trava de emergência para transientes extremos, agora também aplicado em faixas **Mono (`channelCount == 1`)** via `stepLookaheadMonoLimiter`.
- **Normalização `-14 LUFS` *cut-only*:** faixas altas continuam atenuadas para manter o volume uniforme, sem aplicar ganho positivo em faixas silenciosas que poderia saturar antes do limiter.
- **Trocas limpas de AutoEq e pós-reverb protegido:** micro-fade de `5 ms` com *flush* de estado e chave incluindo ganho por banda no AutoEq (cobrindo reimportações com mesmas frequências/Q), além de guarda suave pós-reverb (`0.985f..0.998f`) no caminho Float32.
- **Pré-amp padrão `AUTO_STRICT` e *Bass Mono* em 3 modos:** proteção máxima por padrão no Android, `AUTO_BALANCED` calibrado em 85% (até `-12 dB`), filtro subsônico ativo também sob AutoEq e seletor `BassMonoMode` (`OFF`, `AUTO_ON_WIDEN`, `ALWAYS`) retrocompatível.
- **Telemetria *lock-free* (`EqualizerMeterTelemetry`):** medição de redução de ganho (`GR` em dB) sem alocação na thread de áudio, com reset automático em bypass, flush, pausa, fim de faixa e Google Cast ativo.

### Interface, Perfis e Estabilidade (`Muzix`)
- **Comparação A/B instantânea sem recolher o painel:** o chip interno **EQ Ligado / Som Original (A/B)** alterna o áudio ao vivo mantendo o cartão aberto nas Configurações.
- **Medidor de GR, banner de Cast e novos seletores:** barra discreta de *Gain Reduction* em tempo real (`Lifecycle.State.STARTED`, 100 ms), aviso quando reproduzindo via Google Cast, seletor de 3 modos para **Bass Mono (< 100 Hz)** e escolha de comportamento do AutoEq ao salvar perfis (`Incluir AutoEq atual`, `Manter ativo` ou `Limpar ao carregar`).
- **Presets e responsividade da UI:** reconhecimento de presets (`Hi-Fi / Harman`, `Open Stage`, `Clean Bass`, etc.) agora valida também os extras DSP e eliminação de chamadas `runBlocking { getString(...) }` ao abrir seletores de equalizador.
