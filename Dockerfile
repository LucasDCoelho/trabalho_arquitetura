# Imagem do servidor (perfil prod). Contexto de build: a raiz do repositório.
#   docker build -t missao-marte-servidor .

# --- Estágio de build ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Só o necessário para configurar o build multi-módulo (os demais módulos entram só com o build.gradle).
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
COPY core/build.gradle core/build.gradle
COPY console/build.gradle console/build.gradle
COPY jogo/build.gradle jogo/build.gradle
COPY desktop/build.gradle desktop/build.gradle
COPY servidor servidor
# Versão web: o processResources do servidor a empacota em static/.
COPY web web
# O settings.gradle inclui ':android' e o Gradle 9 exige a pasta. Vazia (sem build.gradle), o plugin
# Android não é aplicado e a imagem não precisa do Android SDK.
RUN mkdir -p android

# O gradlew pode chegar com CRLF (checkout no Windows), o que quebraria o shebang no Linux.
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew \
    && ./gradlew :servidor:bootJar --no-daemon --console=plain \
    && cp "$(ls servidor/build/libs/*.jar | grep -v -- '-plain.jar' | head -n 1)" /app/servidor.jar

# --- Estágio final ------------------------------------------------------------------------------
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system marte && useradd --system --gid marte --no-create-home marte
COPY --from=build --chown=marte:marte /app/servidor.jar /app/servidor.jar
USER marte

ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
    CMD curl --fail --silent http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/servidor.jar"]
