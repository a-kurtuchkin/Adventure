# Localization inventory

Status: **draft** (Ф7A.1a, 2026-11-29).

Working inventory for the application-localization phase. It records what
exists before extraction, ordering and translation. It is not the final
translation guide; that will be `docs/localization.md` in Ф7A.5.

## Scope and method

- Parsed `app/src/main/res/values/strings.xml`.
- Scanned `app/src/main/java` for Compose UI literals, hardcoded strings,
  `contentDescription` values and diagnostic log calls.
- Scanned for Cyrillic literals in Kotlin to find strings outside resources.
- Separated app UI, log-viewer UI, diagnostic log payload and generated
  content/defaults.
- No translation, extraction or resource move was performed in this step.

## Baseline

| Metric | Value |
|---|---:|
| `<string>` resources | 586 |
| `<plurals>` resources | 9 |
| Format strings (`%...`) | 90 |
| Section/comment lines | 115 |
| `translatable=false` | 0 |
| `values-ru/` | absent |
| `values-en/` | absent |
| Duplicate-value groups | 34 |
| Strings in duplicate groups | 82 |
| `Logger.log(...)` calls | 50 across 13 files |
| Russian diagnostic calls at inventory time | 8 one-line (more in multiline calls; all normalized in 1c) |
| Log-viewer UI resources (`logs_*`) | 7 |

The current default `values/strings.xml` is Russian. There is no
`values-ru/`; the invariant “default English, Russian in `values-ru`” is
not implemented yet.

Post-Ф7A.1e snapshot (2026-11-29): 643 strings, 9 plurals, 621 translatable + 22
`translatable=false` entries. This count includes the extracted debug
panel, theme color labels, project/theme/reader state, log-viewer UI and
technical symbols/hints. Hard ordering is complete (14 sections,
alphabetical keys, technical block, plurals last). Translation is still
pending.

## Resource shape

Resources are grouped by comments and prefixes, but the order is not
strictly alphabetical and the header prefix list is incomplete. Prefixes
seen in keys that are not listed in the header include `theme`, `help`,
`subroutine`, `validation`, `item`, `initial`, `dialog`, `action`,
`icon`, `variables_header_`, `scene_picker_` and `word_`.

Current high-level groups:

| Prefix | Strings | Notes |
|---|---:|---|
| `editor_` | 107 | Largest group; contains many subareas |
| `reader_` | 75 | HUD, menus, slots, death/end, gate, reasons |
| `subroutine_` | 55 | Editor subroutines |
| `settings_` | 42 | Settings and accessibility |
| `validation_` / `theme_` / `item_` | 35 each | Validation, theme editor, list items |
| `dialog_` | 31 | Shared and specific dialogs |
| `help_` | 25 | Editor help |
| `template_` | 24 | Templates |
| `details_` | 16 | Adventure details |
| `setup_` | 16 | First-run setup |
| `stats_` | 13 | Statistics |
| `projects_` | 12 | Project list |
| `logs_` | 7 | Log viewer UI |
| `menu_` | 7 | Main menu |
| `action_` | 7 | Shared actions |
| `step_` | 6 | Step-service notification |
| `var_` / `scene_` / `variable_` | 6 / 6 / 4 | Variable kinds, picker, variables |
| `library_` / `search_` / `import_` | 4 each | Library, search, import |
| other | 7 | `app`, `icon`, `label`, `variables`, `initial` |

### Plurals

All 9 plurals are Russian-shaped (`one`, `few`, `many`, `other`):
`steps`, `word_scenes`, `word_words`, `word_choices`, `word_minutes`,
`word_parameters`, `word_effects`, `word_variables`, `word_tags`.

The helper is gone after Ф7A.1f; call sites use
`resources.getQuantityString(...)`. English uses `one`/`other`, Russian
uses `one`/`few`/`many`/`other`.

### Duplicate values

There are 34 duplicate-value groups (82 strings). Examples:

