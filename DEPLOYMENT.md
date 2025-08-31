# Deployment Guide - Plain Language Analysis System

## Overview
This guide covers deploying both the backend service and Drupal module for the Plain Language Analysis system.

## Prerequisites

- Docker and Docker Compose (for backend)
- Azure CLI (for cloud deployment)
- Drupal 10.x site
- SSH access to Drupal server
- API keys from OpenAI and/or Anthropic (optional but recommended)

## Quick Start

### 1. Local Development Setup

```bash
# Clone the repository
git clone [repository-url]
cd klarsprak-drupal

# Copy environment file and add API keys
cp backend/.env.example backend/.env
# Edit .env and add your OPENAI_API_KEY and ANTHROPIC_API_KEY

# Start backend with Docker Compose
cd backend
docker-compose up -d

# Verify backend is running
curl http://localhost:8080/api/v2/health
```

### 2. Deploy Drupal Module

```bash
# From project root
./deploy-script.sh /path/to/drupal http://localhost:8080/api/v2

# Or for production with deployed backend
./deploy-script.sh /path/to/drupal https://your-backend.azurewebsites.net/api/v2
```

## Backend Deployment Options

### Option 1: Docker Compose (Recommended for Development)

```bash
cd backend

# Create .env file with your API keys
cat > .env << EOF
OPENAI_API_KEY=sk-...
ANTHROPIC_API_KEY=sk-ant-...
EOF

# Start services
docker-compose up -d

# View logs
docker-compose logs -f

# Stop services
docker-compose down
```

### Option 2: Direct Clojure (Development)

```bash
cd backend

# With API keys
OPENAI_API_KEY=sk-... ANTHROPIC_API_KEY=sk-ant-... clojure -M:run

# Without LLM features (basic analysis only)
clojure -M:run
```

### Option 3: Azure Container Apps (Production)

```bash
cd backend

# Make deploy script executable
chmod +x deploy-backend.sh

# Deploy to Azure
./deploy-backend.sh \
  --resource-group myResourceGroup \
  --registry myRegistry \
  --openai-key sk-... \
  --anthropic-key sk-ant-...

# The script will output the backend URL
# Example: https://plain-language-backend.azureapp.io
```

### Option 4: Docker (Production)

```bash
cd backend

# Build production image
docker build -t plain-language-backend:prod .

# Run with environment variables
docker run -d \
  -p 8080:8080 \
  -e OPENAI_API_KEY=sk-... \
  -e ANTHROPIC_API_KEY=sk-ant-... \
  -e PRODUCTION=true \
  --name plain-language-backend \
  plain-language-backend:prod
```

## Drupal Module Deployment

### Automated Deployment

```bash
# Check script parameters
./deploy-script.sh --help

# Deploy to production
./deploy-script.sh \
  /home/u274214963/domains/drupal-test.digdir.cloud/public_html \
  https://your-backend-url.com/api/v2
```

### Manual Deployment

1. **Upload Module**
   ```bash
   # Create archive
   cd drupal/modules/custom
   tar -czf plain_language.tar.gz plain_language/
   
   # Upload to server
   scp -P 65002 plain_language.tar.gz user@server:/tmp/
   ```

2. **Install on Server**
   ```bash
   # SSH to server
   ssh -p 65002 user@server
   
   # Extract module
   cd /path/to/drupal/modules/custom
   tar -xzf /tmp/plain_language.tar.gz
   
   # Enable module
   drush en plain_language -y
   
   # Clear cache
   drush cr
   ```

3. **Configure Module**
   - Navigate to `/admin/config/content/plain-language/enhanced`
   - Set backend API endpoint
   - Enable desired LLM modules
   - Configure permissions

## Configuration

### Backend Environment Variables

| Variable | Description | Required |
|----------|-------------|----------|
| `OPENAI_API_KEY` | OpenAI API key for GPT-5 | No* |
| `ANTHROPIC_API_KEY` | Anthropic API key for Claude | No* |
| `PORT` | Server port (default: 8080) | No |
| `PRODUCTION` | Production mode flag | No |
| `API_KEY` | Optional API authentication | No |

\* At least one LLM API key recommended for full functionality

### Drupal Module Settings

