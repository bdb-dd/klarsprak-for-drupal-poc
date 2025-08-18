#!/bin/bash

# Simple script to find where the plain_language module is installed
# Usage: ./find-module.sh /path/to/drupal

if [ $# -eq 0 ]; then
    echo "Usage: $0 /path/to/drupal"
    exit 1
fi

DRUPAL_ROOT="$1"

echo "Searching for plain_language module in: $DRUPAL_ROOT"
echo "================================================"
echo ""

# First, let's see what's in the modules directory
echo "1. Checking standard module directories:"
echo ""

if [ -d "$DRUPAL_ROOT/modules" ]; then
    echo "Contents of $DRUPAL_ROOT/modules:"
    ls -la "$DRUPAL_ROOT/modules/" 2>/dev/null | head -10
    echo ""
fi

if [ -d "$DRUPAL_ROOT/modules/custom" ]; then
    echo "Contents of $DRUPAL_ROOT/modules/custom:"
    ls -la "$DRUPAL_ROOT/modules/custom/" 2>/dev/null
    echo ""
fi

if [ -d "$DRUPAL_ROOT/sites/default/modules" ]; then
    echo "Contents of $DRUPAL_ROOT/sites/default/modules:"
    ls -la "$DRUPAL_ROOT/sites/default/modules/" 2>/dev/null
    echo ""
fi

if [ -d "$DRUPAL_ROOT/sites/default/modules/custom" ]; then
    echo "Contents of $DRUPAL_ROOT/sites/default/modules/custom:"
    ls -la "$DRUPAL_ROOT/sites/default/modules/custom/" 2>/dev/null
    echo ""
fi

echo "2. Searching for plain_language directory:"
echo ""
find "$DRUPAL_ROOT" -type d -name "plain_language" 2>/dev/null | while read -r dir; do
    echo "Found: $dir"
    # Check if it looks like our module
    if [ -f "$dir/plain_language.info.yml" ]; then
        echo "  ✓ Has plain_language.info.yml - This is likely our module!"
        echo "  Contents:"
        ls -la "$dir/" | head -10
    fi
    echo ""
done

echo "3. Searching for any .info.yml files with 'plain_language':"
echo ""
find "$DRUPAL_ROOT" -name "*plain_language*.info.yml" 2>/dev/null | while read -r file; do
    echo "Found: $file"
    echo "  First few lines:"
    head -5 "$file" | sed 's/^/    /'
    echo ""
done

echo "================================================"
echo "Search complete!"
echo ""
echo "If the module was found, use that path when running debug-ckeditor.sh"
echo "If not found, the module may need to be deployed first."