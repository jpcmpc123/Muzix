# PROGRESS

## Objetivo atual
Disponibilizar e validar em dispositivo real a release `v1.0.96` (melhorias das Fases 1 e 2 do Equalizador Android no `core` e `Muzix`, somadas à base de rede da `v1.0.95`).

## O que foi feito
- `core` (`fix/playback-three-layers`, `cb37a93`): aplicadas as Fases 1 e 2 do equalizador — teto linear `-1,0 dBTP` com *dual-release*, normalização `-14 LUFS` *cut-only*, `PreampMode.AUTO_STRICT` padrão, micro-fade `5 ms` em trocas de AutoEq, **Mono 4x True-Peak Lookahead**, `BassMonoMode` (`OFF` / `AUTO_ON_WIDEN` / `ALWAYS`), `SavedAutoEqBehavior` (`KEEP_CURRENT` / `APPLY_SAVED` / `CLEAR`), guarda suave pós-reverb (`0.985f..0.998f`) em `ConvolutionReverbAudioProcessor.kt` e `EqualizerMeterTelemetry` `@Volatile` com resets em pause/idle/ended/Cast em `MediaServiceHandlerImpl.kt`.
- `Muzix` (`main`, `2003aa5` → release `v1.0.96`, `versionCode 196`): desacoplado bypass A/B em `SettingScreen.kt`, removidos `runBlocking { getString(...) }` em `OpenEq.android.kt` e `SettingScreen.kt`, adicionados medidor compacto de `GR`, banner de Google Cast, seletor `BassMonoMode`, opções `SavedAutoEqBehavior` no diálogo de salvar perfil, validação dos 5 extras DSP em `EqualizerPresets.kt` e strings EN/PT-BR.
- Validação local completa: **440/440** testes passaram (`domain`: 144, `autoEqService`: 2, `data`: 62, `media3`: 49, `composeApp`: 183) e `git apply --check .github/patches/core-optimizations.patch` retornou `PATCH_CHECK_OK`.

## Decisões e travas
- Responder sempre em `pt-BR`, de forma concisa; UX limpa estilo YouTube Music.
- TIDAL: manter código/chaves/esquema, porém inutilizável (`TIDAL_DISABLED = true`, zero chamadas HTTP).
- Mini player: NÃO exibir mensagem "Conectando…".
- Nunca encerrar executores de `SharedOkHttp`/`sharedMediaOkHttpClient` (apenas `connectionPool.evictAll()`).
- Manter `Muzix/core/` vazio nos commits; CI clona `jpcmpc123/core` (`fix/playback-three-layers`) e aplica `.github/patches/core-optimizations.patch` (validar com `git apply --check`).
- Nunca editar `CrossfadeExoPlayerAdapter.kt`; não usar `runBlocking { getString(...) }` em handlers de clique.

## Pendências e bugs conhecidos
- `BrowserCookieTest.kt:171` (`:data:jvmTest` sem filtro): falha pré-existente por timestamp fixo de expiração (fora do filtro `mapping.*`/`repository.*` da CI).
- Pendente instalação e teste em aparelho real da `v1.0.96` via GitHub Releases.

## Próximo passo exato
- Instalar o APK oficial da release `v1.0.96` em dispositivo real e validar na prática Equalizador (A/B, Bass Mono, GR meter, AutoEq e Bluetooth/Speaker) além da estabilidade de rede.
