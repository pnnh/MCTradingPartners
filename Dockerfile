# syntax=docker/dockerfile:1
# MCTradingPartners headless regression image.
#
# Docker Desktop on Windows cannot drive a real NeoForge/Minecraft GUI
# (no GPU display for runClient; mouse/keyboard injection into MC is not practical).
# This image runs the geometry + pricing unit tests that lock the List/Save
# click-theft fix (the bug behind “price flips” and missing Listed/Saved feedback).
#
# Host GUI verification (required for end-to-end List → Save → VSS):
#   gradlew.bat runClient
#   /mctp editor
#   Search → click item → List → Save  (expect chat [MCTP] Listed… / Saved…)
#
# Build / run:
#   docker build -t mctp-test .
#   docker run --rm mctp-test
#   docker compose -f docker-compose.test.yml up --build

FROM eclipse-temurin:21-jdk-jammy

WORKDIR /workspace

ARG JAVA_TOOL_OPTIONS=""
ENV JAVA_TOOL_OPTIONS=${JAVA_TOOL_OPTIONS}
ENV GRADLE_USER_HOME=/workspace/.gradle-docker

COPY gradlew gradlew.bat settings.gradle build.gradle gradle.properties ./
COPY gradle ./gradle
COPY src ./src

RUN --mount=type=cache,target=/workspace/.gradle-docker \
    chmod +x gradlew && ./gradlew --no-daemon test

CMD ["./gradlew", "--no-daemon", "test"]
