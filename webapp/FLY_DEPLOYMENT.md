# Fly.io Deployment Guide

## Why Fly.io?

- **Simpler**: No complex cloud infrastructure to manage
- **Cheaper**: ~$5-10/month (or free with generous free tier)
- **Faster**: Deploy in seconds, not minutes
- **Global**: 30+ regions worldwide
- **Developer-friendly**: Great CLI and simple configuration

## Prerequisites

1. Install Fly CLI:
```bash
# macOS
brew install flyctl

# or Linux/WSL
curl -L https://fly.io/install.sh | sh
```

2. Create Fly account:
```bash
fly auth signup
# or login if you have an account
fly auth login
```

## Initial Setup

### 1. Create the app (one-time)

```bash
# Create app with a unique name
fly apps create drupal-agent

# Or let Fly generate a name
fly apps create
```

### 2. Set secrets

```bash
fly secrets set OPENAI_API_KEY="your-openai-key"
fly secrets set ANTHROPIC_API_KEY="your-anthropic-key"
```

### 3. Deploy

```bash
fly deploy
```

That's it! Your app will be live at `https://drupal-agent.fly.dev`

## Configuration Details

The `fly.toml` file configures:
- **Region**: Amsterdam (ams) - closest to Norway
- **Scaling**: Auto-scales from 1 to N machines
- **Resources**: 1 shared CPU, 512MB RAM (adjustable)
- **Health checks**: Every 30 seconds
- **Auto-stop**: Stops when no traffic (saves money)
- **Auto-start**: Starts on incoming requests

## Common Commands

```bash
# Deploy latest changes
fly deploy

# View logs
fly logs

# Check app status
fly status

# SSH into container
fly ssh console

# Scale resources
fly scale vm shared-cpu-1x --memory 1024

# Add regions
fly regions add arn  # Stockholm
fly regions add lhr  # London

# List secrets (names only)
fly secrets list

# Update a secret
fly secrets set OPENAI_API_KEY="new-key"

# Open app in browser
fly open
```

## GitHub Actions Setup

1. Get your Fly API token:
```bash
fly auth token
```

2. Add to GitHub secrets:
   - Go to Settings → Secrets → Actions
   - Add `FLY_API_TOKEN` with the token value

3. Push to main branch to deploy automatically

## Monitoring

### Dashboard
```bash
fly dashboard
```

### Metrics
```bash
fly metrics
```

### Logs
```bash
# Stream logs
fly logs

# Last 100 lines
fly logs -n 100
```

## Scaling

### Vertical Scaling (bigger machines)
```bash
# Upgrade to dedicated CPU
fly scale vm dedicated-cpu-1x --memory 2048
```

### Horizontal Scaling (more machines)
```bash
# Scale to multiple regions
fly scale count 3 --region ams,arn,lhr

# Or auto-scale based on load
fly autoscale set min=1 max=10
```

## Custom Domain

1. Add domain to Fly:
```bash
fly domains add example.com
```

2. Get DNS records:
```bash
fly domains show example.com
```

3. Add the provided DNS records to your domain provider

4. Fly automatically handles SSL certificates

## Backup and Restore

### Export secrets
```bash
fly secrets list > secrets-backup.txt
```

### Clone to new app
```bash
fly apps create drupal-agent-staging
fly deploy --app drupal-agent-staging
```

## Troubleshooting

### App won't start
```bash
# Check logs
fly logs

# SSH in and debug
fly ssh console
cd /app
java -jar app.jar
```

### Out of memory
```bash
# Increase memory
fly scale memory 1024
```

### High latency
```bash
# Add more regions
fly regions add arn  # Stockholm
fly regions add fra  # Frankfurt
```

## Cost Optimization

### Free Tier
- 3 shared-cpu-1x VMs (512MB each)
- 160GB outbound data transfer
- Perfect for small apps

### Paid Usage
- ~$5/month for always-on instance
- ~$0.02/GB for extra bandwidth
- Scale to zero when not in use

### Tips
1. Use `auto_stop_machines = true` to save money
2. Start with shared CPU, upgrade if needed
3. Use multiple small machines instead of one large
4. Monitor usage with `fly dashboard`

## Migration from Other Platforms

### From Heroku
```bash
# Similar experience, just run:
fly launch
fly deploy
```

### From Azure/AWS
- No infrastructure to manage
- Automatic SSL and load balancing
- Built-in secrets management
- Global deployment by default

## Support

- Documentation: https://fly.io/docs
- Community: https://community.fly.io
- Status: https://status.flyio.net