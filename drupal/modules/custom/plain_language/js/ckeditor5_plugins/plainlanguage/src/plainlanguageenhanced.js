/**
 * @file
 * Enhanced Plain Language CKEditor 5 plugin with full backend integration.
 */

import { Plugin } from 'ckeditor5/src/core';
import { ButtonView } from 'ckeditor5/src/ui';
import { ContextualBalloon, clickOutsideHandler } from 'ckeditor5/src/ui';
import { View } from 'ckeditor5/src/ui';

/**
 * Enhanced Plain Language plugin for CKEditor 5.
 */
export default class PlainLanguageEnhanced extends Plugin {
  /**
   * @inheritdoc
   */
  static get pluginName() {
    return 'PlainLanguageEnhanced';
  }

  /**
   * @inheritdoc
   */
  static get requires() {
    return [ContextualBalloon];
  }

  /**
   * @inheritdoc
   */
  init() {
    const editor = this.editor;
    
    // Load configuration from Drupal settings
    this.config = this.loadConfiguration();
    
    // Initialize UI components
    this.initializeToolbar();
    this.initializeSidebar();
    this.initializeInlineHighlighting();
    
    // Set up real-time analysis if enabled
    if (this.config.real_time_analysis) {
      this.setupRealTimeAnalysis();
    }
    
    // Initialize LLM module controls
    if (this.config.llm_modules.enabled) {
      this.initializeLLMControls();
    }
  }

  /**
   * Load configuration from Drupal settings.
   */
  loadConfiguration() {
    const settings = drupalSettings.plainLanguage || {};
    return {
      api_endpoint: settings.api_endpoint || 'http://localhost:8080/api/v2',
      api_timeout: settings.api_timeout || 30,
      api_key: settings.api_key || '',
      real_time_analysis: settings.real_time_analysis || false,
      default_audience: settings.default_audience || 'general',
      llm_modules: settings.llm_modules || {},
      ui_settings: settings.ui_settings || {},
      thresholds: settings.thresholds || {},
      features: settings.features || {}
    };
  }

  /**
   * Initialize toolbar buttons.
   */
  initializeToolbar() {
    const editor = this.editor;
    
    // Main analysis button
    editor.ui.componentFactory.add('plainLanguageAnalyze', locale => {
      const buttonView = new ButtonView(locale);
      
      buttonView.set({
        label: Drupal.t('Analyze Text'),
        icon: this.getAnalyzeIcon(),
        tooltip: true,
        class: 'plain-language-analyze-btn'
      });
      
      buttonView.on('execute', () => {
        this.performAnalysis();
      });
      
      return buttonView;
    });
    
    // Quick improve button
    if (this.config.llm_modules.enabled) {
      editor.ui.componentFactory.add('plainLanguageQuickImprove', locale => {
        const buttonView = new ButtonView(locale);
        
        buttonView.set({
          label: Drupal.t('Quick Improve'),
          icon: this.getImproveIcon(),
          tooltip: true,
          class: 'plain-language-improve-btn'
        });
        
        buttonView.on('execute', () => {
          this.quickImprove();
        });
        
        return buttonView;
      });
    }
    
    // Module dropdown
    if (this.config.llm_modules.enabled) {
      this.createModuleDropdown();
    }
  }

  /**
   * Create module selection dropdown.
   */
  createModuleDropdown() {
    const editor = this.editor;
    
    editor.ui.componentFactory.add('plainLanguageModules', locale => {
      const dropdownView = createDropdown(locale);
      
      dropdownView.buttonView.set({
        label: Drupal.t('Improvement Modules'),
        icon: this.getModulesIcon(),
        tooltip: true,
        withText: true
      });
      
      // Add module items
      const items = this.getEnabledModules();
      addListToDropdown(dropdownView, items);
      
      return dropdownView;
    });
  }

  /**
   * Get list of enabled modules.
   */
  getEnabledModules() {
    const modules = [];
    const config = this.config.llm_modules;
    
    // Understanding modules
    if (config.understand) {
      Object.keys(config.understand).forEach(key => {
        if (config.understand[key]) {
          modules.push({
            id: key,
            category: 'understand',
            label: this.getModuleLabel(key),
            icon: '🧠'
          });
        }
      });
    }
    
    // Use modules
    if (config.use) {
      Object.keys(config.use).forEach(key => {
        if (config.use[key]) {
          modules.push({
            id: key,
            category: 'use',
            label: this.getModuleLabel(key),
            icon: '⚡'
          });
        }
      });
    }
    
    // Target adaptation modules
    if (config.target) {
      Object.keys(config.target).forEach(key => {
        if (config.target[key]) {
          modules.push({
            id: key,
            category: 'target',
            label: this.getModuleLabel(key),
            icon: '👥'
          });
        }
      });
    }
    
    // Cross-cutting modules
    if (config.cross_cutting) {
      Object.keys(config.cross_cutting).forEach(key => {
        if (config.cross_cutting[key]) {
          modules.push({
            id: key,
            category: 'cross_cutting',
            label: this.getModuleLabel(key),
            icon: '🔄'
          });
        }
      });
    }
    
    return modules;
  }