- delete action: `projects_delete`, `projects_delete_confirm`,
  `details_delete_confirm`, `reader_slots_delete`, `dialog_delete`,
  `theme_delete_confirm`;
- save action: `editor_exit_dialog_save`, `dialog_save`, `theme_save`;
- loading: `stats_loading`, `logs_loading`, `library_loading`;
- loading the adventure/read action: `editor_load`, `reader_slots_load`;
- menu/settings titles: `menu_settings`/`settings_title`,
  `menu_projects`/`projects_title`;
- untitled placeholders: `variable_untitled`, `initial_state_untitled`,
  `subroutine_param_untitled`;
- no-text placeholders: `item_editor_choice_no_text`,
  `editor_template_picker_no_text`.

These are candidates for reuse, but not automatic merges: identical
Russian text can diverge in English or need different grammar/context.

## Hardcoded and out-of-resource strings

### Compose/debug UI

| File | Lines | Surface | Classification |
|---|---|---|---|
| `ui/reader/DebugPanelScreen.kt` | 86, 101, 106, 108, 124, 127, 129, 136, 154, 245, 248, 267, 285, 287, 295, 309, 318, 324, 346, 358, 369, 374, 391, 397, 404, 415, 420, 436, 441, 450, 455, 468, 469, 472, 477 | Debug panel labels, buttons, dialogs | Author-facing; translate. 35 literal occurrences, 28 unique (27 text + `×` glyph) |
| `ui/settings/SettingsScreen.kt` | 543 | Dropdown glyph | Icon; likely non-translatable |
| `ui/editor/EditorSceneItem.kt` | 198, 202 | Refresh/play glyphs | Icon; likely non-translatable |
| `data/theme/AdventureTheme.kt` | 234–239 | Theme preview labels | Preview/debug; verify runtime visibility |

### Generated content/defaults

| File | Lines | Surface | Classification |
|---|---|---|---|
| `projects/SafProjectRepository.kt` | 32, 40, 64, 77, 80 | Default new-project title, chapter title, copy suffix | User-visible generated content |
| `ui/editor/AdventureEditorViewModel.kt` | 1031, 1274 | Default chapter title | User-visible generated content |
| `utils/FontManager.kt` | 158 | Legacy default-font alias | Not UI; keep as compatibility token |
| `utils/FontSettings.kt` | 144, 171 | Legacy default-font alias | Not UI; keep as compatibility token |

### Log viewer and diagnostics

- Log viewer UI resources: `logs_copy`, `logs_loading`, `logs_empty`,
  `logs_copied`, `logs_clear_title`, `logs_clear_message`, `logs_cleared`.
  These are user-facing UI and must be translated.
- `Logger.getLogContent` returned four user-visible state/error texts
  (`utils/Logger.kt`). These were UI strings, not payload; moved to
  resources in 1c.
- Diagnostic payload: 50 `Logger.log(...)` calls. At inventory time eight
  one-line calls and additional multiline calls contained Russian text;
  all Russian diagnostic payloads were normalized to English in 1c. They
  remain payload, not resources.
- `LogViewerScreen.kt:161` uses a technical clipboard label; not UI copy.

### Technical/placeholder literals

| File | Lines | Literal type |
|---|---|---|
| `ui/editor/SubroutinesScreen.kt` | 677, 685 | `min`/`max` parameter placeholders |
| `ui/editor/TemplateEditDialog.kt` | 101, 137, 147, 346, 354 | Template example IDs/conditions and `min`/`max` |
| `ui/editor/ThemeEditorScreen.kt` | 411 | Color format hint (`#RRGGBB`) |
| `ui/editor/VariablesSection.kt` | 190, 198 | `min`/`max` parameter placeholders |
| `ui/editor/StoryStatsScreen.kt` | 191 | Empty spacer text |
| `ui/editor/SubroutineCallDialog.kt` | 118, 134 | Dynamic labels built from names + existing `*_kind_*` resources |

