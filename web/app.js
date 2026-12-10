// TrendForge frontend - all processing happens in the Java backend.
// This file only renders and sends fetch() requests to it.
let currentTrend = null;
let currentIdeas = [];
let selectedIdea = null;
let currentScript = null;
let currentCountry = "Global"; // default: worldwide trends
let currentSource = "local"; // "local" (built-in) or "google" (Google Trends)
const $ = (id) => document.getElementById(id);

function show(screenId) {
  ["screen-feed", "screen-detail", "screen-ideas", "screen-result", "screen-projects"]
    .forEach(id => $(id).classList.add("hidden"));
  $(screenId).classList.remove("hidden");
  $("nav-feed").classList.toggle("active", screenId === "screen-feed");
  $("nav-projects").classList.toggle("active", screenId === "screen-projects");
  window.scrollTo(0, 0);
}


function platformClass(p) {
  if (p === "TikTok") return "s-tiktok";
  if (p === "Instagram") return "s-instagram";
  if (p === "Twitter/X") return "s-twitter";
  return "s-youtube";
}

function platformIcon(p) {
  if (p === "TikTok") return "🎵";
  if (p === "Instagram") return "📸";
  if (p === "Twitter/X") return "𝕏";
  if (p === "Google") return "🔍";
  return "▶";
}
async function api(path, options) {
  const res = await fetch(path, options);
  const data = await res.json();
  if (!res.ok) {
    toast(data.error || "Something went wrong", true);
    throw new Error(data.error);
  }
  return data;
}

