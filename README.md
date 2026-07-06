# Estapar Parking

Serviço de gestão de entradas, estacionamento, saídas e faturamento de uma garagem. A aplicação recebe eventos por webhook, mantém o estado das permanências em MySQL e publica os eventos processados no Kafka por meio de transactional outbox.

## Stack

- Java 21 e Kotlin 2.1
- Spring Boot 3.5
- Spring Web MVC e Spring Data JDBC
- MySQL 8.4 e Flyway
- Apache Kafka
- Gradle com version catalog
- JUnit 5, MockMvc, Mockito e Testcontainers

Os DTOs e objetos imutáveis são compilados como records da JVM com `@JvmRecord`.

## Arquitetura

```mermaid
flowchart LR
    Simulator["Simulador da garagem"] -->|"GET /garage"| Init["Inicialização"]
    Client["Cliente HTTP"] -->|"POST /webhook"| API["Controllers"]
    Client -->|"GET /revenue"| API
    API --> Services["Serviços de aplicação"]
    Init --> Services
    Services --> Domain["Domínio e políticas"]
    Services --> Repositories["Ports de persistência"]
    Repositories --> MySQL[(MySQL)]
    Services -->|"mesma transação"| Outbox[(Transactional outbox)]
    Services -->|"mesma transação"| Insights[(Event insights)]
    Publisher["Outbox publisher"] --> Outbox
    Publisher --> Kafka[(Kafka)]
    Insights --> Business["Dashboard de negócio"]
    Kafka -.-> Lake["Data lake / warehouse futuro"]
```

O repositório está dividido em:

- `app`: aplicação Kotlin/Spring, domínio, adapters e migrations.
- `infra`: Dockerfile, Docker Compose e configuração local da infraestrutura.

O domínio não depende dos detalhes JDBC ou Kafka. Interfaces como `GarageRepository`, `ParkingSessionRepository`, `RevenueRepository` e `EventPublisher` delimitam os adapters externos.

## Executando com Docker

Pré-requisitos:

- Docker com Compose.
- Simulador da garagem disponível em `http://localhost:3000`.

Inicie primeiro o simulador fornecido no enunciado:

```bash
docker run -d --name garage-sim --network=host cfontes0estapar/garage-sim:1.0.0
```

Depois, na raiz do projeto:

```bash
cp infra/.env.example infra/.env
docker compose --env-file infra/.env -f infra/docker-compose.yml up --build
```

A API ficará disponível em `http://localhost:3003`. O container acessa o simulador pelo endereço `host.docker.internal:3000`.

## Interface demonstrativa

Acesse `http://localhost:3003` no navegador. O próprio Spring Boot serve uma interface Bootstrap, sem Node ou build separado, que permite:

- executar visualmente `ENTRY → PARKED → EXIT` usando as vagas reais da configuração;
- consultar o faturamento por data e setor;
- acompanhar os eventos recentes com placas mascaradas;
- verificar a readiness da aplicação;
- abrir os dashboards técnico e de negócio do Grafana;
- acessar o Prometheus.

O Grafana local permite acesso anônimo somente para leitura, facilitando a apresentação dos dashboards. A conta administrativa continua configurável pelas variáveis de ambiente.

### Demonstração visual

#### Operação da garagem

A interface reúne o fluxo de entrada, estacionamento e saída, além da consulta de faturamento e dos atalhos operacionais.

![Interface demonstrativa da operação da garagem](./docs/images/demo-interface.png)

#### Dashboard de negócio

O dashboard de business insights acompanha receita, ticket médio, permanências, ocupação e indicadores por setor.

![Dashboard Grafana de métricas de negócio](./docs/images/business-insights-dashboard.png)

#### Dashboard de observabilidade

O painel técnico consolida a saúde da API, do MySQL, do Kafka e do transactional outbox, junto das métricas HTTP.

![Dashboard Grafana de observabilidade técnica](./docs/images/observability-dashboard.png)

Para encerrar e preservar os dados do MySQL:

```bash
docker compose --env-file infra/.env -f infra/docker-compose.yml down
```

Para remover também o volume local:

```bash
docker compose --env-file infra/.env -f infra/docker-compose.yml down -v
```

## Executando a aplicação localmente

É necessário ter o JDK 21 e o simulador em execução. Suba apenas a infraestrutura:

```bash
docker compose -f infra/docker-compose.yml up -d mysql kafka
cd app
./gradlew bootRun
```

As migrations Flyway são aplicadas automaticamente na inicialização. Em seguida, a aplicação consulta `GET /garage` no simulador e faz upsert dos setores e vagas.

## API

### Entrada

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{
    "license_plate": "ZUL0001",
    "event_type": "ENTRY",
    "entry_time": "2025-01-01T12:00:00Z"
  }'
```

### Veículo estacionado

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{
    "license_plate": "ZUL0001",
    "event_type": "PARKED",
    "lat": -23.561684,
    "lng": -46.655981
  }'
```

### Saída

```bash
curl -X POST http://localhost:3003/webhook \
  -H 'Content-Type: application/json' \
  -d '{
    "license_plate": "ZUL0001",
    "event_type": "EXIT",
    "exit_time": "2025-01-01T13:01:00Z"
  }'
```

