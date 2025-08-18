<?php

namespace Drupal\plain_language\Plugin\CKEditor5Plugin;

use Drupal\ckeditor5\Plugin\CKEditor5PluginDefault;
use Drupal\ckeditor5\Plugin\CKEditor5PluginConfigurableInterface;
use Drupal\ckeditor5\Plugin\CKEditor5PluginConfigurableTrait;
use Drupal\Core\Form\FormStateInterface;
use Drupal\editor\EditorInterface;

/**
 * CKEditor 5 Plain Language plugin.
 *
 * @CKEditor5Plugin(
 *   id = "plain_language_plainlanguage",
 *   ckeditor5 = @CKEditor5AspectsOfCKEditor5Plugin(
 *     plugins = {"plainlanguage.PlainLanguage"}
 *   ),
 *   drupal = @DrupalAspectsOfCKEditor5Plugin(
 *     label = @Translation("Plain Language"),
 *     description = @Translation("Provides plain language analysis in CKEditor 5"),
 *     library = "plain_language/ckeditor5_plugin",
 *     elements = false,
 *     toolbar_items = {
 *       "plainLanguage": @Translation("Plain Language")
 *     }
 *   )
 * )
 */
class PlainLanguage extends CKEditor5PluginDefault implements CKEditor5PluginConfigurableInterface {

  use CKEditor5PluginConfigurableTrait;

  public function defaultConfiguration() {
    return [
      'enabled' => TRUE,
      'real_time' => FALSE,
    ];
  }

  public function buildConfigurationForm(array $form, FormStateInterface $form_state) {
    $form['enabled'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable Plain Language Analysis'),
      '#default_value' => $this->configuration['enabled'],
    ];

    $form['real_time'] = [
      '#type' => 'checkbox',
      '#title' => $this->t('Enable Real-time Analysis'),
      '#default_value' => $this->configuration['real_time'],
      '#states' => [
        'visible' => [
          ':input[name="enabled"]' => ['checked' => TRUE],
        ],
      ],
    ];

    return $form;
  }

  public function validateConfigurationForm(array &$form, FormStateInterface $form_state) {
  }

  public function submitConfigurationForm(array &$form, FormStateInterface $form_state) {
    $this->configuration['enabled'] = $form_state->getValue('enabled');
    $this->configuration['real_time'] = $form_state->getValue('real_time');
  }

}