// ---------- 195 countries with ISO codes -> flag images ----------
// The ISO code maps to a real flag image in web/flags/<iso>.png.
// (Global is separate - it is not a country and always stays first.)
const ALL_COUNTRIES = [
  ["Afghanistan","af"],["Albania","al"],["Algeria","dz"],["Andorra","ad"],["Angola","ao"],
  ["Antigua and Barbuda","ag"],["Argentina","ar"],["Armenia","am"],["Australia","au"],["Austria","at"],
  ["Azerbaijan","az"],["Bahamas","bs"],["Bahrain","bh"],["Bangladesh","bd"],["Barbados","bb"],
  ["Belarus","by"],["Belgium","be"],["Belize","bz"],["Benin","bj"],["Bhutan","bt"],
  ["Bolivia","bo"],["Bosnia and Herzegovina","ba"],["Botswana","bw"],["Brazil","br"],["Brunei","bn"],
  ["Bulgaria","bg"],["Burkina Faso","bf"],["Burundi","bi"],["Cabo Verde","cv"],["Cambodia","kh"],
  ["Cameroon","cm"],["Canada","ca"],["Central African Republic","cf"],["Chad","td"],["Chile","cl"],
  ["China","cn"],["Colombia","co"],["Comoros","km"],["Congo (Brazzaville)","cg"],["Congo (Kinshasa)","cd"],
  ["Costa Rica","cr"],["Croatia","hr"],["Cuba","cu"],["Cyprus","cy"],["Czechia","cz"],
  ["Denmark","dk"],["Djibouti","dj"],["Dominica","dm"],["Dominican Republic","do"],["Ecuador","ec"],
  ["Egypt","eg"],["El Salvador","sv"],["Equatorial Guinea","gq"],["Eritrea","er"],["Estonia","ee"],
  ["Eswatini","sz"],["Ethiopia","et"],["Fiji","fj"],["Finland","fi"],["France","fr"],
  ["Gabon","ga"],["Gambia","gm"],["Georgia","ge"],["Germany","de"],["Ghana","gh"],
  ["Greece","gr"],["Grenada","gd"],["Guatemala","gt"],["Guinea","gn"],["Guinea-Bissau","gw"],
  ["Guyana","gy"],["Haiti","ht"],["Honduras","hn"],["Hungary","hu"],["Iceland","is"],
  ["India","in"],["Indonesia","id"],["Iran","ir"],["Iraq","iq"],["Ireland","ie"],
  ["Israel","il"],["Italy","it"],["Ivory Coast","ci"],["Jamaica","jm"],["Japan","jp"],
  ["Jordan","jo"],["Kazakhstan","kz"],["Kenya","ke"],["Kiribati","ki"],["Kuwait","kw"],
  ["Kyrgyzstan","kg"],["Laos","la"],["Latvia","lv"],["Lebanon","lb"],["Lesotho","ls"],
  ["Liberia","lr"],["Libya","ly"],["Liechtenstein","li"],["Lithuania","lt"],["Luxembourg","lu"],
  ["Madagascar","mg"],["Malawi","mw"],["Malaysia","my"],["Maldives","mv"],["Mali","ml"],
  ["Malta","mt"],["Marshall Islands","mh"],["Mauritania","mr"],["Mauritius","mu"],["Mexico","mx"],
  ["Micronesia","fm"],["Moldova","md"],["Monaco","mc"],["Mongolia","mn"],["Montenegro","me"],
  ["Morocco","ma"],["Mozambique","mz"],["Myanmar","mm"],["Namibia","na"],["Nauru","nr"],
  ["Nepal","np"],["Netherlands","nl"],["New Zealand","nz"],["Nicaragua","ni"],["Niger","ne"],
  ["Nigeria","ng"],["North Korea","kp"],["North Macedonia","mk"],["Norway","no"],["Oman","om"],
  ["Pakistan","pk"],["Palau","pw"],["Palestine","ps"],["Panama","pa"],["Papua New Guinea","pg"],
  ["Paraguay","py"],["Peru","pe"],["Philippines","ph"],["Poland","pl"],["Portugal","pt"],
  ["Qatar","qa"],["Romania","ro"],["Russia","ru"],["Rwanda","rw"],["Saint Kitts and Nevis","kn"],
  ["Saint Lucia","lc"],["Saint Vincent and the Grenadines","vc"],["Samoa","ws"],["San Marino","sm"],["Sao Tome and Principe","st"],
  ["Saudi Arabia","sa"],["Senegal","sn"],["Serbia","rs"],["Seychelles","sc"],["Sierra Leone","sl"],
  ["Singapore","sg"],["Slovakia","sk"],["Slovenia","si"],["Solomon Islands","sb"],["Somalia","so"],
  ["South Africa","za"],["South Korea","kr"],["South Sudan","ss"],["Spain","es"],["Sri Lanka","lk"],
  ["Sudan","sd"],["Suriname","sr"],["Sweden","se"],["Switzerland","ch"],["Syria","sy"],
  ["Tajikistan","tj"],["Tanzania","tz"],["Thailand","th"],["Timor-Leste","tl"],["Togo","tg"],
  ["Tonga","to"],["Trinidad and Tobago","tt"],["Tunisia","tn"],["Turkey","tr"],["Turkmenistan","tm"],
  ["Tuvalu","tv"],["Uganda","ug"],["Ukraine","ua"],["United Arab Emirates","ae"],["United Kingdom","gb"],
  ["United States","us"],["Uruguay","uy"],["Uzbekistan","uz"],["Vanuatu","vu"],["Vatican City","va"],
  ["Venezuela","ve"],["Vietnam","vn"],["Yemen","ye"],["Zambia","zm"],["Zimbabwe","zw"]
];

function isoFor(countryName) {
  for (const [name, iso] of ALL_COUNTRIES) {
    if (name === countryName) return iso;
  }
  return null; // Global or unknown
}

function flagImg(countryName, cls) {
  const iso = isoFor(countryName);
  const src = iso ? "flags/" + iso + ".png" : "flags/globe.png";
  const cls2 = cls || "flag";
  return '<img src="' + src + '" alt="' + escapeHtml(countryName || "Global")
    + ' flag" class="' + cls2 + '">';
}

// ---------- custom country dropdown (flag images) ----------
let dropdownOpen = false;
let dropdownFiltered = null; // search text or null
let savedCountries = [];

async function buildCountryDropdown() {
  const btn = $("country-select");
  btn.innerHTML = flagImg(currentCountry) + " " + escapeHtml(currentCountry);
  updateRemoveButton();
}

