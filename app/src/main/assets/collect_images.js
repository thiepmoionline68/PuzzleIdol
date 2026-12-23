// Lists the picture addresses on the page, in page order. The result is untrusted: the app validates it.
(function () {
  var found = [];
  function add(value) {
    if (!value) return;
    var url;
    try { url = new URL(value, document.baseURI).href; } catch (e) { return; }
    if (url.indexOf('https://') === 0 && found.indexOf(url) < 0 && found.length < 200) found.push(url);
  }
  // The widest candidate of "a.jpg 300w, b.jpg 900w".
  function widest(set) {
    var best = null, size = -1;
    (set || '').split(/,(?=\s*\S+\s+[\d.]+[wx])|,\s+/).forEach(function (part) {
      var bits = part.trim().split(/\s+/);
      var width = parseFloat(bits[1]) || 0;
      if (bits[0] && width > size) { best = bits[0]; size = width; }
    });
    return best;
  }
  document.querySelectorAll('meta[property="og:image"]').forEach(function (m) { add(m.content); });
  document.querySelectorAll('img').forEach(function (img) {
    // Icons and avatars. Width 1 is a lazy-loading placeholder, 0 not loaded yet.
    if (img.naturalWidth > 1 && img.naturalWidth < 80) return;
    add(widest(img.getAttribute('srcset') || img.getAttribute('data-srcset')) ||
      img.getAttribute('data-src') || img.currentSrc || img.src);
  });
  document.querySelectorAll('a[href]').forEach(function (a) {
    if (/\.(jpe?g|png|webp)(\?|$)/i.test(a.href)) add(a.href);
  });
  return found;
})();