  /**
   * Get human-readable label for module.
   */
  getModuleLabel(moduleId) {
    const labels = {
      sentence_simplification: Drupal.t('Simplify Sentences'),
      technical_term_explanation: Drupal.t('Explain Technical Terms'),
      concept_clarification: Drupal.t('Clarify Concepts'),
      context_addition: Drupal.t('Add Context'),
      readability_optimization: Drupal.t('Optimize Readability'),
      instruction_clarification: Drupal.t('Clarify Instructions'),
      process_visualization: Drupal.t('Visualize Process'),
      cta_enhancement: Drupal.t('Enhance Call-to-Action'),
      form_assistance: Drupal.t('Form Field Help'),
      contact_optimizer: Drupal.t('Optimize Contact Info'),
      action_planning: Drupal.t('Create Action Plan'),
      youth_adaptation: Drupal.t('Adapt for Youth'),
      senior_adaptation: Drupal.t('Adapt for Seniors'),
      new_speakers_adaptation: Drupal.t('Adapt for New Speakers'),
      professional_adaptation: Drupal.t('Adapt for Professionals'),
      parent_adaptation: Drupal.t('Adapt for Parents'),
      bureaucratic_converter: Drupal.t('Remove Bureaucracy'),
      passive_to_active: Drupal.t('Active Voice'),
      gender_neutral: Drupal.t('Gender Neutral'),
      cultural_sensitivity: Drupal.t('Cultural Sensitivity'),
      legal_compliance: Drupal.t('Legal Simplification'),
      summarization: Drupal.t('Summarize')
    };
    
    return labels[moduleId] || moduleId;
  }

  /**
   * Initialize sidebar panel.
   */
  initializeSidebar() {
    if (!this.config.ui_settings.show_sidebar) {
      return;
    }
    
    // Create sidebar container
    const sidebarView = new View();
    sidebarView.setTemplate({
      tag: 'div',
      attributes: {
        class: ['plain-language-sidebar'],
        'data-state': 'collapsed'
      },
      children: [
        {
          tag: 'div',
          attributes: {
            class: ['sidebar-header']
          },
          children: [
            {
              tag: 'h3',
              children: [Drupal.t('Plain Language Analysis')]
            },
            {
              tag: 'button',
              attributes: {
                class: ['toggle-btn'],
                'aria-label': Drupal.t('Toggle sidebar')
              },
              children: ['⟨']
            }
          ]
        },
        {
          tag: 'div',
          attributes: {
            class: ['sidebar-content']
          },
          children: [
            this.createScoreSection(),
            this.createIssuesSection(),
            this.createSuggestionsSection(),
            this.createActionsSection()
          ]
        }
      ]
    });
    
    // Add to editor UI
    this.sidebarView = sidebarView;
    this.attachSidebar();
  }

  /**
   * Create score display section.
   */
  createScoreSection() {
    return {
      tag: 'div',
      attributes: {
        class: ['score-section']
      },
      children: [
        {
          tag: 'h4',
          children: [Drupal.t('Scores')]
        },
        {
          tag: 'div',
          attributes: {
            class: ['score-grid']
          },
          children: [
            this.createScoreCard('iso', Drupal.t('ISO Compliance'), 0),
            this.createScoreCard('lix', Drupal.t('Readability (LIX)'), 0),
            this.createScoreCard('find', Drupal.t('Findability'), 0),
            this.createScoreCard('understand', Drupal.t('Understanding'), 0)
          ]
        }
      ]
    };
  }

  /**
   * Create individual score card.
   */
  createScoreCard(id, label, value) {
    return {
      tag: 'div',
      attributes: {
        class: ['score-card'],
        'data-score-id': id
      },
      children: [
        {
          tag: 'div',
          attributes: {
            class: ['score-label']
          },
          children: [label]
        },
        {
          tag: 'div',
          attributes: {
            class: ['score-value'],
            'data-value': value
          },
          children: [String(value)]
        },
        {
          tag: 'div',
          attributes: {
            class: ['score-bar']
          },
          children: [
            {
              tag: 'div',
              attributes: {
                class: ['score-fill'],
                style: `width: ${value}%`
              }
            }
          ]
        }
      ]
    };
  }

