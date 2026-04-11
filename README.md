# Functional Test

## Pre-requisitos

- Ter o Java instalado e configurado no `PATH`
- Ter o Maven instalado e configurado no `PATH`
- Ter o arquivo `selenium-server-4.41.0.jar` baixado
- Ter a aplicacao `tasks` publicada e acessivel localmente
- Ter pelo menos um navegador instalado na maquina do node, por exemplo Chrome, Edge ou Firefox

## Onde deixar o Selenium Server

Voce pode deixar o arquivo `selenium-server-4.41.0.jar` em qualquer pasta. O importante e abrir o terminal nessa pasta antes de executar os comandos do Grid.

Exemplo:

```text
C:\tools\selenium\
```

Exemplo de conteudo da pasta:

```text
C:\tools\selenium\selenium-server-4.41.0.jar
```

## URLs usadas no ambiente atual

- Frontend da aplicacao local: `http://localhost:8001/tasks/`
- Frontend da aplicacao para browser rodando em Docker: `http://host.docker.internal:8001/tasks/`
- Backend da aplicacao: `http://localhost:8001/tasks-backend/`
- Selenium Grid UI: `http://localhost:4444/ui`

## Checklist rapido antes de testar

### 1. Validar se a aplicacao esta no ar

Abrir no navegador:

```text
http://localhost:8001/tasks/
```

Se abrir a tela com o titulo `Tasks` e o botao `Add Todo`, o frontend esta pronto para o teste funcional.

### 2. Validar se o backend esta no ar

Abrir no navegador:

```text
http://localhost:8001/tasks-backend/
```

### 3. Validar se o Grid esta respondendo

Abrir no navegador:

```text
http://localhost:4444/ui
```

Ou testar no PowerShell:

```powershell
Invoke-WebRequest http://localhost:4444/status
```

### 4. Validar se existe pelo menos um node registrado

Na tela `http://localhost:4444/ui`, verificar se pelo menos um node aparece como disponivel.

## Subir o Selenium Grid

### 1. Subir o hub

Executar na pasta onde esta o `selenium-server-4.41.0.jar`:

```powershell
java -jar selenium-server-4.41.0.jar hub
```

### 2. Subir o primeiro node

```powershell
java -jar selenium-server-4.41.0.jar node --hub http://localhost:4444 --port 5555 --selenium-manager true
```

### 3. Subir um segundo node

Use outra porta para nao conflitar com o primeiro node:

```powershell
java -jar selenium-server-4.41.0.jar node --hub http://localhost:4444 --port 5556 --selenium-manager true
```

### 4. Validar se o Grid esta de pe

Abrir no navegador:

```text
http://localhost:4444/ui
```

## Subir o Selenium Grid com Docker Compose

### 1. Ir para a pasta `devops`

```powershell
cd C:\Users\LeandrodaSilvaStampi\Desktop\dev\devops
```

### 2. Subir hub e nodes em container

```powershell
docker compose up -d selenium-hub chrome chrome2
```

### 3. Validar se os containers estao ativos

```powershell
docker ps --filter "name=selenium-hub" --filter "name=Chrome-1" --filter "name=Chrome-2"
```

### 4. Validar a interface do Grid

Abrir no navegador:

```text
http://localhost:4444/ui
```

### 5. Derrubar o Grid em Docker quando terminar

```powershell
docker compose stop selenium-hub chrome chrome2
```

## Rodar os testes funcionais

Abrir um terminal na pasta `functional-test` e executar:

```powershell
mvn test "-Dtest=TasksTest" "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=chrome" "-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/"
```

## Rodar no fluxo de producao com Failsafe

Com o plugin configurado no `pom.xml`, voce tambem pode executar os testes funcionais pelo ciclo `verify`:

```powershell
mvn verify "-Dskip.surefire.tests" "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=chrome" "-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/"
```

## Health Check separado

O health check de producao foi separado em um package proprio:

```text
src/test/java/br/ce/wcaquino/tasks/prod/HealthCheckTest.java
```

Para executar apenas o health check:

```powershell
mvn verify "-Dskip.surefire.tests" "-Dit.test=br.ce.wcaquino.tasks.prod.HealthCheckTest" "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=chrome" "-Dtasks.frontend.url=http://host.docker.internal:8002/tasks/"
```

## Fluxo rapido com Docker e Maven

### 1. Subir o Grid em Docker

```powershell
cd C:\Users\LeandrodaSilvaStampi\Desktop\dev\devops
docker compose up -d selenium-hub chrome chrome2
```

### 2. Confirmar se o Grid esta de pe

```powershell
docker ps --filter "name=selenium-hub" --filter "name=Chrome-1" --filter "name=Chrome-2"
```

Abrir no navegador:

```text
http://localhost:4444/ui
```

### 3. Executar os testes funcionais

```powershell
cd C:\Users\LeandrodaSilvaStampi\Desktop\dev\functional-test
mvn test "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=chrome" "-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/"
```

## Rodar todos os testes do modulo

```powershell
mvn test "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=chrome" "-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/"
```

## Trocar o navegador

### Chrome

```powershell
mvn test "-Dtest=TasksTest" "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=chrome" "-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/"
```

### Edge

```powershell
mvn test "-Dtest=TasksTest" "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=edge" "-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/"
```

### Firefox

```powershell
mvn test "-Dtest=TasksTest" "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=firefox" "-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/"
```

## Como confirmar que o teste bateu no Grid

1. Abrir `http://localhost:4444/ui`
2. Executar o comando Maven
3. Verificar se uma sessao aparece em um dos nodes

## Problemas comuns

### O teste nao aparece no Grid

Verifique se o comando Maven esta usando:

```text
-Dselenium.grid.url=http://localhost:4444
```

Se apontar para outro IP incorreto, a criacao da sessao pode falhar com timeout.

Quando o browser roda dentro de um container Docker, `localhost` aponta para o proprio container e nao para a sua maquina host. Nessa situacao, use:

```text
-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/
```

### O segundo node nao sobe

Se aparecer erro de porta em uso, troque a porta:

```powershell
java -jar selenium-server-4.41.0.jar node --hub http://localhost:4444 --port 5556 --selenium-manager true
```

### O PowerShell interpreta errado os parametros do Maven

No PowerShell, prefira passar as propriedades entre aspas:

```powershell
mvn test "-Dtest=TasksTest" "-Dselenium.grid.url=http://localhost:4444" "-Dselenium.browser=chrome" "-Dtasks.frontend.url=http://host.docker.internal:8001/tasks/"
```
