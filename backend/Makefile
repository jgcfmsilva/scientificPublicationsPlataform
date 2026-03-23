.DEFAULT_GOAL := deploy

ifneq (,$(wildcard ./.env))
    include .env
    export
    APPLICATION_NAME ?= dae_project
endif

up:
	docker compose up -d

stop:
	docker compose stop

down:
	docker compose down --rmi local --volumes

down-all:
	docker compose down --rmi all --volumes

build:
	mvn clean package

bash:
	docker compose exec api bash

logs:
	docker compose logs -f api

sql:
	docker compose exec db psql --username ${DB_USER} --password ${DB_NAME}

ps:
	docker compose ps

deploy: build
	docker compose cp target/${APPLICATION_NAME}.war api:/opt/jboss/wildfly/standalone/deployments

monitor: deploy logs

mails:
	docker compose logs -f mailpit
