# =====================================================================
#  Backend Spring Boot - image Docker
#  Le JAR est construit AVANT par Maven (Jenkins : "mvn package"),
#  l'image ne contient donc que le JRE + le livrable target/backend.jar.
#  Base Alpine (bonne pratique de l'atelier 4) : image légère et peu de failles.
# =====================================================================
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="Meriem - 4SSA4" \
      projet="gestion-projets-backend"

WORKDIR /app

# Ne pas exécuter l'application en root (sécurité)
RUN addgroup -S spring && adduser -S spring -G spring

COPY target/backend.jar app.jar
RUN chown spring:spring app.jar
USER spring

EXPOSE 8080

# Docker vérifie lui-même que l'application répond (statut "healthy")
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
