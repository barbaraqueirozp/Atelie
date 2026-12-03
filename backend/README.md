# Ateliê — Backend

API REST do aplicativo Ateliê, desenvolvida com Java, Spring Boot e PostgreSQL.

## 1. Requisitos

- Java JDK 25
- PostgreSQL 18 (versão utilizada nos testes)
- Git
- VS Code ou outra IDE Java
- Android Studio para executar o aplicativo

Não é necessário instalar o Maven separadamente. O projeto possui Maven Wrapper.

## 2. Configuração do banco de dados

Crie um banco de dados vazio chamado `Atelie` no PostgreSQL.

Execute o arquivo `database/schema.sql` utilizando o terminal psql atualizado.

Exemplo:

```bash
psql -h localhost -p 5432 -U postgres -d Atelie -W -v ON_ERROR_STOP=1 --single-transaction -f database/schema.sql
```

Ajuste a porta conforme a configuração do PostgreSQL local.

O script cria as tabelas, views, funções, índices e constraints necessários.

**Atenção:** não execute o script completo sobre um banco já existente e populado. Nesse caso, será necessário atualizar sua estrutura por meio de scripts de migração.

## 3. Executando no Windows

Abra o terminal PowerShell na pasta `backend`.

Configure as variáveis de ambiente:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/Atelie"
$env:DB_USER = "postgres"
$env:DB_PASSWORD = Read-Host "Senha do PostgreSQL" -MaskInput
```

O comando acima para leitura da senha requer PowerShell 7.2 ou superior.

Gere uma chave JWT:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Execute a API:

```powershell
.\mvnw.cmd spring-boot:run
```

## 4. Executando no macOS

Abra o terminal na pasta `backend`.

```bash
export DB_URL="jdbc:postgresql://localhost:5432/Atelie"
export DB_USER="postgres"
read -s "DB_PASSWORD?Digite a senha do PostgreSQL: "
export DB_PASSWORD
export JWT_SECRET="$(openssl rand -base64 32)"
```

Execute:

```bash
./mvnw spring-boot:run
```

As variáveis de ambiente devem ser configuradas no mesmo terminal em que a API será executada.

## 5. Conexão com o aplicativo Android

A API estará disponível em:

```text
http://localhost:8080
```

Para acessar pelo emulador padrão do Android Studio:

```text
http://10.0.2.2:8080/
```

Teste a API acessando:

```text
http://localhost:8080/obras
```

Se o banco estiver vazio, o retorno esperado será uma lista vazia.

## 6. Funcionalidades disponíveis

- Cadastro e login de usuários.
- Autenticação JWT.
- Perfis de compradores e artistas.
- Cadastro de ateliês.
- Publicação e consulta de obras.
- Identificação de localização.
- Busca de artistas e ateliês.
- Agendamento de visitas.
- Confirmação, recusa e cancelamento de visitas.
- Liberação do endereço do ateliê após confirmação.

## 7. Segurança

Nunca envie ao GitHub:

- Senhas do banco de dados.
- Chaves JWT.
- Arquivos de configuração com credenciais.
- Arquivos privados de testes da API.
- Imagens enviadas pelos usuários.

Cada desenvolvedor deve utilizar suas próprias credenciais locais.

A geração de uma nova chave JWT invalida os tokens emitidos anteriormente pela API.

## 8. Banco de dados e imagens

O repositório disponibiliza somente a estrutura do banco, sem registros pessoais dos usuários.

Cada desenvolvedor deverá cadastrar suas próprias contas e obras para realizar os testes.

As imagens publicadas são armazenadas localmente na pasta `uploads/`, que não é versionada pelo Git.

A comunicação HTTP é destinada ao ambiente local de desenvolvimento. Para produção, deverá ser utilizado HTTPS.

## Atualização do banco de dados — Sistema de favoritos

O sistema de favoritos utiliza o PostgreSQL para armazenar as obras favoritas de cada usuário, garantindo a persistência dos dados e a sincronização entre as telas do aplicativo.

### Para quem já possui o banco Atelie

Não é necessário excluir ou recriar o banco de dados.

1. Abra o DBeaver.
2. Conecte-se ao banco Atelie.
3. Abra o arquivo `database/migrations/001_favoritos.sql`.
4. Execute todo o script SQL.
5. Reinicie a API.

A migration cria a tabela `favorito` e seus relacionamentos, preservando os dados existentes.

Caso a tabela já exista com a estrutura correta, o script poderá ser executado novamente.

### Para novas instalações

Siga as instruções de configuração inicial deste README e utilize o arquivo `database/schema.sql` atualizado.

A tabela de favoritos já está incluída na estrutura completa do banco. Não é necessário executar a migration separadamente.

### Endpoints de favoritos

| Método | Endpoint | Funcionalidade |
|---|---|---|
| GET | `/favoritos` | Listar favoritos do usuário autenticado |
| PUT | `/favoritos/{idObra}` | Adicionar uma obra aos favoritos |
| DELETE | `/favoritos/{idObra}` | Remover uma obra dos favoritos |

Todos os endpoints exigem autenticação JWT.

Os favoritos são vinculados ao usuário autenticado e armazenados individualmente no banco de dados.

## Atualização do banco — Gerenciamento de obras

Para integrantes que já possuem o banco Atelie criado,
execute a migração:

database/migrations/002_gerenciamento_obras.sql

O arquivo pode ser aberto e executado pelo DBeaver,
utilizando o banco Atelie.

Caso a migração de favoritos ainda não tenha sido aplicada,
execute primeiro a 001_favoritos.sql.

A atualização adiciona o status "excluida" às obras,
permitindo a exclusão lógica sem apagar seu histórico.

Novas funcionalidades:

- Listagem das obras do artista autenticado.
- Edição de título, descrição, categoria e preço.
- Substituição opcional da imagem.
- Exclusão lógica de obras.
- Remoção dos favoritos associados às obras excluídas.
- Proteção contra edição e exclusão de obras vendidas,
reservadas ou vinculadas a transações não canceladas.

Para instalações novas, utilize database/schema.sql.

Não importe o schema completo sobre um banco existente.





## Atualização do banco — Notificações

Para bancos de dados existentes, execute a migração:

database/migrations/003_notificacoes.sql

A migração cria a tabela de notificações e seus índices,

preservando os dados existentes.

Para novas instalações, utilize o arquivo:

database/schema.sql

### Funcionalidades implementadas

- Notificação de solicitação de visita.

- Notificação de confirmação de visita.

- Notificação de recusa de visita.

- Notificação de cancelamento de visita.

- Listagem individual por usuário autenticado.

- Contador de notificações não lidas.

- Marcação individual e coletiva como lida.

- Preservação da data da primeira leitura.

- Integração com o sino e o perfil no aplicativo Android.

### Endpoints

| Método | Endpoint | Funcionalidade |

|---|---|---|

| GET | /notificacoes | Listar notificações |

| GET | /notificacoes/nao-lidas | Contar não lidas |

| PATCH | /notificacoes/{id}/lida | Marcar uma como lida |

| PATCH | /notificacoes/lidas | Marcar todas como lidas |

Todos os endpoints exigem autenticação JWT.

As notificações são internas ao aplicativo.

Notificações push em segundo plano ainda não foram implementadas.
