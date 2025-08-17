# LLM-Powered Improvement Modules Plan

## Overview
This document outlines specialized LLM-powered improvement modules for each ISO 24495-1 principle and their sub-topics. Each module is designed to provide intelligent, context-aware text improvements using GPT-5 and Claude Sonnet 4.1.

## Architecture Principles
1. **Modular Design**: Each improvement module is independent and focused on a specific aspect
2. **Prompt Engineering**: Carefully crafted prompts for consistent, high-quality outputs
3. **Context Preservation**: Maintain meaning and intent while improving clarity
4. **Measurable Impact**: Each improvement can be validated against ISO metrics

---

## 1. FIND (Finne) - Information Architecture Modules

### 1.1 Heading Generation Module
**Purpose**: Generate clear, descriptive headings for unstructured text

**Capabilities**:
- Analyze text sections to identify main topics
- Generate hierarchical heading structure (H1, H2, H3)
- Create scannable, keyword-rich headings
- Maintain logical information flow

**Prompt Template**:
```
Analyze the following text and generate clear, descriptive headings that help readers quickly find information.
Requirements:
- Use Norwegian language
- Create a hierarchical structure (main heading and subheadings)
- Each heading should be 3-7 words
- Include keywords that readers would look for
- Follow klarspråk principles

Text: {text}

Output format:
# Main heading
## Subheading 1
[content summary]
## Subheading 2
[content summary]
```

### 1.2 Information Restructuring Module
**Purpose**: Reorganize content for better findability

**Capabilities**:
- Reorder paragraphs by importance (inverted pyramid)
- Group related information together
- Create logical flow from general to specific
- Add transitional phrases between sections

**Prompt Template**:
```
Restructure this text to improve information findability:
- Put the most important information first
- Group related topics together
- Add brief introductions to each section
- Maintain all original information
- Use Norwegian klarspråk

Original text: {text}
```

### 1.3 Navigation Enhancement Module
**Purpose**: Add navigational elements to improve scanning

**Capabilities**:
- Generate table of contents for long documents
- Create bullet-point summaries
- Add "In this section" previews
- Generate FAQ sections from content

**Prompt Template**:
```
Create navigational aids for this text:
1. Brief overview (2-3 sentences)
2. Key points as bullet list
3. "In this section you will learn" preview
Keep Norwegian klarspråk style.

Text: {text}
```

### 1.4 Metadata Generation Module
**Purpose**: Create metadata for better searchability

**Capabilities**:
- Generate descriptive titles
- Create meta descriptions
- Extract key terms and tags
- Generate alternative search phrases

---

## 2. UNDERSTAND (Forstå) - Comprehension Enhancement Modules

### 2.1 Sentence Simplification Module
**Purpose**: Break down complex sentences while preserving meaning

**Capabilities**:
- Split compound-complex sentences
- Convert nested clauses to simple sentences
- Reduce sentence length to max 20 words
- Maintain logical connections

**Prompt Template**:
```
Simplify these sentences for better understanding:
- Maximum 20 words per sentence
- Use simple sentence structures
- Keep all important information
- Use Norwegian klarspråk
- Add connecting words where needed

Complex text: {text}
```

### 2.2 Technical Term Explanation Module
**Purpose**: Clarify technical terms and jargon

**Capabilities**:
- Identify technical terms requiring explanation
- Generate inline definitions
- Create glossary entries
- Suggest simpler alternatives

**Prompt Template**:
```
Identify and explain technical terms in this text:
1. Find all technical/specialized terms
2. Provide simple Norwegian explanations
3. Suggest everyday alternatives where possible
4. Format: Term - "explanation in parentheses"

Text: {text}
```

### 2.3 Concept Clarification Module
**Purpose**: Make abstract concepts concrete

**Capabilities**:
- Add examples and analogies
- Use concrete language
- Add visual descriptions
- Connect to everyday experiences

**Prompt Template**:
```
Make these abstract concepts more concrete:
- Add practical examples
- Use analogies from everyday life
- Replace abstract words with concrete ones
- Keep Norwegian cultural context

Abstract text: {text}
```

### 2.4 Context Addition Module
**Purpose**: Add missing context for better understanding

**Capabilities**:
- Identify assumed knowledge gaps
- Add background information
- Explain cause-and-effect relationships
- Provide necessary prerequisites

**Prompt Template**:
```
Add context to help readers understand:
- Identify what background knowledge is assumed
- Add brief explanations where needed
- Explain why this information matters
- Use Norwegian klarspråk

Text needing context: {text}
```

