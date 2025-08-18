#!/bin/bash

# Comprehensive Drupal Plain Language Module Diagnostic Script
# Usage: ./diagnose-drupal.sh /path/to/drupal

set -e

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

if [ $# -eq 0 ]; then
    echo "Usage: $0 /path/to/drupal"
    exit 1
fi

DRUPAL_ROOT="$1"

echo "========================================="
echo "Drupal Plain Language Module Diagnostics"
echo "========================================="
echo ""
echo "Drupal Root: $DRUPAL_ROOT"
echo ""

# 1. Check Drupal structure
echo -e "${YELLOW}1. Checking Drupal structure...${NC}"

# Check if it's a Drupal 8/9/10 installation
if [ -f "$DRUPAL_ROOT/web/index.php" ]; then
    echo -e "${GREEN}✓ Detected Drupal with web/ directory (Composer structure)${NC}"
    DRUPAL_WEBROOT="$DRUPAL_ROOT/web"
    MODULE_BASE="$DRUPAL_ROOT/web/modules"
elif [ -f "$DRUPAL_ROOT/index.php" ]; then
    echo -e "${GREEN}✓ Detected standard Drupal structure${NC}"
    DRUPAL_WEBROOT="$DRUPAL_ROOT"
    MODULE_BASE="$DRUPAL_ROOT/modules"
else
    echo -e "${RED}✗ Not a valid Drupal installation${NC}"
    exit 1
fi

# 2. Find module location
echo ""
echo -e "${YELLOW}2. Locating plain_language module...${NC}"

# Possible locations in order of preference
LOCATIONS=(
    "$MODULE_BASE/custom/plain_language"
    "$MODULE_BASE/contrib/plain_language"
    "$MODULE_BASE/plain_language"
    "$DRUPAL_ROOT/sites/default/modules/custom/plain_language"
    "$DRUPAL_ROOT/sites/default/modules/plain_language"
    "$DRUPAL_ROOT/sites/all/modules/custom/plain_language"
    "$DRUPAL_ROOT/sites/all/modules/plain_language"
)

MODULE_PATH=""
for loc in "${LOCATIONS[@]}"; do
    if [ -d "$loc" ] && [ -f "$loc/plain_language.info.yml" ]; then
        MODULE_PATH="$loc"
        echo -e "${GREEN}✓ Module found at: $MODULE_PATH${NC}"
        break
    fi
done

if [ -z "$MODULE_PATH" ]; then
    echo -e "${RED}✗ Module not found${NC}"
    echo "  Expected locations checked:"
    for loc in "${LOCATIONS[@]}"; do
        echo "    - $loc"
    done
    
    # Try to find it anywhere
    echo ""
    echo "  Searching entire Drupal installation..."
    FOUND=$(find "$DRUPAL_ROOT" -name "plain_language.info.yml" 2>/dev/null | head -1)
    if [ -n "$FOUND" ]; then
        MODULE_PATH=$(dirname "$FOUND")
        echo -e "${YELLOW}  ⚠ Found at non-standard location: $MODULE_PATH${NC}"
    else
        echo -e "${RED}  ✗ Module not found anywhere${NC}"
        echo ""
        echo "  The module needs to be deployed. Run:"
        echo "  ./deploy-script.sh $DRUPAL_ROOT http://localhost:8081/api/v2"
        exit 1
    fi
fi

# 3. Check module files
echo ""
echo -e "${YELLOW}3. Checking module integrity...${NC}"

REQUIRED_FILES=(
    "plain_language.info.yml"
    "plain_language.module"
    "plain_language.routing.yml"
    "plain_language.permissions.yml"
    "plain_language.libraries.yml"
)

MISSING_FILES=()
for file in "${REQUIRED_FILES[@]}"; do
    if [ -f "$MODULE_PATH/$file" ]; then
        echo -e "${GREEN}  ✓ $file${NC}"
    else
        echo -e "${RED}  ✗ $file missing${NC}"
        MISSING_FILES+=("$file")
    fi
done

# 4. Check CKEditor 5 files
echo ""
echo -e "${YELLOW}4. Checking CKEditor 5 integration...${NC}"

if [ -f "$MODULE_PATH/plain_language.ckeditor5.yml" ]; then
    echo -e "${GREEN}  ✓ plain_language.ckeditor5.yml exists${NC}"
else
    echo -e "${RED}  ✗ plain_language.ckeditor5.yml missing${NC}"
    echo "    This file is required for CKEditor 5 plugin registration"
fi

# Check JS plugin structure
JS_PATH="$MODULE_PATH/js/ckeditor5_plugins/plainlanguage/src"
if [ -d "$JS_PATH" ]; then
    echo -e "${GREEN}  ✓ JavaScript plugin directory exists${NC}"
    
    if [ -f "$JS_PATH/index.js" ]; then
        echo -e "${GREEN}    ✓ index.js entry point${NC}"
    else
        echo -e "${RED}    ✗ index.js missing${NC}"
    fi
    
    if [ -f "$JS_PATH/plainlanguageenhanced.js" ]; then
        echo -e "${GREEN}    ✓ Main plugin file${NC}"
    else
        echo -e "${RED}    ✗ plainlanguageenhanced.js missing${NC}"
    fi
else
    echo -e "${RED}  ✗ JavaScript plugin directory structure incorrect${NC}"
    echo "    Expected: $JS_PATH"
fi

# Check PHP plugin class
PHP_PLUGIN="$MODULE_PATH/src/Plugin/CKEditor5Plugin/PlainLanguage.php"
if [ -f "$PHP_PLUGIN" ]; then
    echo -e "${GREEN}  ✓ PHP plugin class exists${NC}"
else
    echo -e "${RED}  ✗ PHP plugin class missing${NC}"
fi

# 5. Check module status
echo ""
echo -e "${YELLOW}5. Checking module status...${NC}"

if command -v drush &> /dev/null; then
    cd "$DRUPAL_WEBROOT"
    
    # Check if module is installed
    if drush pm:list --type=module 2>/dev/null | grep -q "plain_language"; then
        STATUS=$(drush pm:list --type=module --filter="plain_language" --format=json 2>/dev/null | grep -o '"status":"[^"]*"' | cut -d'"' -f4)
        if [ "$STATUS" = "Enabled" ] || [ "$STATUS" = "enabled" ]; then
            echo -e "${GREEN}  ✓ Module is enabled${NC}"
        else
            echo -e "${YELLOW}  ⚠ Module is installed but not enabled${NC}"
            echo "    Run: drush en plain_language -y"
        fi
    else
        echo -e "${RED}  ✗ Module is not installed${NC}"
        echo "    Run: drush en plain_language -y"
    fi
else
    echo -e "${YELLOW}  ⚠ Drush not available - cannot check status${NC}"
fi

# 6. Check permissions
echo ""
echo -e "${YELLOW}6. Checking file permissions...${NC}"

# Get owner of index.php for reference
if [ -f "$DRUPAL_WEBROOT/index.php" ]; then
    EXPECTED_OWNER=$(stat -c "%U:%G" "$DRUPAL_WEBROOT/index.php" 2>/dev/null || stat -f "%Su:%Sg" "$DRUPAL_WEBROOT/index.php" 2>/dev/null)
    MODULE_OWNER=$(stat -c "%U:%G" "$MODULE_PATH" 2>/dev/null || stat -f "%Su:%Sg" "$MODULE_PATH" 2>/dev/null)
    
    if [ "$MODULE_OWNER" = "$EXPECTED_OWNER" ]; then
        echo -e "${GREEN}  ✓ Module ownership matches Drupal ($MODULE_OWNER)${NC}"
    else
        echo -e "${YELLOW}  ⚠ Module owner ($MODULE_OWNER) differs from Drupal ($EXPECTED_OWNER)${NC}"
        echo "    This might cause permission issues"
    fi
fi

# 7. Summary and recommendations
echo ""
echo "========================================="
echo -e "${BLUE}Summary & Recommendations:${NC}"
echo "========================================="

if [ ${#MISSING_FILES[@]} -gt 0 ]; then
    echo -e "${RED}Missing files detected. Re-deploy the module:${NC}"
    echo "  ./deploy-script.sh $DRUPAL_ROOT http://localhost:8081/api/v2"
    echo ""
fi

if [ ! -f "$MODULE_PATH/plain_language.ckeditor5.yml" ] || [ ! -f "$JS_PATH/index.js" ]; then
    echo -e "${RED}CKEditor 5 integration incomplete. The module needs updating.${NC}"
    echo ""
fi

echo -e "${YELLOW}Next steps:${NC}"
echo "1. Clear all caches:"
echo "   drush cr"
echo ""
echo "2. Enable the module (if not enabled):"
echo "   drush en plain_language -y"
echo ""
echo "3. Configure text formats:"
echo "   - Go to: /admin/config/content/formats"
echo "   - Edit your text format"
echo "   - Add 'Plain Language' button to toolbar"
echo ""
echo "4. Configure module settings:"
echo "   - Go to: /admin/config/content/plain-language/enhanced"
echo "   - Set backend endpoint: http://localhost:8081/api/v2"
echo ""
echo "5. Check browser console for JavaScript errors"
echo ""

if [ -n "$MODULE_PATH" ]; then
    echo -e "${GREEN}Module location: $MODULE_PATH${NC}"
fi

echo "========================================="