# ---------- Étape 1 : compilation Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests
# On récupère aussi le driver JDBC PostgreSQL pour l'installer dans WildFly
RUN mvn -q dependency:copy -Dartifact=org.postgresql:postgresql:42.7.3 -DoutputDirectory=/jdbc

# ---------- Étape 2 : serveur WildFly ----------
FROM quay.io/wildfly/wildfly:31.0.1.Final-jdk17
COPY --from=build /jdbc/postgresql-42.7.3.jar /tmp/postgresql.jar
COPY docker/setup-datasource.cli /tmp/setup-datasource.cli
# Configure le driver + la datasource au moment du build de l'image
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/setup-datasource.cli \
    && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history
# ROOT.war => l'application répond directement sur /api/...
COPY --from=build /app/target/ROOT.war /opt/jboss/wildfly/standalone/deployments/ROOT.war
EXPOSE 8080
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0"]
