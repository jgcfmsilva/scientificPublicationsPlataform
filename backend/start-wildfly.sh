#!/bin/bash
set -e

export JBOSS_CLI=$WILDFLY_HOME/bin/jboss-cli.sh
CONFIG_FILE=${WILDFLY_CONFIG:-standalone-full.xml}

if [ ! -f wildfly.started ]; then
function wait_for_server() {
  until `$JBOSS_CLI -c "ls /deployment" &> /dev/null`; do
    echo "Waiting"
    sleep 1
  done
}

mkdir -p /tmp/deployments
mv $DEPLOYMENTS_DIR/* /tmp/deployments

echo "************************* >>> Starting WildFly <<< *************************"
$WILDFLY_HOME/bin/standalone.sh -c "$CONFIG_FILE" > /dev/null &
wait_for_server

echo "************************* >>> Setup Datasource <<< *************************"
$JBOSS_CLI -c << EOF
batch

# Adds PostgreSQL driver module
module add --name=org.postgresql --resources=$WILDFLY_HOME/bin/postgresql-$POSTGRES_DRIVER_VERSION.jar --dependencies=javax.api,javax.transaction.api
/subsystem=datasources/jdbc-driver=postgres:add(driver-name="postgres",driver-module-name="org.postgresql",driver-class-name=org.postgresql.Driver)

# Adds the datasource
data-source add \
  --jndi-name=$DATASOURCE_JNDI \
  --name=$DATASOURCE_NAME \
  --connection-url=jdbc:postgresql://$DB_HOST:$DB_PORT/$DB_NAME \
  --driver-name=postgres \
  --user-name=$DB_USER \
  --password=$DB_PASS \
  --check-valid-connection-sql="SELECT 1" \
  --background-validation=true \
  --background-validation-millis=60000 \
  --flush-strategy=IdleConnections \
  --min-pool-size=10 --max-pool-size=100  --pool-prefill=false

# Increase upload limit to 512 MB (bytes) for multipart requests.
/subsystem=undertow/server=default-server/http-listener=default:write-attribute(name=max-post-size,value=536870912)

# Executes the batch
run-batch
EOF

echo "************************* >>> Shutting down Wildfly <<< *************************"
$JBOSS_CLI -c ":shutdown"

mv /tmp/deployments/* $DEPLOYMENTS_DIR
rm -rf /tmp/deployments

touch wildfly.started
fi

echo "************************* >>> Ensuring upload limit <<< *************************"
$JBOSS_CLI << EOF
embed-server --server-config=$CONFIG_FILE
/subsystem=undertow/server=default-server/http-listener=default:write-attribute(name=max-post-size,value=536870912)
stop-embedded-server
EOF

echo "************************* >>> Starting Wildfly Web Server <<< *************************"
exec $WILDFLY_HOME/bin/standalone.sh -b=0.0.0.0 -bmanagement=0.0.0.0 -c "$CONFIG_FILE"
