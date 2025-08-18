#!/bin/bash

# Enhanced Plain Language Module Deployment Script
# Usage: ./deploy-script.sh <drupal-root-path> [backend-url]
# 
# This script deploys the enhanced Plain Language module with:
# - ISO 24495-1 compliance checking
# - 24 LLM improvement modules
# - Full CKEditor 5 integration

set -e

# Check parameters
if [ $# -lt 1 ] || [ $# -gt 2 ]; then
    echo "Usage: $0 <drupal-root-path> [backend-url]"
    echo "Example: $0 /home/u274214963/domains/drupal-test.digdir.cloud/public_html http://backend.example.com:8080"
    echo ""
    echo "Note: backend-url defaults to http://localhost:8081/api/v2 if not specified"
    exit 1
fi

SSH_USER="u274214963"
SSH_PORT="65002"
SSH_HOST="82.198.227.3"
FILE_OWNER="u274214963"
FILE_GROUP="o1007711758"
DRUSH="./vendor/bin/drush"
DRUPAL_ROOT=$1
BACKEND_URL=${2:-"http://localhost:8081/api/v2"}
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
MODULE_DIR="$SCRIPT_DIR/../modules/custom/plain_language"
MODULE_ARCHIVE="/tmp/plain_language.tar.gz"

echo "========================================="
echo "Enhanced Plain Language Module Deployment"
echo "========================================="
echo "Target: $SSH_HOST:$SSH_PORT"
echo "Drupal Root: $DRUPAL_ROOT"
echo "Backend URL: $BACKEND_URL"
echo ""

# Check if backend is configured for production
if [[ "$BACKEND_URL" == "http://localhost:8081"* ]]; then
    echo "⚠️  WARNING: Using localhost backend URL."
    echo "   For production, deploy the backend service and provide its URL."
    echo "   Example: ./deploy-script.sh /path/to/drupal https://api.example.com"
    echo ""
    read -p "Continue with localhost backend? (y/n): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

# Create archive
echo "Creating module archive..."
if [ -d "$MODULE_DIR" ]; then
    # Remove old archive if exists
    rm -f "$MODULE_ARCHIVE"
    
    # Create new archive from the module directory
    cd "$SCRIPT_DIR/../modules/custom"
    tar -czf "$MODULE_ARCHIVE" plain_language/
    echo "✅ Module archive created at $MODULE_ARCHIVE"
    
    # Return to original directory
    cd "$SCRIPT_DIR"
else
    echo "❌ ERROR: Module directory not found at $MODULE_DIR"
    exit 1
fi

# Upload module
echo "Uploading module archive..."
scp -P $SSH_PORT "$MODULE_ARCHIVE" "$SSH_USER@$SSH_HOST:/tmp/"

# Deploy on server
echo "Deploying on server..."
ssh -p $SSH_PORT "$SSH_USER@$SSH_HOST" << EOF
    set -e
    
    # Set variables on remote server
    DRUPAL_ROOT="$DRUPAL_ROOT"
    FILE_OWNER="$FILE_OWNER"
    FILE_GROUP="$FILE_GROUP"
    DRUSH="$DRUSH"
    
    # Determine module directory
    echo "Checking module directory structure..."
    if [ -d "\$DRUPAL_ROOT/web/modules" ]; then
        MODULE_DIR="\$DRUPAL_ROOT/web/modules/custom"
        echo "Using web/modules/custom directory"
    elif [ -d "\$DRUPAL_ROOT/modules" ]; then
        MODULE_DIR="\$DRUPAL_ROOT/modules/custom"
        echo "Using modules/custom directory"
    else
        echo "ERROR: Cannot find modules directory!"
        exit 1
    fi
    
    # Create custom directory if it doesn't exist
    mkdir -p "\$MODULE_DIR"
    
    # Extract module
    echo "Extracting module to \$MODULE_DIR..."
    cd "\$MODULE_DIR"
    tar -xzf /tmp/plain_language.tar.gz
    rm /tmp/plain_language.tar.gz
    
    # Set permissions
    echo "Setting permissions..."
    chown -R \$FILE_OWNER:\$FILE_GROUP plain_language/
    chmod -R 755 plain_language/
    
    # Check if module is already enabled
    echo "Checking module status..."
    cd "\$DRUPAL_ROOT"
    if \$DRUSH pm:list --status=enabled --format=list | grep -q "^plain_language\$"; then
        echo "Module already enabled, updating..."
        \$DRUSH pm:uninstall plain_language -y 2>/dev/null || true
    fi
    
    # Enable module
    echo "Enabling module..."
    \$DRUSH en plain_language -y
    
    # Configure backend URL if provided
    if [ -n "$BACKEND_URL" ] && [ "$BACKEND_URL" != "http://localhost:8081/api/v2" ]; then
        echo "Configuring backend URL..."
        \$DRUSH config:set plain_language.settings api_endpoint "$BACKEND_URL" -y
    fi
    
    # Set default permissions for content editors
    echo "Setting default permissions..."
    \$DRUSH role:perm:add content_editor 'use plain language analysis' 2>/dev/null || true
    \$DRUSH role:perm:add content_editor 'use plain language improvements' 2>/dev/null || true
    \$DRUSH role:perm:add content_editor 'export plain language reports' 2>/dev/null || true
    
    # Clear all caches
    echo "Clearing all caches..."
    \$DRUSH cr
    
    # Rebuild CKEditor configuration
    echo "Rebuilding CKEditor configuration..."
    \$DRUSH config:import --partial --source=modules/custom/plain_language/config/install -y 2>/dev/null || true
    
    echo "✅ Module deployed successfully!"
EOF

echo ""
echo "========================================="
echo "✅ Deployment Complete!"
echo "========================================="
echo ""
echo "Next steps:"
echo ""
echo "1. 🔧 Configure module settings:"
echo "   https://drupal-test.digdir.cloud/admin/config/content/plain-language/enhanced"
echo ""
echo "2. 👥 Review and adjust permissions:"
echo "   https://drupal-test.digdir.cloud/admin/people/permissions#module-plain_language"
echo ""
echo "3. 🎨 Configure CKEditor text formats:"
echo "   https://drupal-test.digdir.cloud/admin/config/content/formats"
echo ""
echo "4. 🚀 Start the backend service (if not running):"
echo "   cd backend"
echo "   OPENAI_API_KEY=your-key ANTHROPIC_API_KEY=your-key clojure -M:run"
echo ""
echo "5. 📝 Test the module:"
echo "   Create or edit content with CKEditor"
echo "   Click the 'Analyze Text' button in the toolbar"
echo ""
echo "Backend URL configured as: $BACKEND_URL"
echo ""
echo "For help, see: https://drupal-test.digdir.cloud/admin/help/plain-language"