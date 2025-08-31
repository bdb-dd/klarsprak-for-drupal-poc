# Fly.io optimized Dockerfile for unified Clojure app

# Build stage
FROM clojure:temurin-21-alpine AS builder

# Install Node.js for Shadow CLJS
RUN apk add --no-cache nodejs npm

WORKDIR /app

# Copy package files and install npm dependencies
COPY package*.json ./
RUN npm ci

# Copy deps.edn and download Clojure dependencies
COPY deps.edn shadow-cljs.edn ./
RUN clojure -P

# Copy source code
COPY src ./src
COPY resources ./resources
COPY build.clj ./

# Build the complete application
RUN clojure -T:build uber

# Runtime stage - minimal image
FROM eclipse-temurin:21-jre-alpine

# Add curl for health checks
RUN apk add --no-cache curl

WORKDIR /app

# Copy the uberjar from builder
COPY --from=builder /app/target/klarsprak-for-drupal-*-standalone.jar app.jar

# Create non-root user
RUN addgroup -g 1000 app && \
    adduser -D -u 1000 -G app app && \
    chown -R app:app /app

USER app

# Fly.io uses PORT environment variable
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8080/api/v2/health || exit 1

# Run the application
CMD ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]