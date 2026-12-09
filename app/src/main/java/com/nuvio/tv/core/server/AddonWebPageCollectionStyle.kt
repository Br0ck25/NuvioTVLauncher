package com.nuvio.tv.core.server

/** The add-on page's styles for the collection editor: collections, folders, pickers, sources, import. Part of [AddonWebPage], used exactly as written. */
internal const val COLLECTION_EDITOR_STYLE = """  /* ── Collection cards ── */
  .collection-card {
    background: rgba(255, 255, 255, 0.03);
    border: 1px solid rgba(255, 255, 255, 0.07);
    border-radius: 16px;
    margin-bottom: 1rem;
    overflow: hidden;
    transition: opacity 0.2s;
  }
  .collection-disabled { opacity: 0.4; }
  .collection-header {
    display: flex;
    align-items: center;
    gap: 0.5rem;
    padding: 0.875rem 1rem;
  }
  .collection-title-input {
    flex: 1;
    background: transparent;
    border: none;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 0;
    padding: 0.25rem 0;
    color: #fff;
    font-family: inherit;
    font-size: 1rem;
    font-weight: 600;
    letter-spacing: -0.01em;
  }
  .collection-title-input:focus { border-bottom-color: rgba(255, 255, 255, 0.5); outline: none; }
  .collection-title-input::placeholder { color: rgba(255,255,255,0.2); }
  .col-actions {
    display: flex;
    align-items: center;
    gap: 0.35rem;
    flex-shrink: 0;
  }
  .col-meta-row {
    display: flex;
    align-items: center;
    padding: 0 1rem;
    gap: 0.5rem;
  }
  .col-meta-label {
    font-size: 0.7rem;
    font-weight: 500;
    color: rgba(255,255,255,0.3);
    text-transform: uppercase;
    letter-spacing: 0.06em;
    min-width: 60px;
    flex-shrink: 0;
  }
  .folder-summary {
    font-size: 0.75rem;
    color: rgba(255, 255, 255, 0.25);
    padding: 0 1rem 0.75rem;
  }
  .badge-collection-disabled {
    font-size: 0.6rem;
    font-weight: 700;
    letter-spacing: 0.05em;
    text-transform: uppercase;
    color: rgba(207, 102, 121, 0.9);
    background: rgba(207, 102, 121, 0.12);
    padding: 0.2rem 0.5rem;
    border-radius: 100px;
    flex-shrink: 0;
  }
  .collapse-header { cursor: pointer; -webkit-tap-highlight-color: transparent; user-select: none; }
  .collapse-arrow {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    transition: transform 0.25s ease;
    font-size: 0.8rem;
    color: rgba(255,255,255,0.25);
    flex-shrink: 0;
  }
  .collapse-arrow.open { transform: rotate(90deg); }

  /* ── Collection settings section ── */
  .col-settings {
    padding: 0.5rem 1rem 0.75rem;
    display: flex;
    flex-direction: column;
    gap: 0.6rem;
    border-top: 1px solid rgba(255,255,255,0.05);
  }
  .col-setting-row {
    display: flex;
    align-items: center;
    gap: 0.6rem;
    min-height: 36px;
  }
  .col-setting-row select, .col-setting-row input[type="url"] {
    flex: 1;
    background: rgba(255,255,255,0.05);
    border: 1px solid rgba(255,255,255,0.08);
    border-radius: 8px;
    padding: 0.45rem 0.6rem;
    color: #fff;
    font-family: inherit;
    font-size: 0.8rem;
    min-width: 0;
  }
  .col-setting-row select:focus, .col-setting-row input:focus {
    border-color: rgba(255,255,255,0.25);
    outline: none;
  }
  .col-setting-row select option { background: #111; color: #fff; }
  .col-setting-row img {
    width: 44px;
    height: 25px;
    object-fit: cover;
    border-radius: 4px;
    border: 1px solid rgba(255,255,255,0.08);
    flex-shrink: 0;
  }

  /* ── Toggle switch (replaces checkboxes) ── */
  .toggle-switch {
    position: relative;
    width: 40px;
    height: 22px;
    flex-shrink: 0;
    cursor: pointer;
    -webkit-tap-highlight-color: transparent;
  }
  .toggle-switch input { opacity: 0; width: 0; height: 0; position: absolute; }
  .toggle-track {
    position: absolute;
    inset: 0;
    background: rgba(255,255,255,0.12);
    border-radius: 11px;
    transition: background 0.2s;
  }
  .toggle-switch input:checked + .toggle-track { background: rgba(255,255,255,0.85); }
  .toggle-thumb {
    position: absolute;
    top: 2px;
    left: 2px;
    width: 18px;
    height: 18px;
    background: #000;
    border-radius: 50%;
    transition: transform 0.2s;
    box-shadow: 0 1px 3px rgba(0,0,0,0.4);
  }
  .toggle-switch input:checked ~ .toggle-thumb { transform: translateX(18px); background: #000; }
  .toggle-switch:not(:has(input:checked)) .toggle-thumb { background: rgba(255,255,255,0.6); }
  .toggle-label {
    font-size: 0.8rem;
    color: rgba(255,255,255,0.5);
    flex: 1;
  }

  /* ── Folder cards ── */
  .folder-card {
    background: rgba(255,255,255,0.025);
    border-top: 1px solid rgba(255,255,255,0.05);
    padding: 0;
    margin: 0;
  }
  .folder-card:last-of-type { border-bottom: 1px solid rgba(255,255,255,0.05); }
  .folder-header {
    display: flex;
    align-items: center;
    gap: 0.5rem;
    padding: 0.65rem 1rem;
  }
  .folder-title-input {
    flex: 1;
    background: transparent;
    border: none;
    border-bottom: 1px solid rgba(255,255,255,0.08);
    border-radius: 0;
    padding: 0.2rem 0;
    color: #fff;
    font-family: inherit;
    font-size: 0.875rem;
    font-weight: 500;
  }
  .folder-title-input:focus { border-bottom-color: rgba(255,255,255,0.4); outline: none; }
  .folder-title-input::placeholder { color: rgba(255,255,255,0.2); }

  /* ── Folder expanded settings ── */
  .folder-settings {
    padding: 0.75rem 1rem 1rem;
    display: flex;
    flex-direction: column;
    gap: 0.75rem;
  }
  .folder-settings-group {
    background: rgba(255,255,255,0.03);
    border-radius: 10px;
    overflow: hidden;
  }
  .folder-settings-group-label {
    font-size: 0.65rem;
    font-weight: 600;
    color: rgba(255,255,255,0.25);
    text-transform: uppercase;
    letter-spacing: 0.08em;
    padding: 0.6rem 0.75rem 0.35rem;
  }
  .folder-setting-item {
    display: flex;
    align-items: center;
    gap: 0.5rem;
    padding: 0.5rem 0.75rem;
    min-height: 40px;
  }
  .folder-setting-item + .folder-setting-item {
    border-top: 1px solid rgba(255,255,255,0.04);
  }
  .folder-setting-item select, .folder-setting-item input[type="url"] {
    flex: 1;
    background: rgba(255,255,255,0.05);
    border: 1px solid rgba(255,255,255,0.08);
    border-radius: 8px;
    padding: 0.4rem 0.55rem;
    color: #fff;
    font-family: inherit;
    font-size: 0.8rem;
    min-width: 0;
  }
  .folder-setting-item select:focus, .folder-setting-item input:focus {
    border-color: rgba(255,255,255,0.25);
    outline: none;
  }
  .folder-setting-item select option { background: #111; color: #fff; }
  .folder-setting-item img {
    width: 32px;
    height: 32px;
    object-fit: cover;
    border-radius: 6px;
    border: 1px solid rgba(255,255,255,0.08);
    flex-shrink: 0;
  }
  .folder-setting-label {
    font-size: 0.8rem;
    color: rgba(255,255,255,0.45);
    min-width: 55px;
    flex-shrink: 0;
  }

  /* ── Cover mode picker ── */
  .cover-mode-picker {
    display: flex;
    gap: 0;
    border-radius: 8px;
    overflow: hidden;
    border: 1px solid rgba(255,255,255,0.08);
    flex: 1;
  }
  .cover-mode-btn {
    flex: 1;
    background: transparent;
    border: none;
    color: rgba(255,255,255,0.4);
    font-family: inherit;
    font-size: 0.75rem;
    font-weight: 500;
    padding: 0.45rem 0.5rem;
    cursor: pointer;
    transition: all 0.2s;
    -webkit-tap-highlight-color: transparent;
  }
  .cover-mode-btn + .cover-mode-btn { border-left: 1px solid rgba(255,255,255,0.06); }
  .cover-mode-btn.active {
    background: rgba(255,255,255,0.1);
    color: #fff;
  }
  .cover-mode-btn:hover:not(.active) { background: rgba(255,255,255,0.05); }

  /* ── Emoji picker ── */
  .emoji-picker-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 36px;
    height: 36px;
    background: rgba(255,255,255,0.05);
    border: 1px solid rgba(255,255,255,0.1);
    border-radius: 8px;
    font-size: 1.2rem;
    cursor: pointer;
    transition: all 0.2s;
    padding: 0 0.4rem;
    -webkit-tap-highlight-color: transparent;
  }
  .emoji-picker-btn:hover { border-color: rgba(255,255,255,0.25); background: rgba(255,255,255,0.08); }
  .emoji-grid-wrap {
    display: none;
    margin-top: 0.5rem;
    background: rgba(255,255,255,0.04);
    border: 1px solid rgba(255,255,255,0.08);
    border-radius: 10px;
    padding: 0.6rem;
  }
  .emoji-grid-wrap.open { display: block; }
  .emoji-grid-search {
    width: 100%;
    background: rgba(255,255,255,0.05);
    border: 1px solid rgba(255,255,255,0.08);
    border-radius: 8px;
    padding: 0.5rem 0.65rem;
    color: #fff;
    font-family: inherit;
    font-size: 0.8rem;
    margin-bottom: 0.5rem;
  }
  .emoji-grid-search:focus { border-color: rgba(255,255,255,0.25); outline: none; }
  .emoji-grid { max-height: 220px; overflow-y: auto; }
  .emoji-grid [data-cat] {
    display: grid;
    grid-template-columns: repeat(8, 1fr);
    gap: 2px;
  }
  .emoji-cat-label { grid-column: 1 / -1; }
  .emoji-cell {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    aspect-ratio: 1;
    font-size: 1.25rem;
    cursor: pointer;
    border-radius: 8px;
    transition: background 0.15s;
    border: none;
    background: transparent;
    -webkit-tap-highlight-color: transparent;
  }
  .emoji-cell:hover { background: rgba(255,255,255,0.1); }

  /* ── Catalog sources ── */
  .source-item {
    display: flex;
    align-items: center;
    gap: 0.4rem;
    padding: 0.4rem 0.75rem;
    font-size: 0.78rem;
    color: rgba(255,255,255,0.55);
  }
  .source-item + .source-item { border-top: 1px solid rgba(255,255,255,0.04); }
  .source-label { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .source-search-input {
    width: 100%;
    background: rgba(255,255,255,0.05);
    border: 1px solid rgba(255,255,255,0.08);
    border-radius: 8px;
    padding: 0.5rem 0.65rem;
    color: #fff;
    font-family: inherit;
    font-size: 0.8rem;
    margin-bottom: 0.25rem;
  }
  .source-search-input:focus { border-color: rgba(255,255,255,0.25); outline: none; }
  .tmdb-source-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 0.5rem;
  }
  .tmdb-source-grid input,
  .tmdb-source-grid select {
    width: 100%;
    min-width: 0;
  }
  .tmdb-source-wide {
    grid-column: 1 / -1;
  }
  .tmdb-mode-picker {
    display: flex;
    flex-wrap: wrap;
    gap: 0.4rem;
    margin-bottom: 0.65rem;
  }
  .tmdb-mode-btn {
    background: rgba(255,255,255,0.04);
    border: 1px solid rgba(255,255,255,0.08);
    border-radius: 100px;
    color: rgba(255,255,255,0.5);
    padding: 0.45rem 0.7rem;
    font-family: inherit;
    font-size: 0.74rem;
    font-weight: 600;
  }
  .tmdb-mode-btn.active {
    color: #fff;
    border-color: rgba(130,170,255,0.5);
    background: rgba(130,170,255,0.16);
  }
  .tmdb-helper {
    grid-column: 1 / -1;
    color: rgba(255,255,255,0.28);
    font-size: 0.74rem;
    line-height: 1.45;
  }
  .tmdb-preset-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 0.5rem;
  }
  .tmdb-preset-card {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 0.5rem;
    border: 1px solid rgba(255,255,255,0.08);
    border-radius: 8px;
    padding: 0.6rem 0.7rem;
    background: rgba(255,255,255,0.035);
    color: rgba(255,255,255,0.82);
    font-family: inherit;
    text-align: left;
  }
  .tmdb-preset-card span:first-child {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .tmdb-checkbox {
    grid-column: 1 / -1;
    display: flex;
    align-items: center;
    gap: 0.5rem;
    color: rgba(255,255,255,0.55);
    font-size: 0.78rem;
  }
  .source-provider {
    font-size: 0.62rem;
    font-weight: 700;
    letter-spacing: 0.05em;
    text-transform: uppercase;
    color: rgba(130, 170, 255, 0.95);
    border: 1px solid rgba(130, 170, 255, 0.25);
    border-radius: 100px;
    padding: 0.08rem 0.35rem;
    flex-shrink: 0;
  }

  /* ── Shared small buttons ── */
  .btn-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    background: transparent;
    border: 1px solid rgba(255,255,255,0.08);
    border-radius: 6px;
    color: rgba(255,255,255,0.35);
    cursor: pointer;
    transition: all 0.2s;
    padding: 0;
    flex-shrink: 0;
    -webkit-tap-highlight-color: transparent;
  }
  .btn-icon:hover { background: rgba(255,255,255,0.08); border-color: rgba(255,255,255,0.2); color: #fff; }
  .btn-icon:disabled { opacity: 0.15; cursor: not-allowed; pointer-events: none; }
  .btn-icon.danger { border-color: rgba(207,102,121,0.25); color: rgba(207,102,121,0.6); }
  .btn-icon.danger:hover { background: rgba(207,102,121,0.12); color: #CF6679; }
  .sources-filtering .btn-icon:not(.danger) { opacity: 0.15; pointer-events: none; }
  .import-overlay {
    position: fixed;
    top: 0; left: 0; width: 100%; height: 100%;
    background: rgba(0, 0, 0, 0.92);
    backdrop-filter: blur(20px);
    -webkit-backdrop-filter: blur(20px);
    z-index: 500;
    display: none;
    align-items: center;
    justify-content: center;
    padding: 1.5rem;
  }
  .import-overlay.visible { display: flex; }
  .import-modal {
    background: #111;
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 16px;
    padding: 1.5rem;
    width: 100%;
    max-width: 500px;
  }
  .import-tab { display: none; }
  .import-tab.active { display: block; }
  .import-tab-btn { font-size: 0.8rem !important; padding: 0.5rem 1rem !important; flex: 1; }
  .import-tab-btn.active { background: rgba(255,255,255,0.1); border-color: rgba(255,255,255,0.3); }
  @media (max-width: 480px) {
    .page { padding: 0 1rem 5rem; }
    .header { padding: 2rem 0 2rem; }
    .header-logo { height: 32px; }
  }"""