1. **API Configuration**
   - Endpoint: Backend service URL
   - Timeout: 30-120 seconds
   - API Key: If backend requires authentication

2. **Module Selection**
   - Enable/disable specific LLM modules
   - Choose default improvement strategy
   - Set target audience defaults

3. **Permissions**
   ```bash
   # Grant permissions via Drush
   drush role:perm:add content_editor 'use plain language analysis'
   drush role:perm:add content_editor 'use plain language improvements'
   ```

## Testing Deployment

### 1. Test Backend Health
```bash
curl https://your-backend/api/v2/health
```

Expected response:
```json
{
  "status": "healthy",
  "llm_enabled": true,
  "modules_loaded": 24,
  "version": "2.0.0"
}
```

### 2. Test Analysis Endpoint
```bash
curl -X POST https://your-backend/api/v2/iso-compliance/check \
  -H "Content-Type: application/json" \
  -d '{"text": "Test text for analysis"}'
```

### 3. Test Drupal Integration
1. Edit content with CKEditor
2. Click "Analyze Text" button
3. Verify sidebar shows scores
4. Try "Quick Improve" if LLM enabled

## Monitoring

### Backend Logs

**Docker Compose:**
```bash
docker-compose logs -f text-quality-backend
```

**Azure Container Apps:**
```bash
az containerapp logs show -g myResourceGroup -n plain-language-backend --follow
```

### Drupal Logs
```bash
# Via Drush
drush watchdog:show --filter="plain_language"

# Or in Drupal UI
# /admin/reports/dblog
```

## Troubleshooting

### Backend Issues

**Connection refused:**
- Check firewall rules
- Verify backend is running: `docker ps`
- Check port binding: `netstat -tulpn | grep 8081`

**LLM features not working:**
- Verify API keys are set correctly
- Check backend logs for API errors
- Test API keys directly with provider

**High latency:**
- Enable Redis caching
- Reduce number of active modules
- Use "quick" improvement strategy

### Drupal Module Issues

**Module not appearing:**
```bash
drush cr
drush pm:list | grep plain_language
```

**CKEditor button missing:**
- Clear browser cache
- Rebuild CKEditor config
- Check text format settings

**Permission denied:**
```bash
drush role:perm:add authenticated 'use plain language analysis'
```

## Performance Optimization

### Backend
1. **Enable Redis caching** (included in docker-compose)
2. **Scale horizontally** in Azure:
   ```bash
   az containerapp update -g myResourceGroup -n app-name --min-replicas 2
   ```
3. **Use CDN** for static assets

### Drupal
1. **Enable module caching** in settings
2. **Limit real-time analysis** for large documents
3. **Use batch processing** for multiple documents

## Security Considerations

1. **Secure API Keys**
   - Never commit to git
   - Use environment variables
   - Rotate regularly

2. **Network Security**
   - Use HTTPS in production
   - Implement rate limiting
   - Add API authentication if public

3. **Drupal Permissions**
   - Restrict LLM features to trusted roles
   - Audit module usage regularly
   - Monitor API costs

## Rollback Procedure

### Backend
```bash
# Docker: Revert to previous image
docker pull plain-language-backend:previous-tag
docker stop plain-language-backend
docker run -d plain-language-backend:previous-tag

# Azure: Revert deployment
az containerapp revision list -g myResourceGroup -n app-name
az containerapp update -g myResourceGroup -n app-name --revision previous-revision
```

### Drupal Module
```bash
# Disable module
drush pm:uninstall plain_language

# Restore previous version
cd modules/custom
rm -rf plain_language
tar -xzf plain_language-backup.tar.gz

# Re-enable
drush en plain_language -y
drush cr
```

## Support

For issues or questions:
1. Check logs (backend and Drupal)
2. Verify API keys and endpoints
3. Test individual components
4. Review configuration settings

## Cost Estimation

**Monthly costs (approximate):**
- Azure Container Apps: $20-50
- OpenAI API: $10-100 (usage-based)
- Anthropic API: $10-100 (usage-based)
- Redis Cache: $15-30 (optional)

**Cost optimization:**
- Use caching aggressively
- Limit LLM calls to necessary improvements
- Use "quick" strategy for most content
- Batch process when possible