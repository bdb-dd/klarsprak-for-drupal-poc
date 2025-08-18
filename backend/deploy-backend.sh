#!/bin/bash

# Backend Service Deployment Script for Azure Container Apps
# Usage: ./deploy-backend.sh [options]

set -e

# Default values
RESOURCE_GROUP=""
CONTAINER_APP_NAME="plain-language-backend"
REGISTRY_NAME=""
IMAGE_TAG="latest"
OPENAI_KEY=""
ANTHROPIC_KEY=""
PORT=8080

# Parse command line arguments
while [[ $# -gt 0 ]]; do
    case $1 in
        --resource-group|-g)
            RESOURCE_GROUP="$2"
            shift 2
            ;;
        --app-name|-n)
            CONTAINER_APP_NAME="$2"
            shift 2
            ;;
        --registry|-r)
            REGISTRY_NAME="$2"
            shift 2
            ;;
        --tag|-t)
            IMAGE_TAG="$2"
            shift 2
            ;;
        --openai-key)
            OPENAI_KEY="$2"
            shift 2
            ;;
        --anthropic-key)
            ANTHROPIC_KEY="$2"
            shift 2
            ;;
        --port|-p)
            PORT="$2"
            shift 2
            ;;
        --help|-h)
            echo "Backend Service Deployment Script"
            echo ""
            echo "Usage: $0 [options]"
            echo ""
            echo "Options:"
            echo "  -g, --resource-group    Azure resource group name (required)"
            echo "  -r, --registry          Azure Container Registry name (required)"
            echo "  -n, --app-name          Container app name (default: plain-language-backend)"
            echo "  -t, --tag               Image tag (default: latest)"
            echo "  --openai-key            OpenAI API key for GPT-5"
            echo "  --anthropic-key         Anthropic API key for Claude"
            echo "  -p, --port              Service port (default: 8080)"
            echo "  -h, --help              Show this help message"
            echo ""
            echo "Example:"
            echo "  $0 -g myResourceGroup -r myRegistry --openai-key sk-... --anthropic-key sk-..."
            exit 0
            ;;
        *)
            echo "Unknown option: $1"
            echo "Use --help for usage information"
            exit 1
            ;;
    esac
done

# Validate required parameters
if [ -z "$RESOURCE_GROUP" ] || [ -z "$REGISTRY_NAME" ]; then
    echo "❌ ERROR: Resource group and registry name are required"
    echo "Use --help for usage information"
    exit 1
fi

echo "========================================="
echo "Plain Language Backend Deployment"
echo "========================================="
echo "Resource Group: $RESOURCE_GROUP"
echo "Registry: $REGISTRY_NAME"
echo "App Name: $CONTAINER_APP_NAME"
echo "Image Tag: $IMAGE_TAG"
echo "Port: $PORT"
echo ""

# Check if Azure CLI is installed
if ! command -v az &> /dev/null; then
    echo "❌ ERROR: Azure CLI is not installed"
    echo "Install from: https://docs.microsoft.com/en-us/cli/azure/install-azure-cli"
    exit 1
fi

# Login to Azure (if not already logged in)
echo "Checking Azure login status..."
if ! az account show &> /dev/null; then
    echo "Please log in to Azure:"
    az login
fi

# Build the Docker image
echo "Building Docker image..."
docker build -t $CONTAINER_APP_NAME:$IMAGE_TAG .

# Tag for Azure Container Registry
echo "Tagging image for ACR..."
docker tag $CONTAINER_APP_NAME:$IMAGE_TAG $REGISTRY_NAME.azurecr.io/$CONTAINER_APP_NAME:$IMAGE_TAG

# Login to ACR
echo "Logging in to Azure Container Registry..."
az acr login --name $REGISTRY_NAME

# Push to ACR
echo "Pushing image to ACR..."
docker push $REGISTRY_NAME.azurecr.io/$CONTAINER_APP_NAME:$IMAGE_TAG

