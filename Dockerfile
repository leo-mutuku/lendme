# ---- Stage 1: build the jar with the full JDK + Maven wrapper ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# The repo's .mvn/toolchains.xml points at a JDK on a developer machine;
# inside the image, point it at this image's JDK instead.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN printf '<toolchains><toolchain><type>jdk</type><provides><version>21</version></provides><configuration><jdkHome>%s</jdkHome></configuration></toolchain></toolchains>' \
        "$JAVA_HOME" > .mvn/toolchains.xml \
 && chmod +x mvnw \
 && ./mvnw -B -q dependency:go-offline

# Sources last, so changing code doesn't re-download dependencies.
COPY src src
RUN ./mvnw -B -q package -DskipTests \
 && cp target/lendme-*.jar app.jar

# ---- Stage 2: small runtime image, JRE only, non-root user ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 lendme
COPY --from=build /app/app.jar app.jar
USER lendme

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