In Ф7A.1c these were extracted as `translatable=false`: `symbol_delete`,
`settings_dropdown_symbol`, `editor_rebuild_symbol`,
`editor_preview_symbol`, `theme_color_hex_hint`,
`editor_param_min_hint`, `editor_param_max_hint`,
`editor_condition_example_use_item` and
`editor_condition_example_item_positive`.

The debug panel is **author-facing**, not developer-only: its 27 unique
text strings are translated. The two `×` occurrences are a glyph, not
text.

### Exception/error strings that may surface

`data/SaveSlot.kt`, `utils/ProgressStore.kt`, `utils/SlotManager.kt`,
`utils/SlotStore.kt` and `utils/QuestStorage.kt` contain Cyrillic
exception messages. Some may be shown through reader error dialogs.
They need review in Ф7A.1b/1c: user-visible error → resource; internal
diagnostic → English technical exception.

## Ordering observations for Ф7A.1d

- The file is grouped by comments, but section order and key order are
  not standardized.
- Shared strings sit between feature groups; `action`, `dialog`, `label`,
  `icon`, `item` and `word` sections need a fixed position.
- Some groups (`theme`, `help`, `subroutine`, `validation`) are not
  represented in the header prefix list.
- Keys inside sections are not consistently alphabetical; for example,
  `menu_statistics` precedes `menu_create`.
- Plurals are at the end, which is a useful fixed convention.
- A deterministic sectioned order (fixed section sequence + alphabetical
  keys inside each section) is recommended over global alphabetical
  order, because translation review needs semantic grouping.

## Ф7A.1b decision: `translatable=false`

Approved list. No attributes have been applied yet; they will be added
during extraction/ordering. `translatable=false` means the string has no
locale variants and always uses the default value.

| ID | Reason |
|---|---|
| `app_name` | Product/brand name “Adventure” |
| `action_global_menu_symbol` | Glyph, not text |
| `icon_plus` | Glyph, not text |
| `reader_hud_health_fmt` | Emoji + number only |
| `reader_hud_inventory_fmt` | Emoji + number only |
| `reader_hud_journal_fmt` | Emoji + number only |
| `theme_contrast_badge_pass` | Technical badge `AA` |
| `theme_contrast_badge_fail` | Technical badge `!` |
| `theme_contrast_pass` | Technical label `AA` |
| `theme_contrast_ratio_fmt` | Format-only ratio/status composition |
| `editor_scene_id_label_fmt` | Technical `ID: %1$s` label |
| `template_next_scene_resolved_fmt` | Format-only `%1$s (%2$s)` |
| `editor_template_args_label_fmt` | Format-only `%1$s (%2$s)` |

Keep translatable:

- all `logs_*` UI and `Logger.getLogContent` state/error texts;
- all 27 unique text strings in the author-facing debug panel;
- user-visible generated titles and copy suffixes;
- reader/editor/settings/dialog/accessibility strings;
- `reader_hud_*_desc`, `theme_contrast_fail`, all `var_kind_*`;
- error messages that can reach a user-facing dialog.

Technical literals that are not resources yet (debug-panel `×`, min/max
placeholders, example IDs, `#RRGGBB`) are not part of this list; handle
them in Ф7A.1c when deciding whether to extract or leave inline.

## Appendix A. Full string-key list

Keys are grouped by prefix; values are intentionally not copied here.