  /**
   * Create issues section.
   */
  createIssuesSection() {
    return {
      tag: 'div',
      attributes: {
        class: ['issues-section']
      },
      children: [
        {
          tag: 'h4',
          children: [Drupal.t('Issues Found')]
        },
        {
          tag: 'ul',
          attributes: {
            class: ['issues-list'],
            id: 'plain-language-issues'
          }
        }
      ]
    };
  }

  /**
   * Create suggestions section.
   */
  createSuggestionsSection() {
    return {
      tag: 'div',
      attributes: {
        class: ['suggestions-section']
      },
      children: [
        {
          tag: 'h4',
          children: [Drupal.t('Suggestions')]
        },
        {
          tag: 'div',
          attributes: {
            class: ['suggestions-list'],
            id: 'plain-language-suggestions'
          }
        }
      ]
    };
  }

  /**
   * Create actions section.
   */
  createActionsSection() {
    return {
      tag: 'div',
      attributes: {
        class: ['actions-section']
      },
      children: [
        {
          tag: 'h4',
          children: [Drupal.t('Actions')]
        },
        {
          tag: 'div',
          attributes: {
            class: ['action-buttons']
          },
          children: this.createActionButtons()
        }
      ]
    };
  }

  /**
   * Create action buttons.
   */
  createActionButtons() {
    const buttons = [];
    
    // Quick improve button
    if (this.config.llm_modules.enabled) {
      buttons.push({
        tag: 'button',
        attributes: {
          class: ['btn', 'btn-primary'],
          'data-action': 'quick-improve'
        },
        children: [Drupal.t('Quick Improve')]
      });
      
      // Comprehensive improve button
      buttons.push({
        tag: 'button',
        attributes: {
          class: ['btn', 'btn-secondary'],
          'data-action': 'comprehensive-improve'
        },
        children: [Drupal.t('Comprehensive Improve')]
      });
    }
    
    // Export report button
    if (this.config.features.export_reports) {
      buttons.push({
        tag: 'button',
        attributes: {
          class: ['btn', 'btn-outline'],
          'data-action': 'export-report'
        },
        children: [Drupal.t('Export Report')]
      });
    }
    
    // Compare versions button
    if (this.config.features.compare_versions) {
      buttons.push({
        tag: 'button',
        attributes: {
          class: ['btn', 'btn-outline'],
          'data-action': 'compare-versions'
        },
        children: [Drupal.t('Compare Versions')]
      });
    }
    
    return buttons;
  }

  /**
   * Perform text analysis.
   */
  async performAnalysis() {
    const text = this.editor.getData();
    
    if (!text) {
      this.showNotification(Drupal.t('No text to analyze'), 'warning');
      return;
    }
    
    this.showLoadingState();
    
    try {
      // Call backend API
      const response = await fetch(`${this.config.api_endpoint}/iso-compliance/check`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-API-Key': this.config.api_key
        },
        body: JSON.stringify({
          text: text,
          include_suggestions: true
        })
      });
      
      if (!response.ok) {
        throw new Error(`Analysis failed: ${response.statusText}`);
      }
      
      const result = await response.json();
      this.displayAnalysisResults(result);
      
