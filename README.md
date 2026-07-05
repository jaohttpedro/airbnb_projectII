# Airbnt — Trabalho de Microsserviços com Saga Pattern, RabbitMQ, Retry e DLQ

Sistema de reservas estilo Airbnb, dividido em microsserviços, com **Saga Pattern por coreografia** entre `booking-service` e `payment-service` via **RabbitMQ**, **retry automático**, **Dead Letter Queue (DLQ)**, prevenção de overbooking e observabilidade com **Prometheus + Grafana**.

---

## 1. Arquitetura

### 1.1 Serviços

| Serviço | Porta | Responsabilidade |
|---|---:|---|
| `service-discovery` | 8761 | Eureka Server (registro dos serviços) |
| `api-gateway` | 8080 | Entrada única do sistema, roteia por prefixo de path |
| `user-service` | 8083 | Cadastro e consulta de usuários (CRUD simples) |
| `accommodation-service` | 8084 | Cadastro e consulta de acomodações (CRUD simples) |
| `booking-service` | 8081 | Criação/cancelamento de reservas, orquestra a saga |
| `payment-service` | 8082 | Aprovação, recusa e estorno de pagamento |
| RabbitMQ | 5672 / 15672 | Broker de eventos + painel de filas |
| Prometheus | 9090 | Coleta de métricas |
| Grafana | 3000 | Dashboards |

`user-service` e `accommodation-service` são CRUDs isolados — não participam da saga, não usam RabbitMQ. `booking-service` e `payment-service` são os únicos que trocam eventos assíncronos entre si.

### 1.2 Fluxo síncrono

```
Cliente
  ↓
api-gateway (resolve o path e balanceia via Eureka)
  ↓
user-service / accommodation-service / booking-service / payment-service
```

Ao criar uma reserva, o `booking-service` também faz chamadas síncronas internas pro `user-service` e `accommodation-service` (via Eureka + load balancer) pra validar que usuário e acomodação existem, e pra buscar nome do hóspede e preço da diária.

### 1.3 Fluxo assíncrono (Saga)

Fluxo de sucesso:

```text
ReservaPagamentoEvent (booking → payment)
    ↓
PagamentoAprovadoEvent (payment → booking)
    ↓
ReservaFinalizadaEvent (booking publica, sem consumidor hoje)
```

Fluxo de recusa:

```text
ReservaPagamentoEvent (booking → payment)
    ↓
PagamentoRecusadoEvent (payment → booking)
    ↓
ReservaCanceladaEvent (booking publica)
```

Fluxo de cancelamento manual (reserva já `CONFIRMED`):

```text
Cliente pede cancelamento
    ↓
ReservaCanceladaEvent (booking → payment)
    ↓
PagamentoEstornadoEvent (payment → booking, se havia pagamento aprovado)
```

### 1.4 Exchange e filas

Exchange principal: `reserva.exchange` — Dead Letter Exchange: `reserva.dlx`

| Fila principal | DLQ |
|---|---|
| `reserva.pagamento.queue` | `reserva.pagamento.dlq` |
| `pagamento.aprovado.queue` | `pagamento.aprovado.dlq` |
| `pagamento.recusado.queue` | `pagamento.recusado.dlq` |
| `pagamento.estornado.queue` | `pagamento.estornado.dlq` |
| `reserva.cancelada.queue` | `reserva.cancelada.dlq` |
| `reserva.finalizada.queue` | `reserva.finalizada.dlq` |

> `reserva.finalizada.queue` não tem consumidor hoje (seria um futuro `notification-service`/`review-service`) — mensagens se acumulam ali, isso é esperado, não é erro.

Retry configurado nos consumers: 3 tentativas, backoff de 1s a 5s, depois a mensagem vai pra DLQ (`default-requeue-rejected=false`).

---

## 2. Subindo o projeto

### 2.1 Infraestrutura (RabbitMQ + Prometheus + Grafana)

Na raiz do projeto:

```bash
docker compose up -d
```

- RabbitMQ: `http://localhost:15672` (guest / guest)
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (admin / admin) → dashboard **Airbnt - Booking & Payment** na pasta **Airbnt**

### 2.2 Serviços Java

Um terminal por serviço, **nessa ordem** (cada um precisa registrar no Eureka antes do próximo depender dele):