### 2.5 Readability Optimization Module
**Purpose**: Optimize text for specific readability levels

**Capabilities**:
- Adjust vocabulary complexity
- Modify sentence structures
- Balance detail vs. simplicity
- Target specific LIX scores

---

## 3. USE (Bruke) - Actionability Enhancement Modules

### 3.1 Instruction Clarification Module
**Purpose**: Make instructions clear and actionable

**Capabilities**:
- Convert passive instructions to active commands
- Add specific action verbs
- Number sequential steps
- Add time estimates and deadlines

**Prompt Template**:
```
Transform into clear, actionable instructions:
1. Use imperative mood (command form)
2. Number all steps
3. One action per step
4. Add time/deadline information
5. Include what happens next
Norwegian klarspråk required.

Current text: {text}
```

### 3.2 Process Visualization Module
**Purpose**: Structure processes for easy following

**Capabilities**:
- Create step-by-step procedures
- Add decision points
- Include prerequisites
- Specify outcomes

**Prompt Template**:
```
Create a clear process description:
- Prerequisites needed
- Step-by-step procedure
- Decision points (if X, then Y)
- Expected outcomes
- Contact for help
Format as numbered list in Norwegian.

Process text: {text}
```

### 3.3 Form Filling Assistance Module
**Purpose**: Clarify form fields and requirements

**Capabilities**:
- Explain each field's purpose
- Provide example entries
- Clarify requirements
- Add helper text

**Prompt Template**:
```
Create helpful form field descriptions:
- What information is needed
- Format requirements
- Examples of correct entries
- Why this information is required
Brief, clear Norwegian explanations.

Form fields: {fields}
```

### 3.4 Call-to-Action Enhancement Module
**Purpose**: Create clear, compelling calls-to-action

**Capabilities**:
- Generate specific action phrases
- Add urgency indicators
- Include benefit statements
- Provide next steps

**Prompt Template**:
```
Create effective calls-to-action:
- Clear action verb
- Specific what to do
- When to do it
- What happens after
- How to get help
Norwegian klarspråk style.

Context: {context}
```

### 3.5 Contact Information Optimizer Module
**Purpose**: Present contact information effectively

**Capabilities**:
- Structure contact details clearly
- Add context for each contact method
- Include availability times
- Specify response expectations

---

## 4. TARGET-ADAPTED (Målgruppetilpasset) - Audience Adaptation Modules

### 4.1 Youth Adaptation Module (13-18 years)
**Purpose**: Adapt text for teenage readers

**Capabilities**:
- Use youth-friendly vocabulary
- Add relatable examples
- Shorter paragraphs
- Contemporary references

**Prompt Template**:
```
Adapt for teenagers (13-18):
- Use everyday Norwegian youth language
- Short sentences and paragraphs
- Relatable examples
- Direct, informal tone
- Keep respectful but not patronizing

Original: {text}
```

### 4.2 Senior Adaptation Module (65+ years)
**Purpose**: Optimize for older readers

**Capabilities**:
- Clear, respectful language
- Avoid modern jargon
- Larger logical chunks
- Traditional expressions

**Prompt Template**:
```
Adapt for senior readers (65+):
- Clear, respectful Norwegian
- Avoid English terms
- Explain digital concepts
- Traditional word choices
- Patient, thorough explanations

Original: {text}
```

### 4.3 New Norwegian Speakers Module
**Purpose**: Adapt for non-native speakers

**Capabilities**:
- Use basic vocabulary (A2-B1 level)
- Avoid idioms and expressions
- Simple sentence structures
- Cultural context explanations

**Prompt Template**:
```
Adapt for new Norwegian speakers:
- Basic vocabulary only
- No idioms or expressions
- Simple grammar
- Short sentences (max 15 words)
- Explain Norwegian-specific concepts

Original: {text}
```

### 4.4 Professional Audience Module
**Purpose**: Maintain precision while improving clarity

**Capabilities**:
- Keep technical accuracy
- Improve structure
- Add executive summaries
- Enhance scannability

**Prompt Template**:
```
Optimize for professional readers:
- Keep technical precision
- Add executive summary
- Use clear structure
- Professional but accessible tone
- Norwegian business language

Original: {text}
```

### 4.5 Parent/Guardian Module
**Purpose**: Adapt information for parents

**Capabilities**:
- Focus on practical implications
- Add action items for parents
- Include child safety aspects
- Timeline and deadline emphasis

