## Reprodução Mais Estável com BravePipe e VISIONOS (v1.0.101)

### Reprodução
- **Menos erros HTTP 403 no BravePipe:** depois de uma rejeição, a verificação `HEAD` só é pulada de novo após 5 verificações consecutivas bem-sucedidas **e** o fim de uma pausa mínima (10 → 20 → 30 min).
- **Retentativas verificadas:** uma faixa recém-rejeitada nunca mais pula a verificação `HEAD` na nova tentativa, evitando o atraso de vários segundos para tocar.
- **VISIONOS com pausa progressiva:** em rejeições 403 consecutivas, a pausa passa de 15 para 30 e depois 60 min; volta ao normal após sucesso ou troca de rede.
