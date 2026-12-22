# Um pacote só, com as telas e o servidor. Ver docs/publicar.md

# 1) Telas (React)
FROM node:24-alpine AS telas
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2) Servidor (Spring Boot), com as telas dentro
FROM maven:3.9-eclipse-temurin-25 AS servidor
WORKDIR /app
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
COPY --from=telas /app/dist ./src/main/resources/static
# Os testes rodam antes de publicar (ver docs/publicar.md), não aqui
RUN mvn -B -q package -DskipTests && cp target/*.jar /app/app.jar

# 3) O que vai para a hospedagem: só o Java e o pacote, sem usuário administrador
FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home alugacar
WORKDIR /app
COPY --from=servidor /app/app.jar ./app.jar
USER alugacar
EXPOSE 8080
# Cabe numa máquina de 1 GB; se faltar memória, o processo cai e a hospedagem sobe outro
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