# Check if Container Apps environment exists
echo "Checking Container Apps environment..."
ENVIRONMENT_NAME="${RESOURCE_GROUP}-env"
if ! az containerapp env show -g $RESOURCE_GROUP -n $ENVIRONMENT_NAME &> /dev/null; then
    echo "Creating Container Apps environment..."
    az containerapp env create \
        -g $RESOURCE_GROUP \
        -n $ENVIRONMENT_NAME \
        --location northeurope
fi

# Check if container app exists
if az containerapp show -g $RESOURCE_GROUP -n $CONTAINER_APP_NAME &> /dev/null; then
    echo "Updating existing container app..."
    
    # Update the container app
    az containerapp update \
        -g $RESOURCE_GROUP \
        -n $CONTAINER_APP_NAME \
        --image $REGISTRY_NAME.azurecr.io/$CONTAINER_APP_NAME:$IMAGE_TAG
    
    # Update environment variables if provided
    if [ -n "$OPENAI_KEY" ]; then
        az containerapp update \
            -g $RESOURCE_GROUP \
            -n $CONTAINER_APP_NAME \
            --set-env-vars OPENAI_API_KEY="$OPENAI_KEY"
    fi
    
    if [ -n "$ANTHROPIC_KEY" ]; then
        az containerapp update \
            -g $RESOURCE_GROUP \
            -n $CONTAINER_APP_NAME \
            --set-env-vars ANTHROPIC_API_KEY="$ANTHROPIC_KEY"
    fi
else
    echo "Creating new container app..."
    
    # Build environment variables string
    ENV_VARS="PORT=$PORT PRODUCTION=true"
    if [ -n "$OPENAI_KEY" ]; then
        ENV_VARS="$ENV_VARS OPENAI_API_KEY=$OPENAI_KEY"
    fi
    if [ -n "$ANTHROPIC_KEY" ]; then
        ENV_VARS="$ENV_VARS ANTHROPIC_API_KEY=$ANTHROPIC_KEY"
    fi
    
    # Create the container app
    az containerapp create \
        -g $RESOURCE_GROUP \
        -n $CONTAINER_APP_NAME \
        --environment $ENVIRONMENT_NAME \
        --image $REGISTRY_NAME.azurecr.io/$CONTAINER_APP_NAME:$IMAGE_TAG \
        --target-port $PORT \
        --ingress 'external' \
        --min-replicas 1 \
        --max-replicas 3 \
        --cpu 0.5 \
        --memory 1 \
        --env-vars $ENV_VARS
fi

# Get the application URL
echo "Getting application URL..."
APP_URL=$(az containerapp show -g $RESOURCE_GROUP -n $CONTAINER_APP_NAME --query properties.configuration.ingress.fqdn -o tsv)

if [ -n "$APP_URL" ]; then
    FULL_URL="https://$APP_URL"
    
    echo ""
    echo "========================================="
    echo "✅ Deployment Complete!"
    echo "========================================="
    echo ""
    echo "Backend Service URL: $FULL_URL"
    echo "API Endpoint: $FULL_URL/api/v2"
    echo ""
    echo "Testing the deployment:"
    echo "  curl $FULL_URL/api/v2/health"
    echo ""
    echo "Configure Drupal to use this backend:"
    echo "  1. Go to Drupal admin > Configuration > Plain Language > Enhanced Settings"
    echo "  2. Set API Endpoint to: $FULL_URL/api/v2"
    echo "  3. Click 'Test Connection' to verify"
    echo ""
    echo "View logs:"
    echo "  az containerapp logs show -g $RESOURCE_GROUP -n $CONTAINER_APP_NAME --follow"
    echo ""
    echo "Scale the application:"
    echo "  az containerapp update -g $RESOURCE_GROUP -n $CONTAINER_APP_NAME --min-replicas 2 --max-replicas 5"
else
    echo "⚠️  WARNING: Could not retrieve application URL"
    echo "Check the deployment status:"
    echo "  az containerapp show -g $RESOURCE_GROUP -n $CONTAINER_APP_NAME"
fi