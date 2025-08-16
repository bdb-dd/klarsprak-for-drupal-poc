# Text Quality Backend Service

A Clojure-based backend service that provides plain language analysis and text quality assessment APIs.

## Features

- Plain language compliance checking
- Readability score calculation
- Text improvement suggestions
- RESTful API compatible with Drupal Plain Language module

## Development

### Prerequisites

- Clojure CLI tools
- Java 21 or higher

### Running locally

```bash
# Download dependencies
clojure -P

# Run development server
clojure -M:run

# Or run with REPL
clojure -M:dev
(require '[digdir.server :as server])
(def server (server/start-server 8080))

# Build uberjar
clojure -T:build uber
```

### API Endpoints

- `POST /api/v1/plain-language/analyze` - Analyze text for plain language compliance
- `POST /api/v1/readability/score` - Calculate readability score
- `POST /api/v1/suggestions` - Get text improvement suggestions
- `GET /api/v1/config/rules` - Get current plain language rules
- `GET /health` - Health check endpoint

## Docker

### Build image

```bash
docker build -t text-quality-backend .
```

### Run with Docker Compose

```bash
docker-compose up
```

## Deployment to Azure Container Apps

### Prerequisites

- Azure CLI installed
- Azure Container Registry created
- Azure Container Apps environment set up

### Build and push to Azure Container Registry

```bash
# Login to Azure
az login

# Login to ACR
az acr login --name <your-registry-name>

# Build and tag image
docker build -t <your-registry-name>.azurecr.io/text-quality-backend:latest .

# Push to ACR
docker push <your-registry-name>.azurecr.io/text-quality-backend:latest
```

### Deploy to Container Apps

```bash
az containerapp create \
  --name text-quality-backend \
  --resource-group <your-resource-group> \
  --environment <your-environment-name> \
  --image <your-registry-name>.azurecr.io/text-quality-backend:latest \
  --target-port 8080 \
  --ingress 'external' \
  --min-replicas 1 \
  --max-replicas 3
```

## Configuration

The service uses environment variables for configuration:

- `PORT` - Server port (default: 8080)
- `PRODUCTION` - Production mode flag (default: false)

## API Examples

### Analyze Text

```bash
curl -X POST http://localhost:8080/api/v1/plain-language/analyze \
  -H "Content-Type: application/json" \
  -d '{"text": "We will utilize the comprehensive methodology to facilitate optimal implementation."}'
```

### Get Readability Score

```bash
curl -X POST http://localhost:8080/api/v1/readability/score \
  -H "Content-Type: application/json" \
  -d '{"text": "This is a simple sentence. It is easy to read."}'
```