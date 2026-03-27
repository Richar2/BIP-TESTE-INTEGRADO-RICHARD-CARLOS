# Desafio Fullstack Integrado

Solucao completa em camadas (DB, EJB, Backend, Frontend) para gestao de beneficios, com CRUD, transferencia de valores entre beneficios e rastreabilidade de operacoes.

---

## 1. Arquitetura

```
┌───────────────────────────────────────────────────────┐
│                    Frontend (Angular 15)               │
│          Listagem | Formulario | Transferencia         │
│                       :4200                            │
└──────────────────────┬────────────────────────────────┘
                       │ HTTP REST (JSON)
                       │ proxy /api/ →
┌──────────────────────▼────────────────────────────────┐
│                Backend (Spring Boot 3.2.5)              │
│                                                         │
│  Controller ──→ Service ──→ Repository ──→ H2 Database  │
│       │              │                                   │
│   Swagger/OpenAPI    │── EJB Service (logica corrigida)  │
│   GlobalExceptionHandler                                 │
│                       :8081                              │
└──────────────────────┬────────────────────────────────┘
                       │
┌──────────────────────▼────────────────────────────────┐
│              H2 Database (in-memory)                    │
│         BENEFICIO + TRANSFERENCIA                       │
│   Inicializado automaticamente com schema.sql + data.sql│
└─────────────────────────────────────────────────────────┘
```

| Camada | Tecnologia | Responsabilidade |
|--------|-----------|------------------|
| **Database** | H2 in-memory | Persistencia com schema e seed automaticos |
| **EJB** | Jakarta EJB (`@Stateless`) | Logica critica de transferencia (bug corrigido) |
| **Backend** | Spring Boot 3.2.5, Java 17 | API REST, validacoes, regras de negocio |
| **Frontend** | Angular 15, TypeScript | Interface com formularios reativos |

---

## 2. Modelo de Dados

### Diagrama ER

```mermaid
erDiagram
    BENEFICIO {
        BIGINT ID PK
        VARCHAR NOME
        VARCHAR DESCRICAO
        DECIMAL VALOR
        BOOLEAN ATIVO
        BIGINT VERSION
    }

    TRANSFERENCIA {
        BIGINT ID PK
        BIGINT BENEFICIO_ORIGEM_ID FK
        BIGINT BENEFICIO_DESTINO_ID FK
        DECIMAL VALOR
        TIMESTAMP DATA_HORA
        VARCHAR STATUS
        VARCHAR OBSERVACAO
    }

    BENEFICIO ||--o{ TRANSFERENCIA : "origem"
    BENEFICIO ||--o{ TRANSFERENCIA : "destino"
```

### Decisoes de modelagem

| Decisao | Justificativa |
|---------|---------------|
| `BENEFICIO` preservada | Tabela original do teste, sem alteracoes no schema |
| `TRANSFERENCIA` adicionada | Rastreabilidade: registra cada operacao com status, timestamp e observacao |
| `VERSION` em BENEFICIO | Suporte a optimistic locking via `@Version` do JPA |
| `STATUS` com CHECK | Apenas `CONCLUIDA` ou `ERRO` — valores controlados no banco |
| `ATIVO` como soft delete | Exclusao logica sem perda de dados |
| Scripts idempotentes | `CREATE TABLE IF NOT EXISTS` permite re-execucao segura |

---

## 3. Como Executar

### Pre-requisitos (execucao local)

- Java 17+
- Maven 3.9+
- Node.js 16+ e npm

### Execucao local

**Backend** (terminal 1):

```bash
cd backend-module
mvn clean package -DskipTests
java -jar target/backend-module-0.0.1-SNAPSHOT.jar
```

**Frontend** (terminal 2):

```bash
cd frontend
npm install
npx ng serve
```

Acesse: `http://localhost:4200`

O banco H2 e inicializado automaticamente — nao precisa executar SQL manualmente.

### Execucao com Docker (opcional)

```bash
docker compose up --build
```

| Servico | URL |
|---------|-----|
| Frontend | `http://localhost:4200` |
| Backend | `http://localhost:8081` |
| Swagger | `http://localhost:8081/swagger-ui.html` |

Docker **nao e dependencia exclusiva**. A aplicacao roda normalmente sem ele.

---

## 4. Endpoints da API

### Beneficios