function renderDropdownPanel() {
  const panel = $("country-panel");
  panel.innerHTML = "";
  const q = dropdownFiltered ? dropdownFiltered.toLowerCase() : "";
  const mk = (name, count) => {
    const row = document.createElement("div");
    row.className = "country-row" + (name === currentCountry ? " selected" : "");
    row.innerHTML = flagImg(name) + "<span>" + escapeHtml(name)
      + (count > 0 ? "  (" + count + " trends)" : "") + "</span>";
    row.onclick = () => pickCountry(name);
    panel.appendChild(row);
  };
  if (q === "" || "global".includes(q)) mk("Global", 0);
  for (const c of savedCountries) {
    if (q !== "" && !c.name.toLowerCase().includes(q)) continue;
    mk(c.name, c.trendCount);
  }
  for (const [name] of ALL_COUNTRIES) {
    if (savedCountries.some(c => c.name === name)) continue;
    if (q !== "" && !name.toLowerCase().includes(q)) continue;
    mk(name, 0);
  }
}

async function toggleDropdown() {
  dropdownOpen = !dropdownOpen;
  $("country-panel").style.display = dropdownOpen ? "block" : "none";
  $("country-search").style.display = dropdownOpen ? "block" : "none";
  if (dropdownOpen) {
    await refreshSavedCountries();
    renderDropdownPanel();
    const s = $("country-search");
    s.value = "";
    dropdownFiltered = null;
    s.focus();
  }
}

async function refreshSavedCountries() {
  try {
    const data = await api("/api/countries");
    savedCountries = data.countries.filter(c => !c.isGlobal);
  } catch (e) { savedCountries = []; }
}

async function pickCountry(name) {
  dropdownOpen = false;
  $("country-panel").style.display = "none";
  $("country-search").style.display = "none";
  if (name !== "Global") {
    // only ADD when the country isn't saved yet; selecting an
    // already-saved country just filters (no duplicate-add error)
    const already = savedCountries.some(c => c.name === name);
    if (!already) {
      const ok = await addCountry(name);
      if (!ok) { await buildCountryDropdown(); return; }
    }
  }
  currentCountry = name;
  await buildCountryDropdown();
  showFeed();
}

function filterCountries() {
  dropdownFiltered = $("country-search").value.trim();
  renderDropdownPanel();
}

document.addEventListener("click", (ev) => {
  if (!dropdownOpen) return;
  const bar = document.querySelector(".filter-bar");
  if (bar && !bar.contains(ev.target)) {
    dropdownOpen = false;
    $("country-panel").style.display = "none";
    $("country-search").style.display = "none";
  }
});

function updateRemoveButton() {
  const btn = $("remove-country-btn");
  if (btn) btn.style.display = currentCountry === "Global" ? "none" : "inline";
}

async function removeSelectedCountry() {
  if (currentCountry === "Global") return;
  const name = currentCountry;
  if (!confirm('Remove "' + name + '"? Its trends move back to Global.')) return;
  try {
    const data = await api("/api/countries/delete", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ name: name })
    });
    toast(data.message);
    currentCountry = "Global";
    await buildCountryDropdown();
    showFeed();
  } catch (e) { /* toast already shown */ }
}

async function addCountry(name) {
  try {
    await api("/api/countries", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ name: name })
    });
  } catch (e) {
    return false;
  }
  await refreshSavedCountries();
  return true;
}

// ---------- SCREEN 1: feed ----------

function setSource(source) {
  currentSource = source;
  $("src-local").classList.toggle("active", source === "local");
  $("src-google").classList.toggle("active", source === "google");
  showFeed();
}

