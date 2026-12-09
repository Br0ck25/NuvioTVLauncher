package com.nuvio.tv.core.server

import com.nuvio.tv.R

/** The add-on page's script: adding and removing add-ons, saving and its status, text helpers. Part of [AddonWebPage], used exactly as written. */
internal fun AddonWebPageValues.saveScript(): String = """async function addAddon() {
  if (!allowAddonManagement) return;
  const input = document.getElementById('addonUrl');
  const errorEl = document.getElementById('addError');
  let url = input.value.trim();
  if (!url) return;

  if (url.startsWith('stremio://')) {
    url = url.replace(/^stremio:\/\//, 'https://');
  }
  if (!url.startsWith('http://') && !url.startsWith('https://')) {
    url = 'https://' + url;
  }
  if (url.endsWith('/manifest.json')) {
    url = url.replace(/\/manifest\.json$/, '');
  }
  url = url.replace(/\/+$/, '');

  if (addons.some(function(a) { return a.url === url; })) {
    errorEl.textContent = '${context.getString(R.string.web_error_addon_exists).replace("'", "\\'")}';
    errorEl.style.display = 'block';
    setTimeout(function() { errorEl.style.display = 'none'; }, 3000);
    return;
  }

  errorEl.style.display = 'none';
  var addBtn = document.getElementById('addBtn');
  addBtn.disabled = true;
  var manifest = null;
  try {
    var manifestRes = await fetchWithTimeout(manifestUrlFor(url), {}, 8000);
    if (manifestRes.ok) manifest = await manifestRes.json();
  } catch (e) {
    manifest = null;
  }
  addBtn.disabled = false;
  var name = (manifest && manifest.name) || url;
  if (isTrackingManifest(manifest)) {
    showTrackingConsent({ url: url, name: name });
    return;
  }
  addons.push({ url: url, name: name, description: null, isNew: true });
  input.value = '';
  renderAddons();
}

var pendingTrackingAddon = null;

function manifestUrlFor(url) {
  var queryStart = url.indexOf('?');
  if (queryStart < 0) return url + '/manifest.json';
  return url.substring(0, queryStart).replace(/\/+$/, '') + '/manifest.json' + url.substring(queryStart);
}

function isTrackingManifest(manifest) {
  if (!manifest || !Array.isArray(manifest.resources)) return false;
  return manifest.resources.some(function(resource) {
    var name = typeof resource === 'string' ? resource : (resource && resource.name);
    return name === 'player' || name === 'library';
  });
}

function showTrackingConsent(addon) {
  pendingTrackingAddon = addon;
  document.getElementById('trackingConsentBody').textContent = i18n.trackingConsentBody.replace('%1${'$'}s', addon.name);
  document.getElementById('trackingConsentCheck').checked = false;
  updateTrackingConsentButton();
  document.getElementById('trackingConsent').style.display = 'block';
}

function updateTrackingConsentButton() {
  document.getElementById('trackingConsentInstall').disabled = !document.getElementById('trackingConsentCheck').checked;
}

function cancelTrackingConsent() {
  pendingTrackingAddon = null;
  document.getElementById('trackingConsent').style.display = 'none';
}

function confirmTrackingConsent() {
  if (!pendingTrackingAddon || !document.getElementById('trackingConsentCheck').checked) return;
  var addon = pendingTrackingAddon;
  pendingTrackingAddon = null;
  document.getElementById('trackingConsent').style.display = 'none';
  if (!addons.some(function(a) { return a.url === addon.url; })) {
    addons.push({ url: addon.url, name: addon.name, description: null, isNew: true, trackingConsent: true });
  }
  document.getElementById('addonUrl').value = '';
  renderAddons();
}

function removeAddon(index) {
  if (!allowAddonManagement) return;
  addons.splice(index, 1);
  renderAddons();
}

async function saveChanges() {
  var saveBtn = document.getElementById('saveBtn');
  saveBtn.disabled = true;

  var urls = addons.map(function(a) { return a.url; });
  var catalogOrderKeys = catalogs.map(function(c) { return c.key; });
  var disabledCatalogKeys = catalogs
    .filter(function(c) { return c.isDisabled; })
    .map(function(c) { return c.disableKey; });
  try {
    var res = await fetchWithTimeout('/api/addons', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json; charset=utf-8' },
      body: JSON.stringify({
        urls: urls,
        catalogOrderKeys: catalogOrderKeys,
        disabledCatalogKeys: disabledCatalogKeys,
        collections: collections,
        disabledCollectionKeys: disabledCollectionKeys,
        followAddonsOrder: followAddonsOrder,
        trackingConsentUrls: addons
          .filter(function(a) { return a.trackingConsent; })
          .map(function(a) { return a.url; })
      })
    }, 8000);
    var data = await res.json();

    if (data.status === 'pending_confirmation') {
      showPendingStatus();
      pollStatus(data.id);
    } else if (data.error) {
      showErrorStatus(data.error);
      saveBtn.disabled = false;
    }
  } catch (e) {
    showErrorStatus('${context.getString(R.string.web_error_failed_save).replace("'", "\\'")}');
    saveBtn.disabled = false;
  }
}

function showPendingStatus() {
  var overlay = document.getElementById('statusOverlay');
  var content = document.getElementById('statusContent');
  content.innerHTML =
    '<div class="status-icon"><div class="spinner"></div></div>' +
    '<div class="status-title">${context.getString(R.string.web_status_waiting_tv).replace("'", "\\'")}</div>' +
    '<div class="status-message">${context.getString(R.string.web_status_msg_waiting_tv).replace("'", "\\'")}</div>';
  content.className = 'status-content';
  overlay.classList.add('visible');
}

function showSuccessStatus() {
  var content = document.getElementById('statusContent');
  content.innerHTML =
    '<div class="status-icon"><div class="status-svg"><svg viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6L9 17l-5-5"/></svg></div></div>' +
    '<div class="status-title">${context.getString(R.string.web_status_changes_applied).replace("'", "\\'")}</div>' +
    '<div class="status-message">' + escapeHtml(successStatusMessage) + '</div>';
  content.className = 'status-content status-success';
  setTimeout(dismissStatus, 2500);
}

function showRejectedStatus() {
  var content = document.getElementById('statusContent');
  content.innerHTML =
    '<div class="status-icon"><div class="status-svg"><svg viewBox="0 0 24 24" fill="none" stroke="rgba(207,102,121,0.9)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 6L6 18M6 6l12 12"/></svg></div></div>' +
    '<div class="status-title">${context.getString(R.string.web_status_changes_rejected).replace("'", "\\'")}</div>' +
    '<div class="status-message">${context.getString(R.string.web_status_msg_changes_rejected).replace("'", "\\'")}</div>';
  content.className = 'status-content status-rejected';
  setTimeout(function() {
    addons = JSON.parse(JSON.stringify(originalAddons));
    catalogs = JSON.parse(JSON.stringify(originalCatalogs));
    collections = JSON.parse(JSON.stringify(originalCollections));
    disabledCollectionKeys = originalDisabledCollectionKeys.slice();
    renderAddons();
    renderCatalogs();
    renderCollections();
    dismissStatus();
  }, 2500);
}

function showErrorStatus(msg) {
  var overlay = document.getElementById('statusOverlay');
  var content = document.getElementById('statusContent');
  content.innerHTML =
    '<div class="status-icon"><div class="status-svg"><svg viewBox="0 0 24 24" fill="none" stroke="rgba(207,102,121,0.9)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M12 8v4M12 16h.01"/></svg></div></div>' +
    '<div class="status-title">${context.getString(R.string.web_status_error).replace("'", "\\'")}</div>' +
    '<div class="status-message">' + escapeHtml(msg) + '</div>' +
    '<div class="status-dismiss"><button class="btn" onclick="dismissStatus()">${context.getString(R.string.web_btn_dismiss).replace("'", "\\'")}</button></div>';
  content.className = 'status-content status-error';
  overlay.classList.add('visible');
}

function showTimeoutStatus() {
  var content = document.getElementById('statusContent');
  content.innerHTML =
    '<div class="status-icon"><div class="status-svg"><svg viewBox="0 0 24 24" fill="none" stroke="rgba(207,102,121,0.9)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/></svg></div></div>' +
    '<div class="status-title">${context.getString(R.string.web_status_timeout).replace("'", "\\'")}</div>' +
    '<div class="status-message">${context.getString(R.string.web_status_msg_timeout).replace("'", "\\'")}</div>' +
    '<div class="status-dismiss"><button class="btn" onclick="dismissStatus()">${context.getString(R.string.web_btn_dismiss).replace("'", "\\'")}</button></div>';
  content.className = 'status-content status-error';
}

function showDisconnectedStatus() {
  var content = document.getElementById('statusContent');
  content.innerHTML =
    '<div class="status-icon"><div class="status-svg"><svg viewBox="0 0 24 24" fill="none" stroke="rgba(207,102,121,0.9)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M1 1l22 22M16.72 11.06A10.94 10.94 0 0 1 19 12.55M5 12.55a10.94 10.94 0 0 1 5.17-2.39M10.71 5.05A16 16 0 0 1 22.56 9M1.42 9a15.91 15.91 0 0 1 4.7-2.88M8.53 16.11a6 6 0 0 1 6.95 0M12 20h.01"/></svg></div></div>' +
    '<div class="status-title">${context.getString(R.string.web_connection_lost).replace("'", "\\'")}</div>' +
    '<div class="status-message">${context.getString(R.string.web_status_msg_connection_lost).replace("'", "\\'")}</div>' +
    '<div class="status-dismiss"><button class="btn" onclick="dismissStatus()">${context.getString(R.string.web_btn_dismiss).replace("'", "\\'")}</button></div>';
  content.className = 'status-content status-error';
}

function dismissStatus() {
  var overlay = document.getElementById('statusOverlay');
  overlay.classList.remove('visible');
  document.getElementById('saveBtn').disabled = false;
  if (pollTimer) {
    clearTimeout(pollTimer);
    pollTimer = null;
  }
}

async function pollStatus(changeId) {
  pollStartTime = Date.now();
  consecutiveErrors = 0;

  var poll = async function() {
    if (Date.now() - pollStartTime > POLL_TIMEOUT) {
      showTimeoutStatus();
      document.getElementById('saveBtn').disabled = false;
      return;
    }

    try {
      var res = await fetchWithTimeout('/api/status/' + changeId, {}, 4000);
      var data = await res.json();
      consecutiveErrors = 0;

      if (data.status === 'confirmed') {
        showSuccessStatus();
        setTimeout(function() {
          loadState();
          document.getElementById('saveBtn').disabled = false;
        }, 2000);
      } else if (data.status === 'rejected') {
        showRejectedStatus();
      } else if (data.status === 'not_found') {
        showDisconnectedStatus();
        document.getElementById('saveBtn').disabled = false;
      } else {
        pollTimer = setTimeout(poll, POLL_INTERVAL);
      }
    } catch (e) {
      consecutiveErrors++;
      if (consecutiveErrors >= 3) {
        showDisconnectedStatus();
        document.getElementById('saveBtn').disabled = false;
      } else {
        pollTimer = setTimeout(poll, 2000);
      }
    }
  };
  poll();
}

function escapeHtml(str) {
  var div = document.createElement('div');
  div.textContent = str;
  return div.innerHTML;
}

function formatTemplate(template, values) {
  return String(template || '').replace(/\{(\w+)\}/g, function(match, key) {
    return Object.prototype.hasOwnProperty.call(values, key) ? values[key] : match;
  });
}

function formatCatalogTitle(name, type) {
  var safeName = name || '';
  var safeType = type || '';
  if (!safeType) return safeName;
  return safeName + ' - ' + localizedCatalogType(safeType);
}

function localizedCatalogType(value) {
  var normalized = String(value || '').toLowerCase();
  if (normalized === 'movie') return i18n.movie;
  if (normalized === 'series' || normalized === 'tv') return i18n.series;
  return toTitleCase(value);
}

function toTitleCase(value) {
  if (!value) return '';
  return value.charAt(0).toUpperCase() + value.slice(1);
}"""
