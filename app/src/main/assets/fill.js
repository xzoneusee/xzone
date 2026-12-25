(function (name, user) {
  var count = 0;
  var setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
  document.querySelectorAll('input').forEach(function (el) {
    var type = (el.type || 'text').toLowerCase();
    if (type !== 'text' || el.disabled || el.readOnly || !el.offsetParent) return;
    var hint = [el.name, el.id, el.placeholder, el.autocomplete, el.getAttribute('aria-label')];
    Array.prototype.forEach.call(el.labels || [], function (l) { hint.push(l.textContent); });
    (el.getAttribute('aria-labelledby') || '').split(' ').forEach(function (id) {
      var l = id && document.getElementById(id);
      if (l) hint.push(l.textContent);
    });
    var h = hint.join(' ').toLowerCase();
    var value = null;
    if (/user[\s_-]?name|user[\s_-]?id|ইউজার/.test(h)) value = user;
    else if (/search|company|card|e-?mail/.test(h)) return;
    else if (/name|নাম/.test(h)) value = name;
    if (value === null) return;
    el.focus();
    setter.call(el, value);
    el.dispatchEvent(new Event('input', { bubbles: true }));
    el.dispatchEvent(new Event('change', { bubbles: true }));
    el.blur();
    count++;
  });
  return count;
})
