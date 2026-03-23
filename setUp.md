# DAE Scientific Publications Platform

## Arrancar o projeto

Na raiz do projeto:

```bash
make up
```

Isso sobe backend, frontend e servicos de suporte.

## Containers (onde correm e para que servem)

- frontend: app Nuxt em `http://localhost:3000`
- backend: API WildFly em `http://localhost:8080` (admin em `http://localhost:9990`)
- db: PostgreSQL em `localhost:5432`
- mailpit: SMTP em `localhost:1025` e UI em `http://localhost:8025`
- ollama: LLM em `http://localhost:11434`
- tika: extracao de texto em `http://localhost:9998`

## Swagger
http://localhost:8080/dae_project/swagger/dist/

## Emails

Os emails (ex.: recuperacao de password) sao enviados de forma assincrona via fila JMS e ficam disponiveis no Mailpit em `http://localhost:8025`.

## Parar os containers

```bash
docker compose stop
```

## Mandar os containers em baixo

```bash
docker compose down
```

Se quiser remover volumes locais:

```bash
docker compose down --volumes
```

Se preferires, podes usar os comandos do Makefile:

```bash
make stop
make down
make down-volumes
```

http://localhost:9990/console/index.html#undertow-server;name=default-server - alterar para Max Post Size 536870912 (512mb) - caso seja um ficheiro com um tamanho superior ao default