Os webhooks processados retornam `HTTP 200` sem corpo.

### Faturamento

```bash
curl 'http://localhost:3003/revenue?date=2025-01-01&sector=A'
```

Resposta:

```json
{
  "amount": 18.00,
  "currency": "BRL",
  "timestamp": "2025-01-01T15:00:00Z"
}
```

O intervalo diário usa o fuso configurado em `GARAGE_TIME_ZONE`.

### Erros

Todos os endpoints utilizam o mesmo contrato de erro:

```json
{
  "timestamp": "2025-01-01T12:00:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "CONFLICT",
  "message": "Garage is full",
  "path": "/webhook"
}
```

Os códigos HTTP relevantes são:

- `400`: JSON, parâmetros ou campos inválidos.
- `404`: sessão, setor ou vaga não encontrados.
- `409`: garagem cheia, vaga ocupada ou transição inválida.
- `503`: configuração da garagem indisponível.
- `500`: falha interna não prevista, sem exposição de detalhes ao cliente.

## Regras implementadas

- Uma placa pode possuir somente uma permanência ativa.
- Uma vaga pode possuir somente um veículo estacionado.
- O evento `ENTRY` reserva capacidade global da garagem; como ele não informa uma vaga, a associação física ocorre no evento `PARKED`, pelas coordenadas.
- Permanências nos estados `ENTERED` e `PARKED` contam para a lotação; com 100% da capacidade, novas entradas são rejeitadas.
- Até 30 minutos de permanência não há cobrança.
- Após o período gratuito, a duração é arredondada para cima em horas completas.
- Com ocupação abaixo de 25%, aplica-se fator `0.90`.
- De 25% até 50%, aplica-se fator `1.00`.
- Acima de 50% até 75%, aplica-se fator `1.10`.
- Acima de 75%, aplica-se fator `1.25`.
- O fator de preço é capturado na entrada.
- O preço-base do setor é capturado no momento em que o veículo estaciona.

O snapshot impede que uma alteração posterior na configuração modifique o preço de uma permanência já iniciada.

## Idempotência e concorrência

Cada webhook recebe um fingerprint SHA-256 determinístico a partir do tipo e dos dados do evento. O identificador é persistido em `processed_webhook_events` e também identifica o evento do outbox.

A consistência concorrente combina:

- transações no processamento de cada evento;
- leitura com `FOR UPDATE` nos recursos disputados;
- índices únicos para placa ativa, vaga ocupada, fingerprint e evento do outbox;
- `INSERT IGNORE` para tornar a gravação do mesmo evento idempotente.

O teste de integração dispara o mesmo evento simultaneamente por duas threads e comprova a criação de apenas uma sessão, um fingerprint e um evento no outbox.

## Resiliência das integrações

As duas fronteiras externas possuem circuit breakers independentes com Resilience4j:

- `garageSimulator`: três tentativas com espera exponencial; após o limiar de falhas, o circuito abre por 10 segundos antes de permitir uma chamada de teste em half-open;
- `kafkaPublisher`: monitora falhas e chamadas acima de 2 segundos; quando aberto, falha imediatamente por 30 segundos.

Não existe fallback que descarte ou invente dados. Se o Kafka estiver indisponível, o erro retorna ao `OutboxPublisher`, que registra a tentativa e mantém o evento pendente no MySQL. O dashboard técnico apresenta o estado de ambos os circuitos e a taxa de chamadas protegidas.

## Kafka e transactional outbox

O estado da permanência, o fingerprint e o evento do outbox são persistidos na mesma transação MySQL. Um processo agendado bloqueia lotes pendentes com `FOR UPDATE SKIP LOCKED`, publica no tópico e marca cada registro como concluído.

Configuração padrão:

- tópico: `parking.events.v1`;
- chave: placa normalizada;
- garantia: entrega pelo menos uma vez;
- produtor Kafka com idempotência e `acks=all`.

Exemplo de mensagem:

```json
{
  "eventId": "96a8bc18e3ae3fc0296f343a00232d1271bcb7a0c64ec25e036a1d5564319a52",
  "eventType": "EXIT",
  "licensePlate": "ZUL0001",
  "sessionId": 42,
  "sectorId": "A",
  "spotId": 1,
  "occurredAt": "2025-01-01T13:01:00Z",
  "processedAt": "2025-01-01T13:01:00.150Z",
  "entryTime": "2025-01-01T12:00:00Z",
  "durationMinutes": 61,
  "priceFactor": 0.90,
  "basePriceSnapshot": 10.00,
  "amount": 18.00
}
```

Como a entrega é pelo menos uma vez, consumidores devem usar `eventId` para deduplicação.

## Observabilidade

A stack local utiliza Prometheus para coletar e armazenar métricas e Grafana para visualização. Ela sobe junto com o Docker Compose e já provisiona o datasource e o dashboard `Estapar Parking - Observabilidade`.

Acessos padrão:

