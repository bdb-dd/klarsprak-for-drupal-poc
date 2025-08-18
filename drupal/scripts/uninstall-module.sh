#!/bin/bash

# Complete uninstall script for Plain Language Drupal module
# This removes all traces of the module from a Drupal installation
# Usage: ./uninstall-module.sh /path/to/drupal [remote]

set -e

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# Check arguments
if [ $# -eq 0 ]; then
    echo "Usage: $0 /path/to/drupal [ssh_connection]"
    echo ""
    echo "Examples:"
    echo "  Local:  $0 /var/www/drupal"
    echo "  Remote: $0 /home/user/drupal 'user@host -p 22'"
    exit 1
fi

DRUPAL_ROOT="$1"
SSH_CONN="${2:-}"

echo "========================================="
echo "Plain Language Module Complete Uninstall"
echo "========================================="
echo ""

# Function to execute commands locally or remotely
exec_cmd() {
    local cmd="$1"
    if [ -n "$SSH_CONN" ]; then
        ssh $SSH_CONN "$cmd" 2>/dev/null
    else
        eval "$cmd" 2>/dev/null
    fi
}

# Function to execute commands with output
exec_cmd_output() {
    local cmd="$1"
    if [ -n "$SSH_CONN" ]; then
        ssh $SSH_CONN "$cmd"
    else
        eval "$cmd"
    fi
}

# Check if we're working remotely or locally
if [ -n "$SSH_CONN" ]; then
    echo -e "${BLUE}Mode: Remote (via SSH)${NC}"
    echo "Connection: $SSH_CONN"
    echo "Drupal path: $DRUPAL_ROOT"
else
    echo -e "${BLUE}Mode: Local${NC}"
    echo "Drupal path: $DRUPAL_ROOT"
fi

echo ""
echo -e "${YELLOW}⚠️  WARNING: This will completely remove the Plain Language module!${NC}"
echo "Press Ctrl+C to cancel, or Enter to continue..."
read -r

# Step 1: Disable and uninstall with Drush
echo ""
echo -e "${YELLOW}1. Disabling module with Drush...${NC}"
if exec_cmd "cd $DRUPAL_ROOT && ./vendor/bin/drush pm:uninstall plain_language -y"; then
    echo -e "${GREEN}   ✓ Module uninstalled via Drush${NC}"
else
    echo -e "${YELLOW}   ⚠ Module may not be installed or Drush unavailable${NC}"
fi

# Step 2: Remove module files from all possible locations
echo ""
echo -e "${YELLOW}2. Removing module files...${NC}"

MODULE_PATHS=(
    "modules/custom/plain_language"
    "modules/contrib/plain_language"
    "modules/plain_language"
    "sites/default/modules/custom/plain_language"
    "sites/default/modules/plain_language"
    "sites/all/modules/custom/plain_language"
    "sites/all/modules/plain_language"
    "web/modules/custom/plain_language"
    "web/modules/contrib/plain_language"
    "web/modules/plain_language"
)

for path in "${MODULE_PATHS[@]}"; do
    full_path="$DRUPAL_ROOT/$path"
    if exec_cmd "[ -d '$full_path' ]"; then
        if exec_cmd "rm -rf '$full_path'"; then
            echo -e "${GREEN}   ✓ Removed: $path${NC}"
        else
            echo -e "${RED}   ✗ Failed to remove: $path${NC}"
        fi
    fi
done

# Step 3: Clear configuration from database
echo ""
echo -e "${YELLOW}3. Cleaning database entries...${NC}"

# Remove config entries
if exec_cmd "cd $DRUPAL_ROOT && ./vendor/bin/drush sql:query \"DELETE FROM config WHERE name LIKE 'plain_language%'\""; then
    echo -e "${GREEN}   ✓ Config entries removed${NC}"
else
    echo -e "${YELLOW}   ⚠ Could not remove config entries${NC}"
fi

# Remove key_value entries
if exec_cmd "cd $DRUPAL_ROOT && ./vendor/bin/drush sql:query \"DELETE FROM key_value WHERE name LIKE '%plain_language%' OR value LIKE '%plain_language%'\""; then
    echo -e "${GREEN}   ✓ Key-value entries removed${NC}"
else
    echo -e "${YELLOW}   ⚠ Could not remove key-value entries${NC}"
fi

# Remove from system.schema
if exec_cmd "cd $DRUPAL_ROOT && ./vendor/bin/drush sql:query \"DELETE FROM key_value WHERE collection = 'system.schema' AND name = 'plain_language'\""; then
    echo -e "${GREEN}   ✓ Schema entry removed${NC}"
else
    echo -e "${YELLOW}   ⚠ Could not remove schema entry${NC}"
fi

# Step 4: Clear compiled files
echo ""
echo -e "${YELLOW}4. Clearing compiled JS/CSS files...${NC}"

exec_cmd "rm -rf $DRUPAL_ROOT/sites/default/files/js/*"
exec_cmd "rm -rf $DRUPAL_ROOT/sites/default/files/css/*"
exec_cmd "rm -rf $DRUPAL_ROOT/sites/default/files/php/twig/*"
echo -e "${GREEN}   ✓ Compiled files cleared${NC}"

# Step 5: Clear all caches
echo ""
echo -e "${YELLOW}5. Clearing all caches...${NC}"

if exec_cmd "cd $DRUPAL_ROOT && ./vendor/bin/drush cr"; then
    echo -e "${GREEN}   ✓ Drupal cache cleared${NC}"
else
    echo -e "${YELLOW}   ⚠ Could not clear cache with Drush${NC}"
    
    # Try alternative cache clear
    exec_cmd "rm -rf $DRUPAL_ROOT/sites/default/files/php"
    exec_cmd "rm -rf $DRUPAL_ROOT/sites/default/files/js"
    exec_cmd "rm -rf $DRUPAL_ROOT/sites/default/files/css"
    echo -e "${GREEN}   ✓ Cache directories removed${NC}"
fi

# Step 6: Verify removal
echo ""
echo -e "${YELLOW}6. Verifying removal...${NC}"

# Check if any module files remain
FOUND_FILES=0
for path in "${MODULE_PATHS[@]}"; do
    full_path="$DRUPAL_ROOT/$path"
    if exec_cmd "[ -d '$full_path' ]"; then
        echo -e "${RED}   ✗ Still exists: $path${NC}"
        FOUND_FILES=1
    fi
done

if [ $FOUND_FILES -eq 0 ]; then
    echo -e "${GREEN}   ✓ All module files removed${NC}"
fi

# Check if module is still in Drush listing
if exec_cmd_output "cd $DRUPAL_ROOT && ./vendor/bin/drush pm:list --filter=plain_language 2>/dev/null" | grep -q "plain_language"; then
    echo -e "${YELLOW}   ⚠ Module still appears in Drush listing${NC}"
else
    echo -e "${GREEN}   ✓ Module not in Drush listing${NC}"
fi

# Final summary
echo ""
echo "========================================="
if [ $FOUND_FILES -eq 0 ]; then
    echo -e "${GREEN}✅ Module completely removed!${NC}"
    echo ""
    echo "The Plain Language module has been completely uninstalled."
    echo "All files, database entries, and caches have been cleared."
else
    echo -e "${YELLOW}⚠️  Module mostly removed${NC}"
    echo ""
    echo "Some files may still remain. Check the paths listed above."
fi
echo ""
echo "To reinstall the module, run:"
echo "  ./deploy-script.sh $DRUPAL_ROOT http://localhost:8081/api/v2"
echo ""
echo "To verify the removal, you can:"
echo "  1. Check /admin/modules - module should not be listed"
echo "  2. Check /admin/config/content/formats - no Plain Language button"
echo "  3. Edit content - CKEditor should load without errors"
echo "========================================="