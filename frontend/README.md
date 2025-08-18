# Klarspråk Frontend

ClojureScript frontend for Digdir's Plain Language analysis system, built with Replicant for one-way dataflow and centralized state management.

## Architecture

This frontend follows Replicant's philosophy of treating the UI as a pure function of application state:

- **State**: Centralized in `digdir.frontend.state` - all application data in one place
- **Actions**: Centralized state changes in `digdir.frontend.actions` - all mutations flow through the action system
- **Components**: Pure functions in `digdir.frontend.components` - UI is derived from state
- **API**: HTTP integration in `digdir.frontend.api` - communication with backend services

### One-Way Dataflow

```
User Event → Action → State Change → Re-render
```

All state changes are handled through the Actions system, ensuring predictable dataflow and easy debugging.

## Features

- Real-time text analysis with multiple analysis types
- ISO 24495-1 compliance checking
- LLM-powered improvement suggestions
- Target audience adaptation
- Comprehensive reporting
- Responsive design optimized for Norwegian users

## Development Setup

### Prerequisites

- Clojure CLI tools
- Node.js (for Shadow CLJS)
- Backend server running on `http://localhost:8081`

### Getting Started

1. Install dependencies:
```bash
clj -M:dev
npm install
```

2. Start development server:
```bash
npm run dev
```

3. Open browser to `http://localhost:8080`

### Development Tools

The development environment includes helpful utilities accessible via the browser console:

- `dev.resetState()` - Reset to initial state
- `dev.loadSample()` - Load sample Norwegian text
- `dev.logState()` - Pretty print current state
- `dev.logApiHealth()` - Check API health
- `dev.testBasic()` - Test basic analysis
- `dev.testComprehensive()` - Test comprehensive analysis with LLM
- `dev.simulateError()` - Simulate error state
- `dev.measureRender()` - Measure render performance

### Available Commands

```bash
npm run dev      # Start development server with hot reload
npm run build    # Build optimized production bundle
npm run server   # Start Shadow CLJS server
npm run clean    # Clean compiled files
```

## Backend Integration

The frontend integrates with multiple backend API endpoints:

### Basic API (v0)
- `/plain-language/analyze` - Basic plain language analysis
- `/readability/score` - Readability scoring
- `/suggestions` - Improvement suggestions

### Enhanced API (v1)
- `/api/v1/iso-compliance/check` - ISO 24495-1 compliance analysis
- `/api/v1/audience/analyze` - Target audience analysis
- `/api/v1/structure/validate` - Document structure validation
- `/api/v1/ml/suggest` - ML-powered suggestions
- `/api/v1/report/generate` - Comprehensive reports

### LLM API (v2)
- `/api/v2/improve/quick` - Quick text improvements
- `/api/v2/improve/comprehensive` - Comprehensive improvements
- `/api/v2/improve/targeted` - Targeted improvements
- `/api/v2/improve/progressive` - Progressive improvements
- `/api/v2/modules` - Available improvement modules

## State Structure

```clojure
{:ui {:loading? false
      :error nil
      :current-view :main
      :sidebar-open? true}
 
 :text {:content ""
        :word-count 0
        :character-count 0}
 
 :analysis {:current nil
            :history []
            :loading? false
            :error nil}
 
 :settings {:analysis-type :comprehensive
            :target-audience :general
            :include-llm? false
            :preserve-formality? false
            :backend-url "http://localhost:8081"}
 
 :suggestions {:current []
               :applied-count 0
               :loading? false}
 
 :api {:last-request nil
       :response-time nil
       :error nil}}
```

## Actions System

All state changes flow through the centralized Actions system:

```clojure
(ns digdir.frontend.actions)

;; Text actions
(defn update-text! [text])
(defn clear-text! [])

;; Analysis actions  
(defn analyze-text! [])
(defn clear-analysis! [])

;; Settings actions
(defn update-analysis-type! [type])
(defn update-target-audience! [audience])
(defn toggle-llm! [])

;; Suggestion actions
(defn apply-suggestion! [suggestion])
(defn dismiss-suggestion! [suggestion-id])
```

## Production Build

To create a production build:

```bash
npm run build
```

This creates optimized JavaScript in `resources/public/js/` that can be served by any web server.

## Browser Support

- Modern browsers with ES6 support
- Chrome 60+
- Firefox 55+  
- Safari 12+
- Edge 79+

## Performance

The application is optimized for performance:

- Replicant's efficient DOM diffing
- Lazy loading of components
- Debounced text input
- Efficient state updates
- Production build with advanced compilation

## Troubleshooting

### Common Issues

1. **Backend Connection Failed**
   - Ensure backend server is running on `http://localhost:8081`
   - Check CORS configuration
   - Verify API endpoints are available

2. **Compilation Errors**
   - Run `npm run clean` to clear cached files
   - Check dependencies with `clj -M:dev`
   - Restart Shadow CLJS server

3. **Hot Reload Not Working**  
   - Check browser console for errors
   - Verify Shadow CLJS server is running
   - Try hard refresh (Cmd+Shift+R / Ctrl+Shift+R)

### Debug Mode

Development builds include extensive logging and debugging tools:

- State changes are logged to console
- Performance metrics are tracked
- Global access to app state and functions
- Error boundaries catch and display errors

## Contributing

1. Follow ClojureScript naming conventions
2. All state changes must go through Actions system
3. Components should be pure functions of state
4. Add development utilities for complex features
5. Test with sample Norwegian text

## License

MIT License - see LICENSE file for details