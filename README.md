# Clínica Estoque — API (backend Java / Spring Boot)

Backend completo para o painel de estoque + prontuário da clínica, feito para
casar exatamente com o frontend existente (`login.html`, `estoque.html`,
`js/api.js`, etc). Gera um `.jar` executável, pensado para ser iniciado
automaticamente por outro sistema (`java -jar clinica-estoque-api.jar`).

## ⚠️ Importante: compilar antes de usar

Este projeto **não vem com o `.jar` pronto** porque o ambiente onde ele foi
gerado não tem acesso ao Maven Central (repositório de onde vêm as
dependências do Spring Boot). Você precisa compilar uma vez, na sua máquina
(com internet liberada):

```bash
cd clinica-estoque-api
mvn clean package -DskipTests
```

Isso vai baixar as dependências (só na primeira vez; ficam em cache local em
`~/.m2`) e gerar:

```
target/clinica-estoque-api.jar
```

Esse é o arquivo que o seu outro sistema deve chamar para subir a API:

```bash
java -jar target/clinica-estoque-api.jar
```

Requisitos: **JDK 21** e **Maven 3.9+** instalados na máquina onde for
compilar. Para rodar o `.jar` depois de pronto, só precisa do **JRE 21** (nem
precisa mais do Maven).

## Banco de dados

Por padrão a API usa **MySQL**, criando o schema automaticamente
(`ddl-auto=update`, igual ao `schema-referencia.sql` do projeto).

Configuração via variáveis de ambiente (todas têm valor padrão de
desenvolvimento):

| Variável      | Padrão                                                              |
|---------------|----------------------------------------------------------------------|
| `DB_URL`      | `jdbc:mysql://localhost:3306/clinica_estoque?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC` |
| `DB_USER`     | `root`                                                                |
| `DB_PASS`     | `12345`                                                               |
| `SERVER_PORT` | `8080`                                                                |
| `JWT_SECRET`  | valor de desenvolvimento (troque em produção)                        |
| `JWT_EXP_MS`  | `28800000` (8 horas)                                                  |
| `CORS_ORIGINS`| `*` (libera qualquer origem; restrinja em produção)                   |
| `ADMIN_NOME`  | `Administrador`                                                      |
| `ADMIN_EMAIL` | `admin@clinica.com`                                                  |
| `ADMIN_SENHA` | `Admin@123`                                                          |

Exemplo iniciando com configuração customizada:

```bash
java -jar clinica-estoque-api.jar \
  --DB_URL=jdbc:mysql://localhost:3306/clinica_estoque \
  --DB_USER=meu_usuario \
  --DB_PASS=minha_senha \
  --SERVER_PORT=8080
```

(ou defina como variáveis de ambiente do processo, o que for mais fácil na
ferramenta que vai orquestrar a inicialização automática).

### Não tem MySQL disponível?

Existe um perfil alternativo com banco de arquivo (H2), sem precisar instalar
nada:

```bash
java -jar clinica-estoque-api.jar --spring.profiles.active=h2
```

Os dados ficam salvos em `./data/clinica_estoque.mv.db`, no diretório onde o
`.jar` for executado.

## Login inicial

Na primeira inicialização, se não existir nenhum usuário no banco, a API cria
automaticamente o admin mostrado no `login.html`:

- **E-mail:** `admin@clinica.com`
- **Senha:** `Admin@123`

(pode ser trocado via `ADMIN_EMAIL` / `ADMIN_SENHA` antes da primeira
execução).

## Melhorias mais recentes

- **Alterar senha, de verdade**: o modal de "Alterar senha" nas Configurações
  chamava um botão que só mostrava um aviso de "não implementado". Agora
  existe o endpoint `PUT /usuarios/{id}/senha` (exige a senha atual
  correta; um ADMIN também pode redefinir a senha de outra conta) e o
  frontend está ligado a ele de verdade.
- **Aba Configurações estava sem funcionar**: o arquivo `configuracoes.js`
  existia mas nunca era importado pelo `app.js` — clicar em Configurações
  não fazia nada (tema escuro, modo compacto, alterar senha, ajuda, tudo
  sem efeito). Corrigido: agora é importado e inicializado corretamente, e
  o tema salvo é aplicado já no carregamento da página.
- **Actuator health check**: o `SecurityConfig` já liberava
  `/actuator/health`, mas a dependência nunca tinha sido adicionada ao
  projeto (endpoint inexistente). Adicionada e configurada pra expor só o
  health check.
- **Validação de nome duplicado de produto**: antes era possível cadastrar
  dois produtos com o mesmo nome sem nenhum aviso.
- **Logs de auditoria**: login (sucesso/falha), entradas e saídas de
  estoque agora ficam registrados no log da aplicação — importante para
  rastreabilidade em sistema de uso clínico.

## Documentação interativa da API (Swagger)

Depois de subir a aplicação, acesse:

```
http://localhost:8080/swagger-ui.html
```

Lá dá pra ver todos os endpoints, os modelos de request/response, e testar
chamadas direto pelo navegador (clique em "Authorize" e cole o token JWT do
login para testar rotas protegidas).

