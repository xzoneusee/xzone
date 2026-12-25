(function (name, user) {
  // নিজের জন্মতারিখ
  var DOB = { d: 2, m: 9, y: 2007 };
  var MONTHS = ['january','february','march','april','may','june','july','august',
    'september','october','november','december'];
  var count = 0;
  var setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;

  function hintOf(el) {
    var h = [el.name, el.id, el.placeholder, el.autocomplete, el.title,
      el.getAttribute('aria-label')];
    Array.prototype.forEach.call(el.labels || [], function (l) { h.push(l.textContent); });
    (el.getAttribute('aria-labelledby') || '').split(' ').forEach(function (id) {
      var l = id && document.getElementById(id);
      if (l) h.push(l.textContent);
    });
    return h.join(' ').toLowerCase();
  }
  function part(h) {
    if (/month|মাস/.test(h)) return 'm';
    if (/year|বছর|সাল/.test(h)) return 'y';
    if (/\bday\b|দিন/.test(h)) return 'd';
    return null;
  }
  function matches(text, p) {
    var t = text.trim().toLowerCase();
    if (parseInt(t, 10) === DOB[p]) return true;
    return p === 'm' && (t === MONTHS[DOB.m - 1] || t === MONTHS[DOB.m - 1].slice(0, 3));
  }
  function fire(el) {
    el.dispatchEvent(new Event('input', { bubbles: true }));
    el.dispatchEvent(new Event('change', { bubbles: true }));
  }
  function type(el, value) {
    el.focus();
    el.select && el.select();
    var ok = document.execCommand('insertText', false, value);
    if (!ok || el.value !== value) { setter.call(el, value); fire(el); }
    el.blur();
    count++;
  }

  document.querySelectorAll('input').forEach(function (el) {
    var t = (el.getAttribute('type') || 'text').toLowerCase();
    if (el.disabled || el.readOnly || !el.getClientRects().length) return;
    var h = hintOf(el);
    if (t === 'date') {
      setter.call(el, DOB.y + '-' + ('0' + DOB.m).slice(-2) + '-' + ('0' + DOB.d).slice(-2));
      fire(el);
      count++;
      return;
    }
    if (t !== 'text' && t !== 'search') return;
    if (/user[\s_-]?name|user[\s_-]?id|ইউজার/.test(h)) type(el, user);
    else if (!/search|company|card|e-?mail/.test(h) && /name|নাম/.test(h)) type(el, name);
  });

  document.querySelectorAll('select').forEach(function (el) {
    var p = part(hintOf(el));
    if (!p) return;
    for (var i = 0; i < el.options.length; i++) {
      var o = el.options[i];
      if (matches(o.text, p)) {
        el.selectedIndex = i;
        fire(el);
        count++;
        break;
      }
    }
  });

  // Instagram-এর মতো কাস্টম dropdown: একটা একটা করে খুলে বেছে নেয়
  var boxes = [];
  document.querySelectorAll('[role="combobox"]:not(select):not(input)').forEach(function (el) {
    var p = part(hintOf(el) + ' ' + el.textContent.toLowerCase());
    if (p) boxes.push({ el: el, p: p });
  });
  count += boxes.length;
  (function next(i) {
    if (i >= boxes.length) return;
    boxes[i].el.click();
    setTimeout(function () {
      var options = document.querySelectorAll('[role="option"]');
      for (var j = 0; j < options.length; j++) {
        if (matches(options[j].textContent, boxes[i].p)) { options[j].click(); break; }
      }
      setTimeout(function () { next(i + 1); }, 300);
    }, 400);
  })(0);

  return count;
})
