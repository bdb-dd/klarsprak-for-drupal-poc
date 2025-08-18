#!/bin/bash

# Script to check and configure Plain Language button in CKEditor
# Usage: ./check-ckeditor-button.sh

echo "======================================"
echo "CKEditor Plain Language Button Check"
echo "======================================"
echo ""

DRUPAL_ROOT="/home/u274214963/domains/drupal-test.digdir.cloud/public_html"

echo "1. Checking module status..."
cd "$DRUPAL_ROOT"
if ./vendor/bin/drush pm:list --filter=plain_language --format=json 2>/dev/null | grep -q '"status":"Enabled"'; then
    echo "   ✓ Module is enabled"
else
    echo "   ✗ Module is not enabled"
    echo "   Enabling module..."
    ./vendor/bin/drush en plain_language -y
fi

echo ""
echo "2. Checking CKEditor 5 plugin registration..."
PLUGIN_CHECK=$(./vendor/bin/drush ev "print_r(array_keys(\Drupal::service('plugin.manager.ckeditor5.plugin')->getDefinitions()));" 2>/dev/null | grep -c "plain_language")
if [ "$PLUGIN_CHECK" -gt 0 ]; then
    echo "   ✓ Plugin is registered with CKEditor 5"
else
    echo "   ✗ Plugin not registered"
    echo "   Try clearing cache: ./vendor/bin/drush cr"
fi

echo ""
echo "3. Checking text format configurations..."
echo "   Text formats with CKEditor 5:"
./vendor/bin/drush ev "
\$formats = \Drupal::entityTypeManager()->getStorage('filter_format')->loadMultiple();
foreach (\$formats as \$format) {
  if (\$format->getEditor() && \$format->getEditor()->getEditor() === 'ckeditor5') {
    print '   - ' . \$format->id() . ': ' . \$format->label() . PHP_EOL;
    \$settings = \$format->getEditor()->getSettings();
    if (isset(\$settings['toolbar']['items']) && in_array('plainLanguage', \$settings['toolbar']['items'])) {
      print '     ✓ Plain Language button is in toolbar' . PHP_EOL;
    } else {
      print '     ✗ Plain Language button NOT in toolbar' . PHP_EOL;
    }
  }
}
" 2>/dev/null

echo ""
echo "4. Checking permissions..."
echo "   Roles with plain language permissions:"
./vendor/bin/drush ev "
\$permissions = [
  'use plain language analysis',
  'use plain language improvements',
  'administer plain language'
];
\$roles = \Drupal::entityTypeManager()->getStorage('user_role')->loadMultiple();
foreach (\$roles as \$role) {
  \$has_perms = array_intersect(\$permissions, \$role->getPermissions());
  if (!empty(\$has_perms)) {
    print '   - ' . \$role->id() . ': ' . implode(', ', \$has_perms) . PHP_EOL;
  }
}
" 2>/dev/null

echo ""
echo "5. Module configuration status..."
./vendor/bin/drush ev "
\$config = \Drupal::config('plain_language.settings');
\$endpoint = \$config->get('api_endpoint');
if (\$endpoint) {
  print '   ✓ API endpoint configured: ' . \$endpoint . PHP_EOL;
} else {
  print '   ✗ API endpoint not configured' . PHP_EOL;
}
" 2>/dev/null

echo ""
echo "======================================"
echo "Next Steps:"
echo "======================================"
echo ""
echo "If the Plain Language button is NOT in the toolbar:"
echo ""
echo "1. Go to: https://drupal-test.digdir.cloud/admin/config/content/formats"
echo "2. Click 'Configure' next to your text format (e.g., 'Full HTML')"
echo "3. In the 'Toolbar configuration' section:"
echo "   - Look for 'Plain Language' in 'Available buttons'"
echo "   - Drag it to the 'Active toolbar'"
echo "4. Click 'Save configuration'"
echo ""
echo "If the button doesn't appear in Available buttons:"
echo "1. Clear all caches:"
echo "   cd $DRUPAL_ROOT"
echo "   ./vendor/bin/drush cr"
echo "   rm -rf sites/default/files/js/*"
echo "   rm -rf sites/default/files/css/*"
echo ""
echo "2. Check the module files are correct:"
echo "   ls -la modules/custom/plain_language/"
echo "   ls -la modules/custom/plain_language/js/ckeditor5_plugins/"
echo ""
echo "If you need to configure the backend:"
echo "1. Go to: https://drupal-test.digdir.cloud/admin/config/content/plain-language/enhanced"
echo "2. Set API endpoint to: http://localhost:8081/api/v2"
echo "3. Test the connection"
echo "======================================"