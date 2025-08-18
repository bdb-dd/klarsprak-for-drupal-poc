#!/bin/bash

# Robust CKEditor 5 Debug Script for Plain Language Module
# This version handles permission issues and symlinks better
# Usage: ./debug-ckeditor-robust.sh /path/to/drupal

# Color codes for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Check if Drupal path is provided
if [ $# -eq 0 ]; then
    echo "Usage: $0 /path/to/drupal"
    exit 1
fi

DRUPAL_ROOT="$1"

echo "========================================="
echo "CKEditor 5 Debug Script (Robust Version)"
echo "========================================="
echo ""
echo "Drupal Root: $DRUPAL_ROOT"
echo "Current User: $(whoami)"
echo "Current Directory: $(pwd)"
echo ""

# Test basic access to Drupal root
echo -e "${YELLOW}Testing access to Drupal root...${NC}"
if [ -e "$DRUPAL_ROOT" ]; then
    echo -e "${GREEN}✓ Drupal root exists and is accessible${NC}"
    
    # Check if it's a directory, file, or symlink
    if [ -L "$DRUPAL_ROOT" ]; then
        echo "  Note: Drupal root is a symlink pointing to: $(readlink -f "$DRUPAL_ROOT")"
    elif [ -d "$DRUPAL_ROOT" ]; then
        echo "  Type: Directory"
    fi
    
    # Check permissions
    echo "  Permissions: $(ls -ld "$DRUPAL_ROOT" | awk '{print $1, $3, $4}')"
else
    echo -e "${RED}✗ Cannot access Drupal root${NC}"
    exit 1
fi

echo ""
echo -e "${YELLOW}1. Direct check for module at expected location...${NC}"

MODULE_PATH="$DRUPAL_ROOT/modules/custom/plain_language"

# Use multiple methods to check if directory exists
echo "Checking: $MODULE_PATH"

# Method 1: Using test -e (exists)
if [ -e "$MODULE_PATH" ]; then
    echo -e "${GREEN}✓ Path exists (test -e)${NC}"
else
    echo -e "${RED}✗ Path does not exist (test -e)${NC}"
fi

# Method 2: Using ls
if ls "$MODULE_PATH" >/dev/null 2>&1; then
    echo -e "${GREEN}✓ Can list directory (ls)${NC}"
    echo "  First few items:"
    ls "$MODULE_PATH" 2>/dev/null | head -5 | sed 's/^/    /'
else
    echo -e "${RED}✗ Cannot list directory (ls)${NC}"
fi

# Method 3: Check parent directory
PARENT_DIR="$DRUPAL_ROOT/modules/custom"
echo ""
echo "Checking parent directory: $PARENT_DIR"
if [ -e "$PARENT_DIR" ]; then
    echo -e "${GREEN}✓ Parent directory exists${NC}"
    echo "  Contents:"
    ls -la "$PARENT_DIR" 2>/dev/null | grep -E "^d|plain" | head -10 | sed 's/^/    /'
else
    echo -e "${RED}✗ Parent directory does not exist${NC}"
    
    # Check if modules directory exists
    if [ -e "$DRUPAL_ROOT/modules" ]; then
        echo "  But $DRUPAL_ROOT/modules exists. Contents:"
        ls -la "$DRUPAL_ROOT/modules" 2>/dev/null | head -10 | sed 's/^/    /'
    fi
fi

# Method 4: Using find with maxdepth
echo ""
echo -e "${YELLOW}2. Using find to locate the module...${NC}"
echo "Searching in $DRUPAL_ROOT/modules (max depth 3):"
find "$DRUPAL_ROOT/modules" -maxdepth 3 -type d -name "plain_language" 2>/dev/null | while read -r dir; do
    echo -e "${GREEN}Found: $dir${NC}"
    if [ -f "$dir/plain_language.info.yml" ]; then
        echo "  ✓ Contains plain_language.info.yml"
    fi
done

# If find didn't work, try without type flag
if [ $? -ne 0 ]; then
    echo "Standard find failed, trying without type restriction:"
    find "$DRUPAL_ROOT" -name "plain_language" 2>/dev/null | head -5 | while read -r item; do
        echo "Found: $item"
    done
fi

echo ""
echo -e "${YELLOW}3. Checking module files directly...${NC}"

# Try to check specific files
FILES_TO_CHECK=(
    "plain_language.info.yml"
    "plain_language.module"
    "plain_language.ckeditor5.yml"
    "plain_language.libraries.yml"
)

for file in "${FILES_TO_CHECK[@]}"; do
    FULL_PATH="$MODULE_PATH/$file"
    if [ -f "$FULL_PATH" ] || [ -e "$FULL_PATH" ]; then
        echo -e "${GREEN}  ✓ $file exists${NC}"
        if [ "$file" = "plain_language.info.yml" ]; then
            echo "    First few lines:"
            head -3 "$FULL_PATH" 2>/dev/null | sed 's/^/      /'
        fi
    elif cat "$FULL_PATH" >/dev/null 2>&1; then
        echo -e "${YELLOW}  ⚠ $file is readable but test -f failed${NC}"
    else
        echo -e "${RED}  ✗ $file not found${NC}"
    fi
done

echo ""
echo -e "${YELLOW}4. Checking CKEditor 5 plugin structure...${NC}"

JS_BASE="$MODULE_PATH/js"
if ls "$JS_BASE" >/dev/null 2>&1; then
    echo "JavaScript directory contents:"
    find "$JS_BASE" -type f -name "*.js" 2>/dev/null | head -10 | sed 's/^/  /'
    
    # Alternative find without -type
    if [ $? -ne 0 ]; then
        echo "Alternative search:"
        ls -R "$JS_BASE" 2>/dev/null | grep -E "\.js$" | head -10 | sed 's/^/  /'
    fi
fi

PLUGIN_PATH="$JS_BASE/ckeditor5_plugins/plainlanguage/src"
echo ""
echo "Checking for CKEditor plugin at: $PLUGIN_PATH"
if ls "$PLUGIN_PATH" >/dev/null 2>&1; then
    echo -e "${GREEN}✓ Plugin directory is accessible${NC}"
    echo "  Contents:"
    ls "$PLUGIN_PATH" 2>/dev/null | sed 's/^/    /'
else
    echo -e "${RED}✗ Plugin directory not accessible${NC}"
fi

echo ""
echo -e "${YELLOW}5. Permission diagnostics...${NC}"

# Check if we can read the directory
if [ -r "$MODULE_PATH" ]; then
    echo -e "${GREEN}✓ Directory is readable${NC}"
else
    echo -e "${RED}✗ Directory is not readable${NC}"
fi

# Check if we can execute (enter) the directory
if [ -x "$MODULE_PATH" ]; then
    echo -e "${GREEN}✓ Directory is executable (can enter)${NC}"
else
    echo -e "${RED}✗ Directory is not executable (cannot enter)${NC}"
fi

# Try to get permissions
PERMS=$(stat -c "%a %U:%G" "$MODULE_PATH" 2>/dev/null || stat -f "%Lp %Su:%Sg" "$MODULE_PATH" 2>/dev/null)
if [ -n "$PERMS" ]; then
    echo "  Permissions: $PERMS"
fi

echo ""
echo -e "${YELLOW}6. Alternative access methods...${NC}"

# Try cd into directory
if cd "$MODULE_PATH" 2>/dev/null; then
    echo -e "${GREEN}✓ Can cd into module directory${NC}"
    echo "  Current directory: $(pwd)"
    echo "  Files here:"
    ls | head -10 | sed 's/^/    /'
    cd - >/dev/null
else
    echo -e "${RED}✗ Cannot cd into module directory${NC}"
fi

# Summary
echo ""
echo "========================================="
echo -e "${BLUE}Diagnosis Summary:${NC}"
echo "========================================="

# Since you confirmed the module exists, let's assume it's there but the script can't detect it
echo -e "${YELLOW}The module appears to exist but the script may have permission issues.${NC}"
echo ""
echo "Try these commands directly on the server:"
echo ""
echo "1. Test access:"
echo "   cd $MODULE_PATH && pwd && ls"
echo ""
echo "2. Check permissions:"
echo "   ls -la $DRUPAL_ROOT/modules/custom/"
echo "   stat $MODULE_PATH"
echo ""
echo "3. Check file contents:"
echo "   cat $MODULE_PATH/plain_language.info.yml"
echo ""
echo "4. If permissions are wrong, fix them:"
echo "   chmod 755 $MODULE_PATH"
echo "   chmod 644 $MODULE_PATH/*.yml"
echo ""
echo "5. Clear Drupal cache:"
echo "   drush cr"
echo ""
echo "========================================="