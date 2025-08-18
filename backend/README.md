# Text Quality Backend Service

A comprehensive Clojure-based backend service that provides advanced klarspråk (plain language) analysis based on ISO 24495-1 standards and Norwegian government guidelines.

## Features

### Core Analysis
- **ISO 24495-1 Compliance** - Full implementation of the four governing principles (Find, Understand, Use, Target-adapted)
- **Norwegian Language Analysis** - Specialized analyzers for Norwegian text including:
  - Bureaucratic language detection
  - Passive voice analysis
  - Compound word complexity
  - Nominalization detection
  - LIX readability scoring
- **Heuristic Suggestion Engine** - Code-based suggestions for common improvements
- **Multi-Provider LLM Integration** - Support for OpenAI GPT-5 and Anthropic Claude Sonnet 4.1

### API Features
- Plain language compliance checking
- Readability score calculation (LIX, Fog Index)
- Text improvement suggestions (heuristic and AI-powered)
- Batch document processing
- Comprehensive reporting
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

#### Basic Endpoints (v1)
- `POST /api/v1/plain-language/analyze` - Analyze text for plain language compliance
- `POST /api/v1/readability/score` - Calculate readability score
- `POST /api/v1/suggestions` - Get text improvement suggestions
- `GET /api/v1/config/rules` - Get current plain language rules

#### Enhanced Endpoints (v1)
- `POST /api/v1/iso-compliance/check` - Full ISO 24495-1 compliance analysis
- `POST /api/v1/audience/analyze` - Analyze text appropriateness for target audience
- `POST /api/v1/structure/validate` - Validate document structure and findability
- `POST /api/v1/ml/suggest` - Generate AI-powered improvement suggestions
- `POST /api/v1/report/generate` - Generate comprehensive klarspråk report
- `POST /api/v1/batch/analyze` - Analyze multiple texts in batch

#### Health & Status
- `GET /health` - Basic health check
- `GET /api/v1/health/enhanced` - Enhanced features status

## Docker

### Build image

```bash
docker build -t text-quality-backend .
```

### Run with Docker Compose

```bash
# Runs on port 8081 to avoid conflicts with other services
docker-compose up
# Service will be available at http://localhost:8081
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
- `OPENAI_API_KEY` - OpenAI API key for GPT-5 integration (optional)
- `ANTHROPIC_API_KEY` - Anthropic API key for Claude integration (optional)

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

### ISO Compliance Check

```bash
curl -X POST http://localhost:8080/api/v1/iso-compliance/check \
  -H "Content-Type: application/json" \
  -d '{"text": "Your text here...", "include_suggestions": true}'
```

### Generate Comprehensive Report

```bash
curl -X POST http://localhost:8080/api/v1/report/generate \
  -H "Content-Type: application/json" \
  -d '{"text": "Your text here...", "include_llm": true, "audience": "general"}'
```

### Batch Analysis

```bash
curl -X POST http://localhost:8080/api/v1/batch/analyze \
  -H "Content-Type: application/json" \
  -d '{"texts": ["Text 1", "Text 2", "Text 3"], "analysis_type": "iso"}'
```