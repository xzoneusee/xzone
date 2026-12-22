package com.xzonebd.bravemac

import org.json.JSONObject
import java.security.SecureRandom
import java.time.LocalDate

data class UserProfile(
    val fullName: String,
    val username: String,
    val password: String,
    val birthDay: String,
    val birthMonth: String,
    val birthYear: String
)

object MacBraveProfile {
    private val rng = SecureRandom()

    // MacBook Pro 16 + Brave Browser Desktop User-Agent
    const val USER_AGENT = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

    // তোমার নির্দিষ্ট নামগুলোর তালিকা
    private val fixedNames = listOf(
        "X ZONE",
        "X ZONE BD",
        "JAKIR",
        "JAKIR AHMED",
        "XZ BD"
    )

    fun generateProfile(): UserProfile {
        // ১. নির্দিষ্ট তালিকা থেকে নাম নির্বাচন
        val name = fixedNames[rng.nextInt(fixedNames.size)]

        // ২. ইউজারনেম: xzone. এর সাথে ৫ ডিজিটের ইউনিক সংখ্যা
        val randomFiveDigits = 10000 + rng.nextInt(90000)
        val username = "xzone.$randomFiveDigits"

        // ৩. শক্তিশালী ১২ অক্ষরের পাসওয়ার্ড
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#%*"
        val password = (1..12).map { chars[rng.nextInt(chars.length)] }.joinToString("")

        // ৪. ১৮+ বছর বয়স হিসাব করে জন্মতারিখ
        val y = (LocalDate.now().year - (19 + rng.nextInt(10))).toString()
        val m = (1 + rng.nextInt(12)).toString()
        val d = (1 + rng.nextInt(28)).toString()

        return UserProfile(name, username, password, d, m, y)
    }

    /**
     * MacBook Pro 16 এবং Brave Desktop Browser সিমুলেশন স্ক্রিপ্ট
     */
    fun getStealthJs(): String {
        return """
        (function() {
          try {
            if (window.__braveMacStealth) return;
            window.__braveMacStealth = true;

            // Brave Browser অবজেক্ট তৈরি
            if (!navigator.brave) {
              navigator.brave = {
                isBrave: function() { return Promise.resolve(true); }
              };
            }

            function def(obj, prop, getter) {
              try {
                Object.defineProperty(obj, prop, { get: getter, configurable: true });
              } catch(e) {}
            }

            // macOS ও MacBook Pro 16 স্পেসিফিকেশন
            def(Navigator.prototype, 'webdriver', function() { return false; });
            def(Navigator.prototype, 'platform', function() { return 'MacIntel'; });
            def(Navigator.prototype, 'vendor', function() { return 'Google Inc.'; });
            def(Navigator.prototype, 'maxTouchPoints', function() { return 0; });
            def(Navigator.prototype, 'hardwareConcurrency', function() { return 16; });
            def(Navigator.prototype, 'deviceMemory', function() { return 16; });

            // Client Hints
            var brands = [
              { brand: 'Chromium', version: '130' },
              { brand: 'Brave', version: '130' },
              { brand: 'Not?A_Brand', version: '99' }
            ];
            def(Navigator.prototype, 'userAgentData', function() {
              return {
                brands: brands,
                mobile: false,
                platform: 'macOS',
                toJSON: function() { return { brands: brands, mobile: false, platform: 'macOS' }; },
                getHighEntropyValues: function() {
                  return Promise.resolve({
                    architecture: 'arm',
                    bitness: '64',
                    brands: brands,
                    mobile: false,
                    model: '',
                    platform: 'macOS',
                    platformVersion: '15.1.0',
                    uaFullVersion: '130.0.0.0'
                  });
                }
              };
            });

            // Retina 2x রেজোলিউশন
            def(window, 'devicePixelRatio', function() { return 2; });
            if (window.Screen && Screen.prototype) {
              def(Screen.prototype, 'width', function() { return 1728; });
              def(Screen.prototype, 'height', function() { return 1117; });
              def(Screen.prototype, 'availWidth', function() { return 1728; });
              def(Screen.prototype, 'availHeight', function() { return 1080; });
              def(Screen.prototype, 'colorDepth', function() { return 24; });
              def(Screen.prototype, 'pixelDepth', function() { return 24; });
            }

            // Apple GPU (M3 Pro)
            function patchGL(proto) {
              if (!proto || !proto.getParameter) return;
              var orig = proto.getParameter;
              proto.getParameter = function(p) {
                if (p === 37445) return 'Apple';
                if (p === 37446) return 'Apple M3 Pro';
                return orig.call(this, p);
              };
            }
            if (window.WebGLRenderingContext) patchGL(WebGLRenderingContext.prototype);
            if (window.WebGL2RenderingContext) patchGL(WebGL2RenderingContext.prototype);
          } catch(e) {}
        })();
        """.trimIndent()
    }

