package com.nuvio.tv.core.server

import android.content.Context
import android.content.res.Configuration
import com.nuvio.tv.R
import java.util.Locale

object AddonWebPage {

    fun getHtml(
        baseContext: Context,
        webConfigMode: AddonWebConfigMode = AddonWebConfigMode.FULL
    ): String {
        val tag = baseContext.getSharedPreferences("app_locale", Context.MODE_PRIVATE)
            .getString("locale_tag", null)
        val context = if (!tag.isNullOrEmpty()) {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            baseContext.createConfigurationContext(config)
        } else baseContext
        val isCollectionsOnly = webConfigMode == AddonWebConfigMode.COLLECTIONS_ONLY
        val pageTitle = if (isCollectionsOnly) {
            context.getString(R.string.web_manage_collections_title)
        } else {
            context.getString(R.string.web_manage_addons_title)
        }
        val pageSubtitle = when {
            isCollectionsOnly -> context.getString(R.string.web_manage_collections_subtitle)
            webConfigMode == AddonWebConfigMode.ADDONS_ONLY -> {
                context.getString(R.string.web_manage_addons_only_subtitle)
            }
            else -> context.getString(R.string.web_manage_addons_subtitle)
        }
        val successStatusMessage = if (isCollectionsOnly) {
            context.getString(R.string.web_status_msg_collections_updated)
        } else {
            context.getString(R.string.web_status_msg_addon_updated)
        }
        val allowAddonManagement = webConfigMode.allowAddonManagement
        val allowCatalogManagement = webConfigMode.allowCatalogManagement
        val allowCollectionManagement = webConfigMode.allowCollectionManagement
        val defaultTab = when {
            allowAddonManagement -> "addons"
            allowCatalogManagement -> "catalogs"
            allowCollectionManagement -> "collections"
            else -> "addons"
        }
        val tabButtons = listOfNotNull(
            if (allowAddonManagement) {
                """    <button class="tab${if (defaultTab == "addons") " active" else ""}" type="button" onclick="switchTab('addons')">${context.getString(R.string.web_tab_addons)}</button>"""
            } else {
                null
            },
            if (allowCatalogManagement) {
                """    <button class="tab${if (defaultTab == "catalogs") " active" else ""}" type="button" onclick="switchTab('catalogs')">${context.getString(R.string.web_tab_home_layout)}</button>"""
            } else {
                null
            },
            if (allowCollectionManagement) {
                """    <button class="tab${if (defaultTab == "collections") " active" else ""}" type="button" onclick="switchTab('collections')">${context.getString(R.string.web_tab_collections)}</button>"""
            } else {
                null
            }
        ).joinToString("\n")
        val availableTabsJs = listOfNotNull(
            if (allowAddonManagement) "'addons'" else null,
            if (allowCatalogManagement) "'catalogs'" else null,
            if (allowCollectionManagement) "'collections'" else null
        ).joinToString(prefix = "[", postfix = "]")
        val tabsHtml = """
  <div class="tabs">
${tabButtons}
  </div>
"""
        val addonsTabHtml = if (allowAddonManagement) {
            """
  <div class="tab-content active" id="tab-addons">
    <div class="add-section">
      <label>${context.getString(R.string.web_add_addon_url)}</label>
      <div class="add-row">
        <input type="url" id="addonUrl" placeholder="${context.getString(R.string.web_placeholder_url)}" autocomplete="off" autocapitalize="off" spellcheck="false">
        <button class="btn" id="addBtn" onclick="addAddon()">${context.getString(R.string.web_btn_add)}</button>
      </div>
      <div class="add-error" id="addError"></div>
      <div class="tracking-consent" id="trackingConsent">
        <div class="tracking-consent-title">${context.getString(R.string.addon_tracking_consent_title)}</div>
        <div class="tracking-consent-body" id="trackingConsentBody"></div>
        <label class="tracking-consent-check">
          <input type="checkbox" id="trackingConsentCheck" onchange="updateTrackingConsentButton()">
          <span>${context.getString(R.string.addon_tracking_consent_checkbox)}</span>
        </label>
        <div class="tracking-consent-actions">
          <button class="btn" onclick="cancelTrackingConsent()">${context.getString(R.string.addon_tracking_consent_cancel)}</button>
          <button class="btn" id="trackingConsentInstall" onclick="confirmTrackingConsent()" disabled>${context.getString(R.string.addon_tracking_consent_install)}</button>
        </div>
      </div>
    </div>

    <div class="section-label">${context.getString(R.string.web_installed_addons)}</div>
    <ul class="addon-list" id="addonList"></ul>
    <div class="empty-state" id="emptyState">${context.getString(R.string.web_no_addons)}</div>
  </div>
"""
        } else {
            ""
        }
        val catalogsTabHtml = if (allowCatalogManagement) {
            """
  <div class="tab-content" id="tab-catalogs">
    <div class="section-block">
      <div class="section-label">${context.getString(R.string.web_home_catalogs)}</div>
      <div id="followAddonsToggle" class="addon-item" style="border-top:none;padding:0.75rem 0">
        <div class="catalog-info">
          <div class="catalog-name">${context.getString(R.string.catalog_order_follow_addons)}</div>
          <div class="catalog-meta">${context.getString(R.string.catalog_order_follow_addons_desc)}</div>
        </div>
        <label class="toggle-switch">
          <input type="checkbox" id="followAddonsCheckbox" onchange="toggleFollowAddonsOrder()">
          <span class="toggle-track"></span>
          <span class="toggle-thumb"></span>
        </label>
      </div>
      <div class="add-section" style="display:flex;gap:0.5rem">
        <button class="btn" onclick="enableAllCatalogs()" style="flex:1">${context.getString(R.string.web_btn_enable_all)}</button>
        <button class="btn" onclick="disableAllCatalogs()" style="flex:1">${context.getString(R.string.web_btn_disable_all)}</button>
      </div>
      <ul class="addon-list" id="catalogList"></ul>
      <div class="empty-state" id="catalogEmptyState">${context.getString(R.string.web_no_catalogs)}</div>
    </div>
  </div>
"""
        } else {
            ""
        }
        val collectionsTabHtml = if (allowCollectionManagement) {
            """
  <div class="tab-content${if (defaultTab == "collections") " active" else ""}" id="tab-collections">
    <div class="section-block">
      <div class="section-label">${context.getString(R.string.web_tab_collections)}</div>
      <div class="add-section" style="display:flex;gap:0.5rem">
        <button class="btn" onclick="enableAllCollections()" style="flex:1">${context.getString(R.string.web_btn_show_all)}</button>
        <button class="btn" onclick="disableAllCollections()" style="flex:1">${context.getString(R.string.web_btn_hide_all)}</button>
      </div>
      <div class="add-section" style="display:flex;gap:0.5rem">
        <button class="btn" onclick="addCollection()" style="flex:1">${context.getString(R.string.web_btn_new_collection)}</button>
        <button class="btn" onclick="exportCollections()" style="flex:1">${context.getString(R.string.web_btn_export)}</button>
        <button class="btn" onclick="showImportModal()" style="flex:1">${context.getString(R.string.web_btn_import)}</button>
      </div>
      <div id="collectionsList"></div>
      <div class="empty-state" id="collectionsEmptyState">${context.getString(R.string.web_no_collections)}</div>
    </div>
  </div>
"""
        } else {
            ""
        }
        val page = AddonWebPageValues(
            context, successStatusMessage, allowAddonManagement, allowCatalogManagement,
            allowCollectionManagement, defaultTab, availableTabsJs
        )
        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
<title>${context.getString(R.string.app_name)} - $pageTitle</title>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700;800;900&display=swap" rel="stylesheet">
<style>
$ADDON_PAGE_STYLE
$COLLECTION_EDITOR_STYLE
</style>
</head>
<body>
<div class="page">
  <div class="header">
    <img src="/logo.png" alt="NuvioTV" class="header-logo">
    <p>$pageSubtitle</p>
  </div>

  $tabsHtml

  $addonsTabHtml

  $catalogsTabHtml

  $collectionsTabHtml

  <div class="import-overlay" id="importOverlay">
    <div class="import-modal">
      <div style="font-size:1.1rem;font-weight:700;margin-bottom:1rem">${context.getString(R.string.web_import_collections_title)}</div>
      <div style="display:flex;gap:0.5rem;margin-bottom:1rem">
        <button class="btn import-tab-btn active" onclick="switchImportTab('paste')">${context.getString(R.string.web_import_tab_paste)}</button>
        <button class="btn import-tab-btn" onclick="switchImportTab('file')">${context.getString(R.string.web_import_tab_file)}</button>
        <button class="btn import-tab-btn" onclick="switchImportTab('url')">${context.getString(R.string.web_import_tab_url)}</button>
	      </div>
	      <div id="import-tab-paste" class="import-tab active">
	        <textarea id="importJsonInput" placeholder="${context.getString(R.string.web_import_paste_placeholder)}" style="width:100%;min-height:120px;background:rgba(255,255,255,0.05);border:1px solid rgba(255,255,255,0.12);border-radius:8px;padding:0.75rem;color:#fff;font-family:monospace;font-size:0.8rem;resize:vertical"></textarea>
	      </div>
	      <div id="import-tab-file" class="import-tab">
	        <label style="display:block;text-align:center;padding:2rem;border:2px dashed rgba(255,255,255,0.15);border-radius:12px;cursor:pointer;color:rgba(255,255,255,0.4);font-size:0.85rem;transition:border-color 0.2s" id="fileDropLabel">
	          <input type="file" id="importFileInput" accept=".json,application/json" style="display:none" onchange="onFileSelected(this)">
	          ${context.getString(R.string.web_import_file_select)}
	          <div id="fileSelectedName" style="color:#fff;font-weight:600;margin-top:0.5rem;display:none"></div>
	        </label>
	      </div>
	      <div id="import-tab-url" class="import-tab">
	        <input type="url" id="importUrlInput" placeholder="${context.getString(R.string.collections_import_url_placeholder)}" style="width:100%;background:transparent;border:1px solid rgba(255,255,255,0.12);border-radius:100px;padding:0.875rem 1.25rem;color:#fff;font-family:inherit;font-size:0.9rem">
      </div>
      <div id="importError" style="color:rgba(207,102,121,0.9);font-size:0.8rem;margin-top:0.5rem;display:none"></div>
	      <div id="importSuccess" style="color:rgba(130,200,130,0.9);font-size:0.8rem;margin-top:0.5rem;display:none"></div>
	      <div style="display:flex;gap:0.75rem;margin-top:1rem">
	        <button class="btn" onclick="dismissImportModal()" style="flex:1">${context.getString(R.string.collections_cancel)}</button>
	        <button class="btn" onclick="doImport()" style="flex:1" id="importBtn">${context.getString(R.string.web_btn_import)}</button>
	      </div>
    </div>
  </div>

  <button class="btn btn-save" id="saveBtn" onclick="saveChanges()">${context.getString(R.string.web_btn_save)}</button>
</div>

<div class="status-overlay" id="statusOverlay">
  <div class="status-content" id="statusContent"></div>
</div>

<div class="connection-bar" id="connectionBar">${context.getString(R.string.web_connection_lost)}</div>

<script>
${page.stateScript()}

${page.saveScript()}

${page.collectionEditScript()}

${page.collectionListScript()}
</script>
</body>
</html>
""".trimIndent()
    }
}

/** The values [AddonWebPage]'s script fills in, under the names it uses. */
internal class AddonWebPageValues(
    val context: Context,
    val successStatusMessage: String,
    val allowAddonManagement: Boolean,
    val allowCatalogManagement: Boolean,
    val allowCollectionManagement: Boolean,
    val defaultTab: String,
    val availableTabsJs: String
) {
    fun jsString(resId: Int): String = context.getString(resId)
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "\\n")
}
