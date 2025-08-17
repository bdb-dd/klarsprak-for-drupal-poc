# LLM Improvement Modules API Guide

## Overview
The LLM Improvement Modules provide intelligent, context-aware text improvements based on ISO 24495-1 principles. The system uses GPT-5 and Claude Sonnet 4.1 to deliver high-quality text transformations.

## Quick Start

### 1. Quick Improvement
Fast improvement focusing on critical issues:

```bash
curl -X POST http://localhost:8080/api/v2/improve/quick \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Virksomheten må implementere omfattende retningslinjer."
  }'
```

### 2. Comprehensive Improvement
Full improvement using all relevant modules:

```bash
curl -X POST http://localhost:8080/api/v2/improve/comprehensive \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Your text here...",
    "audience": "youth",
    "preserve_formality": false
  }'
```

### 3. Get Recommendations
Analyze text and get improvement recommendations:

```bash
curl -X POST http://localhost:8080/api/v2/recommendations \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Your text here..."
  }'
```

## Available Modules

### Understanding (Forstå)
- `sentence-simplification` - Break down complex sentences
- `technical-term-explanation` - Explain technical terms
- `concept-clarification` - Make abstract concepts concrete
- `context-addition` - Add missing context
- `readability-optimization` - Optimize for target LIX score

### Use (Bruke)
- `instruction-clarification` - Create clear instructions
- `process-visualization` - Structure processes clearly
- `cta-enhancement` - Improve calls-to-action
- `form-assistance` - Create form field help text
- `contact-optimizer` - Structure contact information
- `action-planning` - Generate action plans

### Target Adaptation (Målgruppetilpasset)
- `youth-adaptation` - Adapt for teenagers (13-18)
- `senior-adaptation` - Adapt for seniors (65+)
- `new-speakers-adaptation` - Adapt for non-native speakers
- `professional-adaptation` - Optimize for professionals
- `parent-adaptation` - Adapt for parents/guardians

### Cross-Cutting
- `bureaucratic-converter` - Convert bureaucratic to plain language
- `passive-to-active` - Convert passive to active voice
- `gender-neutral` - Ensure gender-inclusive language
- `cultural-sensitivity` - Ensure cultural appropriateness
- `legal-compliance` - Simplify legal text accurately
- `summarization` - Create clear summaries

## API Endpoints

### POST /api/v2/improve/quick
Quick improvement for critical issues.

**Request:**
```json
{
  "text": "Text to improve"
}
```

**Response:**
```json
{
  "original": "Original text",
  "improved": "Improved text",
  "validation": {
    "valid": true,
    "iso_improvement": 15,
    "lix_improvement": 10
  },
  "execution_time_ms": 1250
}
```

### POST /api/v2/improve/comprehensive
Comprehensive improvement with all relevant modules.

**Request:**
```json
{
  "text": "Text to improve",
  "audience": "youth|senior|new-speakers|professional|parent",
  "preserve_formality": false
}
```

### POST /api/v2/improve/targeted
Improve specific aspect of text.

**Request:**
```json
{
  "text": "Text to improve",
  "aspect": "findability|understanding|usability|adaptation|bureaucracy"
}
```

### POST /api/v2/improve/progressive
Progressively improve until target score reached.

**Request:**
```json
{
  "text": "Text to improve",
  "target_score": 80,
  "min_improvement": 5
}
```

**Response:**
```json
{
  "success": true,
  "final_text": "Improved text",
  "final_score": 82,
  "iterations": 3,
  "modules_applied": ["bureaucratic-converter", "sentence-simplification"]
}
```

### POST /api/v2/module/apply
Apply specific module to text.

**Request:**
```json
{
  "text": "Text to improve",
  "module_id": "sentence-simplification",
  "options": {
    "target_lix": 40
  }
}
```

### POST /api/v2/batch/improve
Process multiple texts.

**Request:**
```json
{
  "texts": ["Text 1", "Text 2", "Text 3"],
  "strategy": "quick|comprehensive|progressive",
  "options": {}
}
```

### GET /api/v2/modules
List all available modules.

**Response:**
```json
{
  "modules": ["sentence-simplification", "bureaucratic-converter", ...],
  "categories": {
    "understand": [...],
    "use": [...],
    "target": [...],
    "cross-cutting": [...]
  },
  "total": 24
}
```

### GET /api/v2/modules/stats
Get performance statistics for all modules.

### GET /api/v2/modules/:module-id/stats
Get statistics for specific module.

## Examples

### Example 1: Simplify Bureaucratic Text
```bash
curl -X POST http://localhost:8080/api/v2/module/apply \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Virksomheten må iverksette tiltak angående implementering.",
    "module_id": "bureaucratic-converter"
  }'
```

Result:
```json
{
  "original": "Virksomheten må iverksette tiltak angående implementering.",
  "improved": "Bedriften må starte tiltak om gjennomføring.",
  "impact": {
    "iso_improvement": 12,
    "lix_improvement": 8
  }
}
```

### Example 2: Adapt for Youth
```bash
curl -X POST http://localhost:8080/api/v2/improve/comprehensive \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Søknadsprosessen for stipend krever omfattende dokumentasjon.",
    "audience": "youth"
  }'
```

Result:
```json
{
  "improved": "Du må sende inn noen papirer når du søker om stipend. Vi forklarer hva du trenger."
}
```

### Example 3: Progressive Improvement
```bash
curl -X POST http://localhost:8080/api/v2/improve/progressive \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Implementeringen av virksomhetens strategiske parametere.",
    "target_score": 75
  }'
```

Result:
```json
{
  "success": true,
  "final_text": "Bedriften gjennomfører sin plan.",
  "final_score": 78,
  "iterations": 2,
  "modules_applied": ["bureaucratic-converter", "sentence-simplification"]
}
```

## Best Practices

### 1. Module Selection
- Use `quick` for time-sensitive improvements
- Use `comprehensive` for important documents
- Use `targeted` when you know the specific issue
- Use `progressive` when you have a specific quality target

### 2. Audience Targeting
Always specify audience when known:
- `youth` - School communications
- `senior` - Pension/healthcare information
- `new-speakers` - Immigration/integration content
- `professional` - B2B/technical documentation
- `parent` - School/childcare communications

### 3. Performance Optimization
- Cache results for repeated texts
- Use batch processing for multiple documents
- Monitor module statistics to identify best performers

### 4. Quality Assurance
- Always validate improvements maintain meaning
- Check ISO and LIX score improvements
- Review module statistics regularly

## Configuration

Set environment variables:
```bash
OPENAI_API_KEY=your-openai-key
ANTHROPIC_API_KEY=your-anthropic-key
```

## Monitoring

Track module performance:
```bash
# Get all module stats
curl http://localhost:8080/api/v2/modules/stats

# Get specific module stats
curl http://localhost:8080/api/v2/modules/sentence-simplification/stats
```

## Troubleshooting

### LLM Service Not Configured
Ensure API keys are set in environment variables.

### Module Not Found
Check available modules with GET /api/v2/modules.

### No Improvement
Text may already be optimal or need different strategy.

### Slow Response
- Check network connectivity to LLM providers
- Consider using `quick` strategy
- Enable caching for repeated texts

## Cost Management

Estimated costs per 1000 words:
- Quick improvement: ~$0.05
- Comprehensive improvement: ~$0.15
- Progressive improvement: ~$0.10-0.30

Tips for cost reduction:
- Use caching for repeated texts
- Apply quick improvement first
- Target specific aspects when possible
- Batch process similar documents