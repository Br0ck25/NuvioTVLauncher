package com.nuvio.tv.core.server

/** The add-on page's script: the collection list, import and export, start-up. Part of [AddonWebPage], used exactly as written. */
internal fun AddonWebPageValues.collectionListScript(): String = """function getCollectionErrors(col) {
  var errors = [];
  if (!col.title || !col.title.trim()) errors.push('Missing title');
  if (!col.folders || col.folders.length === 0) errors.push('No folders');
  (col.folders || []).forEach(function(f, fi) {
    if (getFolderSources(f).length === 0) {
      errors.push((f.title || i18n.newFolder + ' ' + (fi + 1)) + ': ' + i18n.noSourcesAdded);
    }
  });
  return errors;
}

function updateSaveButtonState() {
  var hasIssues = collections.some(function(col) { return getCollectionErrors(col).length > 0; });
  var saveBtn = document.getElementById('saveBtn');
  if (saveBtn && !saveBtn._polling) {
    saveBtn.style.opacity = hasIssues ? '0.35' : '';
    saveBtn.style.pointerEvents = hasIssues ? 'none' : '';
  }
}

function renderCollections() {
  if (!allowCollectionManagement) return;
  var container = document.getElementById('collectionsList');
  var empty = document.getElementById('collectionsEmptyState');
  if (!container || !empty) return;
  container.innerHTML = '';
  if (collections.length === 0) { empty.style.display = 'block'; return; }
  empty.style.display = 'none';

  collections.forEach(function(col, ci) {
    var disabled = isCollectionDisabled(ci);
    var card = document.createElement('div');
    card.className = 'collection-card' + (disabled ? ' collection-disabled' : '');

    var isExpanded = (expandedCollection === ci);
    var folderCount = (col.folders || []).length;
    var errors = getCollectionErrors(col);

    // ── Collection header: arrow + title + action buttons ──
    var headerHtml =
      '<div class="collection-header collapse-header" onclick="toggleCollectionExpand(' + ci + ')">' +
        '<span class="collapse-arrow' + (isExpanded ? ' open' : '') + '">&#9654;</span>' +
        '<input class="collection-title-input" value="' + escapeAttr(col.title) + '" onchange="updateCollectionTitle(' + ci + ',this.value);updateSaveButtonState()" onclick="event.stopPropagation()" placeholder="' + escapeAttr(i18n.collectionNamePlaceholder) + '">' +
        (disabled ? '<span class="badge-collection-disabled">' + i18n.hidden + '</span>' : '') +
        (errors.length > 0 ? '<span style="font-size:0.6rem;font-weight:700;color:rgba(255,180,60,0.9);background:rgba(255,180,60,0.12);padding:0.2rem 0.5rem;border-radius:100px;flex-shrink:0">' + errors.length + ' ' + (errors.length > 1 ? i18n.issuePlural : i18n.issueSingular) + '</span>' : '') +
        '<div class="col-actions" onclick="event.stopPropagation()">' +
          '<button class="btn-order" onclick="moveCollection(' + ci + ',-1)"' + (ci === 0 ? ' disabled' : '') + '>' +
            '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M18 15l-6-6-6 6"/></svg>' +
          '</button>' +
          '<button class="btn-order" onclick="moveCollection(' + ci + ',1)"' + (ci === collections.length - 1 ? ' disabled' : '') + '>' +
            '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M6 9l6 6 6-6"/></svg>' +
          '</button>' +
          '<button class="btn-icon" onclick="toggleCollection(' + ci + ')" title="' + escapeAttr(disabled ? i18n.show : i18n.hide) + '">' +
            '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="' + (disabled ? 'M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z M12 9a3 3 0 100 6 3 3 0 000-6z' : 'M17.94 17.94A10.07 10.07 0 0112 20c-7 0-11-8-11-8a18.45 18.45 0 015.06-5.94M9.9 4.24A9.12 9.12 0 0112 4c7 0 11 8 11 8a18.5 18.5 0 01-2.16 3.19M1 1l22 22') + '"/></svg>' +
          '</button>' +
          '<button class="btn-icon danger" onclick="removeCollection(' + ci + ')" title="' + escapeAttr(i18n.remove) + '">' +
            '<svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M18 6L6 18M6 6l12 12"/></svg>' +
          '</button>' +
        '</div>' +
      '</div>';

    if (!isExpanded) {
      card.innerHTML = headerHtml +
        '<div class="folder-summary">' + i18n.folders + ': ' + folderCount + '</div>';
      container.appendChild(card);
      return;
    }

    // ── Collection settings (expanded) ──
    var settingsHtml =
      '<div class="col-settings">' +
        '<div class="col-setting-row">' +
          '<span class="col-meta-label">' + i18n.backdrop + '</span>' +
          '<img id="col-backdrop-preview-' + ci + '" src="' + escapeAttr(col.backdropImageUrl || '') + '" style="' + (col.backdropImageUrl ? '' : 'display:none') + '" onerror="this.style.display=\'none\'">' +
          '<input type="url" placeholder="' + escapeAttr(i18n.backdropPlaceholder) + '" value="' + escapeAttr(col.backdropImageUrl || '') + '" oninput="updateCollectionBackdrop(' + ci + ',this.value)">' +
        '</div>' +
        '<div class="col-setting-row">' +
          '<span class="toggle-label">' + i18n.pinAbove + '</span>' +
          '<label class="toggle-switch" onclick="event.stopPropagation()">' +
            '<input type="checkbox"' + (col.pinToTop ? ' checked' : '') + ' onchange="updateCollectionPinToTop(' + ci + ',this.checked)">' +
            '<span class="toggle-track"></span>' +
            '<span class="toggle-thumb"></span>' +
          '</label>' +
        '</div>' +
        '<div class="col-setting-row">' +
          '<span class="toggle-label">' + i18n.focusGlow + '</span>' +
          '<label class="toggle-switch" onclick="event.stopPropagation()">' +
            '<input type="checkbox"' + (col.focusGlowEnabled !== false ? ' checked' : '') + ' onchange="updateCollectionFocusGlow(' + ci + ',this.checked)">' +
            '<span class="toggle-track"></span>' +
            '<span class="toggle-thumb"></span>' +
          '</label>' +
        '</div>' +
        '<div class="col-setting-row">' +
          '<span class="col-meta-label">' + i18n.viewMode + '</span>' +
          '<div class="cover-mode-picker">' +
            '<button class="cover-mode-btn' + ((col.viewMode === 'TABBED_GRID' || !col.viewMode) ? ' active' : '') + '" onclick="updateCollectionViewMode(' + ci + ',\'TABBED_GRID\')">' + i18n.tabs + '</button>' +
            '<button class="cover-mode-btn' + (col.viewMode === 'ROWS' ? ' active' : '') + '" onclick="updateCollectionViewMode(' + ci + ',\'ROWS\')">' + i18n.rows + '</button>' +
            '<button class="cover-mode-btn' + (col.viewMode === 'FOLLOW_LAYOUT' ? ' active' : '') + '" onclick="updateCollectionViewMode(' + ci + ',\'FOLLOW_LAYOUT\')">' + i18n.followHome + '</button>' +
          '</div>' +
        '</div>' +
        ((col.viewMode === 'TABBED_GRID' || !col.viewMode) ?
        '<div class="col-setting-row">' +
          '<span class="toggle-label">' + i18n.showAllTab + '</span>' +
          '<label class="toggle-switch" onclick="event.stopPropagation()">' +
            '<input type="checkbox"' + (col.showAllTab !== false ? ' checked' : '') + ' onchange="updateCollectionShowAllTab(' + ci + ',this.checked)">' +
            '<span class="toggle-track"></span>' +
            '<span class="toggle-thumb"></span>' +
          '</label>' +
        '</div>' : '') +
      '</div>';

    // ── Folders ──
    var foldersHtml = '';
    (col.folders || []).forEach(function(folder, fi) {
      var activeSources = getFolderSources(folder);
      var sourcesHtml = '';
      activeSources.forEach(function(src, si) {
        var isFirstSrc = (si === 0);
        var isLastSrc = (si === activeSources.length - 1);
        var provider = String(src.provider || 'addon').toLowerCase();
        var providerLabel = provider === 'tmdb' ? '<span class="source-provider">TMDB</span>' : (provider === 'trakt' ? '<span class="source-provider">TRAKT</span>' : '');
        sourcesHtml +=
          '<div class="source-item">' +
            '<button class="btn-icon" onclick="moveCatalogSource(' + ci + ',' + fi + ',' + si + ',-1)"' + (isFirstSrc ? ' disabled' : '') + '>' +
              '<svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M18 15l-6-6-6 6"/></svg>' +
            '</button>' +
            '<button class="btn-icon" onclick="moveCatalogSource(' + ci + ',' + fi + ',' + si + ',1)"' + (isLastSrc ? ' disabled' : '') + '>' +
              '<svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M6 9l6 6 6-6"/></svg>' +
            '</button>' +
            '<span class="source-label">' + escapeHtml(catalogSourceLabel(src)) + '</span>' +
            providerLabel +
            '<button class="btn-icon danger" onclick="removeCatalogSource(' + ci + ',' + fi + ',' + si + ')">' +
              '<svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M18 6L6 18M6 6l12 12"/></svg>' +
            '</button>' +
          '</div>';
      });

      var emojiCellsHtml = '';
      EMOJI_CATEGORIES.forEach(function(cat, catIdx) {
        emojiCellsHtml += '<div data-cat="' + cat.name + '">';
        emojiCellsHtml += '<div class="emoji-cat-label" style="grid-column:1/-1;font-size:0.65rem;font-weight:600;color:rgba(255,255,255,0.3);text-transform:uppercase;letter-spacing:0.06em;padding:0.5rem 0 0.25rem">' + escapeHtml(cat.name) + '</div>';
        cat.emojis.forEach(function(em, emIdx) {
          emojiCellsHtml += '<button class="emoji-cell" onclick="selectEmoji(' + ci + ',' + fi + ',' + catIdx + ',' + emIdx + ')">' + em + '</button>';
        });
        emojiCellsHtml += '</div>';
      });

      var existingSources = getFolderSources(folder).filter(isAddonSource);
      var sourceListHtml = '';
      availableCatalogs.filter(function(c) { return c.type !== 'collection'; }).forEach(function(c) {
        var val = c.key.split('_')[0] + '::' + c.type + '::' + c.key.split('_').slice(2).join('_');
        var parts = val.split('::');
        var alreadyAdded = existingSources.some(function(s) { return s.addonId === parts[0] && s.type === parts[1] && s.catalogId === parts[2]; });
        var label = c.catalogName + ' - ' + localizedCatalogType(c.type) + ' (' + c.addonName + ')';
        if (alreadyAdded) {
          sourceListHtml += '<div class="source-item" data-label="' + escapeAttr(label) + '" style="padding:0.4rem 0.75rem;opacity:0.4">' +
            '<span class="source-label">' + escapeHtml(label) + '</span>' +
            '<span style="font-size:0.7rem;color:rgba(130,200,130,0.85);flex-shrink:0">' + escapeHtml(i18n.added) + '</span>' +
          '</div>';
        } else {
          sourceListHtml += '<div class="source-item" data-label="' + escapeAttr(label) + '" style="cursor:pointer;padding:0.4rem 0.75rem" onclick="addCatalogSourceByVal(' + ci + ',' + fi + ',\'' + escapeAttr(val) + '\')">' +
            '<span class="source-label" style="color:rgba(255,255,255,0.45)">' + escapeHtml(label) + '</span>' +
            '<span style="font-size:0.7rem;color:rgba(255,255,255,0.2);flex-shrink:0">' + escapeHtml(i18n.add) + '</span>' +
          '</div>';
        }
      });

      var isFolderExpanded = (expandedFolder === ci + '-' + fi);
      var srcCount = getFolderSources(folder).length;
      var coverMode = folder._coverMode || (folder.coverEmoji ? 'emoji' : (folder.coverImageUrl ? 'image' : 'none'));

      foldersHtml +=
        '<div class="folder-card">' +
          '<div class="folder-header collapse-header" onclick="toggleFolderExpand(' + ci + ',' + fi + ')">' +
            '<span class="collapse-arrow' + (isFolderExpanded ? ' open' : '') + '">&#9654;</span>' +
            '<input class="folder-title-input" value="' + escapeAttr(folder.title) + '" onchange="updateFolderTitle(' + ci + ',' + fi + ',this.value)" onclick="event.stopPropagation()" placeholder="' + escapeAttr(i18n.folderPlaceholder) + '">' +
            (!isFolderExpanded ? '<span style="font-size:0.7rem;color:rgba(255,255,255,0.3);background:rgba(255,255,255,0.06);padding:0.15rem 0.5rem;border-radius:100px;flex-shrink:0">' + srcCount + ' ' + (srcCount !== 1 ? i18n.sourcePlural : i18n.sourceSingular) + '</span>' : '') +
            '<div class="col-actions" onclick="event.stopPropagation()">' +
              '<button class="btn-order" onclick="moveFolder(' + ci + ',' + fi + ',-1)"' + (fi === 0 ? ' disabled' : '') + ' style="width:22px;height:22px">' +
                '<svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M18 15l-6-6-6 6"/></svg>' +
              '</button>' +
              '<button class="btn-order" onclick="moveFolder(' + ci + ',' + fi + ',1)"' + (fi === col.folders.length - 1 ? ' disabled' : '') + ' style="width:22px;height:22px">' +
                '<svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M6 9l6 6 6-6"/></svg>' +
              '</button>' +
              '<button class="btn-icon danger" onclick="removeFolder(' + ci + ',' + fi + ')" style="width:22px;height:22px">' +
                '<svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M18 6L6 18M6 6l12 12"/></svg>' +
              '</button>' +
            '</div>' +
          '</div>' +
          (isFolderExpanded ?
          '<div class="folder-settings">' +
            '<div class="folder-settings-group">' +
              '<div class="folder-settings-group-label">' + i18n.cover + '</div>' +
              '<div class="folder-setting-item">' +
                '<div class="cover-mode-picker">' +
                  '<button class="cover-mode-btn' + (coverMode === 'none' ? ' active' : '') + '" onclick="setFolderCoverMode(' + ci + ',' + fi + ',\'none\')">' + i18n.coverNone + '</button>' +
                  '<button class="cover-mode-btn' + (coverMode === 'emoji' ? ' active' : '') + '" onclick="setFolderCoverMode(' + ci + ',' + fi + ',\'emoji\')">' + i18n.coverEmoji + '</button>' +
                  '<button class="cover-mode-btn' + (coverMode === 'image' ? ' active' : '') + '" onclick="setFolderCoverMode(' + ci + ',' + fi + ',\'image\')">' + i18n.coverImage + '</button>' +
                '</div>' +
              '</div>' +
              (coverMode === 'emoji' ?
              '<div class="folder-setting-item">' +
                '<button class="emoji-picker-btn" onclick="toggleEmojiPicker(' + ci + ',' + fi + ')">' +
                  (folder.coverEmoji ? escapeHtml(folder.coverEmoji) : '😀') +
                '</button>' +
                '<span style="font-size:0.78rem;color:rgba(255,255,255,0.3);flex:1">' + i18n.tapToPickEmoji + '</span>' +
              '</div>' +
              '<div id="emoji-grid-' + ci + '-' + fi + '" class="emoji-grid-wrap" style="margin:0 0.75rem 0.5rem">' +
                '<input class="emoji-grid-search" placeholder="' + escapeAttr(i18n.searchEmojiPlaceholder) + '" oninput="filterEmoji(' + ci + ',' + fi + ',this.value)">' +
                '<div class="emoji-grid" id="emoji-cells-' + ci + '-' + fi + '">' + emojiCellsHtml + '</div>' +
              '</div>' : '') +
              (coverMode === 'image' ?
              '<div class="folder-setting-item">' +
                '<img id="cover-preview-' + ci + '-' + fi + '" src="' + escapeAttr(folder.coverImageUrl || '') + '" style="' + (folder.coverImageUrl ? '' : 'display:none') + '" onerror="this.style.display=\'none\'">' +
                '<input type="url" placeholder="' + escapeAttr(i18n.coverImagePlaceholder) + '" value="' + escapeAttr(folder.coverImageUrl || '') + '" oninput="updateFolderCoverImage(' + ci + ',' + fi + ',this.value)">' +
              '</div>' : '') +
              '<div class="folder-setting-item">' +
                '<input type="url" placeholder="' + escapeAttr(i18n.focusGifPlaceholder) + '" value="' + escapeAttr(folder.focusGifUrl || '') + '" oninput="updateFolderFocusGifUrl(' + ci + ',' + fi + ',this.value)">' +
              '</div>' +
              '<div class="folder-setting-item">' +
                '<span class="toggle-label">' + i18n.playGif + '</span>' +
                '<label class="toggle-switch">' +
                  '<input type="checkbox"' + (folder.focusGifEnabled !== false ? ' checked' : '') + ' onchange="updateFolderFocusGifEnabled(' + ci + ',' + fi + ',this.checked)">' +
                  '<span class="toggle-track"></span>' +
                  '<span class="toggle-thumb"></span>' +
                '</label>' +
              '</div>' +
            '</div>' +
            '<div class="folder-settings-group">' +
              '<div class="folder-settings-group-label">' + i18n.display + '</div>' +
              '<div class="folder-setting-item">' +
                '<span class="folder-setting-label">' + i18n.shape + '</span>' +
                '<select onchange="updateFolderTileShape(' + ci + ',' + fi + ',this.value)">' +
                  '<option value="POSTER"' + (folder.tileShape === 'POSTER' ? ' selected' : '') + '>' + i18n.shapePoster + '</option>' +
                  '<option value="LANDSCAPE"' + (folder.tileShape === 'LANDSCAPE' ? ' selected' : '') + '>' + i18n.shapeWide + '</option>' +
                  '<option value="SQUARE"' + ((folder.tileShape === 'SQUARE' || !folder.tileShape) ? ' selected' : '') + '>' + i18n.shapeSquare + '</option>' +
                '</select>' +
              '</div>' +
              '<div class="folder-setting-item">' +
                '<span class="toggle-label">' + i18n.hideTitle + '</span>' +
                '<label class="toggle-switch">' +
                  '<input type="checkbox" id="ht-' + ci + '-' + fi + '"' + (folder.hideTitle ? ' checked' : '') + ' onchange="updateFolderHideTitle(' + ci + ',' + fi + ',this.checked)">' +
                  '<span class="toggle-track"></span>' +
                  '<span class="toggle-thumb"></span>' +
                '</label>' +
              '</div>' +
              (col.viewMode === 'FOLLOW_LAYOUT' ?
              '<div class="folder-setting-item">' +
                '<span class="folder-setting-label">' + i18n.heroBackdrop + '</span>' +
                '<img id="hero-backdrop-preview-' + ci + '-' + fi + '" src="' + escapeAttr(folder.heroBackdropUrl || '') + '" style="' + (folder.heroBackdropUrl ? '' : 'display:none') + '" onerror="this.style.display=\'none\'">' +
                '<input type="url" placeholder="' + escapeAttr(i18n.heroBackdropPlaceholder) + '" value="' + escapeAttr(folder.heroBackdropUrl || '') + '" oninput="updateFolderHeroBackdropUrl(' + ci + ',' + fi + ',this.value)">' +
              '</div>' +
              '<div class="folder-setting-item">' +
                '<span class="folder-setting-label">' + i18n.heroVideo + '</span>' +
                '<input type="url" placeholder="' + escapeAttr(i18n.heroVideoPlaceholder) + '" value="' + escapeAttr(folder.heroVideoUrl || '') + '" oninput="updateFolderHeroVideoUrl(' + ci + ',' + fi + ',this.value)">' +
              '</div>' +
              '<div class="folder-setting-item">' +
                '<span class="folder-setting-label">' + i18n.titleLogo + '</span>' +
                '<img id="title-logo-preview-' + ci + '-' + fi + '" src="' + escapeAttr(folder.titleLogoUrl || '') + '" style="' + (folder.titleLogoUrl ? '' : 'display:none;') + 'width:52px;height:32px;object-fit:contain" onerror="this.style.display=\'none\'">' +
                '<input type="url" placeholder="' + escapeAttr(i18n.titleLogoPlaceholder) + '" value="' + escapeAttr(folder.titleLogoUrl || '') + '" oninput="updateFolderTitleLogoUrl(' + ci + ',' + fi + ',this.value)">' +
              '</div>' : '') +
            '</div>' +
            '<div class="folder-settings-group">' +
              '<div class="folder-settings-group-label">' + i18n.catalogs + '</div>' +
              '<div style="padding:0.5rem 0.75rem">' +
                '<input class="source-search-input" placeholder="' + escapeAttr(i18n.filterActiveSourcesPlaceholder) + '" oninput="filterActiveSources(' + ci + ',' + fi + ',this.value)" id="active-src-search-' + ci + '-' + fi + '">' +
                '<div id="active-src-list-' + ci + '-' + fi + '" style="max-height:180px;overflow-y:auto;border:1px solid rgba(255,255,255,0.05);border-radius:8px;margin-top:0.25rem">' +
                sourcesHtml +
                (sourcesHtml ? '' : '<div style="padding:0.4rem 0.5rem;font-size:0.78rem;color:rgba(255,255,255,0.2)">' + escapeHtml(i18n.noSourcesAdded) + '</div>') +
                '</div>' +
              '</div>' +
            '</div>' +
            '<div class="folder-settings-group" style="margin-top:0.5rem">' +
              '<div class="folder-settings-group-label">' + i18n.addCatalog + '</div>' +
              '<div style="padding:0.5rem 0.75rem">' +
                '<input class="source-search-input" placeholder="' + escapeAttr(i18n.searchCatalogsPlaceholder) + '" oninput="filterCatalogSources(' + ci + ',' + fi + ',this.value)" id="src-search-' + ci + '-' + fi + '">' +
                '<div id="src-list-' + ci + '-' + fi + '" style="max-height:200px;overflow-y:auto;border:1px solid rgba(255,255,255,0.05);border-radius:8px;margin-top:0.25rem">' + sourceListHtml + '</div>' +
              '</div>' +
            '</div>' +
            '<div class="folder-settings-group" style="margin-top:0.5rem">' +
              '<div class="folder-settings-group-label">' + i18n.addTmdb + '</div>' +
              '<div style="padding:0.5rem 0.75rem">' +
                tmdbBuilderHtml(ci, fi, folder) +
              '</div>' +
            '</div>' +
            '<div class="folder-settings-group" style="margin-top:0.5rem">' +
              '<div class="folder-settings-group-label">' + i18n.traktSources + '</div>' +
              '<div style="padding:0.5rem 0.75rem">' +
                traktBuilderHtml(ci, fi) +
              '</div>' +
            '</div>' +
          '</div>'
          : '') +
        '</div>';
    });

    card.innerHTML = headerHtml + settingsHtml + foldersHtml +
      '<div style="padding:0.5rem 1rem 0.875rem"><button class="btn" onclick="addFolder(' + ci + ')" style="width:100%;padding:0.6rem;font-size:0.8rem">+ ' + i18n.addFolder + '</button></div>';

    container.appendChild(card);
  });
  updateSaveButtonState();
}

function escapeAttr(str) {
  if (!str) return '';
  return str.replace(/&/g,'&amp;').replace(/"/g,'&quot;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
}

function escapeJsSingle(str) {
  return escapeAttr(str).replace(/\\/g, "\\\\").replace(/\r/g, "\\r").replace(/\n/g, "\\n").replace(/'/g, "\\'");
}

function exportCollections() {
  if (collections.length === 0) return;
  var json = JSON.stringify(collections, null, 2);
  var blob = new Blob([json], { type: 'application/json' });
  var url = URL.createObjectURL(blob);
  var a = document.createElement('a');
  a.href = url;
  a.download = 'nuvio-collections.json';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

var activeImportTab = 'paste';

function showImportModal() {
  document.getElementById('importOverlay').classList.add('visible');
  document.getElementById('importJsonInput').value = '';
  document.getElementById('importUrlInput').value = '';
  document.getElementById('importFileInput').value = '';
  document.getElementById('fileSelectedName').style.display = 'none';
  importFileContent = null;
  document.getElementById('importError').style.display = 'none';
  document.getElementById('importSuccess').style.display = 'none';
}

function dismissImportModal() {
  document.getElementById('importOverlay').classList.remove('visible');
}

var importFileContent = null;

function switchImportTab(tab) {
  activeImportTab = tab;
  document.querySelectorAll('.import-tab-btn').forEach(function(b, i) {
    b.classList.toggle('active', ['paste','file','url'][i] === tab);
  });
  document.querySelectorAll('.import-tab').forEach(function(t) { t.classList.remove('active'); });
  document.getElementById('import-tab-' + tab).classList.add('active');
}

function onFileSelected(input) {
  var file = input.files[0];
  if (!file) return;
  document.getElementById('fileSelectedName').textContent = file.name;
  document.getElementById('fileSelectedName').style.display = 'block';
  var reader = new FileReader();
  reader.onload = function(e) { importFileContent = e.target.result; };
  reader.readAsText(file);
}

async function doImport() {
  var errEl = document.getElementById('importError');
  var sucEl = document.getElementById('importSuccess');
  errEl.style.display = 'none';
  sucEl.style.display = 'none';

  var json = '';
	  if (activeImportTab === 'paste') {
	    json = document.getElementById('importJsonInput').value.trim();
	  } else if (activeImportTab === 'file') {
	    if (!importFileContent) { errEl.textContent = i18n.selectFileFirst; errEl.style.display = 'block'; return; }
	    json = importFileContent.trim();
	  } else {
	    var url = document.getElementById('importUrlInput').value.trim();
	    if (!url) { errEl.textContent = i18n.enterUrl; errEl.style.display = 'block'; return; }
	    try {
	      var res = await fetch(url);
	      json = await res.text();
	    } catch (e) {
	      errEl.textContent = i18n.failedFetchUrl + ': ' + e.message;
      errEl.style.display = 'block';
      return;
    }
  }

	  if (!json) { errEl.textContent = i18n.noJsonProvided; errEl.style.display = 'block'; return; }

  try {
    var parsed = JSON.parse(json);
	    if (!Array.isArray(parsed)) { errEl.textContent = i18n.expectedJsonArray; errEl.style.display = 'block'; return; }
	    if (parsed.length === 0) { errEl.textContent = i18n.emptyJsonArray; errEl.style.display = 'block'; return; }
    var validShapes = ['POSTER','LANDSCAPE','SQUARE','poster','wide','square'];
    for (var i = 0; i < parsed.length; i++) {
      var c = parsed[i];
	      if (!c.id || typeof c.id !== 'string') { errEl.textContent = formatTemplate(i18n.importCollectionInvalidId, { index: i + 1 }); errEl.style.display = 'block'; return; }
	      if (!c.title || typeof c.title !== 'string') { errEl.textContent = formatTemplate(i18n.importCollectionInvalidTitle, { collection: c.id }); errEl.style.display = 'block'; return; }
	      if (!Array.isArray(c.folders)) { errEl.textContent = formatTemplate(i18n.importCollectionFoldersArray, { collection: c.title }); errEl.style.display = 'block'; return; }
      for (var j = 0; j < c.folders.length; j++) {
        var f = c.folders[j];
	        if (!f || typeof f !== 'object') { errEl.textContent = formatTemplate(i18n.importFolderInvalidFormat, { collection: c.title, index: j + 1 }); errEl.style.display = 'block'; return; }
	        if (!f.id || typeof f.id !== 'string') { errEl.textContent = formatTemplate(i18n.importFolderMissingId, { collection: c.title, index: j + 1 }); errEl.style.display = 'block'; return; }
	        if (!f.title || typeof f.title !== 'string') { errEl.textContent = formatTemplate(i18n.importFolderMissingTitle, { collection: c.title, folder: f.id }); errEl.style.display = 'block'; return; }
	        var importedSources = Array.isArray(f.sources) ? f.sources : f.catalogSources;
	        if (!Array.isArray(importedSources)) { errEl.textContent = formatTemplate(i18n.importSourcesArray, { collection: c.title, folder: f.title }); errEl.style.display = 'block'; return; }
	        if (f.tileShape && validShapes.indexOf(f.tileShape) < 0) { errEl.textContent = formatTemplate(i18n.importInvalidTileShape, { collection: c.title, folder: f.title, shape: f.tileShape }); errEl.style.display = 'block'; return; }
	        for (var k = 0; k < importedSources.length; k++) {
	          var s = importedSources[k];
	          if (!s || typeof s !== 'object') { errEl.textContent = formatTemplate(i18n.importSourceInvalidFormat, { collection: c.title, folder: f.title, index: k + 1 }); errEl.style.display = 'block'; return; }
	          var provider = (s.provider || 'addon').toLowerCase();
	          if (provider === 'addon' && (typeof s.addonId !== 'string' || typeof s.type !== 'string' || typeof s.catalogId !== 'string')) { errEl.textContent = formatTemplate(i18n.importSourceMissingAddonFields, { collection: c.title, folder: f.title, index: k + 1 }); errEl.style.display = 'block'; return; }
	          if (provider === 'tmdb' && typeof s.tmdbSourceType !== 'string') { errEl.textContent = formatTemplate(i18n.importSourceMissingTmdbType, { collection: c.title, folder: f.title, index: k + 1 }); errEl.style.display = 'block'; return; }
	          if (provider === 'trakt' && typeof s.traktListId !== 'number') { errEl.textContent = formatTemplate(i18n.importSourceMissingTraktId, { collection: c.title, folder: f.title, index: k + 1 }); errEl.style.display = 'block'; return; }
        }
      }
    }
    parsed = normalizeCollectionsForEditing(parsed);
    var existingById = {};
    collections.forEach(function(c, idx) { existingById[c.id] = idx; });
    parsed.forEach(function(imported) {
      if (imported.id in existingById) {
        collections[existingById[imported.id]] = imported;
      } else {
        collections.push(imported);
      }
    });
    renderCollections();
	    sucEl.textContent = formatTemplate(i18n.importSuccess, { count: parsed.length });
    sucEl.style.display = 'block';
    setTimeout(function() { dismissImportModal(); }, 2000);
  } catch (e) {
	    errEl.textContent = i18n.invalidJson + ': ' + e.message;
    errEl.style.display = 'block';
  }
}

var addonUrlInput = document.getElementById('addonUrl');
if (addonUrlInput) {
  addonUrlInput.addEventListener('keydown', function(e) {
    if (e.key === 'Enter') addAddon();
  });
}

loadState();"""
