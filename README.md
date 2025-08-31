# Klarspråk for Drupal

Plain language analysis tools for Drupal and general text quality assessment.

## 📁 Repository Structure

```
klarsprak-drupal/
├── webapp/         # Unified Clojure/ClojureScript web application
└── drupal/         # Drupal module components
```

## 🚀 Main Application

The main application is in the **`webapp/`** directory. See [webapp/README.md](webapp/README.md) for details.

### Quick Start

```bash
cd webapp
npm install
fly deploy  # Deploy to production
```

## 📦 Components

### Web Application (`/webapp`)
The main Clojure/ClojureScript application providing:
- REST API for text analysis
- Web interface for interactive analysis
- Integration with OpenAI and Anthropic APIs
- Norwegian language support

### Drupal Module (`/drupal`)
CKEditor 5 plugin for Drupal providing:
- Real-time text quality feedback
- Plain language suggestions
- Accessibility improvements

## 🛠️ Technologies

- **Backend**: Clojure, http-kit, ring, compojure
- **Frontend**: ClojureScript, shadow-cljs, replicant
- **Infrastructure**: Docker, Fly.io
- **APIs**: OpenAI, Anthropic

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Push to your fork
5. Create a pull request

## 📝 License

MIT