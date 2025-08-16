# Build stage
FROM clojure:temurin-21-alpine AS builder

WORKDIR /app

# Copy deps.edn and download dependencies
COPY deps.edn ./
RUN clojure -P

# Copy source code and resources
COPY src ./src
COPY resources ./resources
COPY build.clj ./

# Build uberjar
RUN clojure -T:build uber

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

# Install required packages
RUN apk add --no-cache \
    bash \
    curl

# Create non-root user
RUN addgroup -g 1000 app && \
    adduser -D -u 1000 -G app app

WORKDIR /app

# Copy the uberjar from builder
COPY --from=builder /app/target/text-quality-backend-*-standalone.jar app.jar

# Change ownership
RUN chown -R app:app /app

USER app

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/health || exit 1

# Run the application
CMD ["java", "-jar", "app.jar"]