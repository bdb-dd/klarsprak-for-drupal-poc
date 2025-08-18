#!/bin/bash

# Test script to verify deploy-script.sh paths are correct

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
MODULE_DIR="$SCRIPT_DIR/../modules/custom/plain_language"
MODULE_ARCHIVE="/tmp/plain_language.tar.gz"

echo "Testing deploy script paths..."
echo "=============================="
echo "Script directory: $SCRIPT_DIR"
echo "Module directory: $MODULE_DIR"
echo "Archive location: $MODULE_ARCHIVE"
echo ""

if [ -d "$MODULE_DIR" ]; then
    echo "✅ Module directory exists!"
    echo "Contents:"
    ls -la "$MODULE_DIR" | head -5
else
    echo "❌ Module directory NOT found!"
fi

echo ""
echo "Testing tar creation..."
if [ -d "$MODULE_DIR" ]; then
    cd "$SCRIPT_DIR/../modules/custom"
    echo "Current directory: $(pwd)"
    echo "Creating test archive..."
    tar -czf /tmp/test_plain_language.tar.gz plain_language/
    if [ -f /tmp/test_plain_language.tar.gz ]; then
        echo "✅ Test archive created successfully!"
        echo "Archive size: $(ls -lh /tmp/test_plain_language.tar.gz | awk '{print $5}')"
        rm /tmp/test_plain_language.tar.gz
    else
        echo "❌ Failed to create test archive"
    fi
fi