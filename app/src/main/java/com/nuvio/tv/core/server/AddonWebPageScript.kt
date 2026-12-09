package com.nuvio.tv.core.server

import com.nuvio.tv.R

/** The add-on page's script: state, strings, tabs, loading, and the add-on and Home layout lists. Part of [AddonWebPage], used exactly as written. */
internal fun AddonWebPageValues.stateScript(): String = """var addons = [];
var originalAddons = [];
var catalogs = [];
var originalCatalogs = [];
var collections = [];
var originalCollections = [];
var disabledCollectionKeys = [];
var originalDisabledCollectionKeys = [];
var availableCatalogs = [];
var followAddonsOrder = false;
var pollTimer = null;
var pollStartTime = 0;
var POLL_TIMEOUT = 120000;
var POLL_INTERVAL = 1500;

var i18n = {
  trackingConsentBody: '${jsString(R.string.addon_tracking_consent_body)}',
  newCollection: '${context.getString(R.string.collections_new).replace("'", "\\'")}',
  backdrop: '${context.getString(R.string.collections_editor_backdrop).replace("'", "\\'")}',
  pinAbove: '${context.getString(R.string.collections_editor_pin_above).replace("'", "\\'")}',
  focusGlow: '${context.getString(R.string.collections_editor_focus_glow).replace("'", "\\'")}',
  viewMode: '${context.getString(R.string.collections_editor_view_mode).replace("'", "\\'")}',
  tabs: '${context.getString(R.string.collections_editor_view_mode_tabs).replace("'", "\\'")}',
  rows: '${context.getString(R.string.collections_editor_view_mode_rows).replace("'", "\\'")}',
  followHome: '${context.getString(R.string.collections_editor_view_mode_follow).replace("'", "\\'")}',
  showAllTab: '${context.getString(R.string.collections_editor_show_all_tab).replace("'", "\\'")}',
  cover: '${context.getString(R.string.collections_editor_cover).replace("'", "\\'")}',
  coverNone: '${context.getString(R.string.collections_editor_cover_none).replace("'", "\\'")}',
  coverEmoji: '${context.getString(R.string.collections_editor_cover_emoji).replace("'", "\\'")}',
  coverImage: '${context.getString(R.string.collections_editor_cover_image_url).replace("'", "\\'")}',
  focusGif: '${context.getString(R.string.collections_editor_focus_gif).replace("'", "\\'")}',
  playGif: '${context.getString(R.string.collections_editor_play_gif).replace("'", "\\'")}',
  heroBackdrop: '${context.getString(R.string.collections_editor_hero_backdrop).replace("'", "\\'")}',
  heroVideo: '${context.getString(R.string.collections_editor_hero_video).replace("'", "\\'")}',
  titleLogo: '${context.getString(R.string.collections_editor_title_logo).replace("'", "\\'")}',
  tileShape: '${context.getString(R.string.collections_editor_tile_shape).replace("'", "\\'")}',
  hideTitle: '${context.getString(R.string.collections_editor_hide_title).replace("'", "\\'")}',
  catalogs: '${context.getString(R.string.collections_editor_catalogs).replace("'", "\\'")}',
  addCatalog: '${context.getString(R.string.collections_editor_add_catalog).replace("'", "\\'")}',
  addTmdb: '${context.getString(R.string.collections_editor_add_source).replace("'", "\\'")}',
  addTrakt: '${context.getString(R.string.collections_editor_add_trakt_source).replace("'", "\\'")}',
  tmdbSearch: '${context.getString(R.string.collections_editor_tmdb_search).replace("'", "\\'")}',
  tmdbSources: '${context.getString(R.string.collections_editor_tmdb_sources).replace("'", "\\'")}',
  traktSources: '${context.getString(R.string.collections_editor_trakt_sources).replace("'", "\\'")}',
  traktList: '${context.getString(R.string.collections_editor_trakt_list).replace("'", "\\'")}',
  traktSearchResults: '${context.getString(R.string.collections_editor_trakt_search_results).replace("'", "\\'")}',
  traktDirection: '${context.getString(R.string.collections_editor_trakt_direction).replace("'", "\\'")}',
  traktAscending: '${context.getString(R.string.collections_editor_trakt_ascending).replace("'", "\\'")}',
  traktDescending: '${context.getString(R.string.collections_editor_trakt_descending).replace("'", "\\'")}',
  tmdbIdOrUrl: '${context.getString(R.string.collections_editor_tmdb_id_or_url).replace("'", "\\'")}',
  tmdbPublicList: '${context.getString(R.string.collections_editor_tmdb_public_list).replace("'", "\\'")}',
  tmdbNetworkId: '${context.getString(R.string.collections_editor_tmdb_network_id).replace("'", "\\'")}',
  tmdbCollectionId: '${context.getString(R.string.collections_editor_tmdb_collection_id).replace("'", "\\'")}',
  tmdbCompanySearch: '${context.getString(R.string.collections_editor_tmdb_company_search).replace("'", "\\'")}',
  tmdbPersonId: '${context.getString(R.string.collections_editor_tmdb_person_id).replace("'", "\\'")}',
  tmdbDisplayTitle: '${context.getString(R.string.collections_editor_tmdb_display_title).replace("'", "\\'")}',
  tmdbTitleHelper: '${context.getString(R.string.collections_editor_tmdb_title_helper).replace("'", "\\'")}',
  tmdbHelpPresets: '${context.getString(R.string.collections_editor_tmdb_help_presets).replace("'", "\\'")}',
  tmdbHelpList: '${context.getString(R.string.collections_editor_tmdb_help_list).replace("'", "\\'")}',
  tmdbHelpProduction: '${context.getString(R.string.collections_editor_tmdb_help_production).replace("'", "\\'")}',
  tmdbHelpNetwork: '${context.getString(R.string.collections_editor_tmdb_help_network).replace("'", "\\'")}',
  tmdbHelpCollection: '${context.getString(R.string.collections_editor_tmdb_help_collection).replace("'", "\\'")}',
  tmdbHelpPerson: '${context.getString(R.string.collections_editor_tmdb_help_person).replace("'", "\\'")}',
  tmdbHelpDirector: '${context.getString(R.string.collections_editor_tmdb_help_director).replace("'", "\\'")}',
  tmdbHelpDiscover: '${context.getString(R.string.collections_editor_tmdb_help_discover).replace("'", "\\'")}',
  tmdbSearchHelper: '${context.getString(R.string.collections_editor_tmdb_search_helper).replace("'", "\\'")}',
  tmdbCollectionHelper: '${context.getString(R.string.collections_editor_tmdb_collection_helper).replace("'", "\\'")}',
  tmdbNetworkHelper: '${context.getString(R.string.collections_editor_tmdb_network_helper).replace("'", "\\'")}',
  tmdbListHelper: '${context.getString(R.string.collections_editor_tmdb_list_helper).replace("'", "\\'")}',
  tmdbPersonHelper: '${context.getString(R.string.collections_editor_tmdb_person_helper).replace("'", "\\'")}',
  tmdbCollection: '${context.getString(R.string.collections_editor_tmdb_collection).replace("'", "\\'")}',
  filterType: '${context.getString(R.string.library_filter_type).replace("'", "\\'")}',
  filterSort: '${context.getString(R.string.library_filter_sort).replace("'", "\\'")}',
  movie: '${context.getString(R.string.type_movie).replace("'", "\\'")}',
  series: '${context.getString(R.string.type_series).replace("'", "\\'")}',
  popular: '${context.getString(R.string.tmdb_entity_rail_popular).replace("'", "\\'")}',
  topRated: '${context.getString(R.string.tmdb_entity_rail_top_rated).replace("'", "\\'")}',
  mostVoted: '${context.getString(R.string.tmdb_entity_rail_most_voted).replace("'", "\\'")}',
  recent: '${context.getString(R.string.tmdb_entity_rail_recent).replace("'", "\\'")}',
  tmdbQuickGenres: '${context.getString(R.string.collections_editor_tmdb_quick_genres).replace("'", "\\'")}',
  tmdbQuickLanguages: '${context.getString(R.string.collections_editor_tmdb_quick_languages).replace("'", "\\'")}',
  tmdbQuickCountries: '${context.getString(R.string.collections_editor_tmdb_quick_countries).replace("'", "\\'")}',
  tmdbQuickKeywords: '${context.getString(R.string.collections_editor_tmdb_quick_keywords).replace("'", "\\'")}',
  tmdbQuickCompanies: '${context.getString(R.string.collections_editor_tmdb_quick_companies).replace("'", "\\'")}',
  tmdbQuickNetworks: '${context.getString(R.string.collections_editor_tmdb_quick_networks).replace("'", "\\'")}',
  tmdbGenres: '${context.getString(R.string.collections_editor_tmdb_genres).replace("'", "\\'")}',
  tmdbDateFrom: '${context.getString(R.string.collections_editor_tmdb_date_from).replace("'", "\\'")}',
  tmdbDateTo: '${context.getString(R.string.collections_editor_tmdb_date_to).replace("'", "\\'")}',
  tmdbRatingMin: '${context.getString(R.string.collections_editor_tmdb_rating_min).replace("'", "\\'")}',
  tmdbRatingMax: '${context.getString(R.string.collections_editor_tmdb_rating_max).replace("'", "\\'")}',
  tmdbVotesMin: '${context.getString(R.string.collections_editor_tmdb_votes_min).replace("'", "\\'")}',
  tmdbLanguage: '${context.getString(R.string.collections_editor_tmdb_language).replace("'", "\\'")}',
  tmdbCountry: '${context.getString(R.string.collections_editor_tmdb_country).replace("'", "\\'")}',
  tmdbKeywords: '${context.getString(R.string.collections_editor_tmdb_keywords).replace("'", "\\'")}',
  tmdbCompanies: '${context.getString(R.string.collections_editor_tmdb_companies).replace("'", "\\'")}',
  tmdbNetworks: '${context.getString(R.string.collections_editor_tmdb_networks).replace("'", "\\'")}',
  tmdbYear: '${context.getString(R.string.collections_editor_tmdb_year).replace("'", "\\'")}',
  tmdbWatchProviders: '${context.getString(R.string.collections_editor_tmdb_watch_providers).replace("'", "\\'")}',
  tmdbWatchRegion: '${context.getString(R.string.collections_editor_tmdb_watch_region).replace("'", "\\'")}',
  tmdbQuickWatchProviders: '${context.getString(R.string.collections_editor_tmdb_quick_watch_providers).replace("'", "\\'")}',
  tmdbQuickWatchRegions: '${context.getString(R.string.collections_editor_tmdb_quick_watch_regions).replace("'", "\\'")}',
  addFolder: '${context.getString(R.string.collections_editor_add_folder).replace("'", "\\'")}',
  newFolder: '${jsString(R.string.collections_editor_new_folder)}',
  folders: '${context.getString(R.string.collections_editor_folders).replace("'", "\\'")}',
  hidden: '${context.getString(R.string.web_badge_disabled).replace("'", "\\'")}',
  display: '${context.getString(R.string.collections_editor_display).replace("'", "\\'")}',
  shape: '${context.getString(R.string.collections_editor_tile_shape).replace("'", "\\'")}',
  shapePoster: '${context.getString(R.string.collections_editor_shape_poster).replace("'", "\\'")}',
  shapeWide: '${context.getString(R.string.collections_editor_shape_wide).replace("'", "\\'")}',
  shapeSquare: '${context.getString(R.string.collections_editor_shape_square).replace("'", "\\'")}',
  tapToPickEmoji: '${context.getString(R.string.collections_editor_cover_emoji).replace("'", "\\'")}',
  added: '${jsString(R.string.web_source_added)}',
  add: '+ ${jsString(R.string.web_btn_add)}',
  movies: '${jsString(R.string.type_movies)}',
  seriesPlural: '${jsString(R.string.type_series_plural)}',
  collectionNamePlaceholder: '${jsString(R.string.collections_editor_placeholder_name)}',
  backdropPlaceholder: '${jsString(R.string.collections_editor_placeholder_backdrop)}',
  folderPlaceholder: '${jsString(R.string.collections_editor_placeholder_folder)}',
  searchEmojiPlaceholder: '${jsString(R.string.collections_editor_search_emoji_placeholder)}',
  coverImagePlaceholder: '${jsString(R.string.collections_editor_placeholder_cover_image)}',
  focusGifPlaceholder: '${jsString(R.string.collections_editor_placeholder_gif)}',
  heroBackdropPlaceholder: '${jsString(R.string.collections_editor_placeholder_hero_backdrop)}',
  heroVideoPlaceholder: '${jsString(R.string.collections_editor_placeholder_hero_video)}',
  titleLogoPlaceholder: '${jsString(R.string.collections_editor_placeholder_title_logo)}',
  filterActiveSourcesPlaceholder: '${jsString(R.string.collections_editor_filter_active_sources_placeholder)}',
  searchCatalogsPlaceholder: '${jsString(R.string.collections_editor_search_catalogs_placeholder)}',
  tmdbDefaultList: '${jsString(R.string.collections_editor_tmdb_default_list)}',
  tmdbDefaultProduction: '${jsString(R.string.collections_editor_tmdb_default_production)}',
  tmdbDefaultNetwork: '${jsString(R.string.collections_editor_tmdb_default_network)}',
  tmdbDefaultDiscover: '${jsString(R.string.collections_editor_tmdb_default_discover)}',
  tmdbMovieCollection: '${jsString(R.string.collections_editor_tmdb_movie_collection)}',
  tmdbModePresets: '${jsString(R.string.collections_editor_tmdb_mode_presets)}',
  tmdbModePublicList: '${jsString(R.string.collections_editor_tmdb_mode_public_list)}',
  tmdbModeProduction: '${jsString(R.string.collections_editor_tmdb_mode_production)}',
  tmdbModeNetwork: '${jsString(R.string.collections_editor_tmdb_mode_network)}',
  tmdbModePerson: '${jsString(R.string.collections_editor_tmdb_mode_person)}',
  tmdbModeDirector: '${jsString(R.string.collections_editor_tmdb_mode_director)}',
  tmdbModeCustom: '${jsString(R.string.collections_editor_tmdb_mode_custom)}',
  tmdbPersonCredits: '${jsString(R.string.collections_editor_tmdb_person_credits)}',
  tmdbDirectorCredits: '${jsString(R.string.collections_editor_tmdb_director_credits)}',
  tmdbPlaceholderList: '${jsString(R.string.collections_editor_tmdb_placeholder_list)}',
  tmdbPlaceholderCollection: '${jsString(R.string.collections_editor_tmdb_placeholder_collection)}',
  tmdbPlaceholderCompany: '${jsString(R.string.collections_editor_tmdb_placeholder_company)}',
  tmdbPlaceholderNetwork: '${jsString(R.string.collections_editor_tmdb_placeholder_network)}',
  tmdbPlaceholderPerson: '${jsString(R.string.collections_editor_tmdb_person_placeholder)}',
  traktIdPlaceholder: '${jsString(R.string.collections_editor_trakt_id_placeholder)}',
  traktNamePlaceholder: '${jsString(R.string.collection_editor_trakt_name_placeholder)}',
  sortOriginal: '${jsString(R.string.collections_editor_sort_original)}',
  sortListOrder: '${jsString(R.string.collections_editor_sort_list_order)}',
  sortRecentlyAdded: '${jsString(R.string.collections_editor_sort_recently_added)}',
  sortTitle: '${jsString(R.string.collections_editor_sort_title)}',
  sortReleased: '${jsString(R.string.collections_editor_sort_released)}',
  sortVotes: '${jsString(R.string.collections_editor_sort_votes)}',
  choiceBoth: '${jsString(R.string.collection_editor_choice_both)}',
  show: '${jsString(R.string.web_title_show)}',
  hide: '${jsString(R.string.web_title_hide)}',
  remove: '${jsString(R.string.web_btn_remove)}',
  sendToTop: '${jsString(R.string.web_order_send_to_top)}',
  sendToBottom: '${jsString(R.string.web_order_send_to_bottom)}',
  moveUp: '${jsString(R.string.cd_move_up)}',
  moveDown: '${jsString(R.string.cd_move_down)}',
  issueSingular: '${jsString(R.string.web_issue_singular)}',
  issuePlural: '${jsString(R.string.web_issue_plural)}',
  sourceSingular: '${jsString(R.string.web_source_singular)}',
  sourcePlural: '${jsString(R.string.web_source_plural)}',
  noSourcesAdded: '${jsString(R.string.web_no_sources_added)}',
  selectFileFirst: '${jsString(R.string.web_import_select_file_first)}',
  enterUrl: '${jsString(R.string.web_import_enter_url)}',
  failedFetchUrl: '${jsString(R.string.web_import_failed_fetch_url)}',
  noJsonProvided: '${jsString(R.string.web_import_no_json)}',
  expectedJsonArray: '${jsString(R.string.web_import_expected_array)}',
  emptyJsonArray: '${jsString(R.string.web_import_empty_array)}',
  invalidJson: '${jsString(R.string.web_import_invalid_json)}',
  importSuccess: '${jsString(R.string.web_import_success)}',
  importCollectionInvalidId: '${jsString(R.string.web_import_error_collection_invalid_id)}',
  importCollectionInvalidTitle: '${jsString(R.string.web_import_error_collection_invalid_title)}',
  importCollectionFoldersArray: '${jsString(R.string.web_import_error_collection_folders_array)}',
  importFolderInvalidFormat: '${jsString(R.string.web_import_error_folder_invalid_format)}',
  importFolderMissingId: '${jsString(R.string.web_import_error_folder_missing_id)}',
  importFolderMissingTitle: '${jsString(R.string.web_import_error_folder_missing_title)}',
  importSourcesArray: '${jsString(R.string.web_import_error_sources_array)}',
  importInvalidTileShape: '${jsString(R.string.web_import_error_invalid_tile_shape)}',
  importSourceInvalidFormat: '${jsString(R.string.web_import_error_source_invalid_format)}',
  importSourceMissingAddonFields: '${jsString(R.string.web_import_error_source_missing_addon_fields)}',
  importSourceMissingTmdbType: '${jsString(R.string.web_import_error_source_missing_tmdb_type)}',
  importSourceMissingTraktId: '${jsString(R.string.web_import_error_source_missing_trakt_id)}',
  errorValidTmdbId: '${jsString(R.string.collections_editor_error_valid_tmdb_id_or_url)}',
  errorLoadTmdbSource: '${jsString(R.string.collections_editor_error_load_tmdb_source)}',
  errorLoadTraktList: '${jsString(R.string.collections_editor_error_load_trakt_list)}'
  };
var connectionLost = false;
var consecutiveErrors = 0;
var allowAddonManagement = ${allowAddonManagement.toString().lowercase()};
var allowCatalogManagement = ${allowCatalogManagement.toString().lowercase()};
var allowCollectionManagement = ${allowCollectionManagement.toString().lowercase()};
var availableTabs = $availableTabsJs;
var successStatusMessage = '${successStatusMessage.replace("'", "\\'")}';
var activeTab = '$defaultTab';

function switchTab(tab) {
  if (availableTabs.indexOf(tab) < 0) return;
  activeTab = tab;
  document.querySelectorAll('.tab').forEach(function(t, i) {
    t.classList.toggle('active', availableTabs[i] === tab);
  });
  document.querySelectorAll('.tab-content').forEach(function(tc) {
    tc.classList.remove('active');
  });
  var target = document.getElementById('tab-' + tab);
  if (target) target.classList.add('active');
}

function buildUnifiedCatalogList() {
  // Server now sends catalogs with collections already interleaved in saved order.
  // Just mark collection entries with extra flags for the UI.
  catalogs.forEach(function(c) {
    if (c.key && c.key.indexOf('collection_') === 0) {
      c.isCollection = true;
      c.collectionId = c.key.replace('collection_', '');
    }
  });
}

function generateId() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
    var r = Math.random() * 16 | 0;
    return (c === 'x' ? r : (r & 0x3 | 0x8)).toString(16);
  });
}

function addonSourceFromCatalog(src) {
  return {
    provider: 'addon',
    addonId: src.addonId,
    type: src.type,
    catalogId: src.catalogId,
    genre: src.genre || null
  };
}

function isAddonSource(src) {
  return !src.provider || String(src.provider).toLowerCase() === 'addon';
}

function getFolderSources(folder) {
  if (!Array.isArray(folder.sources)) {
    folder.sources = (folder.catalogSources || []).map(addonSourceFromCatalog);
  }
  folder.catalogSources = folder.sources
    .filter(isAddonSource)
    .map(function(src) {
      return {
        addonId: src.addonId,
        type: src.type,
        catalogId: src.catalogId,
        genre: src.genre || null
      };
    });
  return folder.sources;
}

function normalizeCollectionsForEditing(items) {
  (items || []).forEach(function(col) {
    (col.folders || []).forEach(function(folder) {
      getFolderSources(folder);
    });
  });
  return items || [];
}

function tmdbDefaultTitle(type) {
  if (type === 'LIST') return i18n.tmdbDefaultList;
  if (type === 'COLLECTION') return i18n.tmdbCollection;
  if (type === 'COMPANY') return i18n.tmdbDefaultProduction;
  if (type === 'NETWORK') return i18n.tmdbDefaultNetwork;
  if (type === 'PERSON') return i18n.tmdbPersonCredits;
  if (type === 'DIRECTOR') return i18n.tmdbDirectorCredits;
  return i18n.tmdbDefaultDiscover;
}

var TMDB_PRESETS = [
  { title: 'Marvel Studios', source: { provider: 'tmdb', tmdbSourceType: 'COMPANY', title: 'Marvel Studios', tmdbId: 420, mediaType: 'MOVIE', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Walt Disney Pictures', source: { provider: 'tmdb', tmdbSourceType: 'COMPANY', title: 'Walt Disney Pictures', tmdbId: 2, mediaType: 'MOVIE', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Pixar', source: { provider: 'tmdb', tmdbSourceType: 'COMPANY', title: 'Pixar', tmdbId: 3, mediaType: 'MOVIE', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Lucasfilm', source: { provider: 'tmdb', tmdbSourceType: 'COMPANY', title: 'Lucasfilm', tmdbId: 1, mediaType: 'MOVIE', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Warner Bros.', source: { provider: 'tmdb', tmdbSourceType: 'COMPANY', title: 'Warner Bros.', tmdbId: 174, mediaType: 'MOVIE', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Netflix', source: { provider: 'tmdb', tmdbSourceType: 'NETWORK', title: 'Netflix', tmdbId: 213, mediaType: 'TV', sortBy: 'popularity.desc', filters: {} } },
  { title: 'HBO', source: { provider: 'tmdb', tmdbSourceType: 'NETWORK', title: 'HBO', tmdbId: 49, mediaType: 'TV', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Disney+', source: { provider: 'tmdb', tmdbSourceType: 'NETWORK', title: 'Disney+', tmdbId: 2739, mediaType: 'TV', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Prime Video', source: { provider: 'tmdb', tmdbSourceType: 'NETWORK', title: 'Prime Video', tmdbId: 1024, mediaType: 'TV', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Hulu', source: { provider: 'tmdb', tmdbSourceType: 'NETWORK', title: 'Hulu', tmdbId: 453, mediaType: 'TV', sortBy: 'popularity.desc', filters: {} } },
  { title: 'Apple TV+', source: { provider: 'tmdb', tmdbSourceType: 'NETWORK', title: 'Apple TV+', tmdbId: 2552, mediaType: 'TV', sortBy: 'popularity.desc', filters: {} } }
];

function tmdbModeLabel(mode) {
  if (mode === 'PRESETS') return i18n.tmdbModePresets;
  if (mode === 'LIST') return i18n.tmdbModePublicList;
  if (mode === 'COLLECTION') return i18n.tmdbCollection;
  if (mode === 'COMPANY') return i18n.tmdbModeProduction;
  if (mode === 'NETWORK') return i18n.tmdbModeNetwork;
  if (mode === 'PERSON') return i18n.tmdbModePerson;
  if (mode === 'DIRECTOR') return i18n.tmdbModeDirector;
  return i18n.tmdbModeCustom;
}

function tmdbModeHelp(mode) {
  if (mode === 'PRESETS') return i18n.tmdbHelpPresets;
  if (mode === 'LIST') return i18n.tmdbHelpList;
  if (mode === 'COLLECTION') return i18n.tmdbHelpCollection;
  if (mode === 'COMPANY') return i18n.tmdbHelpProduction;
  if (mode === 'NETWORK') return i18n.tmdbHelpNetwork;
  if (mode === 'PERSON') return i18n.tmdbHelpPerson;
  if (mode === 'DIRECTOR') return i18n.tmdbHelpDirector;
  return i18n.tmdbHelpDiscover;
}

function setTmdbBuilderMode(ci, fi, mode) {
  collections[ci].folders[fi]._tmdbBuilderMode = mode;
  renderCollections();
}

function cloneTmdbSource(source) {
  return JSON.parse(JSON.stringify(source));
}

async function addTmdbPreset(ci, fi, presetIndex) {
  var folder = collections[ci].folders[fi];
  var preset = TMDB_PRESETS[presetIndex];
  if (!preset) return;
  var metadata = await loadTmdbMetadata(preset.source.tmdbSourceType, preset.source.tmdbId);
  applyTmdbMetadataToFolder(ci, fi, metadata, false);
  getFolderSources(folder).push(cloneTmdbSource(preset.source));
  getFolderSources(folder);
  renderCollections();
}

function tmdbSourceSubtitle(src) {
  var media = src.mediaType === 'TV' ? i18n.seriesPlural : i18n.movies;
  if (src.tmdbSourceType === 'NETWORK') return [i18n.tmdbModeNetwork, i18n.seriesPlural].join(' • ');
  if (src.tmdbSourceType === 'COMPANY') return [i18n.tmdbModeProduction, media, sortLabel(src.sortBy || 'popularity.desc')].join(' • ');
  if (src.tmdbSourceType === 'COLLECTION') return i18n.tmdbCollection;
  if (src.tmdbSourceType === 'LIST') return i18n.tmdbDefaultList;
  if (src.tmdbSourceType === 'PERSON') return [i18n.tmdbPersonCredits, media, sortLabel(src.sortBy || 'popularity.desc')].join(' • ');
  if (src.tmdbSourceType === 'DIRECTOR') return [i18n.tmdbDirectorCredits, media, sortLabel(src.sortBy || 'popularity.desc')].join(' • ');
  return [i18n.tmdbDefaultDiscover, media, sortLabel(src.sortBy || 'popularity.desc')].join(' • ');
}

var EMOJI_CATEGORIES = [
  {name:'${jsString(R.string.collections_editor_emoji_category_streaming)}', emojis:['🎬','🎭','🎥','📺','🍿','🎞️','📽️','🎦','📡','📻']},
  {name:'${jsString(R.string.collections_editor_emoji_category_genres)}', emojis:['💀','👻','🔪','💣','🚀','🛸','🧙','🦸','🧟','🤖','💘','😂','😱','🤯','🥺','😈']},
  {name:'${jsString(R.string.collections_editor_emoji_category_sports)}', emojis:['⚽','🏀','🏈','⚾','🎾','🏐','🏒','🥊','🏎️','🏆','🎯','🏋️']},
  {name:'${jsString(R.string.collections_editor_emoji_category_music)}', emojis:['🎵','🎶','🎤','🎸','🥁','🎹','🎷','🎺','🎻','🪗']},
  {name:'${jsString(R.string.collections_editor_emoji_category_nature)}', emojis:['🌍','🌊','🏔️','🌋','🌅','🌙','⭐','🔥','❄️','🌈','🌸','🍀']},
  {name:'${jsString(R.string.collections_editor_emoji_category_animals)}', emojis:['🐕','🐈','🦁','🐻','🦊','🐺','🦅','🐉','🦋','🐬','🦈','🐙']},
  {name:'${jsString(R.string.collections_editor_emoji_category_food)}', emojis:['🍕','🍔','🍣','🍜','🍩','🍰','🍷','🍺','☕','🧁','🌮','🥗']},
  {name:'${jsString(R.string.collections_editor_emoji_category_travel)}', emojis:['✈️','🚂','🚗','⛵','🏖️','🗼','🏰','🗽','🎡','🏕️','🌆','🛣️']},
  {name:'${jsString(R.string.collections_editor_emoji_category_people)}', emojis:['👨‍👩‍👧‍👦','👫','👶','🧒','👩','👨','🧓','💃','🕺','🥷','🧑‍🚀','🧑‍🎨']},
  {name:'${jsString(R.string.collections_editor_emoji_category_objects)}', emojis:['📱','💻','🎮','🕹️','📷','🔮','💡','🔑','💎','🎁','📚','✏️']},
  {name:'${jsString(R.string.collections_editor_emoji_category_flags)}', emojis:[
    '🏳️‍🌈','🏴‍☠️',
    '🇦🇫','🇦🇱','🇩🇿','🇦🇸','🇦🇩','🇦🇴','🇦🇮','🇦🇬','🇦🇷','🇦🇲','🇦🇼','🇦🇺',
    '🇦🇹','🇦🇿','🇧🇸','🇧🇭','🇧🇩','🇧🇧','🇧🇾','🇧🇪','🇧🇿','🇧🇯','🇧🇲','🇧🇹',
    '🇧🇴','🇧🇦','🇧🇼','🇧🇷','🇧🇳','🇧🇬','🇧🇫','🇧🇮','🇰🇭','🇨🇲','🇨🇦','🇨🇻',
    '🇨🇫','🇹🇩','🇨🇱','🇨🇳','🇨🇴','🇰🇲','🇨🇬','🇨🇩','🇨🇷','🇨🇮','🇭🇷','🇨🇺',
    '🇨🇼','🇨🇾','🇨🇿','🇩🇰','🇩🇯','🇩🇲','🇩🇴','🇪🇨','🇪🇬','🇸🇻','🇬🇶','🇪🇷',
    '🇪🇪','🇸🇿','🇪🇹','🇫🇯','🇫🇮','🇫🇷','🇬🇦','🇬🇲','🇬🇪','🇩🇪','🇬🇭','🇬🇷',
    '🇬🇩','🇬🇹','🇬🇳','🇬🇼','🇬🇾','🇭🇹','🇭🇳','🇭🇰','🇭🇺','🇮🇸','🇮🇳','🇮🇩',
    '🇮🇷','🇮🇶','🇮🇪','🇮🇱','🇮🇹','🇯🇲','🇯🇵','🇯🇴','🇰🇿','🇰🇪','🇰🇮','🇰🇼',
    '🇰🇬','🇱🇦','🇱🇻','🇱🇧','🇱🇸','🇱🇷','🇱🇾','🇱🇮','🇱🇹','🇱🇺','🇲🇴','🇲🇬',
    '🇲🇼','🇲🇾','🇲🇻','🇲🇱','🇲🇹','🇲🇷','🇲🇺','🇲🇽','🇫🇲','🇲🇩','🇲🇨','🇲🇳',
    '🇲🇪','🇲🇦','🇲🇿','🇲🇲','🇳🇦','🇳🇷','🇳🇵','🇳🇱','🇳🇿','🇳🇮','🇳🇪','🇳🇬',
    '🇰🇵','🇲🇰','🇳🇴','🇴🇲','🇵🇰','🇵🇼','🇵🇸','🇵🇦','🇵🇬','🇵🇾','🇵🇪','🇵🇭',
    '🇵🇱','🇵🇹','🇵🇷','🇶🇦','🇷🇴','🇷🇺','🇷🇼','🇰🇳','🇱🇨','🇻🇨','🇼🇸','🇸🇲',
    '🇸🇹','🇸🇦','🇸🇳','🇷🇸','🇸🇨','🇸🇱','🇸🇬','🇸🇰','🇸🇮','🇸🇧','🇸🇴','🇿🇦',
    '🇰🇷','🇸🇸','🇪🇸','🇱🇰','🇸🇩','🇸🇷','🇸🇪','🇨🇭','🇸🇾','🇹🇼','🇹🇯','🇹🇿',
    '🇹🇭','🇹🇱','🇹🇬','🇹🇴','🇹🇹','🇹🇳','🇹🇷','🇹🇲','🇹🇻','🇺🇬','🇺🇦','🇦🇪',
    '🇬🇧','🇺🇸','🇺🇾','🇺🇿','🇻🇺','🇻🇪','🇻🇳','🇾🇪','🇿🇲','🇿🇼'
  ]},
  {name:'${jsString(R.string.collections_editor_emoji_category_symbols)}', emojis:['❤️','💜','💙','💚','💛','🧡','🖤','🤍','✅','❌','⚡','💯']}
];

var openEmojiPicker = null;
var expandedCollection = null; // ci index of expanded collection, null = all collapsed
var expandedFolder = null; // 'ci-fi' key of expanded folder, null = all collapsed

function toggleCollectionExpand(ci) {
  expandedCollection = (expandedCollection === ci) ? null : ci;
  expandedFolder = null; // collapse any open folder when switching collection
  renderCollections();
}

function toggleFolderExpand(ci, fi) {
  var key = ci + '-' + fi;
  expandedFolder = (expandedFolder === key) ? null : key;
  renderCollections();
}

function toggleEmojiPicker(ci, fi) {
  var id = 'emoji-grid-' + ci + '-' + fi;
  var el = document.getElementById(id);
  if (!el) return;
  if (openEmojiPicker && openEmojiPicker !== id) {
    var prev = document.getElementById(openEmojiPicker);
    if (prev) prev.classList.remove('open');
  }
  el.classList.toggle('open');
  openEmojiPicker = el.classList.contains('open') ? id : null;
}

function selectEmoji(ci, fi, catIdx, emojiIdx) {
  var emoji = EMOJI_CATEGORIES[catIdx].emojis[emojiIdx];
  collections[ci].folders[fi].coverEmoji = emoji;
  var el = document.getElementById('emoji-grid-' + ci + '-' + fi);
  if (el) el.classList.remove('open');
  openEmojiPicker = null;
  renderCollections();
}

function clearEmoji(ci, fi) {
  collections[ci].folders[fi].coverEmoji = null;
  renderCollections();
}

function filterEmoji(ci, fi, query) {
  var container = document.getElementById('emoji-cells-' + ci + '-' + fi);
  if (!container) return;
  var q = query.toLowerCase();
  var sections = container.querySelectorAll('[data-cat]');
  sections.forEach(function(sec) {
    var catName = sec.getAttribute('data-cat').toLowerCase();
    var cells = sec.querySelectorAll('.emoji-cell');
    var anyVisible = false;
    cells.forEach(function(cell) {
      var show = !q || catName.indexOf(q) >= 0;
      cell.style.display = show ? '' : 'none';
      if (show) anyVisible = true;
    });
    var label = sec.querySelector('.emoji-cat-label');
    if (label) label.style.display = anyVisible ? '' : 'none';
  });
}

function filterCatalogSources(ci, fi, query) {
  var container = document.getElementById('src-list-' + ci + '-' + fi);
  if (!container) return;
  var q = query.toLowerCase();
  var items = container.children;
  for (var i = 0; i < items.length; i++) {
    var text = items[i].getAttribute('data-label') || '';
    items[i].style.display = (!q || text.toLowerCase().indexOf(q) >= 0) ? '' : 'none';
  }
}

function filterActiveSources(ci, fi, query) {
  var container = document.getElementById('active-src-list-' + ci + '-' + fi);
  if (!container) return;
  var q = query.toLowerCase();
  if (q) { container.classList.add('sources-filtering'); }
  else { container.classList.remove('sources-filtering'); }
  var items = container.querySelectorAll('.source-item');
  for (var i = 0; i < items.length; i++) {
    var text = items[i].textContent || '';
    items[i].style.display = (!q || text.toLowerCase().indexOf(q) >= 0) ? '' : 'none';
  }
}

async function fetchWithTimeout(url, options, timeoutMs) {
  var controller = new AbortController();
  var timer = setTimeout(function() { controller.abort(); }, timeoutMs);
  try {
    var opts = options || {};
    opts.signal = controller.signal;
    return await fetch(url, opts);
  } finally {
    clearTimeout(timer);
  }
}

async function loadState() {
  try {
    var res = await fetchWithTimeout('/api/state', {}, 5000);
    var state = await res.json();
    addons = state.addons || [];
    catalogs = state.catalogs || [];
    collections = normalizeCollectionsForEditing(state.collections || []);
    disabledCollectionKeys = (state.disabledCollectionKeys || []).slice();
    followAddonsOrder = state.followAddonsOrder || false;
    originalAddons = JSON.parse(JSON.stringify(addons));
    originalCatalogs = JSON.parse(JSON.stringify(catalogs));
    originalCollections = JSON.parse(JSON.stringify(collections));
    originalDisabledCollectionKeys = disabledCollectionKeys.slice();
    availableCatalogs = catalogs.map(function(c) {
      return { key: c.key, addonName: c.addonName, catalogName: c.catalogName, type: c.type,
        addonId: c.key.split('_')[0] || '', catalogId: c.key.split('_').slice(2).join('_') || '' };
    });
    buildUnifiedCatalogList();
    setConnectionLost(false);
    renderAddons();
    renderCatalogs();
    renderCollections();
  } catch (e) {
    setConnectionLost(true);
  }
}

function setConnectionLost(lost) {
  connectionLost = lost;
  document.getElementById('connectionBar').className = 'connection-bar' + (lost ? ' visible' : '');
}

function renderAddons() {
  if (!allowAddonManagement) return;
  var list = document.getElementById('addonList');
  var empty = document.getElementById('emptyState');
  if (!list || !empty) return;
  list.innerHTML = '';
  if (addons.length === 0) {
    empty.style.display = 'block';
    return;
  }
  empty.style.display = 'none';
  addons.forEach(function(addon, i) {
    var li = document.createElement('li');
    li.className = 'addon-item';

    var isFirst = (i === 0);
    var isLast = (i === addons.length - 1);

    li.innerHTML =
      '<div class="addon-order">' +
        '<button class="btn-order" onclick="moveAddon(' + i + ',-1)"' + (isFirst ? ' disabled' : '') + '>' +
          '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M18 15l-6-6-6 6"/></svg>' +
        '</button>' +
        '<button class="btn-order" onclick="moveAddon(' + i + ',1)"' + (isLast ? ' disabled' : '') + '>' +
          '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6"/></svg>' +
        '</button>' +
      '</div>' +
      '<div class="addon-info">' +
        '<div class="addon-name">' + escapeHtml(addon.name || addon.url) +
          (addon.isNew ? '<span class="badge-new">${context.getString(R.string.web_badge_new).replace("'", "\\'")}</span>' : '') +
        '</div>' +
        (addon.description ? '<div class="addon-desc">' + escapeHtml(addon.description) + '</div>' : '') +
        '<div class="addon-url">' + escapeHtml(addon.url) + '</div>' +
      '</div>' +
      '<div class="addon-actions">' +
        '<button class="btn btn-remove" onclick="removeAddon(' + i + ')">${context.getString(R.string.web_btn_remove).replace("'", "\\'")}</button>' +
      '</div>';

    list.appendChild(li);
  });
}

function renderCatalogs() {
  if (!allowCatalogManagement) return;
  var list = document.getElementById('catalogList');
  var empty = document.getElementById('catalogEmptyState');
  if (!list || !empty) return;
  list.innerHTML = '';

  // Render follow addons order toggle
  var toggleDiv = document.getElementById('followAddonsToggle');
  if (toggleDiv) {
    var cb = document.getElementById('followAddonsCheckbox');
    if (cb) cb.checked = followAddonsOrder;
  }

  if (catalogs.length === 0) {
    empty.style.display = 'block';
    return;
  }

  empty.style.display = 'none';
  catalogs.forEach(function(catalog, i) {
    var li = document.createElement('li');
    li.className = 'addon-item';
    if (catalog.isDisabled) li.style.opacity = '0.45';

    var isFirst = (i === 0);
    var isLast = (i === catalogs.length - 1);
    var toggleClass = catalog.isDisabled ? 'btn btn-toggle disabled' : 'btn btn-toggle';
    var isCollection = catalog.isCollection || false;
    var typeDisplay = isCollection ? 'Collection' : formatCatalogTitle(catalog.catalogName, catalog.type);

    // In follow addons order mode, disable move buttons for non-collection items
    var moveDisabled = followAddonsOrder && !isCollection;
    var upDisabled = isFirst || moveDisabled;
    var downDisabled = isLast || moveDisabled;
    var topDisabled = isFirst || moveDisabled;
    var bottomDisabled = isLast || moveDisabled;

    li.innerHTML =
      '<div class="addon-order">' +
        '<button class="btn-order" onclick="moveCatalogToTop(' + i + ')"' + (topDisabled ? ' disabled' : '') + ' title="' + escapeAttr(i18n.sendToTop) + '">' +
          '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M18 11l-6-6-6 6"/><path d="M18 18l-6-6-6 6"/></svg>' +
        '</button>' +
        '<button class="btn-order" onclick="moveCatalog(' + i + ',-1)"' + (upDisabled ? ' disabled' : '') + ' title="' + escapeAttr(i18n.moveUp) + '">' +
          '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M18 15l-6-6-6 6"/></svg>' +
        '</button>' +
        '<button class="btn-order" onclick="moveCatalog(' + i + ',1)"' + (downDisabled ? ' disabled' : '') + ' title="' + escapeAttr(i18n.moveDown) + '">' +
          '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6"/></svg>' +
        '</button>' +
        '<button class="btn-order" onclick="moveCatalogToBottom(' + i + ')"' + (bottomDisabled ? ' disabled' : '') + ' title="' + escapeAttr(i18n.sendToBottom) + '">' +
          '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M6 6l6 6 6-6"/><path d="M6 13l6 6 6-6"/></svg>' +
        '</button>' +
      '</div>' +
      '<div class="catalog-info">' +
        '<div class="catalog-name">' + escapeHtml(formatCatalogTitle(catalog.catalogName, catalog.type)) +
          (isCollection ? '<span class="badge-collection">${context.getString(R.string.web_badge_collection).replace("'", "\\'")}</span>' : '') +
          (catalog.isDisabled ? '<span class="badge-disabled">${context.getString(R.string.web_badge_disabled).replace("'", "\\'")}</span>' : '') +
        '</div>' +
        '<div class="catalog-meta">' + escapeHtml(catalog.addonName) + '</div>' +
      '</div>' +
      '<div class="addon-actions">' +
        '<button class="' + toggleClass + '" onclick="toggleCatalog(' + i + ')">' +
          (catalog.isDisabled ? '${context.getString(R.string.web_btn_enable).replace("'", "\\'")}' : '${context.getString(R.string.web_btn_disable).replace("'", "\\'")}') +
        '</button>' +
      '</div>';

    list.appendChild(li);
  });
}

function toggleFollowAddonsOrder() {
  followAddonsOrder = !followAddonsOrder;
  if (followAddonsOrder) {
    // Reorder: addon catalogs in manifest order, collections keep relative position
    var addonItems = catalogs.filter(function(c) { return !c.isCollection; });
    var collectionItems = [];
    var collectionPositions = [];
    catalogs.forEach(function(c, i) {
      if (c.isCollection) {
        collectionItems.push(c);
        collectionPositions.push(i);
      }
    });
    // Rebuild: start with addon items in their original manifest order (from server)
    var manifestAddonOrder = originalCatalogs.filter(function(c) { return !(c.key && c.key.indexOf('collection_') === 0); });
    var addonByKey = {};
    addonItems.forEach(function(a) { addonByKey[a.key] = a; });
    var orderedAddons = manifestAddonOrder.map(function(c) { return addonByKey[c.key]; }).filter(Boolean);
    // Add any addon items not in manifest (shouldn't happen but safety)
    addonItems.forEach(function(a) { if (orderedAddons.indexOf(a) < 0) orderedAddons.push(a); });
    // Place collections at end
    catalogs = orderedAddons.concat(collectionItems);
  }
  renderCatalogs();
}

function moveAddon(index, direction) {
  if (!allowAddonManagement) return;
  var newIndex = index + direction;
  if (newIndex < 0 || newIndex >= addons.length) return;
  var item = addons.splice(index, 1)[0];
  addons.splice(newIndex, 0, item);
  renderAddons();
}

function moveCatalog(index, direction) {
  if (!allowCatalogManagement) return;
  var item = catalogs[index];
  if (!item) return;

  if (followAddonsOrder) {
    // In follow mode, only collections can move, and they jump between addon blocks
    if (!item.isCollection) return;
    var newIndex;
    if (direction < 0) {
      // Move up: find start of previous addon block
      var scanIdx = index - 1;
      while (scanIdx >= 0 && catalogs[scanIdx].isCollection) scanIdx--;
      if (scanIdx < 0) return;
      var targetAddon = catalogs[scanIdx].addonName;
      while (scanIdx > 0 && !catalogs[scanIdx - 1].isCollection && catalogs[scanIdx - 1].addonName === targetAddon) scanIdx--;
      newIndex = scanIdx;
    } else {
      // Move down: find end of next addon block
      var scanIdx = index + 1;
      while (scanIdx < catalogs.length && catalogs[scanIdx].isCollection) scanIdx++;
      if (scanIdx >= catalogs.length) return;
      var targetAddon = catalogs[scanIdx].addonName;
      while (scanIdx < catalogs.length - 1 && !catalogs[scanIdx + 1].isCollection && catalogs[scanIdx + 1].addonName === targetAddon) scanIdx++;
      newIndex = scanIdx;
    }
    if (newIndex === index) return;
    catalogs.splice(index, 1);
    catalogs.splice(direction < 0 ? newIndex : newIndex, 0, item);
  } else {
    var newIndex = index + direction;
    if (newIndex < 0 || newIndex >= catalogs.length) return;
    catalogs.splice(index, 1);
    catalogs.splice(newIndex, 0, item);
  }
  renderCatalogs();
}

function moveCatalogToTop(index) {
  if (!allowCatalogManagement) return;
  if (index <= 0) return;
  if (followAddonsOrder && !catalogs[index].isCollection) return;
  var item = catalogs.splice(index, 1)[0];
  catalogs.unshift(item);
  renderCatalogs();
}

function moveCatalogToBottom(index) {
  if (!allowCatalogManagement) return;
  if (index >= catalogs.length - 1) return;
  if (followAddonsOrder && !catalogs[index].isCollection) return;
  var item = catalogs.splice(index, 1)[0];
  catalogs.push(item);
  renderCatalogs();
}

function toggleCatalog(index) {
  if (!allowCatalogManagement) return;
  var item = catalogs[index];
  if (!item) return;
  item.isDisabled = !item.isDisabled;
  // Sync collection disabled state
  if (item.isCollection) {
    var key = 'collection_' + item.collectionId;
    var idx = disabledCollectionKeys.indexOf(key);
    if (item.isDisabled && idx < 0) disabledCollectionKeys.push(key);
    else if (!item.isDisabled && idx >= 0) disabledCollectionKeys.splice(idx, 1);
  }
  renderCatalogs();
}

function enableAllCatalogs() {
  if (!allowCatalogManagement) return;
  catalogs.forEach(function(item) {
    item.isDisabled = false;
    if (item.isCollection) {
      var key = 'collection_' + item.collectionId;
      var idx = disabledCollectionKeys.indexOf(key);
      if (idx >= 0) disabledCollectionKeys.splice(idx, 1);
    }
  });
  renderCatalogs();
}

function disableAllCatalogs() {
  if (!allowCatalogManagement) return;
  catalogs.forEach(function(item) {
    item.isDisabled = true;
    if (item.isCollection) {
      var key = 'collection_' + item.collectionId;
      if (disabledCollectionKeys.indexOf(key) < 0) disabledCollectionKeys.push(key);
    }
  });
  renderCatalogs();
}

function enableAllCollections() {
  disabledCollectionKeys = [];
  catalogs.forEach(function(item) {
    if (item.isCollection) item.isDisabled = false;
  });
  renderCatalogs();
  renderCollections();
}

function disableAllCollections() {
  collections.forEach(function(col) {
    var key = 'collection_' + col.id;
    if (disabledCollectionKeys.indexOf(key) < 0) disabledCollectionKeys.push(key);
  });
  catalogs.forEach(function(item) {
    if (item.isCollection) item.isDisabled = true;
  });
  renderCatalogs();
  renderCollections();
}"""
