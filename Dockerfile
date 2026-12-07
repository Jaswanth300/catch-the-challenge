FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY src ./src
COPY test ./test

RUN mkdir -p bin/web/assets && \
    find src test -name "*.java" > sources.txt && \
    javac -encoding UTF-8 --release 21 -Xlint:all -d bin @sources.txt && \
    cp src/web/assets/index.html bin/web/assets/index.html && \
    jar cfe CatchTheChallenge.jar web.WebApp -C bin .

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/CatchTheChallenge.jar ./CatchTheChallenge.jar
ENV HOST=0.0.0.0
ENV PORT=8765
ENV DATA_DIR=/app/data
EXPOSE 8765
CMD ["java", "-Djava.awt.headless=true", "-jar", "CatchTheChallenge.jar", "--server"]