async function showFeed() {
  show("screen-feed");
  const grid = $("trend-grid");
  grid.innerHTML = '<div class="loading">Loading viral trends…</div>';
  try {
    // build the URL from country + source
    const params = [];
    if (currentCountry !== "Global") params.push("country=" + encodeURIComponent(currentCountry));
    if (currentSource === "google") params.push("source=google");
    const url = "/api/trends" + (params.length > 0 ? "?" + params.join("&") : "");
    const data = await api(url);
    if (data.source === "google") {
      toast("Live Google Trends loaded" + (data.geo ? " (geo: " + data.geo + ")" : "") + "!");
    } else if (currentSource === "google") {
      toast("Google Trends unreachable - showing the built-in feed instead.");
    } else if (data.purged > 0) {
      toast(data.purged + (data.purged === 1 ? " expired trend" : " expired trends")
        + " removed (older than 14 days). Fresh ones added!");
    }
    grid.innerHTML = "";
    if (data.count === 0) {
      grid.innerHTML = '<div class="empty">No trends for ' + escapeHtml(currentCountry) + " yet.</div>";
      return;
    }
    for (const t of data.trends) {
      const card = document.createElement("div");
      card.className = "trend-card";
      const hot = t.daysSinceViral <= 3 ? '<span class="badge b-hot">🔥 HOT</span>' : "";
      const cLabel = t.country || "Global";
      if (t.platform === "Google") {
        // Google Trends card: same layout + traffic badge + news headline,
        // clickable into the same AI pipeline as built-in trends
        card.innerHTML =
          '<div class="platform-strip s-google">🔍 Google Trends</div>' +
          '<div class="trend-name">' + escapeHtml(t.name) +
          '<span class="g-traffic">' + escapeHtml(t.traffic || "trending") + "</span></div>" +
          '<span class="badge b-category">Search</span>' + hot +
          '<span class="badge b-country">' + flagImg(cLabel) + escapeHtml(cLabel) + "</span>" +
          '<div class="trend-meta">📈 ' + escapeHtml(t.traffic || "trending")
          + " searches · today</div>" +
          (t.newsTitle ? '<div class="g-news">📰 ' + escapeHtml(t.newsTitle) + "</div>" : "") +
          '<div class="heat-bar"><div class="heat-fill" style="width:' + t.heat + '%"></div></div>';
        card.onclick = () => showDetail(t.id);
      } else {
        card.innerHTML =
          '<div class="platform-strip ' + platformClass(t.platform) + '">'
          + platformIcon(t.platform) + " " + t.platform + "</div>" +
          '<div class="trend-name">' + escapeHtml(t.name) + "</div>" +
          '<span class="badge b-category">' + t.category + "</span>" + hot +
          '<span class="badge b-country">' + flagImg(cLabel) + escapeHtml(cLabel) + "</span>" +
          '<div class="trend-meta">🔥 ' + t.popularity + "/100 · viral " +
          t.daysSinceViral + "d ago</div>" +
          '<div class="heat-bar"><div class="heat-fill" style="width:' + t.heat + '%"></div></div>';
        card.onclick = () => showDetail(t.id);
      }
      grid.appendChild(card);
    }
  } catch (e) { /* toast already shown */ }
}

// ---------- SCREEN 2: detail ----------
async function showDetail(id) {
  show("screen-detail");
  $("d-steps").innerHTML = "";
  $("own-idea").value = "";
  try {
    const [t, guide] = await Promise.all([
      api("/api/trends/" + id),
      api("/api/trends/" + id + "/guide")
    ]);
    currentTrend = t;
    $("d-name").textContent = t.name;
    $("d-platform").textContent = t.platform;
    $("d-platform").className = "badge " + platformClass(t.platform);
    $("d-category").textContent = t.category;
    $("d-desc").textContent = t.description;
    const ol = $("d-steps");
    for (const s of guide.steps) {
      const li = document.createElement("li");
      li.textContent = s;
      ol.appendChild(li);
    }
  } catch (e) { /* toast already shown */ }
}

// ---------- SCREEN 3: ideas ----------
async function getIdeas() {
  const userIdea = $("own-idea").value.trim();
  try {
    const data = await api("/api/ideas", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ trendId: currentTrend.id, userIdea: userIdea || null })
    });
    currentIdeas = data.ideas;
    selectedIdea = currentIdeas[0];
    renderIdeas();
    show("screen-ideas");
    $("i-title").textContent = "Ideas for " + data.trendName;
  } catch (e) { /* toast already shown */ }
}

function getIdeasAgain() { show("screen-ideas"); }

function renderIdeas() {
  const grid = $("idea-grid");
  grid.innerHTML = "";
  currentIdeas.forEach((idea, idx) => {
    const card = document.createElement("div");
    card.className = "idea-card" + (idea === selectedIdea ? " selected" : "");
    card.innerHTML =
      '<div class="idea-title">' + escapeHtml(idea.title) + "</div>" +
      '<div class="idea-hook">"' + escapeHtml(idea.hook) + '"</div>' +
      '<div class="idea-meta">Twist: ' + escapeHtml(idea.twist) + "</div>" +
      '<div class="idea-meta">' + idea.type + " · " + idea.duration +
      " · " + idea.difficulty + "</div>";
    card.onclick = () => {
      selectedIdea = idea;
      renderIdeas();
    };
    grid.appendChild(card);
  });
}