    /**
     * ইনস্টাগ্রাম সাইন-আপ ফর্ম অটো-ফিল স্ক্রিপ্ট (ক্লিপবোর্ডের ইমেইলসহ)
     */
    fun getAutoFillJs(p: UserProfile, clipboardEmail: String = ""): String {
        fun q(s: String) = JSONObject.quote(s)
        return """
        (function() {
          function setVal(el, v) {
            if (!el || !v) return 0;
            var proto = el.tagName === 'SELECT' ? HTMLSelectElement.prototype : HTMLInputElement.prototype;
            var desc = Object.getOwnPropertyDescriptor(proto, 'value');
            if (desc && desc.set) desc.set.call(el, v); else el.value = v;
            el.dispatchEvent(new Event('input', { bubbles: true }));
            el.dispatchEvent(new Event('change', { bubbles: true }));
            return 1;
          }

          function fillFirst(sels, val) {
            for (var i = 0; i < sels.length; i++) {
              var el = document.querySelector(sels[i]);
              if (el && !el.disabled) {
                setVal(el, val);
                return 1;
              }
            }
            return 0;
          }

          var filled = 0;

          // ১. কপি করা ইমেইল বসানো
          var clipEmail = ${q(clipboardEmail)};
          if (clipEmail) {
            filled += fillFirst(['input[name="emailOrPhone"]', 'input[name="email"]', 'input[type="email"]'], clipEmail);
          }

          // ২. পুরো নাম
          filled += fillFirst(['input[name="fullName"]', 'input[autocomplete="name"]'], ${q(p.fullName)});

          // ৩. ইউজারনেম (xzone.XXXXX)
          filled += fillFirst(['input[name="username"]', 'input[autocomplete="username"]'], ${q(p.username)});

          // ৪. পাসওয়ার্ড
          filled += fillFirst(['input[name="password"]', 'input[type="password"]'], ${q(p.password)});

          // ৫. জন্মতারিখ (Day, Month, Year)
          filled += fillFirst(['select[title*="Day"]', 'select[name="birthday_day"]'], ${q(p.birthDay)});
          filled += fillFirst(['select[title*="Month"]', 'select[name="birthday_month"]'], ${q(p.birthMonth)});
          filled += fillFirst(['select[title*="Year"]', 'select[name="birthday_year"]'], ${q(p.birthYear)});

          return filled;
        })();
        """.trimIndent()
    }

    /**
     * ওটিপি কোড পেস্ট স্ক্রিপ্ট
     */
    fun getPasteCodeJs(code: String): String {
        fun q(s: String) = JSONObject.quote(s)
        return """
        (function() {
          var selectors = [
            'input[name="email_confirmation_code"]',
            'input[name="code"]',
            'input[autocomplete="one-time-code"]',
            'input[inputmode="numeric"]',
            'input[maxlength="6"]'
          ];
          for (var i = 0; i < selectors.length; i++) {
            var el = document.querySelector(selectors[i]);
            if (el && !el.disabled) {
              el.focus();
              var desc = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value');
              if (desc && desc.set) desc.set.call(el, ${q(code)}); else el.value = ${q(code)};
              el.dispatchEvent(new Event('input', { bubbles: true }));
              el.dispatchEvent(new Event('change', { bubbles: true }));
              return 1;
            }
          }
          return 0;
        })();
        """.trimIndent()
    }
}