```text
action_menu, action_global_menu, action_global_menu_symbol, action_back, action_undo, action_redo, action_debug
app_name
details_header, details_loading, details_error, details_retry, details_read, details_restart, details_load_slot, details_delete, details_restart_title, details_restart_message, details_restart_confirm, details_delete_title, details_delete_message, details_delete_confirm, details_delete_error, details_meta_fmt
dialog_close, dialog_save, dialog_cancel, dialog_delete, dialog_apply, dialog_ok, dialog_yes, dialog_clear, dialog_restore, dialog_create, dialog_done, dialog_replace, dialog_declare, dialog_later, dialog_chapter_steps_title, dialog_chapter_steps_average_hint, dialog_chapter_steps_preset_500, dialog_chapter_steps_preset_1000, dialog_chapter_steps_preset_4000, dialog_chapter_steps_preset_8000, dialog_chapter_steps_custom_label, dialog_chapter_steps_custom_hint, dialog_chapter_steps_repeatable, dialog_chapter_steps_repeatable_hint, dialog_edit_meta_title_hint, dialog_edit_meta_author_hint, dialog_edit_meta_description_hint, dialog_edit_choice_tags_add_effect, dialog_story_stats_chapters_section, dialog_story_stats_lengths_section, dialog_new_scene_id_note
editor_title_untitled, editor_add_scene, editor_no_scenes_hint, editor_no_scenes_save_hint, editor_scene_search_placeholder, editor_scene_search_nothing, editor_scene_search_more_fmt, editor_incoming_scenes_fmt, editor_incoming_scenes_none, editor_incoming_scenes_title, editor_incoming_scenes_empty, editor_scene_text_expand, editor_scene_text_fullscreen_title, editor_load, editor_edit_meta, editor_validate, editor_actions, editor_actions_scene, editor_actions_adventure, editor_actions_check, editor_templates_button, editor_draft_saving, editor_draft_saved, editor_file_saved, editor_file_save_action, editor_exit_dialog_title, editor_exit_dialog_message, editor_exit_dialog_save, editor_exit_dialog_exit, editor_toast_loaded, editor_toast_load_error, editor_toast_add_scene_first, editor_toast_folder_not_selected, editor_toast_updated, editor_toast_saved, editor_toast_save_error, editor_toast_title_first, editor_toast_id_generate_failed, editor_toast_scene_not_found, editor_toast_steps_integer_positive, editor_toast_id_matches, editor_dialog_edit_meta_title, editor_dialog_restore_draft_title, editor_dialog_types_missing_title, editor_dialog_types_missing_message, editor_dialog_health_title, editor_dialog_health_no_issues_message, editor_dialog_stats_title, editor_draft_restore_message_fmt, editor_scene_delete_title, editor_scene_delete_message_fmt, editor_scene_replace_death_title, editor_scene_replace_death_message_fmt, editor_choice_delete_title, editor_choice_delete_message_fmt, editor_choice_effects_title, editor_choice_effects_info, editor_choice_effects_empty, editor_steps_gate_title, editor_new_scene_title, editor_rebuild_id_title, editor_rebuild_id_confirm, editor_rebuild_id_message_fmt, editor_scene_id_label_fmt, editor_scene_id_label_will_generate, editor_scene_id_label_enter_title, editor_steps_display_unset, editor_steps_display_fmt, editor_steps_display_repeatable_suffix, editor_steps_time_minutes_fmt, editor_steps_time_hours_fmt, editor_steps_time_hours_minutes_fmt, editor_choices_count_none, editor_new_scene_default_title_fmt, editor_tag_category_health, editor_tag_category_item, editor_tag_category_journal, editor_search_more_fmt, editor_stats_scenes_fmt, editor_stats_words_fmt, editor_stats_choices_fmt, editor_stats_chapters_fmt, editor_stats_reading_fmt, editor_stats_reading_less_than_minute, editor_stats_avg_fmt, editor_stats_longest_fmt, editor_stats_shortest_fmt, editor_chapter_title_fmt, editor_chapter_details_fmt, editor_chapter_last, editor_chapter_next_steps_fmt, editor_chapter_no_gate, editor_add_from_template, editor_template_no_templates_toast, editor_template_pick_title, editor_template_picker_empty, editor_template_picker_no_text, editor_template_args_title_fmt, editor_template_args_label_fmt, editor_template_args_hint_item_count, editor_template_args_hint_bool, editor_template_args_hint_integer, editor_template_args_hint_default, editor_template_apply_failed, editor_toast_template_applied, editor_subroutines_button, editor_help_button
help_title, help_intro_title, help_intro_body, help_scenes_title, help_scenes_body, help_variables_title, help_variables_body, help_templates_title, help_templates_body, help_merge_title, help_merge_body, help_subroutines_title, help_subroutines_intro, help_subroutines_when_title, help_subroutines_when_body, help_subroutines_how_title, help_subroutines_how_body, help_subroutines_example_title, help_subroutines_example_body, help_subroutines_limits_title, help_subroutines_limits_body, help_subroutines_errors_title, help_subroutines_errors_body, help_tip_title, help_tip_body
icon_plus
import_toast_folder_not_selected, import_toast_success_fmt, import_toast_create_failed, import_toast_error_fmt
initial_state_delete_title, initial_state_delete_message_fmt, initial_state_untitled
item_editor_scene_title_hint, item_editor_scene_chapter_end_badge, item_editor_scene_death_badge, item_editor_scene_text_hint, item_editor_scene_add_tag, item_editor_scene_settings_toggle, item_editor_scene_chapter_end, item_editor_scene_scene_gate, item_editor_scene_merge, item_editor_scene_merge_badge, item_editor_scene_merge_hint, item_editor_scene_merge_sources, item_editor_scene_merge_none, item_editor_scene_merge_add, item_editor_scene_ending, item_editor_scene_death_scene, item_editor_scene_death_options_label, item_editor_scene_death_allow_step_back, item_editor_scene_death_allow_chapter_restart, item_editor_scene_death_allow_adventure_restart, item_editor_scene_add_choice, item_editor_choice_no_text, item_editor_choice_text_hint, item_editor_choice_next_scene_label, item_editor_choice_condition_hint, item_editor_choice_visibility_hint, item_editor_tag_name_hint, item_editor_tag_value_hint, item_editor_tag_display_name_hint, item_initial_state_title, item_initial_state_description, item_initial_state_add_tag, item_empty_template_hint_text, item_load_adventure_title, item_editor_choice_template_label
label_without_title, label_empty
library_title, library_toast_folder_not_selected, library_toast_folder_access_error_fmt, library_loading
logs_copy, logs_loading, logs_empty, logs_copied, logs_clear_title, logs_clear_message, logs_cleared
menu_library, menu_statistics, menu_statistics_steps, menu_create, menu_projects, menu_reader_continue, menu_settings
projects_title, projects_create, projects_create_error, projects_duplicate, projects_duplicate_error, projects_delete, projects_delete_error, projects_delete_title, projects_delete_message, projects_delete_confirm, projects_empty, projects_loading
reader_hud_health_fmt, reader_hud_inventory_fmt, reader_hud_journal_fmt, reader_hud_health_desc, reader_hud_inventory_desc, reader_hud_journal_desc, reader_health_dialog_title, reader_inventory_dialog_title, reader_journal_dialog_title, reader_menu_title, reader_menu_main_menu, reader_menu_slots, reader_menu_step_back, reader_menu_restart, reader_menu_warnings_fmt, reader_slots_title, reader_slots_create, reader_slots_empty, reader_slots_load, reader_slots_delete, reader_slots_retry, reader_slots_default_name_fmt, reader_slots_updated_fmt, reader_slots_limit_fmt, reader_slots_create_title, reader_slots_name_hint, reader_slots_load_title, reader_slots_load_message, reader_slots_delete_title, reader_slots_delete_message_fmt, reader_restart_dialog_title, reader_restart_dialog_message, reader_restart_dialog_positive, reader_perm_no_notifications, reader_perm_no_activity_recognition, reader_error_no_adventure_data, reader_error_parse_fmt, reader_error_compile_fmt, reader_error_launch_fmt, reader_end_text_full, reader_end_text_preview, reader_end_button_restart_preview, reader_end_button_restart, reader_death_button_step_back, reader_death_button_chapter_restart, reader_death_button_restart_preview, reader_death_button_restart, reader_default_death_text, reader_gate_waiting, reader_gate_health_connect_hint, reader_gate_progress_fmt, reader_warning_dialog_title, reader_warning_dialog_intro_fmt, reader_warning_dialog_prompt, reader_warning_dialog_continue, reader_warning_dialog_exit, reader_broken_dialog_title, reader_broken_dialog_intro_fmt, reader_type_errors_dialog_intro_fmt, reader_parse_error_dialog_intro_fmt, reader_compile_error_dialog_intro_fmt, reader_no_data_dialog_intro, reader_progress_error_title, reader_progress_error_intro, reader_dialog_more_fmt, reader_preview_back, reader_choice_disabled, reader_choice_disabled_reason_fmt, reader_choice_gate_reason, reader_choice_reason_need_fmt, reader_choice_reason_compare_fmt, reader_choice_reason_range_fmt, reader_choice_reason_literal, reader_choice_reason_not, reader_choice_reason_or
scene_picker_title, scene_picker_nothing_found, scene_picker_query_hint, scene_no_id, scene_picker_self_row_label, scene_picker_start_typing
search_detail_title, search_detail_text, search_detail_choice_fmt, search_detail_tag
settings_title, settings_logging, settings_open_logs, settings_health_connect, settings_accessibility_title, settings_high_contrast, settings_reduce_motion, settings_fonts_title, settings_font_reader_label, settings_font_interface_label, settings_font_editor_label, settings_font_size_reset, settings_font_size_content_description_fmt, settings_font_sample_reader, settings_font_sample_interface, settings_font_sample_editor, settings_add_font, settings_font_added_fmt, settings_hc_enabled, settings_hc_permission_denied, settings_logging_enabled, settings_logging_disabled, settings_hc_unavailable_device, settings_hc_status_off, settings_hc_status_active, settings_hc_status_unavailable, settings_theme_title, settings_theme_system, settings_theme_light, settings_theme_dark, settings_app_theme_title, settings_reader_theme_title, settings_reader_theme_same, settings_reader_mode_title, settings_reader_mode_author, settings_reader_mode_adaptive, settings_reader_mode_override, settings_permissions_title, settings_enable_notifications, settings_enable_activity, settings_manage_notifications, settings_manage_activity
setup_welcome, setup_instruction, setup_select_folder, setup_toast_notifications_disabled, setup_toast_activity_denied, setup_toast_folder_selected, setup_toast_choose_folder, setup_toast_error_fmt, setup_notifications_title, setup_notifications_explanation, setup_notifications_button, setup_activity_title, setup_activity_explanation, setup_activity_button, setup_skip_for_now, setup_skip_button
stats_title, stats_total, stats_today, stats_last_7_days, stats_last_30_days, stats_last_14_days_title, stats_rank_title, stats_rank_beginner, stats_rank_progress, stats_rank_achieved, stats_no_data, stats_no_permission, stats_loading
step_service_notification_title, step_service_channel_name, step_service_sensor_unavailable, step_service_waiting_for_sensor, step_service_tracking_active, step_service_today_steps_fmt
subroutine_list_title, subroutine_add, subroutine_duplicate, subroutine_untitled, subroutine_empty_hint, subroutine_summary_fmt, subroutine_delete_title, subroutine_delete_message_fmt, subroutine_editor_title, subroutine_editor_title_new, subroutine_id_label, subroutine_id_hint, subroutine_local_scope_hint, subroutine_inputs_title, subroutine_outputs_title, subroutine_add_param, subroutine_no_params, subroutine_steps_title, subroutine_add_step, subroutine_step_title_fmt, subroutine_step_condition_hint, subroutine_body_scope_fmt, subroutine_body_scope_empty, subroutine_param_untitled, subroutine_param_kind_input, subroutine_param_kind_output, subroutine_param_delete_title, subroutine_param_delete_message_fmt, subroutine_step_delete_title, subroutine_step_delete_message_fmt, subroutine_step_effects_title, subroutine_step_effects_info, subroutine_step_effects_fmt, subroutine_step_effects_button, subroutine_step_call_title, subroutine_step_call_fmt, subroutine_step_no_call, subroutine_step_call_button, subroutine_choice_label, subroutine_call_dialog_choice_title, subroutine_call_no_subroutines, subroutine_call_pick, subroutine_call_inputs, subroutine_call_outputs, subroutine_call_not_selected, subroutine_call_discard, subroutine_call_remove, subroutine_call_no_scope, subroutine_call_no_targets, subroutine_call_no_parameters, subroutine_call_choice_availability_hint, subroutine_unsaved_title, subroutine_unsaved_message_fmt, subroutine_unsaved_no_id, subroutine_unsaved_discard
template_list_title, template_add, template_delete_title, template_delete_message_fmt, template_edit_title, template_new_title, template_id_hint_default, template_id_hint_invalid, template_next_scene_unset, template_next_scene_self, template_next_scene_resolved_fmt, template_next_scene_missing_fmt, template_saved_toast, template_no_id, template_edit_id_label, template_edit_text_label, template_edit_text_hint, template_edit_text_desc, template_edit_visibility_label, template_edit_availability_label, template_edit_next_scene_label, template_edit_params_label, template_edit_add_param, template_edit_effects_label
theme_editor_title, theme_loading, theme_error, theme_name, theme_preset, theme_light, theme_dark, theme_font, theme_scale_fmt, theme_save, theme_preview, theme_saved, theme_deleted, theme_delete, theme_delete_title, theme_delete_message, theme_delete_confirm, theme_contrast_title, theme_contrast_light, theme_contrast_dark, theme_contrast_badge_pass, theme_contrast_badge_fail, theme_contrast_pass, theme_contrast_fail, theme_contrast_ratio_fmt, theme_contrast_hc_note, theme_contrast_role_text, theme_contrast_role_choice, theme_contrast_role_hud, theme_contrast_role_primary, theme_contrast_role_primary_container, theme_contrast_role_surface, theme_contrast_role_surface_variant, theme_contrast_role_error, theme_contrast_role_error_container
validation_title_condition_parse_error, validation_title_types_not_declared, validation_desc_types_not_declared, validation_title_unknown_variable, validation_title_has_on_non_bool, validation_title_set_flag_on_non_bool, validation_title_remove_flag_on_non_bool, validation_title_modify_stat_on_non_numeric, validation_title_compare_on_non_numeric, validation_title_in_range_on_non_numeric, validation_title_initial_flag_on_non_bool, validation_title_initial_stat_on_non_numeric, validation_title_duplicate_scene_id, validation_title_missing_start_scene, validation_title_missing_next_scene, validation_title_unreachable_scene, validation_title_removing_unestablished_item, validation_title_death_scene_without_health, validation_title_condition_on_unestablished_flag, validation_title_death_without_death_scene, validation_title_dead_end, validation_title_ending_scene_with_choices, validation_title_unreachable_invariant, validation_title_dead_condition, validation_title_merge_no_incoming, validation_title_merge_source_not_linked, validation_title_merge_source_unreachable, validation_title_subroutine_signature, validation_title_duplicate_subroutine_id, validation_title_missing_subroutine, validation_title_invalid_subroutine_call, validation_title_subroutine_cycle, validation_summary_errors_fmt, validation_summary_warnings_fmt, validation_title_missing_merge_source
var_kind_bool, var_kind_integer, var_kind_int_min, var_kind_int_range, var_kind_item_count, var_kind_item_list
variable_delete_title, variable_delete_message_fmt, variable_untitled, variable_name_hint
variables_header_title, variables_header_description, variables_header_add
```

## Appendix B. Plurals

```text
steps
word_scenes
word_words
word_choices
word_minutes
word_parameters
word_effects
word_variables
word_tags
```
