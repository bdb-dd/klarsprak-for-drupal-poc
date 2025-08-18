#!/bin/bash

# Simple module verification script
# Run this directly on the server where you know the module exists
# Usage: ./verify-module.sh

echo "======================================"
echo "Plain Language Module Verification"
echo "======================================"
echo ""

# Since we know the module is at this location
MODULE_PATH="/home/u274214963/domains/drupal-test.digdir.cloud/public_html/modules/custom/plain_language"

echo "1. Module location:"
echo "   $MODULE_PATH"
echo ""

echo "2. Module files:"
cd "$MODULE_PATH" 2>/dev/null && {
    echo "   Successfully entered module directory"
    echo "   Files present:"
    ls -la | sed 's/^/   /'
    echo ""
    
    echo "3. Checking critical files:"
    
    # Check info file
    if [ -f "plain_language.info.yml" ]; then
        echo "   ✓ plain_language.info.yml exists"
        echo "     First 5 lines:"
        head -5 plain_language.info.yml | sed 's/^/     /'
    else
        echo "   ✗ plain_language.info.yml missing"
    fi
    echo ""
    
    # Check CKEditor 5 config
    if [ -f "plain_language.ckeditor5.yml" ]; then
        echo "   ✓ plain_language.ckeditor5.yml exists"
        echo "     First 5 lines:"
        head -5 plain_language.ckeditor5.yml | sed 's/^/     /'
    else
        echo "   ✗ plain_language.ckeditor5.yml missing - THIS IS REQUIRED FOR CKEDITOR!"
    fi
    echo ""
    
    # Check libraries
    if [ -f "plain_language.libraries.yml" ]; then
        echo "   ✓ plain_language.libraries.yml exists"
        grep -A 5 "ckeditor5_plugin:" plain_language.libraries.yml | sed 's/^/     /'
    else
        echo "   ✗ plain_language.libraries.yml missing"
    fi
    echo ""
    
    echo "4. Checking JavaScript plugin structure:"
    if [ -d "js/ckeditor5_plugins/plainlanguage/src" ]; then
        echo "   ✓ Plugin directory exists"
        echo "   Contents:"
        ls -la js/ckeditor5_plugins/plainlanguage/src/ 2>/dev/null | sed 's/^/     /'
        
        if [ -f "js/ckeditor5_plugins/plainlanguage/src/index.js" ]; then
            echo "   ✓ index.js exists"
        else
            echo "   ✗ index.js missing - THIS IS REQUIRED!"
            echo "     Creating index.js..."
            mkdir -p js/ckeditor5_plugins/plainlanguage/src
            cat > js/ckeditor5_plugins/plainlanguage/src/index.js << 'EOF'
/**
 * @file
 * Main entry point for the Plain Language CKEditor 5 plugin.
 */

import PlainLanguagePlugin from './plainlanguageenhanced';

export default {
  PlainLanguage: PlainLanguagePlugin
};
EOF
            echo "     index.js created!"
        fi
    else
        echo "   ✗ Plugin directory structure missing"
        echo "     Expected: js/ckeditor5_plugins/plainlanguage/src/"
    fi
    echo ""
    
    echo "5. Checking PHP plugin class:"
    if [ -f "src/Plugin/CKEditor5Plugin/PlainLanguage.php" ]; then
        echo "   ✓ PHP plugin class exists"
        grep -E "@CKEditor5Plugin|class PlainLanguage" src/Plugin/CKEditor5Plugin/PlainLanguage.php | head -3 | sed 's/^/     /'
    else
        echo "   ✗ PHP plugin class missing"
    fi
    echo ""
    
} || {
    echo "   ERROR: Cannot enter module directory"
    echo "   This might be a permission issue"
}

echo "6. Checking Drupal status:"
DRUPAL_PATH="/home/u274214963/domains/drupal-test.digdir.cloud/public_html"
if [ -f "$DRUPAL_PATH/vendor/bin/drush" ]; then
    echo "   Using drush to check module status..."
    
    # Go to Drupal root
    cd "$DRUPAL_PATH"
    
    # Check module status
    ./vendor/bin/drush pm:list --type=module --filter="plain_language" 2>/dev/null | sed 's/^/   /'
    
    # Clear cache
    echo ""
    echo "   Clearing cache..."
    ./vendor/bin/drush cr 2>/dev/null && echo "   ✓ Cache cleared" || echo "   ✗ Cache clear failed"
else
    echo "   Drush not available at $DRUPAL_PATH/vendor/bin/drush"
fi

echo ""
echo "======================================"
echo "Actions to take:"
echo "======================================"
echo ""
echo "1. If any files are missing above, re-run the deployment:"
echo "   ./deploy-script.sh /home/u274214963/domains/drupal-test.digdir.cloud/public_html http://localhost:8081/api/v2"
echo ""
echo "2. Enable the module if not enabled:"
echo "   cd /home/u274214963/domains/drupal-test.digdir.cloud/public_html"
echo "   ./vendor/bin/drush en plain_language -y"
echo ""
echo "3. Clear all caches:"
echo "   ./vendor/bin/drush cr"
echo "   rm -rf sites/default/files/js/*"
echo "   rm -rf sites/default/files/css/*"
echo ""
echo "4. Check text format configuration:"
echo "   - Go to: /admin/config/content/formats"
echo "   - Edit your text format (e.g., 'Full HTML')"
echo "   - In the 'Toolbar configuration' section:"
echo "     * Check if 'Plain Language' button is available"
echo "     * Drag it to the active toolbar if needed"
echo "   - Save the configuration"
echo ""
echo "5. Test in CKEditor:"
echo "   - Create/edit content"
echo "   - Look for the Plain Language button in the toolbar"
echo "   - Check browser console (F12) for JavaScript errors"
echo ""
echo "======================================">