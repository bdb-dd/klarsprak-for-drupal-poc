# Replicant Learning Notes

## Overview

Replicant is a Clojure library for building user interfaces using pure functions and data-driven approaches. It's described as "merely a rendering library" that focuses on creating stateless, data-driven user interfaces.

### Key Philosophy
> "The user interface is a function of application state. Whenever state changes, call this function to update the UI."

> "Functional programming in the UI? It always felt like a pipe dream, and React was the closest we would ever get." - Peter Strömberg

## Core Features

### 1. UI Creation with Hiccup
- Uses Clojure data literals to create interfaces
- Renders to strings or live DOM
- Supports server and client-side rendering

### 2. Core Principles
- Encourages reusable UI elements through pure functions
- Promotes "data-driven interactivity"
- Enables easy testing of UI components
- Stateless, data-driven UIs
- Unidirectional top-down rendering

### 3. Unique Features
- Declarative event handling
- Data-driven transitions
- Custom element aliases
- Minimal DOM updates when re-rendering
- Zero dependencies
- Efficient rendering

## Getting Started

### Basic DOM Rendering Example
```clojure
(require '[replicant.dom :as r])

(r/render js/document.body
  [:div.media
   [:aside.media-thumb
    [:img.rounded-lg {:src "/images/christian.jpg"}]]
   [:main.grow
    [:h2.font-bold "Christian Johansen"]
    [:p "Just wrote some documentation for Replicant."]
    [:p.opacity-50
     "Posted February 26th 2025"]]])
```

### Basic String Rendering Example
```clojure
(require '[replicant.string :as s])

(s/render
  [:div.media
   [:aside.media-thumb
    [:img.rounded-lg {:src "/images/christian.jpg"}]]
   [:main.grow
    [:h2.font-bold "Christian Johansen"]
    [:p "Just wrote some documentation for Replicant."]]])
```

## Hiccup Reference

### Syntax Overview
- Uses Clojure data literals (vectors, keywords, maps, strings) to represent HTML
- Basic tag structure: `[:tagname content]`
- Supports any browser-supported tag, including custom elements

### Tag Examples
```clojure
[:br]                     ; Simple self-closing tag
[:h1 "Hello Replicant"]   ; Tag with text content
[:ul 
  [:li "Item 1"] 
  [:li "Item 2"]]         ; Nested elements
```

### Attributes
- Added via map after tag name
- Supports standard DOM attributes
- Example: `[:img {:src "/image.jpg" :width 160}]`

### Special Attribute Features
1. **ID**: `[:h1#heading "Title"]`
2. **Classes**: `[:img.rounded-lg.block]`
3. **Styles**: `[:div {:style {:font-family "helvetica"}}]`
4. **Event Handlers**: `[:button {:on {:click (fn [e] ...)}}]`

### Unique Capabilities
- Supports `nil` children
- Flexible nested element structures
- Conditional attributes
- Life-cycle hooks
- Mounting/unmounting transitions
- Element keys for optimization
- Supports lists and fragments
- Allows deeply nested and irregular element structures
- Handles conditional rendering gracefully

## Tutorials

### 1. Tic-Tac-Toe Tutorial
A comprehensive tutorial that walks through building a Tic-Tac-Toe game using Replicant.

**Tutorial Overview:**
- Creating UI components
- Developing a game engine
- Connecting game logic to user interface
- Test-driven development

**Key Development Stages:**

1. **Project Setup**
   - Uses tools.deps and shadow-cljs
   - Configures development environment
   - Sets up Portfolio for UI component development

2. **UI Components**
   - Developed cell and board components
   - Implemented SVG marks for X and O
   - Added interactive transitions and styling
   - Created flexible, data-driven UI elements

3. **Game Engine**
   - Implemented game state management
   - Created rules for player turns
   - Added validation for legal moves
   - Developed win condition detection

4. **Connecting Components**
   - Converted game state to UI representation
   - Used atoms for state management
   - Implemented global event handling
   - Rendered game state changes dynamically

**Key Technical Approaches:**
- Test-driven development
- Separation of concerns
- Data-driven UI rendering
- Functional programming principles

### 2. i18n Alias Tutorial
Demonstrates how to create a flexible internationalization system using Replicant aliases.

