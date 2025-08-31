# Klarspråk for Drupal Web Application

Unified Clojure/ClojureScript application for plain language analysis.

## 🏗️ Project Structure

```
webapp/
├── src/
│   ├── clj/        # Clojure backend code
│   ├── cljs/       # ClojureScript frontend code
│   └── cljc/       # Shared code
├── resources/
│   ├── public/     # Static assets
│   └── logback.xml # Logging config
├── deps.edn        # Dependencies
├── shadow-cljs.edn # Frontend build
├── Dockerfile      # Container image
└── fly.toml        # Fly.io config
```

## 🚀 Quick Start

### Development

```bash
# Install dependencies
npm install

# Option 1: Run both frontend and backend together (recommended)
npm run dev:all

# Option 2: Run separately in different terminals
# Terminal 1: Frontend with hot reload (port 8050)
npm run dev:frontend

# Terminal 2: Backend API server (port 8080)
npm run dev:backend
```

### Production Build

```bash
npm run build:all
```

## 🐳 Docker

```bash
docker build -t klarsprak-for-drupal .
docker run -p 8080:8080 klarsprak-for-drupal
```

## ☁️ Deploy to Fly.io

```bash
# First time setup
fly auth login
fly apps create drupal-agent
fly secrets set OPENAI_API_KEY="your-key"
fly secrets set ANTHROPIC_API_KEY="your-key"

# Deploy
fly deploy
```

## 📝 Environment Variables

- `OPENAI_API_KEY` - OpenAI API key
- `ANTHROPIC_API_KEY` - Anthropic API key
- `PORT` - Server port (default: 8080)
- `PRODUCTION` - Production mode flag

## 🛠️ Commands

```bash
npm run dev       # Start development server
npm run build     # Build frontend
npm run build:all # Build everything
npm run clean     # Clean build artifacts
```

## 📦 Tech Stack

- **Backend**: Clojure, http-kit, ring, compojure
- **Frontend**: ClojureScript, shadow-cljs, replicant
- **Deployment**: Fly.io, Docker

## 📈 Monitoring

```bash
fly logs          # View logs
fly status        # Check status
fly dashboard     # Open dashboard
```