// ---------- SCREEN 4: script/result ----------
async function getScript() {
  const mode = document.querySelector('input[name="mode"]:checked').value;
  const userIdea = $("own-idea") ? $("own-idea").value.trim() : "";
  try {
    const data = await api("/api/script", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        trendId: currentTrend.id,
        userIdea: userIdea || null,
        mode: mode
      })
    });
    currentScript = data;
    renderResult(data.ideaTitle, data.trendName, data.mode, data.script);
    show("screen-result");
  } catch (e) { /* toast already shown */ }
}

/** Renders the result screen: styled card sections instead of raw text. */
function renderResult(title, trendName, mode, script) {
  $("r-title").textContent = title + " — " + trendName;
  const modeBadge = mode === "rundown"
    ? '<span class="badge b-category">Quick Rundown</span>'
    : '<span class="badge b-hot">Auto-Edit Script</span>';
  $("r-meta").innerHTML = modeBadge;
  $("r-script").innerHTML = parseScript(script);
  show("screen-result");
}

/**
 * Turns the plain-text script into styled HTML sections.
 * Parses: HOOK, meta lines, SHOT LIST rows, TWIST/SOUND/CAPTION/CTA,
 * HASHTAGS and POSTING TIPS. Falls back to a simple paragraph for
 * anything unrecognized.
 */
function parseScript(script) {
  const esc = escapeHtml;
  const lines = script.split("\n");
  let html = "";
  let inShots = false;
  for (let raw of lines) {
    const line = raw.trim();
    if (line === "") continue;
    if (line.startsWith("AUTO-EDIT SCRIPT:") || line.startsWith("QUICK RUNDOWN:")) continue;
    // meta lines: "Trend: x", "Estimated duration: x", "Difficulty: x"
    if (line.startsWith("Trend: ") || line.startsWith("Estimated duration: ")
        || line.startsWith("Difficulty: ")) {
      html += '<div class="meta-row"><b>' + esc(line) + "</b></div>";
      continue;
    }
    if (line.startsWith("HOOK")) {
      const text = line.replace(/^HOOK[^:]*:\s*/, "");
      html += '<div class="sec-label">Hook — first 2 seconds</div>'
        + '<div class="hook-line">"' + esc(text) + '"</div>';
      continue;
    }
    if (line.startsWith("SHOT LIST")) { inShots = true; html += '<div class="sec-label">Shot list</div>'; continue; }
    if (inShots) {
      // e.g. "[03-07s] Shot 2 (one-take corner shot): desc -- cut: x"
      const m = line.match(/^\[(\d+-\d+s)\]\s*Shot\s*(\d+)\s*\(([^)]*)\):\s*(.*)$/);
      if (m) {
        const cutIdx = m[4].indexOf("-- cut:");
        const desc = cutIdx > 0 ? m[4].substring(0, cutIdx).trim() : m[4];
        const cut = cutIdx > 0 ? m[4].substring(cutIdx + 8).trim() : "";
        html += '<div class="shot-row">'
          + '<div class="shot-time">' + esc(m[1]) + "</div>"
          + '<div class="shot-body">'
          + '<div class="shot-label">Shot ' + esc(m[2]) + " · " + esc(m[3]) + "</div>"
          + '<div class="shot-desc">' + esc(desc) + "</div>"
          + (cut ? '<div class="shot-cut"><b>cut:</b> ' + esc(cut) + "</div>" : "")
          + "</div></div>";
        continue;
      }
      inShots = false; // not a shot row anymore
    }
    if (line.startsWith("TWIST:")) {
      html += '<div class="sec-label">The twist</div>'
        + '<div class="twist-line">' + esc(line.substring(7)) + "</div>";
      continue;
    }
    if (line.startsWith("POSTING TIPS")) {
      html += '<div class="sec-label">Posting tips</div><ul class="tip-list">';
      continue;
    }
    if (line.startsWith("- ")) {
      html += "<li>" + esc(line.substring(2)) + "</li>";
      continue;
    }
    if (line.startsWith("HASHTAGS:")) {
      const tags = line.substring(9).trim().split(/\s+/);
      html += '<div class="sec-label">Hashtags</div><div class="tag-row">'
        + tags.map(t => '<span class="tag">' + esc(t) + "</span>").join("") + "</div>";
      continue;
    }
    if (line.startsWith("SOUND: ") || line.startsWith("CAPTION: ") || line.startsWith("CTA: ")) {
      const idx = line.indexOf(": ");
      html += '<div class="kv-row"><b>' + esc(line.substring(0, idx)) + ":</b> "
        + esc(line.substring(idx + 2)) + "</div>";
      continue;
    }
    // rundown bullets "- x: y"
    if (line.startsWith("- ")) {
      html += '<div class="kv-row">' + esc(line.substring(2)) + "</div>";
      continue;
    }
    html += '<div class="kv-row">' + esc(line) + "</div>";
  }
  if (html.includes("tip-list") && !html.endsWith("</ul>")) html += "</ul>";
  return html;
}