| Metodo | URI | Status | Descricao |
|--------|-----|--------|-----------|
| GET | `/api/v1/beneficios` | 200 | Listar beneficios ativos |
| GET | `/api/v1/beneficios/{id}` | 200 / 404 | Buscar por ID |
| POST | `/api/v1/beneficios` | 201 / 400 | Criar beneficio |
| PUT | `/api/v1/beneficios/{id}` | 200 / 404 | Atualizar beneficio |
| DELETE | `/api/v1/beneficios/{id}` | 204 / 400 | Desativar (exclusao logica) |
| POST | `/api/v1/beneficios/transferencias` | 201 / 400 / 404 / 422 | Transferir valor |

### Transferencias

| Metodo | URI | Status | Descricao |
|--------|-----|--------|-----------|
| GET | `/api/v1/transferencias` | 200 | Historico de transferencias |
| GET | `/api/v1/transferencias/{id}` | 200 / 404 | Detalhe de transferencia |

### Swagger / OpenAPI

- Swagger UI: `http://localhost:8081/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8081/api-docs`

### Console H2 (desenvolvimento)

- URL: `http://localhost:8081/h2-console`
- JDBC URL: `jdbc:h2:mem:beneficiodb`
- User: `sa` / Senha: (vazio)

---

## 5. Correcao do Bug EJB

O `BeneficioEjbService.transfer()` original tinha os seguintes problemas:

```java
// ANTES (com bug):
Beneficio from = em.find(Beneficio.class, fromId);
Beneficio to   = em.find(Beneficio.class, toId);
from.setValor(from.getValor().subtract(amount));
to.setValor(to.getValor().add(amount));
em.merge(from);
em.merge(to);
```

**Problemas identificados:**
- Sem validacao de existencia dos beneficios (NullPointerException)
- Sem validacao de saldo suficiente (saldo negativo)
- Sem locking (lost updates em concorrencia)
- Sem validacao de valor positivo
- Sem verificacao de IDs distintos
- Sem registro/rastreabilidade da operacao

### Correcoes aplicadas

| Correcao | Implementacao |
|----------|---------------|
| Null-check nos IDs | `IllegalArgumentException` se nulo |
| IDs distintos | `IllegalArgumentException` se iguais |
| Valor positivo | `IllegalArgumentException` se <= 0 |
| Existencia dos beneficios | `BeneficioNaoEncontradoException` |
| Beneficios ativos | `BeneficioInativoException` |
| Saldo suficiente | `SaldoInsuficienteException` |
| Pessimistic locking | `em.find(..., LockModeType.PESSIMISTIC_WRITE)` |
| Lock ordenado | Menor ID primeiro — previne deadlock |
| Optimistic locking | `@Version` na entidade Beneficio |
| Rastreabilidade | Registro na tabela TRANSFERENCIA |
| Atomicidade | `@Stateless` (EJB) e `@Transactional` (Spring) |

### Estrategia de locking

```
1. Locks adquiridos em ordem deterministica (menor ID primeiro)
   → Duas threads transferindo A→B e B→A adquirem locks na mesma ordem
   → Elimina deadlock

2. PESSIMISTIC_WRITE no EntityManager
   → Nenhuma outra transacao le/escreve o registro enquanto a transferencia esta em andamento
   → Evita lost updates

3. @Version na entidade (optimistic locking)
   → Camada extra de seguranca
   → Se o pessimistic falhar por algum motivo, o optimistic detecta a modificacao
```

---

## 6. Testes

```bash
cd backend-module
mvn test
```

### 52 testes automatizados

#### Unitarios (BeneficioServiceTest) — 19 testes

| Grupo | Cenarios |
|-------|----------|
| Listar | Retorna apenas ativos, lista vazia |
| Buscar | Existente, inexistente |
| Criar | Valido, default ativo=true |
| Atualizar | Existente, inexistente |
| Deletar | Ativo, ja inativo, inexistente |
| Transferir | Valida com registro, total do saldo, saldo insuficiente com registro de erro, mesmo ID, origem inexistente, destino inexistente, origem inativa, destino inativo |

#### Controller (BeneficioControllerTest) — 17 testes

| Cenarios |
|----------|
| CRUD: listar (200, vazio), buscar (200, 404), criar (201, 400 validacao, 400 sem valor, 400 valor negativo), atualizar (200), deletar (204, 400 ja inativo) |
| Transferencia: valida (201), saldo insuficiente (422), mesmo ID (400), valor zero (400), sem valor (400), sem origemId (400) |

#### Integracao (BeneficioIntegrationTest) — 16 testes

| Grupo | Cenarios |
|-------|----------|
| CRUD | Fluxo completo, buscar inexistente, deletar ja inativo, validacao invalida |
| Transferencia | Sucesso com saldos e historico, total do saldo, saldo insuficiente com saldos intactos, mesmo ID, origem inexistente, destino inexistente, valor zero, valor negativo, sem campos, multiplas transferencias acumulando historico |
| Locking | Verifica campo version, version retornado apos atualizacao |