**Prompt Template**:
```
Adapt for parents/guardians:
- What parents need to know
- Action items for parents
- Important dates/deadlines
- How to help their children
- Clear Norwegian, practical focus

Original: {text}
```

---

## 5. Cross-Cutting Enhancement Modules

### 5.1 Bureaucratic to Plain Language Converter
**Purpose**: Transform bureaucratic language systematically

**Capabilities**:
- Replace formal vocabulary
- Simplify legal language
- Maintain legal accuracy
- Add human touch

### 5.2 Passive to Active Voice Converter
**Purpose**: Convert passive constructions to active

**Capabilities**:
- Identify passive voice patterns
- Determine logical subjects
- Rewrite in active voice
- Maintain formal register where needed

### 5.3 Cultural Sensitivity Adapter
**Purpose**: Ensure cultural appropriateness

**Capabilities**:
- Adapt examples for diversity
- Remove cultural assumptions
- Add inclusive language
- Respect various backgrounds

### 5.4 Gender-Neutral Language Module
**Purpose**: Ensure gender-inclusive language

**Capabilities**:
- Replace gendered terms
- Use inclusive pronouns
- Neutral job titles
- Balanced examples

### 5.5 Legal Compliance Checker
**Purpose**: Ensure legal requirements are met

**Capabilities**:
- Verify required disclaimers
- Check mandatory information
- Maintain legal precision
- Flag potential issues

---

## Implementation Strategy

### Phase 1: Core Modules (Week 1-2)
Priority modules for immediate impact:
1. Sentence Simplification Module
2. Instruction Clarification Module
3. Bureaucratic to Plain Language Converter
4. Youth Adaptation Module

### Phase 2: Enhancement Modules (Week 3-4)
Modules for comprehensive improvement:
1. Heading Generation Module
2. Technical Term Explanation Module
3. Process Visualization Module
4. New Norwegian Speakers Module

### Phase 3: Specialized Modules (Week 5-6)
Advanced modules for specific needs:
1. Information Restructuring Module
2. Concept Clarification Module
3. Call-to-Action Enhancement Module
4. Professional Audience Module

### Phase 4: Support Modules (Week 7-8)
Cross-cutting functionality:
1. Passive to Active Voice Converter
2. Cultural Sensitivity Adapter
3. Gender-Neutral Language Module
4. Legal Compliance Checker

---

## Technical Implementation

### Module Structure
```clojure
(defprotocol ImprovementModule
  (improve [this text context options])
  (validate [this original improved])
  (measure-impact [this original improved]))
```

### Prompt Management
- Version control for all prompts
- A/B testing capability
- Performance metrics tracking
- Continuous improvement process

### Quality Assurance
- Automated testing against known improvements
- Human review sampling
- Metric validation (before/after scores)
- Feedback loop integration

### Cost Optimization
- Intelligent caching
- Batch processing
- Selective module application
- Token usage monitoring

---

## Success Metrics

### Module Performance
- Improvement rate: >80% of texts show metric improvement
- User satisfaction: >4.5/5 rating
- Processing time: <2 seconds per module
- Cost efficiency: <$0.10 per document

### Quality Metrics
- ISO score improvement: Average +15 points
- LIX reduction: Average -10 points
- Error rate: <5% incorrect improvements
- Preservation rate: 100% of critical information retained

### Business Impact
- User engagement: +30% completion rate
- Support tickets: -20% reduction
- Processing time: -50% for document review
- Compliance rate: +25% for government documents

---

## Risk Mitigation

### Quality Risks
- **Risk**: Oversimplification loses meaning
- **Mitigation**: Always validate against original, maintain technical accuracy flags

### Technical Risks
- **Risk**: LLM API availability
- **Mitigation**: Multi-provider fallback, caching, graceful degradation

### Cost Risks
- **Risk**: Excessive API costs
- **Mitigation**: Smart caching, batch processing, selective application

### Compliance Risks
- **Risk**: Legal accuracy compromised
- **Mitigation**: Legal review flag, precision mode, human verification option

---

## Next Steps

1. **Implement Priority Modules**: Start with Phase 1 modules
2. **Create Test Suite**: Comprehensive tests for each module
3. **Build Evaluation Framework**: Measure improvement effectiveness
4. **Deploy Incrementally**: Roll out modules gradually with monitoring
5. **Gather Feedback**: User studies and iterative improvement
6. **Optimize Performance**: Refine prompts based on results