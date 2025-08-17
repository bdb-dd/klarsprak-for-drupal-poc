#!/bin/bash

# Plain Language Module Deployment Script
# Usage: ./deploy-script.sh <drupal-root-path>

set -e

# Check parameters
if [ $# -ne 1 ]; then
    echo "Usage: $0 <drupal-root-path>"
    echo "Example: $0 /home/u274214963/domains/drupal-test.digdir.cloud/public_html"
    exit 1
fi

SSH_USER="u274214963"
SSH_PORT="65002"
SSH_HOST="82.198.227.3"
FILE_OWNER="u274214963"
FILE_GROUP="o1007711758"
DRUSH="./vendor/bin/drush"
DRUPAL_ROOT=$1
MODULE_ARCHIVE="drupal/modules/custom/plain_language.tar.gz"

echo "Deploying Plain Language module to $SSH_HOST:$SSH_PORT..."

# Create archive if it doesn't exist
if [ ! -f "$MODULE_ARCHIVE" ]; then
    echo "Creating module archive..."
    cd drupal/modules/custom && tar -czf plain_language.tar.gz plain_language/
    cd ../../../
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
    
    # Enable module
    echo "Enabling module..."
    cd "\$DRUPAL_ROOT"
    \$DRUSH en plain_language -y
    
    # Clear cache
    echo "Clearing cache..."
    \$DRUSH cr
    
    echo "Module deployed successfully!"
EOF

echo "Deployment complete!"
echo "Next steps:"
echo "1. Configure permissions at https://drupal-test.digdir.cloud/admin/people/permissions"
echo "2. Configure module settings at https://drupal-test.digdir.cloud/admin/config/content/plain-language"