---

## 7. Estrutura do Projeto

```
.
├── docker-compose.yml
├── .gitignore
├── .github/workflows/ci.yml
│
├── db/
│   ├── schema.sql
│   └── seed.sql
│
├── ejb-module/
│   └── src/main/java/com/example/ejb/
│       ├── BeneficioEjbService.java
│       ├── entity/
│       │   ├── Beneficio.java
│       │   └── Transferencia.java
│       └── exception/
│           ├── SaldoInsuficienteException.java
│           ├── BeneficioNaoEncontradoException.java
│           └── BeneficioInativoException.java
│
├── backend-module/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
│       ├── main/java/com/example/backend/
│       │   ├── BackendApplication.java
│       │   ├── config/
│       │   │   └── CorsConfig.java
│       │   ├── controller/
│       │   │   ├── BeneficioController.java
│       │   │   └── TransferenciaController.java
│       │   ├── dto/
│       │   │   ├── BeneficioRequestDTO.java
│       │   │   ├── BeneficioResponseDTO.java
│       │   │   ├── TransferenciaRequestDTO.java
│       │   │   ├── TransferenciaResponseDTO.java
│       │   │   └── ErrorResponseDTO.java
│       │   ├── entity/
│       │   │   ├── Beneficio.java
│       │   │   └── Transferencia.java
│       │   ├── exception/
│       │   │   ├── GlobalExceptionHandler.java
│       │   │   ├── ResourceNotFoundException.java
│       │   │   └── SaldoInsuficienteException.java
│       │   ├── repository/
│       │   │   ├── BeneficioRepository.java
│       │   │   └── TransferenciaRepository.java
│       │   └── service/
│       │       ├── BeneficioService.java
│       │       └── TransferenciaService.java
│       ├── main/resources/
│       │   ├── application.properties
│       │   ├── schema.sql
│       │   └── data.sql
│       └── test/java/com/example/backend/
│           ├── service/BeneficioServiceTest.java
│           ├── controller/BeneficioControllerTest.java
│           └── integration/BeneficioIntegrationTest.java
│
└── frontend/
    ├── package.json
    ├── angular.json
    ├── proxy.conf.json
    ├── Dockerfile
    ├── nginx.conf
    └── src/
        ├── index.html
        ├── styles.css
        └── app/
            ├── app.module.ts
            ├── app.component.ts
            ├── models/
            │   └── beneficio.model.ts
            ├── services/
            │   └── beneficio.service.ts
            └── components/
                ├── beneficio-list/
                ├── beneficio-form/
                ├── transferencia/
                └── transferencia-historico/
```

---

## 8. Decisoes Tecnicas

| Decisao | Justificativa |
|---------|---------------|
| **EJB simulado no Spring** | Projeto roda em Spring Boot, sem container JakartaEE. A logica do EJB foi corrigida no arquivo original e replicada no `BeneficioService` usando `@Transactional` |
| **Soft delete** | `DELETE` nao remove o registro, apenas seta `ativo=false`. Listagem retorna apenas ativos |
| **DTOs com Records** | Java Records para DTOs imutaveis — padrao Request/Response separado |
| **ErrorResponseDTO** | Respostas de erro padronizadas com timestamp, status e mensagem |
| **H2 in-memory** | Banco inicializado automaticamente via `schema.sql` e `data.sql` no classpath |
| **URLs relativas no Angular** | `/api/v1/...` funciona tanto local (via proxy) quanto Docker (via nginx) |
| **Docker opcional** | `docker compose up --build` disponivel, mas aplicacao roda normalmente sem Docker |

---

## 9. Melhorias Futuras

Itens considerados mas nao implementados por estarem fora do escopo do teste:

- **MOVIMENTACAO_BENEFICIO**: Tabela generica de auditoria para registrar qualquer alteracao de saldo (criacao, edicao manual, transferencia). Cada linha teria tipo (CREDITO/DEBITO), motivo (TRANSFERENCIA/AJUSTE/CRIACAO) e referencia opcional a transferencia. Seria uma evolucao natural da tabela TRANSFERENCIA para rastreabilidade completa.

- **Paginacao**: `Pageable` nos endpoints de listagem para volumes maiores de dados.

- **PostgreSQL**: Substituir H2 por banco relacional real em producao.

- **Testes E2E**: Cypress ou Playwright para testes de fluxo completo no frontend.