      // Highlight issues if enabled
      if (this.config.ui_settings.highlight_issues) {
        this.highlightIssues(result.issues);
      }
      
    } catch (error) {
      console.error('Analysis error:', error);
      this.showNotification(Drupal.t('Analysis failed: @error', {'@error': error.message}), 'error');
    } finally {
      this.hideLoadingState();
    }
  }

  /**
   * Quick improve text using AI.
   */
  async quickImprove() {
    const text = this.editor.getData();
    
    if (!text) {
      this.showNotification(Drupal.t('No text to improve'), 'warning');
      return;
    }
    
    this.showLoadingState(Drupal.t('Improving text...'));
    
    try {
      const response = await fetch(`${this.config.api_endpoint}/improve/quick`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-API-Key': this.config.api_key
        },
        body: JSON.stringify({
          text: text
        })
      });
      
      if (!response.ok) {
        throw new Error(`Improvement failed: ${response.statusText}`);
      }
      
      const result = await response.json();
      
      // Show improvement dialog
      this.showImprovementDialog(result);
      
    } catch (error) {
      console.error('Improvement error:', error);
      this.showNotification(Drupal.t('Improvement failed: @error', {'@error': error.message}), 'error');
    } finally {
      this.hideLoadingState();
    }
  }

  /**
   * Apply specific module to selected text.
   */
  async applyModule(moduleId) {
    const selection = this.editor.model.document.selection;
    const range = selection.getFirstRange();
    
    let text;
    if (range && !range.isCollapsed) {
      // Get selected text
      text = this.getTextFromRange(range);
    } else {
      // Use entire document
      text = this.editor.getData();
    }
    
    if (!text) {
      this.showNotification(Drupal.t('No text selected'), 'warning');
      return;
    }
    
    this.showLoadingState(Drupal.t('Applying @module...', {'@module': this.getModuleLabel(moduleId)}));
    
    try {
      const response = await fetch(`${this.config.api_endpoint}/module/apply`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-API-Key': this.config.api_key
        },
        body: JSON.stringify({
          text: text,
          module_id: moduleId,
          options: {
            target_audience: this.config.default_audience
          }
        })
      });
      
      if (!response.ok) {
        throw new Error(`Module application failed: ${response.statusText}`);
      }
      
      const result = await response.json();
      
      // Show result and allow user to accept/reject
      this.showModuleResult(result, range);
      
    } catch (error) {
      console.error('Module error:', error);
      this.showNotification(Drupal.t('Module failed: @error', {'@error': error.message}), 'error');
    } finally {
      this.hideLoadingState();
    }
  }

  /**
   * Show improvement dialog.
   */
  showImprovementDialog(result) {
    const dialog = new View();
    dialog.setTemplate({
      tag: 'div',
      attributes: {
        class: ['improvement-dialog']
      },
      children: [
        {
          tag: 'h3',
          children: [Drupal.t('Text Improvement')]
        },
        {
          tag: 'div',
          attributes: {
            class: ['improvement-metrics']
          },
          children: [
            {
              tag: 'span',
              children: [Drupal.t('ISO improvement: @score', {'@score': result.validation.iso_improvement})]
            },
            {
              tag: 'span',
              children: [Drupal.t('LIX improvement: @score', {'@score': result.validation.lix_improvement})]
            }
          ]
        },
        {
          tag: 'div',
          attributes: {
            class: ['text-comparison']
          },
          children: [
            {
              tag: 'div',
              attributes: {
                class: ['original-text']
              },
              children: [
                {
                  tag: 'h4',
                  children: [Drupal.t('Original')]
                },
                {
                  tag: 'div',
                  children: [result.original]
                }
              ]
            },
            {
              tag: 'div',
              attributes: {
                class: ['improved-text']
              },
              children: [
                {
                  tag: 'h4',
                  children: [Drupal.t('Improved')]
                },
                {
                  tag: 'div',
                  children: [result.improved]
                }
              ]
            }
          ]
        },
        {
          tag: 'div',
          attributes: {
            class: ['dialog-actions']
          },
          children: [
            {
              tag: 'button',
              attributes: {
                class: ['btn', 'btn-primary'],
                'data-action': 'accept'
              },
              children: [Drupal.t('Accept')]
            },
            {
              tag: 'button',
              attributes: {
                class: ['btn', 'btn-secondary'],
                'data-action': 'reject'
              },
              children: [Drupal.t('Reject')]
            }
          ]
        }
      ]
    });
    
    // Show dialog
    this.showDialog(dialog);
  }

  /**
   * Get icon SVGs.
   */
  getAnalyzeIcon() {
    return '<svg viewBox="0 0 20 20"><path d="M10 2a8 8 0 100 16 8 8 0 000-16zm0 14a6 6 0 110-12 6 6 0 010 12zm0-10a1 1 0 011 1v3a1 1 0 01-2 0V7a1 1 0 011-1zm0 8a1 1 0 100-2 1 1 0 000 2z"/></svg>';
  }

  getImproveIcon() {
    return '<svg viewBox="0 0 20 20"><path d="M10 2l2.5 5 5.5.5-4 4L15 17l-5-2.5L5 17l1-5.5-4-4L7.5 7 10 2z"/></svg>';
  }

  getModulesIcon() {
    return '<svg viewBox="0 0 20 20"><path d="M4 4h4v4H4V4zm8 0h4v4h-4V4zM4 12h4v4H4v-4zm8 0h4v4h-4v-4z"/></svg>';
  }
}