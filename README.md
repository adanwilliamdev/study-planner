# 📚 Study Planner API

Aplicação **100% Java**: API REST + interface web em **Vaadin Flow** (sem JavaScript escrito à mão).

API REST **100% Java** para organização da rotina de estudos: autenticação JWT, matérias, tarefas, cronograma semanal, sessões de foco (Pomodoro), estatísticas, materiais de estudo e notificações em tempo real via WebSocket.

![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2-brightgreen?style=flat-square&logo=springboot)
![License](https://img.shields.io/badge/License-MIT-green?style=flat-square)

## ✨ Funcionalidades

- **Autenticação:** cadastro e login com JWT de curta duração (30 min) + **refresh token com rotação e revogação** (logout, detecção de reuso); senhas com BCrypt; limite de tentativas de login.
- **Busca paginada de tarefas:** filtros por status, prioridade, matéria, texto e prazo.
- **Proteção contra abuso:** limite global de requisições por IP (ligado em produção).
- **Matérias:** CRUD com cor e carga horária.
- **Tarefas:** prioridades, prazos e status.
- **Cronograma semanal:** sessões por dia e horário, com detecção de conflito, conclusão e reabertura.
- **Foco (Pomodoro):** registro de ciclos de foco, com matéria opcional.
- **Estatísticas:** foco por dia e matéria, sequência de dias, tarefas concluídas e cumprimento do cronograma.
- **Materiais de estudo:** PDFs, links e resumos por matéria.
- **Notificações em tempo real:** alertas de prazo via WebSocket (STOMP).

## 🛠️ Stack

| Camada | Tecnologias |
|---|---|
| Linguagem / framework | Java 17, Spring Boot 3.2 |
| API e segurança | Spring Web, Spring Security, JWT (jjwt) |
| Persistência | Spring Data JPA, Hibernate, H2 (dev), PostgreSQL + Flyway (prod) |
| Tempo real | Spring WebSocket, STOMP |
| Documentação | Springdoc OpenAPI / Swagger |
| Build | Maven |

## 📁 Estrutura

```text
study-planner-api/
├── src/main/java/com/studyplanner/
│   ├── config/  controller/  dto/  entity/  exception/
│   ├── repository/  security/  service/  websocket/
├── src/main/resources/   (application*.properties, db/migration)
├── src/test/java/        (testes unitários e de API)
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

## 🖥️ Interface web (Vaadin Flow)

Abra `http://localhost:8080` após subir a aplicação: login/cadastro, painel semanal (foco por dia e por matéria, sequência, atrasos), tarefas com filtro e prazo, matérias e timer Pomodoro que registra o foco ao fim de cada bloco. Telas em `src/main/java/com/studyplanner/ui`, estilos em `frontend/styles/app.css`. A API JWT continua em `/api/**`, com cadeia de segurança própria; a interface usa sessão.

## 🚀 Executando

Pré-requisitos: JDK 17+ e Maven 3.9+ (a primeira execução baixa o Node do Vaadin automaticamente). Para build de produção: `mvn -Pproduction package`.

```bash
mvn spring-boot:run
```

API em `http://localhost:8080` (H2 em memória no perfil padrão).

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`

## ⚙️ Configuração

| Variável | Descrição |
|---|---|
| `JWT_SECRET` | Chave do JWT, **mínimo 32 caracteres**. Obrigatória no perfil `prod`; o padrão de dev não deve ser usado em produção. |
| `JWT_EXPIRATION_MS` / `JWT_REFRESH_EXPIRATION_MS` | Validade do access token (padrão 30 min) e do refresh token (padrão 7 dias). |
| `RATE_LIMIT_RPM` | Requisições por IP por minuto no perfil `prod` (padrão 300; `0` desliga). |
| `DB_POOL_SIZE` | Tamanho do pool de conexões em `prod` (padrão 10). |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas no navegador, separadas por vírgula. **Vazio por padrão** (nenhuma origem de navegador liberada). Ex.: `http://localhost:5173` para um front local. |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Banco PostgreSQL (perfil `prod`). |
| `SWAGGER_ENABLED` | Liga o Swagger no perfil `prod` (padrão `false`). |

## 🔌 Endpoints principais

| Método | Endpoint | Descrição |
|---|---|---|
| POST | `/api/auth/register` | Cadastro |
| POST | `/api/auth/login` | Login: devolve `token` (access) e `refreshToken` |
| POST | `/api/auth/refresh` | Troca o `refreshToken` por um novo par (rotação; token usado não funciona de novo) |
| POST | `/api/auth/logout` | Revoga o `refreshToken` (204) |
| GET / POST | `/api/materias` | Listar / criar matérias |
| PUT / DELETE | `/api/materias/{id}` | Editar / excluir (remove também tarefas, sessões e materiais) |
| GET / POST | `/api/tarefas` | Listar / criar tarefas |
| GET | `/api/tarefas/busca` | Busca paginada: `status`, `prioridade`, `materiaId`, `q`, `vencimentoAte` (AAAA-MM-DD), `ordenar=prazo\|recentes`, `pagina`, `tamanho` (máx. 100) |
| PUT / DELETE | `/api/tarefas/{id}` | Editar / excluir |
| GET / POST | `/api/cronogramas` | Consultar / criar sessão de estudo |
| PUT | `/api/cronogramas/{id}/concluir` | Concluir sessão |
| PUT | `/api/cronogramas/{id}/reabrir` | Reabrir sessão |
| POST | `/api/foco` | Registrar ciclo de foco (`minutos` 1–180) |
| GET | `/api/estatisticas?dias=7` | Resumo de produtividade (`dias` 1–90) |
| GET | `/api/materiais/materia/{materiaId}` | Materiais de uma matéria |
| POST | `/api/materiais` | Cadastrar material |
| GET | `/actuator/health` | Health check (público) |

Rotas protegidas exigem `Authorization: Bearer <token>`. Erros: `{ "message": "...", "errors": { "campo": "..." } }`.

**WebSocket:** endpoint `/ws`; o `CONNECT` STOMP deve enviar `Authorization: Bearer <token>`; notificações em `/user/queue/notifications`.

## 🐳 Docker

```bash
cp .env.example .env      # defina DB_PASSWORD e JWT_SECRET (openssl rand -base64 48)
docker compose up --build # API em http://localhost:8080
```

Sobe PostgreSQL e a API (perfil `prod`, esquema via Flyway em `src/main/resources/db/migration`). Ao alterar uma entidade JPA, crie uma nova migração `V2__...sql`: o perfil `prod` usa `ddl-auto=validate`.

## 🔒 Segurança

- JWT de curta duração + refresh token opaco (só o hash SHA-256 fica no banco), com rotação a cada uso. Reapresentar um refresh token já usado revoga todas as sessões do usuário.
- JWT stateless, BCrypt, dados isolados por usuário.
- Limite global por IP (`RATE_LIMIT_RPM`) além do limite de tentativas de login.
- Desligamento gracioso, compressão de respostas e JVM ciente de limites de memória do container.
- Validação de entrada (Bean Validation); links de materiais restritos a `http(s)`.
- WebSocket autenticado por JWT.
- Limite de login: 5 falhas por IP + e-mail bloqueiam por 15 min (HTTP 429), em memória (com várias instâncias, use Redis).
- Em produção, coloque a API atrás de HTTPS.

## 🧪 Testes

```bash
mvn verify
```

## 🗺️ Próximos passos

- Redis para limites e revogação em múltiplas instâncias.
- Metas semanais de estudo e lembretes de sessões do cronograma.
- Testes com Testcontainers (PostgreSQL real).

## 📄 Licença

MIT.
