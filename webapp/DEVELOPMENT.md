# Development Guide

## 🚀 Quick Start

```bash
# Install dependencies
npm install

# Run everything (frontend + backend)
npm run dev:all

# Open browser
open http://localhost:8050
```

## 📚 Available Scripts

| Command | Description | Port |
|---------|-------------|------|
| `npm run dev:all` | Run frontend + backend together | 8050 + 8080 |
| `npm run dev:frontend` | Frontend with hot reload | 8050 |
| `npm run dev:backend` | Backend API server | 8080 |
| `npm run build` | Build frontend for production | - |
| `npm run build:all` | Build complete JAR | - |
| `npm run clean` | Clean all build artifacts | - |

## 🏗️ Development Setup

### Frontend (ClojureScript)
- **Dev server**: http://localhost:8050
- **Hot reload**: Automatic on file save
- **REPL**: Connect to port 9630 (shadow-cljs)
- **Config**: `shadow-cljs.edn`

### Backend (Clojure)
- **API server**: http://localhost:8080
- **Health check**: http://localhost:8080/api/v2/health
- **Config**: `deps.edn`
- **Main namespace**: `digdir.server`

## 🔧 Environment Variables

For local development with AI features:

```bash
export OPENAI_API_KEY="your-key"
export ANTHROPIC_API_KEY="your-key"

# Then run
npm run dev:all
```

## 🐛 Debugging

### Frontend Issues
```bash
# Check shadow-cljs build
npx shadow-cljs compile app

# Watch build output
npx shadow-cljs watch app --verbose

# Access REPL
npx shadow-cljs cljs-repl app
```

### Backend Issues
```bash
# Run with debug logging
PRODUCTION=false clojure -M:run

# Connect REPL
clojure -M:dev
```

### Common Problems

**Port already in use:**
```bash
# Find process using port 8080
lsof -i :8080

# Kill process
kill -9 <PID>
```

**Frontend not updating:**
```bash
# Clear shadow-cljs cache
npx shadow-cljs clean
npm run dev:frontend
```

**API calls failing:**
- Check backend is running on port 8080
- Verify CORS is enabled
- Check browser console for errors

## 🧪 Testing

### Manual Testing Flow
1. Start dev environment: `npm run dev:all`
2. Open http://localhost:8050
3. Paste sample text
4. Select "Omfattende analyse"
5. Click "Analyser tekst"
6. Verify results appear

### API Testing
```bash
# Test health endpoint
curl http://localhost:8080/api/v2/health

# Test analysis endpoint
curl -X POST http://localhost:8080/api/v2/report/comprehensive \
  -H "Content-Type: application/json" \
  -d '{"text": "Dette er en test."}'
```

## 📝 Code Structure

### Adding a New API Endpoint

1. Add route in `src/clj/digdir/routes/api.clj`
2. Add handler function
3. Restart backend

### Adding a New UI Component

1. Add view in `src/cljs/digdir/frontend/views.cljs`
2. Add action in `src/cljs/digdir/frontend/actions.cljs`
3. Shadow-cljs will hot reload automatically

## 🚀 Deployment

After making changes:

```bash
# Build and test locally
npm run build:all
java -jar target/klarsprak-for-drupal-1.0.0-standalone.jar

# Deploy to Fly.io
fly deploy
```