```bash
cd service-discovery && .\mvnw.cmd spring-boot:run
cd api-gateway && .\mvnw.cmd spring-boot:run
cd user-service && .\mvnw.cmd spring-boot:run
cd accommodation-service && .\mvnw.cmd spring-boot:run
cd payment-service && .\mvnw.cmd spring-boot:run
cd booking-service && .\mvnw.cmd spring-boot:run
```

Confira em `http://localhost:8761` se todos apareceram: `API-GATEWAY`, `USER-SERVICE`, `ACCOMMODATION-SERVICE`, `PAYMENT-SERVICE`, `BOOKING-SERVICE`.

---

## 3. Testando com Postman

Importe `postman/airbnt.postman_collection.json`. As requisições de criação salvam `userId`/`propertyId`/`bookingId` automaticamente em variáveis da collection, então as próximas requisições já vêm preenchidas.

Ordem sugerida:

1. **1 - User Service → Criar usuário**
2. **2 - Accommodation Service → Criar acomodação**
3. **3 - Booking Service → Criar reserva (sucesso)**
4. **3 - Booking Service → Buscar reserva por ID** (rode de novo após alguns segundos — o status muda de `CREATED` pra `CONFIRMED`/`CANCELLED` de forma assíncrona)
5. **4 - Payment Service → Buscar pagamentos por bookingId**

### 3.1 Cenários pra testar

| Cenário | Como reproduzir | Resultado esperado |
|---|---|---|
| Sucesso | Reserva normal, valor total ≤ 5000 | `CONFIRMED` |
| Pagamento recusado | Reserva com muitas noites (valor total > 5000) | `CANCELLED` |
| Acomodação/usuário inexistente | `userId`/`propertyId` que não existe | `FAILED` na hora, sem passar pelo RabbitMQ |
| Overbooking | Duas reservas pra mesma acomodação com datas sobrepostas | A segunda nasce `FAILED` — "Acomodação já reservada nesse período" |
| Cancelamento com estorno | `POST /bookings/{id}/cancel` numa reserva `CONFIRMED` | Reserva vira `REFUNDED`, payment vira `REFUNDED` |
| Poison message → DLQ | Veja seção 3.2 | Mensagem retry 3x e para em `reserva.pagamento.dlq` |

### 3.2 Forçando uma poison message (DLQ)

1. Crie uma acomodação e anote o `id` gerado.
2. Em `payment-service/src/main/resources/application.properties`, mude `payment.poison-property-id` pra esse `id`.
3. Reinicie o `payment-service`.
4. Crie uma reserva pra essa acomodação.
5. No RabbitMQ (`Queues and Streams` → `reserva.pagamento.dlq`), o `Ready` fica em 1 e **não some sozinho** — só sai com reprocessamento manual.

---

## 4. Regras de negócio configuráveis

Em `payment-service/src/main/resources/application.properties`:

```properties
payment.fail-for-amount-greater-than=5000
payment.poison-property-id=999
```

---

## 5. Observabilidade

Endpoints:

```text
http://localhost:8081/actuator/prometheus  (booking-service)
http://localhost:8082/actuator/prometheus  (payment-service)
http://localhost:9090/targets              (Prometheus — confira se os 3 jobs estão UP)
```

Painéis do dashboard (Grafana): requisições/s, latência HTTP, erros HTTP, memória JVM, mensagens nas filas da saga e mensagens em DLQ.

---

## 6. Troubleshooting

- **404 puro no gateway** (`{"path": "...", "status": 404}`, sem `message`): rota não existe em `GatewayRoutesConfig.java` (api-gateway) pra aquele prefixo de path.
- **"No instances available for X" nos logs do Eureka**: geralmente um bean `RestClient.Builder`/`RestTemplate` `@LoadBalanced` sem um par `@Primary` não-balanceado — o próprio cliente do Eureka pode acabar usando o builder errado.
- **Reserva sempre `FAILED`**: confira se `user-service`/`accommodation-service` estão de pé e registrados no Eureka, e se os IDs usados realmente existem.
- **DLQ não recebe mensagem**: confira se o `payment.poison-property-id` bate com o `propertyId` da reserva, e se o `payment-service` foi reiniciado depois de mudar a property.

---

## 7. Conceitos aplicados

- Microservices, Service Discovery (Eureka), API Gateway
- Event Driven Architecture, Saga Pattern (coreografia)
- RabbitMQ: exchange, filas, dead letter exchange, retry
- Poison Message, Eventual Consistency, Distributed Compensation
- Prevenção de overbooking via isolamento de transação (`SERIALIZABLE`)
- Observability (Actuator, Micrometer, Prometheus, Grafana)
