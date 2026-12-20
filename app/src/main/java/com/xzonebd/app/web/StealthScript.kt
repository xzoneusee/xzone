package com.xzonebd.app.web

import com.xzonebd.app.data.DeviceProfile
import org.json.JSONObject

/**
 * পেজ ভেঙে না দিয়ে নিরাপদভাবে WebView-এর ফিঙ্গারপ্রিন্ট আসল মোবাইল Chrome-এর মতো করে।
 */
object StealthScript {
    private fun q(s: String): String = JSONObject.quote(s)

    fun build(profile: DeviceProfile, canvasSeed: Int, actualWebViewVersion: String? = null): String {
        val chromeFull = profile.resolveChromeVersion(actualWebViewVersion)
        val chromeMaj = chromeFull.substringBefore(".")
        val ua = profile.userAgentWith(actualWebViewVersion)
        val langsArr = profile.langs.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(",") { q(it) }

        return """
        (function(){
          try{
            if(window.__xzStealthReady) return;
            window.__xzStealthReady = true;

            var UA = ${q(ua)};
            var MODEL = ${q(profile.model)};
            var AND_VER = ${q(profile.androidVersion + ".0.0")};
            var CHROME_FULL = ${q(chromeFull)};
            var CHROME_MAJ = ${q(chromeMaj)};
            var LANG = ${q(profile.lang)};
            var LANGS = Object.freeze([$langsArr]);
            var CORES = ${profile.cores};
            var MEM = ${profile.memoryGb};
            var GPU_V = ${q(profile.gpuVendor)};
            var GPU_R = ${q(profile.gpuRenderer)};

            function def(obj, prop, getter){
              try{
                Object.defineProperty(obj, prop, {
                  get: getter,
                  configurable: true
                });
              }catch(e){}
            }

            // ১. Automation / WebView চিহ্ন সরানো
            def(Navigator.prototype, 'webdriver', function(){ return false; });

            // ২. Navigator প্রপার্টি ম্যাচিং
            def(Navigator.prototype, 'userAgent', function(){ return UA; });
            def(Navigator.prototype, 'appVersion', function(){ return UA.replace(/^Mozilla\//, ''); });
            def(Navigator.prototype, 'platform', function(){ return 'Linux armv8l'; });
            def(Navigator.prototype, 'vendor', function(){ return 'Google Inc.'; });
            def(Navigator.prototype, 'language', function(){ return LANG; });
            def(Navigator.prototype, 'languages', function(){ return LANGS; });
            def(Navigator.prototype, 'hardwareConcurrency', function(){ return CORES; });
            def(Navigator.prototype, 'deviceMemory', function(){ return MEM; });
            def(Navigator.prototype, 'maxTouchPoints', function(){ return 5; });

            // ৩. আসল মোবাইল Chrome-এর মতো window.chrome (extension runtime ছাড়া)
            if(!window.chrome){
              try{
                Object.defineProperty(window, 'chrome', {
                  value: {
                    loadTimes: function(){ return {}; },
                    csi: function(){ return { startE: Date.now(), onloadT: Date.now(), pageT: 120, tran: 15 }; }
                  },
                  configurable: true
                });
              }catch(e){}
            }

            // ৪. Client Hints (navigator.userAgentData)
            var brandsList = [
              { brand: 'Chromium', version: CHROME_MAJ },
              { brand: 'Google Chrome', version: CHROME_MAJ },
              { brand: 'Not?A_Brand', version: '99' }
            ];
            var fullBrandsList = [
              { brand: 'Chromium', version: CHROME_FULL },
              { brand: 'Google Chrome', version: CHROME_FULL },
              { brand: 'Not?A_Brand', version: '99.0.0.0' }
            ];
            var uaDataObj = {
              brands: brandsList,
              mobile: true,
              platform: 'Android',
              toJSON: function(){
                return { brands: brandsList, mobile: true, platform: 'Android' };
              },
              getHighEntropyValues: function(){
                return Promise.resolve({
                  architecture: 'arm',
                  bitness: '64',
                  brands: brandsList,
                  fullVersionList: fullBrandsList,
                  mobile: true,
                  model: MODEL,
                  platform: 'Android',
                  platformVersion: AND_VER,
                  uaFullVersion: CHROME_FULL,
                  wow64: false
                });
              }
            };
            def(Navigator.prototype, 'userAgentData', function(){ return uaDataObj; });

            // ৫. WebGL GPU Vendor / Renderer
            function patchGL(proto){
              if(!proto || !proto.getParameter) return;
              var orig = proto.getParameter;
              proto.getParameter = function(p){
                if(p === 37445) return GPU_V;
                if(p === 37446) return GPU_R;
                return orig.call(this, p);
              };
            }
            if(window.WebGLRenderingContext) patchGL(WebGLRenderingContext.prototype);
            if(window.WebGL2RenderingContext) patchGL(WebGL2RenderingContext.prototype);
          }catch(e){}
        })();
        """.trimIndent()
    }
}
