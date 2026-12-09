package com.nuvio.tv.core.server

/** The add-on page's script: collection and folder editing, TMDB and Trakt sources. Part of [AddonWebPage], used exactly as written. */
internal fun AddonWebPageValues.collectionEditScript(): String = """function toggleCollection(ci) {
  var key = 'collection_' + collections[ci].id;
  var idx = disabledCollectionKeys.indexOf(key);
  if (idx >= 0) { disabledCollectionKeys.splice(idx, 1); }
  else { disabledCollectionKeys.push(key); }
  renderCollections();
}

function isCollectionDisabled(ci) {
  return disabledCollectionKeys.indexOf('collection_' + collections[ci].id) >= 0;
}

function addCollection() {
  collections.push({ id: generateId(), title: i18n.newCollection, backdropImageUrl: null, pinToTop: false, focusGlowEnabled: true, viewMode: 'TABBED_GRID', showAllTab: true, folders: [] });
  expandedCollection = collections.length - 1;
  expandedFolder = null;
  renderCollections();
}

function updateCollectionBackdrop(ci, val) {
  collections[ci].backdropImageUrl = val || null;
  var img = document.getElementById('col-backdrop-preview-' + ci);
  if (val) {
    if (img) { img.src = val; img.style.display = ''; }
    else { renderCollections(); }
  } else {
    if (img) img.style.display = 'none';
  }
}

function removeCollection(ci) {
  collections.splice(ci, 1);
  renderCollections();
}

function moveCollection(ci, dir) {
  var ni = ci + dir;
  if (ni < 0 || ni >= collections.length) return;
  var item = collections.splice(ci, 1)[0];
  collections.splice(ni, 0, item);
  renderCollections();
}

function updateCollectionTitle(ci, val) {
  collections[ci].title = val;
}

function addFolder(ci) {
  collections[ci].folders.push({ id: generateId(), title: i18n.newFolder, coverImageUrl: null, focusGifUrl: null, focusGifEnabled: true, coverEmoji: null, tileShape: 'SQUARE', hideTitle: false, heroBackdropUrl: null, heroVideoUrl: null, titleLogoUrl: null, catalogSources: [], sources: [] });
  expandedFolder = ci + '-' + (collections[ci].folders.length - 1);
  renderCollections();
}

function removeFolder(ci, fi) {
  collections[ci].folders.splice(fi, 1);
  renderCollections();
}

function moveFolder(ci, fi, dir) {
  var folders = collections[ci].folders;
  var ni = fi + dir;
  if (ni < 0 || ni >= folders.length) return;
  var item = folders.splice(fi, 1)[0];
  folders.splice(ni, 0, item);
  renderCollections();
}

function updateFolderTitle(ci, fi, val) {
  collections[ci].folders[fi].title = val;
}

function updateFolderCoverImage(ci, fi, val) {
  collections[ci].folders[fi].coverImageUrl = val || null;
  var img = document.getElementById('cover-preview-' + ci + '-' + fi);
  if (val) {
    if (img) { img.src = val; img.style.display = ''; }
    else {
      // Preview element doesn't exist yet, need re-render to add it
      renderCollections();
    }
  } else {
    if (img) img.style.display = 'none';
  }
}

function updateFolderFocusGifUrl(ci, fi, val) {
  collections[ci].folders[fi].focusGifUrl = val || null;
}

function updateFolderFocusGifEnabled(ci, fi, checked) {
  collections[ci].folders[fi].focusGifEnabled = checked;
}

function updateFolderHeroBackdropUrl(ci, fi, val) {
  collections[ci].folders[fi].heroBackdropUrl = val || null;
  var img = document.getElementById('hero-backdrop-preview-' + ci + '-' + fi);
  if (val) {
    if (img) { img.src = val; img.style.display = ''; }
    else { renderCollections(); }
  } else {
    if (img) img.style.display = 'none';
  }
}

function updateFolderHeroVideoUrl(ci, fi, val) {
  collections[ci].folders[fi].heroVideoUrl = val || null;
}

function updateFolderTitleLogoUrl(ci, fi, val) {
  collections[ci].folders[fi].titleLogoUrl = val || null;
  var img = document.getElementById('title-logo-preview-' + ci + '-' + fi);
  if (val) {
    if (img) { img.src = val; img.style.display = ''; }
    else { renderCollections(); }
  } else {
    if (img) img.style.display = 'none';
  }
}

function updateFolderCoverEmoji(ci, fi, val) {
  collections[ci].folders[fi].coverEmoji = val || null;
}

function updateFolderTileShape(ci, fi, val) {
  collections[ci].folders[fi].tileShape = val;
}

function setFolderCoverMode(ci, fi, mode) {
  var folder = collections[ci].folders[fi];
  if (!folder._coverMode) folder._coverMode = folder.coverEmoji ? 'emoji' : (folder.coverImageUrl ? 'image' : 'none');
  folder._coverMode = mode;
  if (mode === 'none') {
    folder.coverEmoji = null;
    folder.coverImageUrl = null;
  } else if (mode === 'emoji') {
    folder.coverImageUrl = null;
  } else if (mode === 'image') {
    folder.coverEmoji = null;
  }
  renderCollections();
}

function updateCollectionViewMode(ci, val) {
  collections[ci].viewMode = val;
  renderCollections();
}

function updateCollectionShowAllTab(ci, checked) {
  collections[ci].showAllTab = checked;
}

function updateCollectionPinToTop(ci, checked) {
  collections[ci].pinToTop = checked;
}

function updateCollectionFocusGlow(ci, checked) {
  collections[ci].focusGlowEnabled = checked;
}

function updateFolderHideTitle(ci, fi, checked) {
  collections[ci].folders[fi].hideTitle = checked;
}

function addCatalogSource(ci, fi) {
  var sel = document.getElementById('src-sel-' + ci + '-' + fi);
  if (!sel || !sel.value) return;
  addCatalogSourceByVal(ci, fi, sel.value);
}

function addCatalogSourceByVal(ci, fi, val) {
  var parts = val.split('::');
  if (parts.length < 3) return;
  var src = { addonId: parts[0], type: parts[1], catalogId: parts[2] };
  var folder = collections[ci].folders[fi];
  var existing = getFolderSources(folder);
  var dup = existing.some(function(s) { return s.addonId === src.addonId && s.type === src.type && s.catalogId === src.catalogId; });
  if (dup) return;
  existing.push(addonSourceFromCatalog(src));
  getFolderSources(folder);
  renderCollections();
}

async function addTmdbSource(ci, fi) {
  var folder = collections[ci].folders[fi];
  var type = folder._tmdbBuilderMode || 'DISCOVER';
  if (type === 'PRESETS') type = 'DISCOVER';
  var titleEl = document.getElementById('tmdb-title-' + ci + '-' + fi);
  var idEl = document.getElementById('tmdb-id-' + ci + '-' + fi);
  var mediaEl = document.getElementById('tmdb-media-' + ci + '-' + fi);
  var bothEl = document.getElementById('tmdb-both-' + ci + '-' + fi);
  var title = (titleEl && titleEl.value.trim()) || tmdbDefaultTitle(type);
  var idRaw = idEl ? idEl.value.trim() : '';
  var mediaType = mediaEl ? mediaEl.value : 'MOVIE';
  var sortBy = document.getElementById('tmdb-sort-' + ci + '-' + fi).value;
  var errorEl = document.getElementById('tmdb-error-' + ci + '-' + fi);
  var tmdbId = parseTmdbIdFromInput(idRaw);
  if (!tmdbId && (type === 'COMPANY' || type === 'COLLECTION') && idRaw) {
    var searchMatch = await firstTmdbSearchResult(type, idRaw);
    if (searchMatch) {
      tmdbId = searchMatch.id;
      if (titleEl && !titleEl.value.trim()) {
        title = searchMatch.title;
        titleEl.value = searchMatch.title;
      }
    }
  }
  if (type !== 'DISCOVER' && (!tmdbId || tmdbId < 1)) {
    errorEl.textContent = i18n.errorValidTmdbId;
    errorEl.style.display = 'block';
    return;
  }
  errorEl.style.display = 'none';
  if (type === 'NETWORK') mediaType = 'TV';
  if (type === 'LIST' || type === 'COLLECTION') mediaType = 'MOVIE';
  var metadata = tmdbId ? await loadTmdbMetadata(type, tmdbId) : null;
  if (metadata && titleEl && !titleEl.value.trim() && metadata.title) {
    title = metadata.title;
  }
  applyTmdbMetadataToFolder(ci, fi, metadata, false);
  var mediaTypes = bothEl && bothEl.checked && (type === 'COMPANY' || type === 'PERSON' || type === 'DIRECTOR' || type === 'DISCOVER') ? ['MOVIE', 'TV'] : [mediaType];
  mediaTypes.forEach(function(selectedMediaType) {
    getFolderSources(folder).push({
      provider: 'tmdb',
      tmdbSourceType: type,
      title: mediaTypes.length > 1 ? title + ' ' + (selectedMediaType === 'TV' ? i18n.seriesPlural : i18n.movies) : title,
      tmdbId: tmdbId,
      mediaType: selectedMediaType,
      sortBy: sortBy,
      filters: type === 'DISCOVER' ? tmdbFiltersFromInputs(ci, fi) : {}
    });
  });
  getFolderSources(folder);
  renderCollections();
}

async function firstTmdbSearchResult(sourceType, query) {
  var results = await searchTmdbSources(sourceType, query);
  return results.length > 0 ? results[0] : null;
}

async function loadTmdbMetadata(sourceType, tmdbId) {
  if (!tmdbId || sourceType === 'DISCOVER') return null;
  try {
    var res = await fetchWithTimeout('/api/tmdb/metadata?sourceType=' + encodeURIComponent(sourceType) + '&id=' + encodeURIComponent(tmdbId), {}, 8000);
    if (!res.ok) return null;
    return await res.json();
  } catch (e) {
    return null;
  }
}

async function searchTmdbSources(sourceType, query) {
  if (!query || (sourceType !== 'COMPANY' && sourceType !== 'COLLECTION')) return [];
  try {
    var res = await fetchWithTimeout('/api/tmdb/search?sourceType=' + encodeURIComponent(sourceType) + '&query=' + encodeURIComponent(query), {}, 8000);
    if (!res.ok) return [];
    var data = await res.json();
    return Array.isArray(data) ? data : [];
  } catch (e) {
    return [];
  }
}

async function autoFillTmdbSource(ci, fi) {
  var folder = collections[ci].folders[fi];
  var type = folder._tmdbBuilderMode || 'DISCOVER';
  if (type === 'PRESETS' || type === 'DISCOVER') return;
  var idEl = document.getElementById('tmdb-id-' + ci + '-' + fi);
  var titleEl = document.getElementById('tmdb-title-' + ci + '-' + fi);
  var errorEl = document.getElementById('tmdb-error-' + ci + '-' + fi);
  var input = idEl ? idEl.value.trim() : '';
  var tmdbId = parseTmdbIdFromInput(input);
  if (!tmdbId && (type === 'COMPANY' || type === 'COLLECTION') && input) {
    var searchMatch = await firstTmdbSearchResult(type, input);
    if (searchMatch) {
      tmdbId = searchMatch.id;
      if (idEl) idEl.value = String(searchMatch.id);
      if (titleEl && !titleEl.value.trim()) titleEl.value = searchMatch.title;
    }
  }
  if (!tmdbId) return;
  var metadata = await loadTmdbMetadata(type, tmdbId);
  if (!metadata) {
    if (errorEl) {
      errorEl.textContent = i18n.errorLoadTmdbSource;
      errorEl.style.display = 'block';
    }
    return;
  }
  if (titleEl && !titleEl.value.trim() && metadata.title) titleEl.value = metadata.title;
  applyTmdbMetadataToFolder(ci, fi, metadata, false);
}

function applyTmdbMetadataToFolder(ci, fi, metadata, render) {
  if (!metadata || !metadata.coverImageUrl) return;
  var folder = collections[ci].folders[fi];
  if (folder.coverImageUrl) return;
  folder.coverImageUrl = metadata.coverImageUrl;
  folder.coverEmoji = null;
  folder._coverMode = 'image';
  var img = document.getElementById('cover-preview-' + ci + '-' + fi);
  if (img) {
    img.src = metadata.coverImageUrl;
    img.style.display = '';
  }
  var coverInput = document.querySelector('input[oninput="updateFolderCoverImage(' + ci + ',' + fi + ',this.value)"]');
  if (coverInput) coverInput.value = metadata.coverImageUrl;
  if (render) renderCollections();
}

function parseTmdbIdFromInput(value) {
  if (!value) return null;
  var matches = String(value).match(/\d+/g);
  if (!matches || matches.length === 0) return null;
  return parseInt(matches[matches.length - 1], 10);
}

async function addTraktSource(ci, fi) {
  var folder = collections[ci].folders[fi];
  var inputEl = document.getElementById('trakt-id-' + ci + '-' + fi);
  var titleEl = document.getElementById('trakt-title-' + ci + '-' + fi);
  var mediaEl = document.getElementById('trakt-media-' + ci + '-' + fi);
  var bothEl = document.getElementById('trakt-both-' + ci + '-' + fi);
  var sortEl = document.getElementById('trakt-sort-' + ci + '-' + fi);
  var sortHowEl = document.getElementById('trakt-sort-how-' + ci + '-' + fi);
  var errorEl = document.getElementById('trakt-error-' + ci + '-' + fi);
  var input = inputEl ? inputEl.value.trim() : '';
  var metadata = await loadTraktMetadata(input);
  if (!metadata || !metadata.traktListId) {
    errorEl.textContent = i18n.errorLoadTraktList;
    errorEl.style.display = 'block';
    return;
  }
  errorEl.style.display = 'none';
  var title = (titleEl && titleEl.value.trim()) || metadata.title || (i18n.traktList + ' ' + metadata.traktListId);
  applyTraktMetadataToFolder(ci, fi, metadata, false);
  var mediaType = mediaEl ? mediaEl.value : 'MOVIE';
  var mediaTypes = bothEl && bothEl.checked ? ['MOVIE', 'TV'] : [mediaType];
  mediaTypes.forEach(function(selectedMediaType) {
    getFolderSources(folder).push({
      provider: 'trakt',
      title: mediaTypes.length > 1 ? title + ' ' + (selectedMediaType === 'TV' ? i18n.seriesPlural : i18n.movies) : title,
      traktListId: metadata.traktListId,
      mediaType: selectedMediaType,
      sortBy: sortEl ? sortEl.value : 'rank',
      sortHow: sortHowEl ? sortHowEl.value : 'asc'
    });
  });
  getFolderSources(folder);
  renderCollections();
}

async function loadTraktMetadata(input) {
  if (!input) return null;
  try {
    var res = await fetchWithTimeout('/api/trakt/metadata?input=' + encodeURIComponent(input), {}, 8000);
    if (!res.ok) return null;
    return await res.json();
  } catch (e) {
    return null;
  }
}

async function autoFillTraktSource(ci, fi) {
  var inputEl = document.getElementById('trakt-id-' + ci + '-' + fi);
  var titleEl = document.getElementById('trakt-title-' + ci + '-' + fi);
  var input = inputEl ? inputEl.value.trim() : '';
  var metadata = await loadTraktMetadata(input);
  if (!metadata) return;
  if (inputEl && metadata.traktListId) inputEl.value = String(metadata.traktListId);
  if (titleEl && !titleEl.value.trim() && metadata.title) titleEl.value = metadata.title;
  applyTraktMetadataToFolder(ci, fi, metadata, false);
}

async function searchTraktSources(ci, fi) {
  var inputEl = document.getElementById('trakt-id-' + ci + '-' + fi);
  var query = inputEl ? inputEl.value.trim() : '';
  var resultsEl = document.getElementById('trakt-results-' + ci + '-' + fi);
  if (!query || !resultsEl) return;
  try {
    var res = await fetchWithTimeout('/api/trakt/search?query=' + encodeURIComponent(query), {}, 8000);
    if (!res.ok) return;
    var data = await res.json();
    var results = Array.isArray(data) ? data : [];
    resultsEl.innerHTML = results.map(function(item) {
      return '<button class="tmdb-preset-card" onclick="addTraktSearchResult(' + ci + ',' + fi + ',' + item.id + ',\'' + escapeJsSingle(item.title || (i18n.traktList + ' ' + item.id)) + '\',\'' + escapeJsSingle(item.coverImageUrl || '') + '\')">' +
        '<span>' + escapeHtml(item.title || (i18n.traktList + ' ' + item.id)) + '<br><small style="color:rgba(255,255,255,0.35);font-weight:400">' + escapeHtml(item.subtitle || i18n.traktList) + '</small></span>' +
        '<span style="color:rgba(130,200,130,0.9);font-size:0.72rem;flex-shrink:0">' + escapeHtml(i18n.add) + '</span>' +
      '</button>';
    }).join('');
  } catch (e) {
  }
}

function addTraktSearchResult(ci, fi, id, title, coverImageUrl) {
  var folder = collections[ci].folders[fi];
  var titleEl = document.getElementById('trakt-title-' + ci + '-' + fi);
  var mediaEl = document.getElementById('trakt-media-' + ci + '-' + fi);
  var bothEl = document.getElementById('trakt-both-' + ci + '-' + fi);
  var sortEl = document.getElementById('trakt-sort-' + ci + '-' + fi);
  var sortHowEl = document.getElementById('trakt-sort-how-' + ci + '-' + fi);
  var resolvedTitle = (titleEl && titleEl.value.trim()) || title || (i18n.traktList + ' ' + id);
  var mediaType = mediaEl ? mediaEl.value : 'MOVIE';
  var mediaTypes = bothEl && bothEl.checked ? ['MOVIE', 'TV'] : [mediaType];
  mediaTypes.forEach(function(selectedMediaType) {
    getFolderSources(folder).push({
      provider: 'trakt',
      title: mediaTypes.length > 1 ? resolvedTitle + ' ' + (selectedMediaType === 'TV' ? i18n.seriesPlural : i18n.movies) : resolvedTitle,
      traktListId: id,
      mediaType: selectedMediaType,
      sortBy: sortEl ? sortEl.value : 'rank',
      sortHow: sortHowEl ? sortHowEl.value : 'asc'
    });
  });
  if (coverImageUrl && !folder.coverImageUrl) {
    folder.coverImageUrl = coverImageUrl;
    folder.coverEmoji = null;
    folder._coverMode = 'image';
  }
  getFolderSources(folder);
  renderCollections();
}

function applyTraktMetadataToFolder(ci, fi, metadata, render) {
  if (!metadata || !metadata.coverImageUrl) return;
  var folder = collections[ci].folders[fi];
  if (folder.coverImageUrl) return;
  folder.coverImageUrl = metadata.coverImageUrl;
  folder.coverEmoji = null;
  folder._coverMode = 'image';
  if (render) renderCollections();
}

function removeCatalogSource(ci, fi, si) {
  var folder = collections[ci].folders[fi];
  getFolderSources(folder).splice(si, 1);
  getFolderSources(folder);
  renderCollections();
}

function moveCatalogSource(ci, fi, si, dir) {
  var folder = collections[ci].folders[fi];
  var sources = getFolderSources(folder);
  var ni = si + dir;
  if (ni < 0 || ni >= sources.length) return;
  var item = sources.splice(si, 1)[0];
  sources.splice(ni, 0, item);
  getFolderSources(folder);
  renderCollections();
}

function catalogSourceLabel(src) {
  if (String(src.provider || 'addon').toLowerCase() === 'tmdb') return tmdbSourceLabel(src);
  if (String(src.provider || 'addon').toLowerCase() === 'trakt') return traktSourceLabel(src);
  var match = availableCatalogs.find(function(c) {
    return c.key === src.addonId + '_' + src.type + '_' + src.catalogId;
  });
  if (match) return match.catalogName + ' - ' + localizedCatalogType(match.type) + ' (' + match.addonName + ')';
  return src.catalogId + ' - ' + localizedCatalogType(src.type) + ' (' + src.addonId + ')';
}

function tmdbSourceLabel(src) {
  var media = src.mediaType === 'TV' ? i18n.seriesPlural : i18n.movies;
  var type = src.tmdbSourceType || 'DISCOVER';
  var title = src.title || tmdbDefaultTitle(type);
  return title + ' - ' + typeLabel(type) + ' (' + media + ')';
}

function traktSourceLabel(src) {
  var media = src.mediaType === 'TV' ? i18n.seriesPlural : i18n.movies;
  var title = src.title || i18n.traktList + ' ' + (src.traktListId || '');
  return title + ' - ' + i18n.traktList + ' (' + media + ', ' + traktSortLabel(src.sortBy || 'rank') + ')';
}

function traktSortLabel(value) {
  if (value === 'added') return i18n.sortRecentlyAdded;
  if (value === 'title') return i18n.sortTitle;
  if (value === 'released') return i18n.sortReleased;
  if (value === 'popularity') return i18n.popular;
  if (value === 'votes') return i18n.sortVotes;
  return i18n.sortListOrder;
}

function typeLabel(value) {
  var type = String(value || '').toUpperCase();
  if (type === 'LIST') return i18n.tmdbDefaultList;
  if (type === 'COLLECTION') return i18n.tmdbCollection;
  if (type === 'COMPANY') return i18n.tmdbModeProduction;
  if (type === 'NETWORK') return i18n.tmdbModeNetwork;
  if (type === 'PERSON') return i18n.tmdbPersonCredits;
  if (type === 'DIRECTOR') return i18n.tmdbDirectorCredits;
  if (type === 'DISCOVER') return i18n.tmdbDefaultDiscover;
  return (value || '').toLowerCase().replace(/_/g, ' ').replace(/\b\w/g, function(c) { return c.toUpperCase(); });
}

function sortLabel(value) {
  if (value === 'original') return i18n.sortOriginal;
  if (value === 'vote_average.desc') return i18n.topRated;
  if (value === 'vote_count.desc') return i18n.mostVoted;
  if (value === 'primary_release_date.desc' || value === 'first_air_date.desc') return i18n.recent;
  return i18n.popular;
}

function tmdbFiltersFromInputs(ci, fi) {
  function value(id) {
    var el = document.getElementById(id + '-' + ci + '-' + fi);
    return el && el.value.trim() ? el.value.trim() : null;
  }
  function numberValue(id) {
    var raw = value(id);
    return raw ? Number(raw) : null;
  }
  return {
    withGenres: value('tmdb-genres'),
    releaseDateGte: value('tmdb-release-gte'),
    releaseDateLte: value('tmdb-release-lte'),
    voteAverageGte: numberValue('tmdb-vote-gte'),
    voteAverageLte: numberValue('tmdb-vote-lte'),
    voteCountGte: numberValue('tmdb-vote-count-gte'),
    withOriginalLanguage: value('tmdb-language'),
    withOriginCountry: value('tmdb-country'),
    withKeywords: value('tmdb-keywords'),
    withCompanies: value('tmdb-companies'),
    withNetworks: value('tmdb-networks'),
    year: numberValue('tmdb-year'),
    watchRegion: value('tmdb-watch-region'),
    withWatchProviders: value('tmdb-watch-providers')
  };
}

function tmdbBuilderHtml(ci, fi, folder) {
  var mode = folder._tmdbBuilderMode || 'PRESETS';
  var modes = ['PRESETS', 'LIST', 'COMPANY', 'NETWORK', 'COLLECTION', 'PERSON', 'DIRECTOR', 'DISCOVER'];
  var html = '<div class="tmdb-mode-picker">';
  modes.forEach(function(item) {
    html += '<button class="tmdb-mode-btn' + (mode === item ? ' active' : '') + '" onclick="setTmdbBuilderMode(' + ci + ',' + fi + ',\'' + item + '\')">' + tmdbModeLabel(item) + '</button>';
  });
  html += '</div><div class="tmdb-helper">' + escapeHtml(tmdbModeHelp(mode)) + '</div>';
  if (mode === 'PRESETS') {
    html += '<div class="tmdb-preset-grid" style="margin-top:0.65rem">';
    TMDB_PRESETS.forEach(function(preset, index) {
      html += '<button class="tmdb-preset-card" onclick="addTmdbPreset(' + ci + ',' + fi + ',' + index + ')">' +
        '<span>' + escapeHtml(preset.title) + '<br><small style="color:rgba(255,255,255,0.35);font-weight:400">' + escapeHtml(tmdbSourceSubtitle(preset.source)) + '</small></span>' +
        '<span style="color:rgba(130,200,130,0.9);font-size:0.72rem;flex-shrink:0">' + escapeHtml(i18n.add) + '</span>' +
      '</button>';
    });
    html += '</div>';
    return html;
  }
  var needsId = mode !== 'DISCOVER';
  var showMedia = mode === 'COMPANY' || mode === 'PERSON' || mode === 'DIRECTOR' || mode === 'DISCOVER';
  var defaultSort = mode === 'LIST' || mode === 'COLLECTION' ? 'original' : 'popularity.desc';
  var idLabel = mode === 'LIST' ? i18n.tmdbPublicList :
    mode === 'COLLECTION' ? i18n.tmdbCollectionId :
    mode === 'COMPANY' ? i18n.tmdbCompanySearch :
    (mode === 'PERSON' || mode === 'DIRECTOR') ? i18n.tmdbPersonId : i18n.tmdbNetworkId;
  var idPlaceholder = mode === 'LIST' ? i18n.tmdbPlaceholderList :
    mode === 'COLLECTION' ? i18n.tmdbPlaceholderCollection :
    mode === 'COMPANY' ? i18n.tmdbPlaceholderCompany :
    (mode === 'PERSON' || mode === 'DIRECTOR') ? i18n.tmdbPlaceholderPerson : i18n.tmdbPlaceholderNetwork;
  var idHelper = mode === 'LIST' ? i18n.tmdbListHelper :
    mode === 'COLLECTION' ? i18n.tmdbCollectionHelper :
    mode === 'COMPANY' ? i18n.tmdbSearchHelper :
    (mode === 'PERSON' || mode === 'DIRECTOR') ? i18n.tmdbPersonHelper : i18n.tmdbNetworkHelper;
  html += '<div class="tmdb-source-grid" style="margin-top:0.65rem">';
  if (needsId) {
    html += '<label class="tmdb-helper">' + escapeHtml(idLabel) + '</label>' +
      '<input id="tmdb-id-' + ci + '-' + fi + '" class="tmdb-source-wide" type="text" inputmode="numeric" placeholder="' + escapeAttr(idPlaceholder) + '" onblur="autoFillTmdbSource(' + ci + ',' + fi + ')">' +
      '<div class="tmdb-helper">' + escapeHtml(idHelper) + '</div>';
  }
  html += '<label class="tmdb-helper">' + escapeHtml(i18n.tmdbDisplayTitle) + '</label>' +
    '<input id="tmdb-title-' + ci + '-' + fi + '" class="tmdb-source-wide" placeholder="' + escapeAttr(tmdbDefaultTitle(mode)) + '">' +
    '<div class="tmdb-helper">' + escapeHtml(i18n.tmdbTitleHelper) + '</div>';
  if (showMedia) {
    html += '<label class="tmdb-helper">' + escapeHtml(i18n.filterType) + '</label>' +
      '<select id="tmdb-media-' + ci + '-' + fi + '" onchange="refreshTmdbGenreChipLabels(' + ci + ',' + fi + ')">' +
      '<option value="MOVIE">' + escapeHtml(i18n.movie) + '</option>' +
      '<option value="TV">' + escapeHtml(i18n.series) + '</option>' +
    '</select>' +
      '<label class="tmdb-checkbox"><input id="tmdb-both-' + ci + '-' + fi + '" type="checkbox"> ' + escapeHtml(i18n.choiceBoth) + '</label>';
  } else {
    html += '<input id="tmdb-media-' + ci + '-' + fi + '" type="hidden" value="' + (mode === 'NETWORK' ? 'TV' : 'MOVIE') + '">';
  }
  html += '<label class="tmdb-helper">' + escapeHtml(i18n.filterSort) + '</label>' +
    '<select id="tmdb-sort-' + ci + '-' + fi + '">' +
    ((mode === 'LIST' || mode === 'COLLECTION') ? '<option value="original" selected>' + escapeHtml(i18n.sortOriginal) + '</option>' : '') +
    (mode === 'COLLECTION' ? '' : '<option value="popularity.desc"' + (defaultSort === 'popularity.desc' ? ' selected' : '') + '>' + escapeHtml(i18n.popular) + '</option>') +
    '<option value="vote_average.desc">' + escapeHtml(i18n.topRated) + '</option>' +
    '<option value="vote_count.desc">' + escapeHtml(i18n.mostVoted) + '</option>' +
    '<option value="' + (mode === 'NETWORK' ? 'first_air_date.desc' : 'primary_release_date.desc') + '">' + escapeHtml(i18n.recent) + '</option>' +
  '</select>';
  if (mode === 'DISCOVER') {
    html += tmdbQuickChipsHtml(ci, fi) +
      '<input id="tmdb-genres-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbGenres) + '">' +
      '<input id="tmdb-release-gte-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbDateFrom) + '">' +
      '<input id="tmdb-release-lte-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbDateTo) + '">' +
      '<input id="tmdb-vote-gte-' + ci + '-' + fi + '" type="number" step="0.1" min="0" max="10" placeholder="' + escapeAttr(i18n.tmdbRatingMin) + '">' +
      '<input id="tmdb-vote-lte-' + ci + '-' + fi + '" type="number" step="0.1" min="0" max="10" placeholder="' + escapeAttr(i18n.tmdbRatingMax) + '">' +
      '<input id="tmdb-vote-count-gte-' + ci + '-' + fi + '" type="number" min="0" inputmode="numeric" placeholder="' + escapeAttr(i18n.tmdbVotesMin) + '">' +
      '<input id="tmdb-language-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbLanguage) + '">' +
      '<input id="tmdb-country-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbCountry) + '">' +
      '<input id="tmdb-keywords-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbKeywords) + '">' +
      '<input id="tmdb-companies-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbCompanies) + '">' +
      '<input id="tmdb-networks-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbNetworks) + '">' +
      '<input id="tmdb-year-' + ci + '-' + fi + '" type="number" min="1900" max="2100" inputmode="numeric" placeholder="' + escapeAttr(i18n.tmdbYear) + '">' +
      '<input id="tmdb-watch-providers-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbWatchProviders) + '">' +
      '<input id="tmdb-watch-region-' + ci + '-' + fi + '" placeholder="' + escapeAttr(i18n.tmdbWatchRegion) + '">';
  }
  html += '<button class="btn tmdb-source-wide" onclick="addTmdbSource(' + ci + ',' + fi + ')" style="padding:0.6rem;font-size:0.8rem">' + i18n.addTmdb + '</button>' +
    '</div>' +
    '<div id="tmdb-error-' + ci + '-' + fi + '" style="display:none;color:rgba(207,102,121,0.9);font-size:0.75rem;margin-top:0.5rem"></div>';
  return html;
}

function traktBuilderHtml(ci, fi) {
  var html = '<div class="tmdb-source-grid" style="margin-top:0.65rem">';
  html += '<label class="tmdb-helper">' + escapeHtml(i18n.traktList) + '</label>' +
    '<input id="trakt-id-' + ci + '-' + fi + '" class="tmdb-source-wide" type="text" placeholder="' + escapeAttr(i18n.traktIdPlaceholder) + '" onblur="autoFillTraktSource(' + ci + ',' + fi + ')">';
  html += '<label class="tmdb-helper">' + escapeHtml(i18n.tmdbDisplayTitle) + '</label>' +
    '<input id="trakt-title-' + ci + '-' + fi + '" class="tmdb-source-wide" placeholder="' + escapeAttr(i18n.traktNamePlaceholder) + '">';
  html += '<label class="tmdb-helper">' + escapeHtml(i18n.filterType) + '</label>' +
    '<select id="trakt-media-' + ci + '-' + fi + '">' +
      '<option value="MOVIE">' + escapeHtml(i18n.movie) + '</option>' +
      '<option value="TV">' + escapeHtml(i18n.series) + '</option>' +
    '</select>' +
    '<label class="tmdb-checkbox"><input id="trakt-both-' + ci + '-' + fi + '" type="checkbox"> ' + escapeHtml(i18n.choiceBoth) + '</label>';
  html += '<label class="tmdb-helper">' + escapeHtml(i18n.filterSort) + '</label>' +
    '<select id="trakt-sort-' + ci + '-' + fi + '">' +
      '<option value="rank">' + escapeHtml(i18n.sortListOrder) + '</option>' +
      '<option value="added">' + escapeHtml(i18n.sortRecentlyAdded) + '</option>' +
      '<option value="title">' + escapeHtml(i18n.sortTitle) + '</option>' +
      '<option value="released">' + escapeHtml(i18n.sortReleased) + '</option>' +
      '<option value="popularity">' + escapeHtml(i18n.popular) + '</option>' +
      '<option value="votes">' + escapeHtml(i18n.sortVotes) + '</option>' +
    '</select>';
  html += '<label class="tmdb-helper">' + escapeHtml(i18n.traktDirection) + '</label>' +
    '<select id="trakt-sort-how-' + ci + '-' + fi + '">' +
      '<option value="asc">' + escapeHtml(i18n.traktAscending) + '</option>' +
      '<option value="desc">' + escapeHtml(i18n.traktDescending) + '</option>' +
    '</select>';
  html += '<button class="btn tmdb-source-wide" onclick="searchTraktSources(' + ci + ',' + fi + ')" style="padding:0.6rem;font-size:0.8rem">' + i18n.tmdbSearch + '</button>';
  html += '<button class="btn tmdb-source-wide" onclick="addTraktSource(' + ci + ',' + fi + ')" style="padding:0.6rem;font-size:0.8rem">' + i18n.addTrakt + '</button>' +
    '</div>' +
    '<div id="trakt-error-' + ci + '-' + fi + '" style="display:none;color:rgba(207,102,121,0.9);font-size:0.75rem;margin-top:0.5rem"></div>' +
    '<div class="tmdb-helper" style="margin-top:0.75rem">' + escapeHtml(i18n.traktSearchResults) + '</div>' +
    '<div id="trakt-results-' + ci + '-' + fi + '" class="tmdb-preset-grid" style="margin-top:0.5rem"></div>';
  return html;
}

function tmdbQuickChipsHtml(ci, fi) {
  return tmdbGenreChipGroupHtml(ci, fi) +
  tmdbChipGroupHtml(i18n.tmdbQuickLanguages, [
    ['English', 'tmdb-language', 'en'],
    ['Korean', 'tmdb-language', 'ko'],
    ['Japanese', 'tmdb-language', 'ja'],
    ['Hindi', 'tmdb-language', 'hi'],
    ['Spanish', 'tmdb-language', 'es']
  ], ci, fi) +
  tmdbChipGroupHtml(i18n.tmdbQuickCountries, [
    ['United States', 'tmdb-country', 'US'],
    ['Korea', 'tmdb-country', 'KR'],
    ['Japan', 'tmdb-country', 'JP'],
    ['India', 'tmdb-country', 'IN'],
    ['United Kingdom', 'tmdb-country', 'GB']
  ], ci, fi) +
  tmdbChipGroupHtml(i18n.tmdbQuickKeywords, [
    ['Superhero', 'tmdb-keywords', '9715'],
    ['Based on Novel', 'tmdb-keywords', '818'],
    ['Time Travel', 'tmdb-keywords', '4379'],
    ['Space', 'tmdb-keywords', '9882']
  ], ci, fi) +
  tmdbChipGroupHtml(i18n.tmdbQuickCompanies, [
    ['Marvel', 'tmdb-companies', '420'],
    ['Disney', 'tmdb-companies', '2'],
    ['Pixar', 'tmdb-companies', '3'],
    ['Lucasfilm', 'tmdb-companies', '1'],
    ['Warner Bros.', 'tmdb-companies', '174']
  ], ci, fi) +
  tmdbChipGroupHtml(i18n.tmdbQuickNetworks, [
    ['Netflix', 'tmdb-networks', '213'],
    ['HBO', 'tmdb-networks', '49'],
    ['Disney+', 'tmdb-networks', '2739'],
    ['Prime Video', 'tmdb-networks', '1024'],
    ['Hulu', 'tmdb-networks', '453']
  ], ci, fi) +
  tmdbChipGroupHtml(i18n.tmdbQuickWatchProviders, [
    ['Netflix', 'tmdb-watch-providers', '8'],
    ['Prime Video', 'tmdb-watch-providers', '119'],
    ['Disney+', 'tmdb-watch-providers', '337'],
    ['Apple TV+', 'tmdb-watch-providers', '350'],
    ['Hulu', 'tmdb-watch-providers', '15']
  ], ci, fi) +
  tmdbChipGroupHtml(i18n.tmdbQuickWatchRegions, [
    ['US', 'tmdb-watch-region', 'US'],
    ['UK', 'tmdb-watch-region', 'GB'],
    ['Canada', 'tmdb-watch-region', 'CA'],
    ['Australia', 'tmdb-watch-region', 'AU'],
    ['Germany', 'tmdb-watch-region', 'DE']
  ], ci, fi);
}

function tmdbGenreChipGroupHtml(ci, fi) {
  var chips = [
    ['Action', 'Drama', '28', '18'],
    ['Adventure', 'Comedy', '12', '35'],
    ['Animation', 'Animation', '16', '16'],
    ['Comedy', 'Crime', '35', '80'],
    ['Horror', 'Sci-Fi', '27', '10765'],
    ['Sci-Fi', 'Reality', '878', '10764']
  ];
  var html = '<div class="tmdb-helper">' + escapeHtml(i18n.tmdbQuickGenres) + '</div><div class="tmdb-mode-picker tmdb-source-wide">';
  chips.forEach(function(chip) {
    html += '<button class="tmdb-mode-btn" data-movie-label="' + escapeAttr(chip[0]) + '" data-tv-label="' + escapeAttr(chip[1]) + '" onclick="setTmdbGenreValue(' + ci + ',' + fi + ',\'' + escapeAttr(chip[2]) + '\',\'' + escapeAttr(chip[3]) + '\',this)">' + escapeHtml(chip[0]) + '</button>';
  });
  html += '</div>';
  return html;
}

function tmdbChipGroupHtml(label, chips, ci, fi) {
  var html = '<div class="tmdb-helper">' + escapeHtml(label) + '</div><div class="tmdb-mode-picker tmdb-source-wide">';
  chips.forEach(function(chip) {
    html += '<button class="tmdb-mode-btn" onclick="setTmdbFilterValue(\'' + chip[1] + '\',' + ci + ',' + fi + ',\'' + escapeAttr(chip[2]) + '\')">' + escapeHtml(chip[0]) + '</button>';
  });
  html += '</div>';
  return html;
}

function setTmdbFilterValue(prefix, ci, fi, value) {
  var el = document.getElementById(prefix + '-' + ci + '-' + fi);
  if (el) el.value = value;
}

function setTmdbGenreValue(ci, fi, movieValue, tvValue, button) {
  var mediaEl = document.getElementById('tmdb-media-' + ci + '-' + fi);
  var value = mediaEl && mediaEl.value === 'TV' ? tvValue : movieValue;
  var el = document.getElementById('tmdb-genres-' + ci + '-' + fi);
  if (el) el.value = value;
  if (button && mediaEl && mediaEl.value === 'TV' && button.dataset.tvLabel) {
    button.textContent = button.dataset.tvLabel;
  }
}

function refreshTmdbGenreChipLabels(ci, fi) {
  var mediaEl = document.getElementById('tmdb-media-' + ci + '-' + fi);
  var useTv = mediaEl && mediaEl.value === 'TV';
  var container = mediaEl ? mediaEl.closest('.tmdb-source-grid') : null;
  if (!container) return;
  container.querySelectorAll('[data-movie-label][data-tv-label]').forEach(function(button) {
    button.textContent = useTv ? button.dataset.tvLabel : button.dataset.movieLabel;
  });
}"""
