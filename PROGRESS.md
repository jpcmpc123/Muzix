# PROGRESS

## Objetivo atual
Publicar e validar em dispositivo real a release `v1.0.97` (restauração e otimização máxima do carrossel nativo *"Suas descobertas diárias"* na Home mantendo a posição original e exibição exclusivamente nativa).

## O que foi feito
- `core` (`fix/playback-three-layers`): adicionado reconhecimento multilíngue (`isDailyDiscoverTitle` / `isDailyDiscoverShelf`) e proteção em `isClassicQuickPicksShelf` (`HomeItem.kt`) + testes em `HomeQuickPicksOrderTest.kt` para impedir colisão com *Quick picks* mantendo ordem original e zero fallback sintético.
- `Muzix` (`main`, `v1.0.97`, `versionCode 197`):
  - `HomeScreen.kt`: substituído `isSongCardShelf()` por `isDiscoverCarouselShelf()` tolerando clipes `16:9` misturados e variações de `moreEndpoint` em prateleiras nativas de Descobertas Diárias (e limiar de 75% de músicas quadradas em prateleiras genéricas).
  - `HomeSectionStyles.kt` e `AdapterItems.kt`: otimização completa de `HomeDiscoverSection` (pré-computação `@Immutable DiscoverCardUi`, estilo escuro elevado fora do loop, zero hover/animações no Android, imagens `600 px` RAM-first com *prefetch* deslizante `[atual - 1 .. atual + 2]`, e `playRadio` sem `runBlocking`).
  - Adicionado `HomeDiscoverShelfTest.kt` e atualizado `changelogs/1.0.97/pt-BR.md`.
- `v1.0.96` / `core cb37a93`: Equalizador Android Fases 1 e 2 e base de rede `v1.0.95` integrados e mantidos.

## Decisões e travas
- Responder sempre em `pt-BR`, de forma concisa; UX limpa estilo YouTube Music.
- Home "Descobertas diárias": exibir **somente prateleiras nativas** retornadas pelo YouTube Music e **na posição original** (sem fallback sintético e sem mover de posição).
- TIDAL: manter código/chaves/esquema, porém inutilizável (`TIDAL_DISABLED = true`, zero chamadas HTTP).
- Mini player: NÃO exibir mensagem "Conectando…".
- Nunca encerrar executores de `SharedOkHttp`/`sharedMediaOkHttpClient` (apenas `connectionPool.evictAll()`).
- Manter `Muzix/core/` vazio nos commits; CI clona `jpcmpc123/core` (`fix/playback-three-layers`) e aplica `.github/patches/core-optimizations.patch` (validar com `git apply --check`).
- Nunca editar `CrossfadeExoPlayerAdapter.kt`; não usar `runBlocking { getString(...) }` em handlers de clique.
- Não manter APKs locais na VM; publicar builds sempre nas GitHub Releases.

## Pendências e bugs conhecidos
- `BrowserCookieTest.kt:171` (`:data:jvmTest` sem filtro): falha pré-existente por timestamp fixo de expiração (fora do filtro `mapping.*`/`repository.*` da CI).
- Pendente validação em aparelho real da `v1.0.97` (carrossel nativo "Suas descobertas diárias" na Home, Equalizador e estabilidade geral).

## Próximo passo exato
- Instalar a release oficial `v1.0.97` do GitHub Releases e validar o carrossel de Descobertas Diárias e o Equalizador no dispositivo real.
