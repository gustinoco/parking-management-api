# Testes de carga

Os testes usam k6 2.0 e exercitam o fluxo completo da aplicação:

1. `POST /webhook` com `ENTRY`.
2. `POST /webhook` com `PARKED`.
3. `POST /webhook` com `EXIT`.
4. `GET /revenue` para o setor utilizado.

O arquivo `test-data.json` contém as 30 vagas determinísticas do `garage-sim:1.0.0`. Cada VU recebe uma vaga exclusiva e só começa uma nova permanência depois da saída anterior. Isso evita que conflitos de placa, vaga ou lotação contaminem a medição de desempenho.

Os timestamps simulam uma permanência de 61 minutos; o teste não precisa aguardar esse período em tempo real.

## Pré-requisitos

- Aplicação disponível em `http://localhost:3003`.
- Configuração do simulador já carregada pela aplicação.
- Docker com Compose.

## Smoke test

Executa três fluxos sequenciais e exige 100% dos checks válidos:

```bash
docker compose -f test/docker-compose.yml --profile smoke run --rm k6-smoke
```

## Teste de carga

O perfil padrão sobe gradualmente até 20 VUs, mantém a carga por 45 segundos e reduz até zero:

```bash
docker compose -f test/docker-compose.yml --profile load run --rm k6-load
```

Para uma execução curta:

```bash
TARGET_VUS=5 \
RAMP_UP=2s \
STEADY=10s \
RAMP_DOWN=2s \
docker compose -f test/docker-compose.yml --profile load run --rm k6-load
```

`TARGET_VUS` não pode ultrapassar 30, pois cada fluxo concorrente precisa de uma vaga exclusiva. Para testar capacidade HTTP acima desse limite sem gerar conflitos funcionais, deve ser criado outro cenário que não abra permanências, por exemplo apenas consultas de faturamento.

## Thresholds

O teste falha quando qualquer condição abaixo não é atendida:

- mais de 99% dos checks devem passar;
- menos de 1% das requisições pode falhar;
- latência HTTP p95 abaixo de 500 ms;
- latência HTTP p99 abaixo de 1 segundo;
- mais de 99% dos fluxos devem completar;
- nenhum fluxo pode terminar com falha.

## Configuração

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `BASE_URL` | `http://host.docker.internal:3003` | Endereço da aplicação visto pelo container k6 |
| `TARGET_VUS` | `20` | Quantidade máxima de fluxos concorrentes |
| `RAMP_UP` | `15s` | Duração da subida de carga |
| `STEADY` | `45s` | Duração no patamar máximo |
| `RAMP_DOWN` | `10s` | Duração da redução de carga |
| `PACING_SECONDS` | `0.1` | Pausa entre fluxos de uma mesma VU |
| `REQUEST_TIMEOUT` | `2s` | Timeout de cada chamada HTTP |

Os resultados completos são gravados em `test/results/smoke-summary.json` e `test/results/load-summary.json`. Esses artefatos não são versionados.
