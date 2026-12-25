(function (name, user, email, password) {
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
    return p === 'm' && (t.indexOf(MONTHS[DOB.m - 1].slice(0, 3)) === 0 || t.indexOf('সেপ্টে') === 0);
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

  // --- স্মার্ট সাবমিট ফাংশন (ইনস্টাগ্রামের লোডিং শেষ হওয়া পর্যন্ত অপেক্ষা করবে) ---
  function triggerSubmit() {
    var maxTries = 30; // সর্বোচ্চ ১৫ সেকেন্ড (30 x 500ms) অপেক্ষা করবে
    var tries = 0;

    var timer = setInterval(function () {
      tries++;

      // সাবমিট বাটনটি খোঁজা
      var btn = document.querySelector('form button[type="submit"]') ||
                document.querySelector('button[type="submit"]');

      if (!btn) {
        var allBtns = document.querySelectorAll('button');
        for (var i = 0; i < allBtns.length; i++) {
          var txt = (allBtns[i].innerText || allBtns[i].textContent || '').toLowerCase();
          if (/sign\s*up|সাইন\s*আপ|submit|next|পরবর্তী/.test(txt)) {
            btn = allBtns[i];
            break;
          }
        }
      }

      if (btn) {
        // ইনস্টাগ্রামের লোডিং শেষ হয়ে বাটন সচল হয়েছে কিনা চেক করা
        var isDisabled = btn.disabled || 
                         btn.getAttribute('aria-disabled') === 'true' || 
                         btn.hasAttribute('disabled');

        // লোডিং শেষ এবং বাটন একটিভ হওয়া মাত্র ক্লিক করবে
        if (!isDisabled) {
          clearInterval(timer);

          setTimeout(function () {
            btn.scrollIntoView({ block: 'center' });

            // রিয়্যাল মাউস ক্লিক ইভেন্ট ফায়ার করা (React যাতে মিস না করে)
            var events = ['pointerdown', 'mousedown', 'pointerup', 'mouseup', 'click'];
            events.forEach(function (eName) {
              btn.dispatchEvent(new MouseEvent(eName, {
                bubbles: true,
                cancelable: true,
                view: window
              }));
            });

            if (typeof btn.click === 'function') {
              btn.click();
            }
          }, 400);

          return;
        }
      }

      // ১৫ সেকেন্ড পার হয়ে গেলে স্বয়ংক্রিয়ভাবে টাইমার বন্ধ হবে
      if (tries >= maxTries) {
        clearInterval(timer);
        if (btn) btn.click();
      }
    }, 500);
  }

  // ১. ইনপুট ফিল্ডগুলো পূরণ করা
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

    if (t !== 'text' && t !== 'search' && t !== 'email' && t !== 'password') return;

    if (t === 'password' || /pass(word)?|পাসওয়ার্ড|পাসওয়ার্ড/.test(h)) {
      if (password) { type(el, password); return; }
    }

    if (t === 'email' || /e-?mail|ইমেইল/.test(h)) {
      if (email) { type(el, email); return; }
      if (t === 'email') return;
    }

    if (/user[\s_-]?name|user[\s_-]?id|ইউজার/.test(h)) type(el, user);
    else if (!/search|company|card|e-?mail|pass/.test(h) && /name|নাম/.test(h)) type(el, name);
  });

  // ২. ড্রপডাউন সিলেক্ট করা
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

  // ৩. Instagram কাস্টম ড্রপডাউন (Combobox) সিলেক্ট করা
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
        triggerSubmit(); // বক্স সিলেক্ট শেষ হলে স্মার্ট সাবমিট চালু হবে
        return;
      }
      boxes[i].el.click();
      setTimeout(function () {
        pick(boxes[i], 0, function () { setTimeout(function () { next(i + 1); }, 400); });
      }, 300);
    }, 500);
  } else {
    triggerSubmit(); // বক্স না থাকলে সরাসরি স্মার্ট সাবমিট চালু হবে
  }

  return count;
})
