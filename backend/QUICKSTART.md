# Quick Start Guide - Enhanced Klarspråk Analysis

## 🚀 Getting Started

### 1. Install Dependencies
```bash
clojure -P
```

### 2. Start the Server
```bash
# Basic mode (no LLM) - runs on port 8081 to avoid conflicts
PORT=8081 clojure -M:run

# With LLM support
PORT=8081 OPENAI_API_KEY=your-key ANTHROPIC_API_KEY=your-key clojure -M:run

# Or use Docker Compose (automatically uses port 8081)
docker-compose up -d
```

The server will start on http://localhost:8081

## 📊 Key Features

### ISO 24495-1 Compliance Check
Analyzes text against the four core principles:
- **Find** - Can readers find the information?
- **Understand** - Can readers understand it?
- **Use** - Can readers use the information?
- **Target-adapted** - Is it appropriate for the audience?

```bash
curl -X POST http://localhost:8081/api/v1/iso-compliance/check \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Din tekst her...",
    "include_suggestions": true
  }'
```

### Norwegian Language Analysis
Specialized analysis for Norwegian text:
- Bureaucratic language detection
- Passive voice analysis
- Compound word complexity
- LIX readability scoring

```bash
curl -X POST http://localhost:8081/api/v1/plain-language/analyze \
  -H "Content-Type: application/json" \
  -d '{"text": "Din tekst her..."}'
```

### Comprehensive Report
Get a complete analysis with all metrics:

```bash
curl -X POST http://localhost:8080/api/v1/report/generate \
  -H "Content-Type: application/json" \
  -d '{
    "text": "Din tekst her...",
    "include_llm": false,
    "audience": "general"
  }'
```

## 🎯 Example Analysis

### Bad Text (Bureaucratic)
```
"Virksomheten må implementere omfattende retningslinjer 
angående effektivisering av arbeidsprosessene."
```
- **ISO Score**: ~52/100 (Acceptable)
- **Norwegian Score**: ~77/100 (Good)
- **Issues**: Bureaucratic terms, complex words
- **Suggestions**: Replace "virksomhet" → "bedrift", "implementere" → "gjennomføre"

### Good Text (Clear)
```
"Vi hjelper deg med søknaden. 
Send den til oss på e-post: hjelp@example.no"
```
- **ISO Score**: ~84/100 (Good)
- **Norwegian Score**: ~96/100 (Excellent)
- **LIX Score**: 37 (Easy to read)

## 📈 Scoring Guide

### ISO Compliance Levels
- **85-100**: Excellent
- **70-84**: Good
- **50-69**: Acceptable
- **0-49**: Needs Improvement

### LIX Readability
- **< 30**: Very easy (children's books)
- **30-40**: Easy (youth books)
- **40-50**: Medium (newspapers)
- **50-60**: Difficult (official texts)
- **> 60**: Very difficult (academic texts)

## 🔧 Configuration

### Environment Variables
```bash
PORT=8080                    # Server port
OPENAI_API_KEY=sk-...      # For GPT-5 suggestions
ANTHROPIC_API_KEY=sk-...   # For Claude suggestions
```

### Testing the System
```bash
# Run unit tests
clojure -M:test -e "(require '[clojure.test :as t]) (t/run-all-tests #\"digdir.*\")"

# Run system verification
clojure test_system.clj
```

## 🏗️ Architecture

```
┌─────────────────────────────────────┐
│         API Endpoints               │
├─────────────────────────────────────┤
│     Enhanced Route Handlers         │
├─────────────────────────────────────┤
│  ┌──────────┐ ┌──────────────────┐ │
│  │   ISO    │ │    Norwegian     │ │
│  │Compliance│ │    Analyzer      │ │
│  └──────────┘ └──────────────────┘ │
├─────────────────────────────────────┤
│  ┌──────────┐ ┌──────────────────┐ │
│  │Suggestion│ │   LLM Client     │ │
│  │  Engine  │ │ (GPT-5/Claude)   │ │
│  └──────────┘ └──────────────────┘ │
└─────────────────────────────────────┘
```

## 📚 Further Reading

- [ISO 24495-1:2023 Plain Language Standard](https://www.iso.org/standard/78907.html)
- [Språkrådet - Klarspråk](https://www.sprakradet.no/klarsprak/)
- [Norwegian Language Act §9](https://lovdata.no/dokument/NL/lov/2021-05-21-42)

## 🆘 Troubleshooting

### LLM features not working?
- Check API keys are set correctly
- Verify network connectivity to OpenAI/Anthropic

### High LIX scores?
- Break long sentences (max 20-25 words)
- Use simpler words (max 12 characters)
- Reduce subordinate clauses

### Low ISO compliance?
- Add clear headings and structure
- Include actionable instructions
- Add contact information
- Use consistent tone