## Visual

O frontend (login + painel) agora usa um único sistema de cores e tipografia
entre as duas telas — antes cada uma tinha uma paleta ligeiramente
diferente. Principais mudanças:

- Ícones de menu, topo e cards trocados de emoji para SVGs consistentes.
- Cores de status corrigidas para o significado real (ex.: "estoque baixo"
  agora é vermelho/âmbar, "em estoque" é verde — antes ambos usavam tons de
  rosa e não davam pra distinguir rapidamente).
- Cards do dashboard com selo de ícone colorido em vez de fundo em
  gradiente cheio, superfícies com borda sutil em vez de sombra pesada.
- Tema escuro e modo compacto continuam funcionando normalmente.

## Frontend embutido no backend

O frontend (`login.html`, `estoque.html`, `css/`, `js/`) agora fica dentro de
`src/main/resources/static/` e é servido pelo próprio Spring Boot. Isso quer
dizer que **um único `.jar` sobe API + tela juntos** — não precisa de
servidor HTTP separado para os arquivos estáticos.

Depois de rodar `java -jar clinica-estoque-api.jar`, acesse:

```
http://localhost:8080/
```

(redireciona automaticamente para `/login.html`). O `api.js` foi ajustado
para usar URL relativa (mesma origem), então funciona em qualquer porta/host
sem precisar editar nada.

Se no futuro você quiser voltar a servir o frontend separado (outro
servidor/porta), basta:
1. Copiar o conteúdo de `src/main/resources/static/` para onde for hospedar.
2. Trocar `const BASE_URL = '';` de volta para
   `const BASE_URL = 'http://SEU_HOST:8080';` em `js/api.js`.
3. Garantir que `CORS_ORIGINS` no backend inclua a origem do frontend.

## Conectando o frontend

O `api.js` do frontend usa URL relativa (`BASE_URL = ''`) — funciona sozinho
quando frontend e backend estão no mesmo `.jar`/mesma origem, que é o caso
por padrão agora.

## Endpoints implementados

Autenticação:
- `POST /auth/login`

Produtos:
- `GET /produtos`, `GET /produtos/{id}`, `POST /produtos`, `PUT /produtos/{id}`, `DELETE /produtos/{id}` (exclusão lógica)

Movimentações (entrada/saída de estoque, FIFO por validade):
- `POST /movimentacoes/entrada`
- `POST /movimentacoes/saida`
- `GET /movimentacoes?produtoId=&tipo=&dataInicio=&dataFim=`

Lotes:
- `GET /lotes`

Pacientes:
- `GET /pacientes` (lista simples, ativos)
- `GET /pacientes/busca?busca=&ativo=&page=&size=`
- `GET /pacientes/{id}`, `POST /pacientes`, `PUT /pacientes/{id}`, `DELETE /pacientes/{id}` (exclusão lógica)

Consultas / prontuário:
- `GET /pacientes/{id}/consultas`
- `POST /pacientes/{id}/consultas` (consome estoque automaticamente via FIFO para cada material informado)

Usuários:
- `GET /usuarios`

Dashboard:
- `GET /dashboard`
- `GET /dashboard/graficos/fluxo-semanal`
- `GET /dashboard/graficos/fluxo-mensal`
- `GET /dashboard/graficos/produtos-mais-vendidos?limite=`
- `GET /dashboard/graficos/produtos-menos-vendidos?limite=`
- `GET /dashboard/graficos/categorias`
- `GET /dashboard/graficos/proximos-vencimento`

Relatórios:
- `GET /relatorios?periodo=&dataInicio=&dataFim=`
- `GET /relatorios/exportar/pdf`
- `GET /relatorios/exportar/excel`

Todos os endpoints (exceto `/auth/login`) exigem o header:
```
Authorization: Bearer <token>
```
que é obtido no login — exatamente como o `auth.js`/`api.js` do frontend já
fazem.

## Regras de negócio importantes

- **FIFO por validade**: ao dar saída de estoque (manual ou por consumo de
  material em consulta), a API sempre consome primeiro o lote que vence mais
  cedo. Lotes vencidos nunca são consumidos. Se a quantidade não couber em um
  único lote, a baixa é dividida automaticamente entre vários lotes.
- **Exclusão lógica**: excluir produto ou paciente apenas marca `ativo=false`,
  preservando o histórico de movimentações/consultas já existente (mesmo
  comportamento sugerido nos textos de confirmação do frontend).
- **Status calculado do produto**: vencido > próximo da validade (≤30 dias) >
  estoque baixo > normal, calculado dinamicamente a partir dos lotes.
- **Relatórios**: baseados nas movimentações de saída do período, calculando
  faturamento (preço de venda no momento) e custo (preço de compra do lote
  efetivamente consumido), com margem e lucro por produto.

## Rodando localmente sem instalar nada (dev rápido)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Isso compila e sobe a API direto, sem precisar empacotar o jar nem instalar
MySQL — ótimo para testar antes de gerar o `.jar` final de produção.
"# KatiaO.F.Clnica" 
