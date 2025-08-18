#!/bin/bash

# CKEditor 5 Debug Script for Plain Language Module
# Usage: ./debug-ckeditor.sh /path/to/drupal

set -e

# Color codes for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Check if Drupal path is provided
if [ $# -eq 0 ]; then
    echo "Usage: $0 /path/to/drupal"
    exit 1
fi

DRUPAL_ROOT="$1"

echo "========================================="
echo "CKEditor 5 Debug Script"
echo "========================================="
echo ""

# Find the module in various possible locations
echo -e "${YELLOW}1. Searching for plain_language module...${NC}"

# Check multiple possible locations
POSSIBLE_PATHS=(
    "$DRUPAL_ROOT/modules/custom/plain_language"
    "$DRUPAL_ROOT/modules/contrib/plain_language"
    "$DRUPAL_ROOT/modules/plain_language"
    "$DRUPAL_ROOT/sites/default/modules/custom/plain_language"
    "$DRUPAL_ROOT/sites/default/modules/plain_language"
    "$DRUPAL_ROOT/sites/all/modules/custom/plain_language"
    "$DRUPAL_ROOT/sites/all/modules/plain_language"
)

MODULE_PATH=""
for path in "${POSSIBLE_PATHS[@]}"; do
    if [ -d "$path" ]; then
        MODULE_PATH="$path"
        echo -e "${GREEN}✓ Found module at: $MODULE_PATH${NC}"
        break
    fi
done

if [ -z "$MODULE_PATH" ]; then
    echo -e "${RED}✗ Module not found in standard locations${NC}"
    echo "  Searched in:"
    for path in "${POSSIBLE_PATHS[@]}"; do
        echo "    - $path"
    done
    echo ""
    echo "  Trying to find it anywhere in Drupal root..."
    FOUND_PATH=$(find "$DRUPAL_ROOT" -type d -name "plain_language" 2>/dev/null | grep -E "modules.*plain_language$" | head -1)
    if [ -n "$FOUND_PATH" ]; then
        MODULE_PATH="$FOUND_PATH"
        echo -e "${GREEN}✓ Found module at: $MODULE_PATH${NC}"
    else
        echo -e "${RED}✗ Module directory not found anywhere${NC}"
        echo ""
        echo "  Please verify the module is installed at one of these locations:"
        echo "  - $DRUPAL_ROOT/modules/custom/plain_language"
        echo "  - $DRUPAL_ROOT/sites/default/modules/custom/plain_language"
        exit 1
    fi
fi

# 2. Check required CKEditor 5 files
echo ""
echo -e "${YELLOW}2. Checking CKEditor 5 configuration files...${NC}"

# Check for .ckeditor5.yml
if [ -f "$MODULE_PATH/plain_language.ckeditor5.yml" ]; then
    echo -e "${GREEN}✓ plain_language.ckeditor5.yml exists${NC}"
    echo "  Content preview:"
    head -5 "$MODULE_PATH/plain_language.ckeditor5.yml" | sed 's/^/    /'
else
    echo -e "${RED}✗ plain_language.ckeditor5.yml is missing${NC}"
    echo "  This file is required for CKEditor 5 plugin registration"
fi

# Check for libraries.yml
if [ -f "$MODULE_PATH/plain_language.libraries.yml" ]; then
    echo -e "${GREEN}✓ plain_language.libraries.yml exists${NC}"
    echo "  CKEditor library definition:"
    grep -A 10 "ckeditor5_plugin:" "$MODULE_PATH/plain_language.libraries.yml" | sed 's/^/    /'
else
    echo -e "${RED}✗ plain_language.libraries.yml is missing${NC}"
fi

# 3. Check JavaScript plugin structure
echo ""
echo -e "${YELLOW}3. Checking JavaScript plugin files...${NC}"

PLUGIN_PATH="$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src"
if [ -d "$PLUGIN_PATH" ]; then
    echo -e "${GREEN}✓ Plugin directory structure exists${NC}"
    
    # Check for index.js
    if [ -f "$PLUGIN_PATH/index.js" ]; then
        echo -e "${GREEN}✓ index.js entry point exists${NC}"
    else
        echo -e "${RED}✗ index.js entry point is missing${NC}"
        echo "  Expected at: $PLUGIN_PATH/index.js"
    fi
    
    # Check for main plugin file
    if [ -f "$PLUGIN_PATH/plainlanguageenhanced.js" ]; then
        echo -e "${GREEN}✓ Main plugin file exists${NC}"
        echo "  Checking for syntax errors..."
        # Basic JavaScript syntax check
        if grep -q "class.*extends" "$PLUGIN_PATH/plainlanguageenhanced.js"; then
            echo -e "${GREEN}  ✓ Basic class structure found${NC}"
        else
            echo -e "${YELLOW}  ⚠ Verify class extends Plugin${NC}"
        fi
    else
        echo -e "${RED}✗ plainlanguageenhanced.js is missing${NC}"
    fi
else
    echo -e "${RED}✗ Plugin directory structure is incorrect${NC}"
    echo "  Expected: $PLUGIN_PATH"
    echo "  Current structure:"
    find "$MODULE_PATH/js" -type f -name "*.js" 2>/dev/null | head -10 | sed 's/^/    /'
fi

# 4. Check PHP plugin class
echo ""
echo -e "${YELLOW}4. Checking PHP plugin class...${NC}"

PHP_PLUGIN="$MODULE_PATH/src/Plugin/CKEditor5Plugin/PlainLanguage.php"
if [ -f "$PHP_PLUGIN" ]; then
    echo -e "${GREEN}✓ PHP plugin class exists${NC}"
    # Check for annotation
    if grep -q "@CKEditor5Plugin" "$PHP_PLUGIN"; then
        echo -e "${GREEN}  ✓ CKEditor5Plugin annotation found${NC}"
    else
        echo -e "${RED}  ✗ Missing @CKEditor5Plugin annotation${NC}"
    fi
else
    echo -e "${RED}✗ PHP plugin class is missing${NC}"
    echo "  Expected at: $PHP_PLUGIN"
fi

# 5. Check CSS files
echo ""
echo -e "${YELLOW}5. Checking CSS files...${NC}"

if [ -f "$MODULE_PATH/css/plain-language-enhanced.css" ]; then
    echo -e "${GREEN}✓ CSS file exists${NC}"
else
    echo -e "${YELLOW}⚠ CSS file missing (non-critical)${NC}"
    echo "  Expected at: $MODULE_PATH/css/plain-language-enhanced.css"
fi

# 6. Run Drupal checks if drush is available
echo ""
echo -e "${YELLOW}6. Running Drupal diagnostics...${NC}"

if command -v drush &> /dev/null; then
    echo "  Using drush to check module status..."
    
    # Check if module is enabled
    if drush pm:list --type=module --status=enabled 2>/dev/null | grep -q plain_language; then
        echo -e "${GREEN}  ✓ Module is enabled${NC}"
    else
        echo -e "${RED}  ✗ Module is not enabled${NC}"
        echo "    Run: drush en plain_language -y"
    fi
    
    # Clear caches
    echo "  Clearing caches..."
    drush cr 2>/dev/null && echo -e "${GREEN}  ✓ Caches cleared${NC}" || echo -e "${YELLOW}  ⚠ Could not clear caches${NC}"
    
    # Check for CKEditor 5 plugins
    echo "  Checking registered CKEditor 5 plugins..."
    drush eval "print_r(\Drupal::service('plugin.manager.ckeditor5.plugin')->getDefinitions());" 2>/dev/null | grep -i plain_language | head -5 | sed 's/^/    /'
else
    echo -e "${YELLOW}  ⚠ Drush not available - skipping Drupal diagnostics${NC}"
fi

# 7. Common issues and solutions
echo ""
echo -e "${YELLOW}7. Common Issues & Solutions:${NC}"
echo ""

if [ ! -f "$MODULE_PATH/plain_language.ckeditor5.yml" ]; then
    echo -e "${RED}Issue: Missing CKEditor 5 configuration${NC}"
    echo "Solution: The plain_language.ckeditor5.yml file has been created."
    echo "         Clear caches and reload the page."
    echo ""
fi

if [ ! -f "$PLUGIN_PATH/index.js" ]; then
    echo -e "${RED}Issue: Missing JavaScript entry point${NC}"
    echo "Solution: The index.js file has been created."
    echo "         This file must export the plugin class."
    echo ""
fi

echo -e "${YELLOW}Recommended actions:${NC}"
echo "1. Clear all caches:"
echo "   drush cr"
echo ""
echo "2. Check browser console for JavaScript errors:"
echo "   - Open browser developer tools (F12)"
echo "   - Check Console tab for errors"
echo "   - Look for 'plain_language' related errors"
echo ""
echo "3. Verify text format configuration:"
echo "   - Go to: /admin/config/content/formats"
echo "   - Edit your text format"
echo "   - Check if Plain Language button is in toolbar"
echo ""
echo "4. Check CKEditor 5 plugin status:"
echo "   - Go to: /admin/reports/status"
echo "   - Look for CKEditor related warnings"
echo ""
echo "5. Enable module if not enabled:"
echo "   drush en plain_language -y"
echo ""
echo "6. Rebuild CKEditor assets:"
echo "   drush cr"
echo "   rm -rf sites/default/files/js/*"
echo "   rm -rf sites/default/files/css/*"
echo ""

# Summary
echo "========================================="
echo -e "${YELLOW}Summary:${NC}"
if [ -f "$MODULE_PATH/plain_language.ckeditor5.yml" ] && [ -f "$PLUGIN_PATH/index.js" ] && [ -f "$PHP_PLUGIN" ]; then
    echo -e "${GREEN}✓ All critical files are in place${NC}"
    echo "  If CKEditor is still not loading, check browser console for errors"
else
    echo -e "${RED}✗ Some critical files are missing${NC}"
    echo "  Review the issues above and run the deploy script again"
fi
echo "========================================="