async function saveProject() {
  if (!currentScript) return;
  try {
    await api("/api/projects", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        trendId: currentScript.trendId,
        ideaTitle: currentScript.ideaTitle,
        scriptText: currentScript.script
      })
    });
    toast("Project saved! It will still be here after a restart.");
  } catch (e) { /* toast already shown */ }
}
async function showProjects() {
  show("screen-projects");
  const list = $("project-list");
  list.innerHTML = '<div class="loading">Loading projects…</div>';
  try {
    const data = await api("/api/projects");
    list.innerHTML = "";
    if (data.count === 0) {
      list.innerHTML = '<div class="empty">No saved projects yet.<br>Generate a script and hit Save!</div>';
      return;
    }
    for (const p of data.projects) {
      const row = document.createElement("div");
      row.className = "project-row";
      const date = new Date(p.createdAt).toLocaleString();
      row.innerHTML =
        '<div class="project-info"><div class="project-title">' +
        escapeHtml(p.ideaTitle) + "</div>" +
        '<div class="project-sub">' + escapeHtml(p.trendName) + "</div>" +
        '<div class="project-date">' + date + "</div></div>";
      const del = document.createElement("button");
      del.className = "del-btn";
      del.textContent = "Delete";
      del.onclick = () => deleteProject(p.id);
      row.appendChild(del);
      row.querySelector(".project-info").onclick = () => openProject(p.id);
      list.appendChild(row);
    }
  } catch (e) { /* toast already shown */ }
}


async function openProject(id) {
  try {
    const p = await api("/api/projects/" + id);
    currentScript = { trendId: p.trendId, ideaTitle: p.ideaTitle, script: p.script, trendName: p.trendName };
    renderResult(p.ideaTitle, p.trendName, "saved", p.script);
    show("screen-result");
  } catch (e) { /* toast already shown */ }
}

async function deleteProject(id) {
  try {
    await api("/api/projects/delete", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ id: id })
    });
    toast("Project deleted.");
    showProjects();
  } catch (e) { /* toast already shown */ }
}

// ---------- helpers ----------
function toast(msg, isError) {
  const t = $("toast");
  t.textContent = msg;
  t.className = "toast show" + (isError ? " error" : "");
  setTimeout(() => { t.className = "toast"; }, 3000);
}

function escapeHtml(s) {
  return String(s)
    .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

buildCountryDropdown().then(() => showFeed()).catch(e => {
  var g = document.getElementById("trend-grid");
  if (g) g.textContent = "INIT ERROR: " + e.message;
});

// ---------- dark mode (persisted in localStorage) ----------
function toggleTheme() {
  const dark = document.body.classList.toggle("dark");
  localStorage.setItem("tf-theme", dark ? "dark" : "light");
  $("theme-toggle").textContent = dark ? "☀️" : "🌙";
}
(function loadTheme() {
  if (localStorage.getItem("tf-theme") === "dark") {
    document.body.classList.add("dark");
    const btn = $("theme-toggle");
    if (btn) btn.textContent = "☀️";
  }
})();
