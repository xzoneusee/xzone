(function (name, user, email, password) {
  var DOB = { d: 2, m: 9, y: 2007 };
  var MONTHS = ['january','february','march','april','may','june','july','august',
    'september','october','november','december'];
  var count = 0;

  // React Controlled Component ভ্যালু ট্র্যাকার ফিক্স
  function setReactInputValue(el, value) {
    if (!el || !value) return;
    el.focus();
    var lastValue = el.value;

    var nativeSetter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
    nativeSetter.call(el, value);

    // React 16+ এর হিডেন ট্র্যাকার সিঙ্ক করা
    var tracker = el._valueTracker;
    if (tracker) {
      tracker.setValue(lastValue);
    }

    el.dispatchEvent(new Event('input', { bubbles: true }));
    el.dispatchEvent(new Event('change', { bubbles: true }));
    el.blur();
    count++;
  }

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
    return p === 'm' && (t.indexOf(MONTHS[DOB.m - 1].slice(0, 3)) === 0 || t.indexOf('সেপ্টে') === 0);
  }

  // বাটন আনলক ও জোরপূর্বক ক্লিক করার ফাংশন
  function forceSubmit() {
    var maxTries = 25;
    var tries = 0;

    var timer = setInterval(function () {
      tries++;
      var btn = document.querySelector('form button[type="submit"]') ||
                document.querySelector('button[type="submit"]');

      if (!btn) {
        var allBtns = document.querySelectorAll('button');
        for (var i = 0; i < allBtns.length; i++) {
          var txt = (allBtns[i].innerText || allBtns[i].textContent || '').toLowerCase();
          if (/sign\s*up|সাইন\s*আপ|submit/.test(txt)) {
            btn = allBtns[i];
            break;
          }
        }
      }

      if (btn) {
        // বাটনের disabled লক জোরপূর্বক তুলে নেওয়া
        btn.removeAttribute('disabled');
        btn.removeAttribute('aria-disabled');
        btn.disabled = false;

        // ফুল মাউস ইভেন্ট সিমুলেশন
        ['pointerdown', 'mousedown', 'mouseup', 'pointerup', 'click'].forEach(function (eName) {
          btn.dispatchEvent(new MouseEvent(eName, {
            bubbles: true,
            cancelable: true,
            view: window
          }));
        });

        try { btn.click(); } catch(e) {}

        // ফর্ম সাবমিট রিকোয়েস্ট পাঠানো
        var form = btn.closest('form') || document.querySelector('form');
        if (form && typeof form.requestSubmit === 'function') {
          try { form.requestSubmit(btn); } catch(e) {}
        }
      }

      // ফর্ম সাবমিট হয়ে গেলে টাইমার বন্ধ হবে
      if (tries >= maxTries || !document.querySelector('input[name="password"]')) {
        clearInterval(timer);
      }
    }, 400);
  }

  // ১. ইনপুট ফিল্ডগুলো পূরণ করা
  document.querySelectorAll('input').forEach(function (el) {
    var t = (el.getAttribute('type') || 'text').toLowerCase();
    if (el.disabled || el.readOnly || !el.getClientRects().length) return;
    var h = hintOf(el);

    if (t !== 'text' && t !== 'search' && t !== 'email' && t !== 'password') return;

    if (t === 'password' || /pass(word)?|পাসওয়ার্ড|পাসওয়ার্ড/.test(h)) {
      if (password) setReactInputValue(el, password);
      return;
    }

    if (t === 'email' || /e-?mail|ইমেইল/.test(h)) {
      if (email) setReactInputValue(el, email);
      return;
    }

    if (/user[\s_-]?name|user[\s_-]?id|ইউজার/.test(h)) setReactInputValue(el, user);
    else if (!/search|company|card|e-?mail|pass/.test(h) && /name|নাম/.test(h)) setReactInputValue(el, name);
  });

  // ২. ড্রপডাউন সিলেক্ট করা
  document.querySelectorAll('select').forEach(function (el) {
    var p = part(hintOf(el));
    if (!p) return;
    for (var i = 0; i < el.options.length; i++) {
      var o = el.options[i];
      if (matches(o.text, p)) {
        el.selectedIndex = i;
        el.dispatchEvent(new Event('change', { bubbles: true }));
        count++;
        break;
      }
    }
  });

  // ৩. কাস্টম কম্বোবক্স সিলেক্ট ও সাবমিট
  var boxes = [];
  document.querySelectorAll('[role="combobox"]:not(select):not(input)').forEach(function (el) {
    var p = part(hintOf(el) + ' ' + el.textContent.toLowerCase());
    if (p) boxes.push({ el: el, p: p });
  });
  count += boxes.length;

  function pick(box, tries, done) {
    var all = Array.prototype.filter.call(document.querySelectorAll('[role="option"]'),
      function (o) { return o.getClientRects().length; });
    var hit = all.filter(function (o) { return matches(o.textContent, box.p); })[0];
    if (!hit && box.p === 'm' && all.length >= 12) hit = all[all.length - 12 + DOB.m - 1];
    if (hit) { hit.scrollIntoView({ block: 'nearest' }); hit.click(); return done(); }
    if (tries >= 10) return done();
    if (tries === 4 && !all.length) box.el.click();
    setTimeout(function () { pick(box, tries + 1, done); }, 250);
  }

  if (boxes.length > 0) {
    setTimeout(function next(i) {
      i = i || 0;
      if (i >= boxes.length) {
        forceSubmit(); // ড্রপডাউন শেষ হলে সাবমিট চালু
        return;
      }
      boxes[i].el.click();
      setTimeout(function () {
        pick(boxes[i], 0, function () { setTimeout(function () { next(i + 1); }, 400); });
      }, 300);
    }, 500);
  } else {
    forceSubmit(); // সরাসরি সাবমিট চালু
  }

  return count;
})
