## Novidades da v1.0.147

- **Matching mais preciso de letras:** classificação prévia de variantes (`Instrumental`, `Karaoke`, `Type Beat`, `Remix`, `Slowed`, `Nightcore`, `Live`, `Acoustic`), trava estrita de duração (`<= 6s`), proteção contra falsos positivos em remixes UGC (ex.: canais independentes) e revalidação automática de entradas antigas no cache local sem afetar músicas oficiais (`Remastered`, `feat.`, `Radio Edit`, `Single Edit`).
- **Sanitização de letras e proteção contra truncamento:** remoção automática do título da música quando aparece na linha 0 no início da letra (inclusive para letras já em cache) e rejeição de letras sincronizadas cortadas no meio da faixa.
- **Menos erros `429` ao pular faixas rápido:** debounce de rede (`1,4s`) mantendo leitura instantânea do cache local e rebaixamento de logs de rate-limit/cooldown no `SimpMusicLyricsRepository`.
- **2º plano e cache de downloads mais limpos:** eliminação de chamadas triplicadas de resolução de letras em segundo plano, rebaixamento de `ERROR_CODE_TIMEOUT/1003` offline para warning e purga definitiva de spans corrompidos no `DOWNLOAD_CACHE` isolada à faixa afetada.