**Key Concepts:**
- Uses m1p library for internationalization (i18n)
- Implements an i18n alias in Replicant for flexible text translation
- Supports multiple language dictionaries
- Allows implicit or explicit locale selection

**Main Implementation Steps:**
1. Create dictionaries for different languages
2. Develop an alias that can lookup translations
3. Use Replicant's alias system to manage translations

**Code Example:**
```clojure
(defalias k [params [locale k]]
  (m1p/lookup {} (get dictionaries locale) k params))
```

**Benefits:**
- "Late bound" translation lookups
- Raised abstraction level for text rendering
- Flexible language switching
- Decoupled dictionary management

**Key Features:**
- Supports multiple languages (Norwegian and English in tutorial)
- Can pass translations implicitly through `:alias-data`
- Allows rendering text without knowing specific language details

## Event Handlers

Event handlers in Replicant provide a declarative way to manage user interactions while maintaining the library's data-driven philosophy.

### Core Characteristics
- Event handlers are defined in a map under the `:on` attribute key
- Use standard browser event names (e.g., `:click`)
- Behave exactly like standard `.addEventListener`

### Basic Syntax
```clojure
[:button {:on {:click (fn [e] (js/alert "Hello!"))}} "Click it"]
```

### Advanced Features

#### 1. Event Handler Options
You can specify `addEventListener` options using the `:replicant.event/` prefix:

```clojure
[:button
 {:on {:replicant.event/handler {:click [:alert "Hello!"]}
       :replicant.event/passive true}}
 "Click it"]
```

#### 2. Data-Driven Event Handlers
Solves the problem of function recreation on each render by requiring global event handler registration:

```clojure
(r/set-dispatch!
 (fn [event-data handler-data]
   (when (= :replicant.trigger/dom-event
            (:replicant/trigger event-data))
     ;; Handle event
     )))
```

#### 3. Action Dispatch Pattern
Define actions as vectors with action type and arguments, supporting multiple actions per event:

```clojure
[:button
 {:on
  {:click [[:action/alert "You clicked!"]
           [:action/issue-command {...}]]}}
 "Like it"]
```

#### 4. Event Data Interpolation
Use placeholders like `:event/target.value` to dynamically replace placeholders with actual event data during event handling.

### Key Benefits
- **Declarative event handling**: Define interactions as data
- **Serializable UI components**: Event handlers can be represented as data
- **Flexible action dispatching**: Support for complex event workflows
- **Easy event data access**: Built-in mechanisms for accessing event properties

## API Documentation

### Namespaces
- `replicant`
- `replicant.alias`
- `replicant.assert`
- `replicant.dom`
- `replicant.hiccup`
- `replicant.protocols`
- `replicant.string`

### Library Status
- **Status**: "Stable, performant and feature complete" with production use
- **Version**: 2025.06.21
- **License**: MIT
- **Dependencies**: Zero dependencies

## Learning Path Recommendations

1. **Start with**: Tic-Tac-Toe Tutorial (beginner-friendly)
2. **Learn**: Hiccup syntax and concepts
3. **Explore**: State management tutorials
4. **Advanced**: Routing tutorial
5. **Specialized**: i18n Alias tutorial for internationalization

## Key Learning Focus
"Learning to use Replicant is mostly learning to create stateless, data-driven user interfaces"

## Additional Resources

### External Links
- [Clojurians Slack](https://clojurians.slack.com)
- [GitHub Repository](https://github.com/cjohansen/replicant)
- [Cljdoc API Documentation](https://cljdoc.org/d/no.cjohansen/replicant/)
- Vimeo Talk
- YouTube Videos

### Learning Categories Available
- Getting Started
- Basics
- Networking
- Forms
- JavaScript Interop
- Aliases

## What Developers Are Saying

The website features positive feedback from developers who have used Replicant, emphasizing its simplicity and effectiveness for functional UI programming.

## Summary

Replicant is a minimalist, functional approach to UI development in Clojure/ClojureScript that emphasizes:
- Pure functions for UI components
- Data-driven rendering
- Stateless design
- Easy testing
- Efficient DOM updates
- Zero dependencies

It's particularly well-suited for developers who prefer functional programming approaches and want a simple, effective way to build user interfaces without the complexity of larger frameworks.