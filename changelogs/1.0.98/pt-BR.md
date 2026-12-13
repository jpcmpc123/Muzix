## Nova Variante FOSS, README com Diferenciais & Limpeza do Repositório (v1.0.98)

### Variante Android 100% FOSS (`Muzix-foss-*`)
- **APKs FOSS limpos prontos para IzzyOnDroid e F-Droid:** gerados em paralelo com `-PisFullBuild=false`, removendo **Sentry**, **Google Play Services Cast**, chaves do **Last.fm**, o bloco binário **`DEPENDENCY_INFO_BLOCK`** (`includeInApk = false` / `includeInBundle = false`) e a permissão `REQUEST_INSTALL_PACKAGES`.
- **Verificação de atualização *opt-in* no `foss`:** o app não faz requisições automáticas ao GitHub na inicialização por padrão na variante FOSS; caso o usuário ative ou verifique manualmente, abre a GitHub Release no navegador.
- **Proteção contra colisão de canal:** `selectBestApkAsset` agora filtra por variante (`-full-` vs `-foss-`), garantindo que usuários `full` continuem no canal `full` e usuários `foss` permaneçam no canal `foss`.
- **Auditoria automatizada no CI:** cada APK `Muzix-foss-*` passa por gate de validação verificando o Signing Block (`0x504b4453`), `AndroidManifest.xml`, remoção de `sentry-debug-meta.properties` e ausência de classes `io/sentry/` e `com/google/android/gms/cast/` no DEX.

### Documentação, Metadados Fastlane & Repositório Limpo
- **`README.md`:** logo corrigido, nova seção **"What's new compared to SimpMusic?"** logo no topo listando todos os diferenciais do Muzix e guia claro comparando `Muzix-full-*` vs `Muzix-foss-*`.
- **Fastlane (`fastlane/metadata/android/`):** novo ícone oficial 512×512 PNG, capturas reais do Muzix em `en-US/images/phoneScreenshots/`, remoção dos banners antigos do SimpMusic e descrições + changelogs atualizados em `en-US` e `pt-BR`.
- **Raiz do repositório:** removidos arquivos auxiliares de desenvolvimento da branch principal (`main`).