- Grafana: `http://localhost:3001`, usuário `admin`, senha `admin`.
- Prometheus: `http://localhost:9090`.
- Health geral: `http://localhost:3003/actuator/health`.
- Liveness: `http://localhost:3003/actuator/health/liveness`.
- Readiness com verificação do MySQL: `http://localhost:3003/actuator/health/readiness`.
- Métricas da aplicação: `http://localhost:3003/actuator/prometheus`.

O dashboard versionado em `infra/observability/grafana/dashboards` contém:

- disponibilidade HTTP da aplicação, verificada pelo Blackbox Exporter;
- disponibilidade, conexões e atividade do MySQL, via MySQL Exporter e HikariCP;
- quantidade de brokers, partições, offsets e publicação no Kafka;
- eventos pendentes e com falha no transactional outbox;
- taxa de requisições e latência HTTP p95.

### Business insights

Cada evento `ENTRY`, `PARKED` e `EXIT` também gera uma linha imutável em `parking_event_insights`. A gravação da permanência, do controle de idempotência, do insight e do outbox ocorre na mesma transação. Se qualquer parte falhar, nenhuma delas é confirmada isoladamente.

O fato analítico contém:

- identificadores do evento e da sessão;
- tipo do evento e placa normalizada;
- setor e vaga quando conhecidos;
- horário de ocorrência e de processamento;
- entrada e duração da permanência;
- fator do preço dinâmico e snapshot do preço-base;
- valor cobrado;
- versão do schema do insight.

O Grafana provisiona um segundo dashboard, `Estapar Parking - Business Insights`, conectado ao MySQL. Ele apresenta receita, ticket médio, permanências concluídas, ocupação atual, receita por setor, volume de eventos, duração média e distribuição do preço dinâmico. A listagem operacional mascara parcialmente as placas.

A tabela funciona como uma projeção analítica operacional. Para alto volume, o payload Kafka contém os mesmos campos enriquecidos e pode alimentar um data lake ou warehouse sem consultar novamente o banco transacional. Consultas históricas pesadas devem migrar para essa camada analítica, com política de retenção e pseudonimização de placas.

Os componentes internos de coleta são `mysql-exporter`, `kafka-exporter` e `blackbox-exporter`. Em um ambiente real, os endpoints Actuator e as credenciais do Grafana devem ficar restritos à rede de administração.

## Testes

Com Docker disponível, o comando executa testes unitários, de controller e de integração:

```bash
cd app
./gradlew test
```

Para executar somente a integração:

```bash
./gradlew test --tests '*ParkingFlowIntegrationTest'
```

O teste de integração cria MySQL e Kafka descartáveis, aplica todas as migrations, percorre `ENTRY → PARKED → EXIT`, verifica faturamento, snapshots, idempotência concorrente e consome os três eventos publicados. Sem Docker, os cenários Testcontainers são ignorados e os demais testes continuam executando.

### Testes de carga

A pasta `test` contém cenários k6 de smoke e carga, além de um dataset com as 30 vagas fornecidas pelo simulador. Cada VU executa o fluxo completo e utiliza uma vaga exclusiva.

```bash
docker compose -f test/docker-compose.yml --profile smoke run --rm k6-smoke
docker compose -f test/docker-compose.yml --profile load run --rm k6-load
```

As opções de volume, duração, thresholds e resultados estão documentadas em [`test/README.md`](test/README.md).

## Configuração

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `SERVER_PORT` | `3003` | Porta HTTP da aplicação |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/estapar` | URL JDBC |
| `SPRING_DATASOURCE_USERNAME` | `estapar` | Usuário do MySQL |
| `SPRING_DATASOURCE_PASSWORD` | `estapar` | Senha do MySQL |
| `GARAGE_SIMULATOR_BASE_URL` | `http://localhost:3000` | URL do simulador |
| `GARAGE_TIME_ZONE` | `America/Campo_Grande` | Fuso usado no faturamento diário |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:29092` | Brokers Kafka |
| `KAFKA_TOPIC` | `parking.events.v1` | Tópico de eventos |
| `OUTBOX_BATCH_SIZE` | `100` | Tamanho máximo do lote |
| `OUTBOX_PUBLISH_DELAY` | `1000` | Intervalo entre publicações, em ms |
| `PROMETHEUS_PORT` | `9090` | Porta da interface do Prometheus |
| `GRAFANA_PORT` | `3001` | Porta da interface do Grafana |
| `GRAFANA_ADMIN_USER` | `admin` | Usuário administrativo local do Grafana |
| `GRAFANA_ADMIN_PASSWORD` | `admin` | Senha administrativa local do Grafana |

## Limitações conhecidas

- A aplicação exige a configuração inicial do simulador; após três tentativas com backoff, o startup falha caso a integração continue indisponível.
- O outbox registra a quantidade de tentativas e o último erro, mas ainda não possui limite de tentativas ou dead-letter queue.
- Este serviço publica os eventos Kafka, mas não implementa consumidores.
- Tracing distribuído e autenticação não fazem parte do escopo atual.
- A projeção de insights ainda está no banco transacional; uma evolução de escala deve enviá-la para um lake ou warehouse pelo Kafka ou por CDC.
