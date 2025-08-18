#!/bin/bash

echo "Verifying Plain Language module removal from REMOTE server..."
echo ""

# Note: Local source files are intentionally preserved
echo "Local source: ../modules/custom/plain_language (preserved for development)"

# Check remote
ssh -p 65002 u274214963@drupal-test.digdir.cloud << 'ENDSSH'
if [ -d "/home/u274214963/domains/drupal-test.digdir.cloud/public_html/modules/custom/plain_language" ]; then
    echo "❌ Remote module directory still exists"
else
    echo "✓ Remote module directory removed"
fi

# Check if module is listed in Drupal
cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html
if ./vendor/bin/drush pm:list | grep -q plain_language; then
    echo "❌ Module still registered in Drupal"
else
    echo "✓ Module not registered in Drupal"
fi
ENDSSH
