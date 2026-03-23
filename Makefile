.DEFAULT_GOAL := up

up:
	cd backend && mvn clean package
	docker compose up -d --build
	docker compose cp backend/target/dae_project.war backend:/opt/jboss/wildfly/standalone/deployments

stop:
	docker compose stop

down:
	docker compose down

down-volumes:
	docker compose down --volumes
