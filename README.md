# Ecommerce Microsservices

Projeto de estudo de uma arquitetura de microsservicos para ecommerce. Atualmente o repositorio contem o frontend Angular e o microsservico de produtos/categorias, com PostgreSQL, armazenamento de imagens no MinIO e acesso externo pelo gateway Nginx.

## Arquitetura

```text
Navegador
   |
   | http://localhost:8000
   v
Nginx Gateway (:8080 interno)
   |-- /                -> Frontend Angular (:4200)
   |-- /api/produtos/  -> Produto Service (:8080)

Produto Service -> PostgreSQL (:5432 interno)
                 -> MinIO (:9000)
```

## Tecnologias

- **Frontend:** Angular 21, TypeScript 5.9, RxJS 7, Tailwind CSS 4 e Lucide Angular
- **Backend:** Java 21, Spring Boot 4.1.1, Spring Web MVC, Spring Data JPA e Validation
- **Banco de dados:** PostgreSQL 18
- **Migracoes:** Flyway
- **Armazenamento de arquivos:** MinIO, cliente AWS S3 SDK
- **Documentacao da API:** SpringDoc OpenAPI / Swagger UI
- **Gateway:** Nginx unprivileged
- **Infraestrutura local:** Docker e Docker Compose
- **Testes:** JUnit 5, Mockito, MockMvc e H2
- **Build:** Maven Wrapper e npm

## Estrutura do projeto

```text
.
├── docker-compose.yaml       # Orquestracao dos containers
├── nginx/
│   └── nginx.conf            # Rotas do gateway
├── frontend/
│   ├── Dockerfile
│   ├── package.json
│   └── src/app/
│       ├── pages/            # Home e Products
│       └── components/       # Header, filtros, cards e banner
└── produto-service/
    ├── Dockerfile
    ├── pom.xml
    └── src/
        ├── main/java/        # Controllers, services, repositories e models
        ├── main/resources/   # Configuracao e migracoes Flyway
        └── test/java/        # Testes de controller, service e repository
```

## Requisitos

- Docker Desktop ou Docker Engine com Docker Compose
- Para executar os projetos fora do Docker:
  - Java 21
  - Node.js 24 e npm 11
  - PostgreSQL
  - MinIO

## Configuracao

Crie um arquivo `.env` na raiz do projeto com as seguintes variaveis:

```dotenv
PRODUTO_DB_PASSWORD=uma_senha_segura
MINIO_ROOT_USER=minioadmin
MINIO_ROOT_PASSWORD=uma_senha_segura
```

O arquivo `.env` esta ignorado pelo Git e nao deve ser versionado.

Os dados do PostgreSQL e do MinIO sao mantidos nos volumes Docker `produto_db_data` e `minio_data`.

## Como rodar com Docker

Na raiz do projeto:

```powershell
docker compose up --build
```

Para iniciar em segundo plano:

```powershell
docker compose up --build -d
```

Para derrubar os containers mantendo os volumes:

```powershell
docker compose down
```

Para derrubar containers e volumes locais:

```powershell
docker compose down -v
```

URLs locais:

| Recurso | URL |
|---|---|
| Aplicacao pelo gateway | <http://localhost:8000> |
| Frontend direto | <http://localhost:4200> |
| MinIO API | <http://localhost:9000> |
| MinIO Console | <http://localhost:9001> |
| Swagger UI | <http://localhost:8000/api/produtos/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8000/api/produtos/v3/api-docs> |

## Como rodar sem Docker

### Frontend

```powershell
cd frontend
npm ci
npm start
```

Acesse <http://localhost:4200>.

### Produto service

Configure as variaveis de ambiente e execute o Maven Wrapper:

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/produto_db"
$env:SPRING_DATASOURCE_USERNAME="postgres"
$env:SPRING_DATASOURCE_PASSWORD="uma_senha"
$env:MINIO_URL="http://localhost:9000"
$env:MINIO_ACCESS_KEY="minioadmin"
$env:MINIO_SECRET_KEY="uma_senha"

