#!/bin/bash

echo "Verifying Plain Language module removal..."
echo ""

# Check local
if [ -d "../drupal/modules/custom/plain_language" ]; then
    echo "❌ Local module directory still exists"
else
    echo "✓ Local module directory removed"
fi

# Check remote
ssh u274214963@drupal-test.digdir.cloud << 'ENDSSH'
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