cd produto-service
.\mvnw spring-boot:run
```

O backend usa as portas definidas pelo Spring, por padrao `8080`.

## API de produtos

Todas as rotas abaixo passam pelo gateway com o prefixo `/api/produtos`.

| Metodo | Rota pelo gateway | Descricao |
|---|---|---|
| `POST` | `/api/produtos/produtos` | Cria um produto e envia sua foto principal ao bucket `produto-fotos` |
| `GET` | `/api/produtos/produtos/{id}` | Busca por identificador |
| `GET` | `/api/produtos/produtos/slug/{slug}` | Busca por slug |
| `GET` | `/api/produtos/produtos` | Lista produtos paginados; aceita `nome`, `page`, `size` e `sort` |
| `PUT` | `/api/produtos/produtos/{id}` | Atualiza nome, descricao, preco e categoria |
| `DELETE` | `/api/produtos/produtos/{id}` | Remove o produto e suas fotos do MinIO |

Exemplo de criacao com `multipart/form-data`:

```powershell
$body = @{
  produto = '{""nome"":""Notebook"",""descricao"":""Notebook para uso profissional"",""preco"":3500.00,""categoriaId"":1}'
  file = Get-Item ".\imagem.jpg"
}
Invoke-RestMethod -Uri "http://localhost:8000/api/produtos/produtos" -Method Post -Form $body
```

## API de categorias

| Metodo | Rota pelo gateway | Descricao |
|---|---|---|
| `POST` | `/api/produtos/categories` | Cria categoria, opcionalmente com categoria pai |
| `GET` | `/api/produtos/categories/{slug}` | Busca categoria por slug |
| `PUT` | `/api/produtos/categories/{slug}` | Atualiza nome e hierarquia |
| `DELETE` | `/api/produtos/categories/{slug}` | Exclui categoria por slug |
| `GET` | `/api/produtos/categories` | Lista categorias em estrutura hierarquica |

Exemplo:

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8000/api/produtos/categories" `
  -Method Post `
  -ContentType "application/json" `
  -Body '{"nome":"Eletronicos","idCategoriaPai":null}'
```

## Banco de dados

As migracoes Flyway estao em `produto-service/src/main/resources/db/migration`.

- Criacao das tabelas de categoria, produto, avaliacao e foto
- Remocao da coluna `QTD_ESTOQUE` de produto
- Restricao de nomes iguais dentro da mesma hierarquia
- URL de foto unica
- Uma unica foto principal por produto

## Implementado

- Microsservico Spring Boot executavel em container Java 21
- CRUD de produtos com paginacao e filtro por nome
- Busca de produto por ID e slug
- CRUD de categorias com hierarquia em arvore
- Geracao de slugs com ID para evitar colisao
- Upload da foto principal no MinIO
- URLs pre-assinadas para leitura das fotos
- Exclusao fisica das fotos ao remover produtos
- Migracoes de banco com Flyway
- Swagger/OpenAPI
- Gateway Nginx para frontend e backend
- Compose com PostgreSQL, MinIO, frontend e microsservico
- Frontend Angular responsivo com layout inicial de loja
- Header, navegacao Home/Products, menu lateral e componentes visuais base
- Testes unitarios e de integracao do backend em H2

## Estado atual do frontend

O frontend possui rotas e componentes visuais para Home e Products. O catalogo exibido atualmente usa dados estaticos e placeholders: o grid de produtos nao recebe a API do backend e os componentes de filtro e banner ainda nao realizam requisicoes HTTP.

Os principais proximos passos sao:

- Conectar o Angular aos endpoints de produtos e categorias
- Transformar os cards e filtros em componentes orientados por dados da API
- Criar tela de cadastro e gerenciamento de produtos/categorias
- Implementar carrinho, favoritos e autenticacao
- Separar cada microsservico em deploy independente

## Testes

Backend:

```powershell
cd produto-service
.\mvnw test
```

Frontend:

```powershell
cd frontend
npm test
```
