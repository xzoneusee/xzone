package com.xzonebd.app.web

import com.xzonebd.app.data.DeviceProfile
import org.json.JSONObject

/**
 * WebView-এর চিহ্ন আড়াল করে আসল মোবাইল Chrome ব্রাউজারের প্রোফাইল পেজ লোডের আগেই ইনজেক্ট করে।
 */
object StealthScript {
    private fun q(s: String): String = JSONObject.quote(s)

    fun build(profile: DeviceProfile, canvasSeed: Int): String {
        val langsArr = profile.langs.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(",") { q(it) }

        return """
        (function(){
          try{
            if(window.__xzStealthReady) return;
            window.__xzStealthReady = true;

            var UA = ${q(profile.userAgent)};
            var MODEL = ${q(profile.model)};
            var BRAND = ${q(profile.brand)};
            var AND_VER = ${q(profile.androidVersion + ".0.0")};
            var CHROME_FULL = ${q(profile.chromeVersion)};
            var CHROME_MAJ = ${q(profile.chromeMajor)};
            var LANG = ${q(profile.lang)};
            var LANGS = [$langsArr];
            var CORES = ${profile.cores};
            var MEM = ${profile.memoryGb};
            var SW = ${profile.screenW};
            var SH = ${profile.screenH};
            var DPR = ${profile.dpr};
            var GPU_V = ${q(profile.gpuVendor)};
            var GPU_R = ${q(profile.gpuRenderer)};
            var TZ = ${q(profile.tz)};
            var TZ_OFF = ${profile.tzOffsetMin};
            var SEED = $canvasSeed;

            function def(obj, prop, getter){
              try{
                Object.defineProperty(obj, prop, {
                  get: getter,
                  configurable: true,
                  enumerable: true
                });
              }catch(e){}
            }

            // ১. WebView / Automation চিহ্ন সরানো
            def(Navigator.prototype, 'webdriver', function(){ return false; });
            try{ delete window.__fxdriver_unwrapped; }catch(e){}
            try{ delete window._phantom; }catch(e){}
            try{ delete window.__nightmare; }catch(e){}

            // ২. Navigator প্রপার্টি ম্যাচিং (Chrome Mobile)
            def(Navigator.prototype, 'userAgent', function(){ return UA; });
            def(Navigator.prototype, 'appVersion', function(){ return UA.replace(/^Mozilla\//, ''); });
            def(Navigator.prototype, 'platform', function(){ return 'Linux armv8l'; });
            def(Navigator.prototype, 'vendor', function(){ return 'Google Inc.'; });
            def(Navigator.prototype, 'language', function(){ return LANG; });
            def(Navigator.prototype, 'languages', function(){ return LANGS.slice(); });
            def(Navigator.prototype, 'hardwareConcurrency', function(){ return CORES; });
            def(Navigator.prototype, 'deviceMemory', function(){ return MEM; });
            def(Navigator.prototype, 'maxTouchPoints', function(){ return 5; });
            def(Navigator.prototype, 'pdfViewerEnabled', function(){ return false; });

            // ৩. window.chrome অবজেক্ট যোগ করা (আসল Chrome-এ থাকে, WebView-তে থাকে না)
            if(!window.chrome){
              Object.defineProperty(window, 'chrome', {
                value: {
                  app: {
                    isInstalled: false,
                    InstallState: { DISABLED: 'disabled', INSTALLED: 'installed', NOT_INSTALLED: 'not_installed' },
                    RunningState: { CANNOT_RUN: 'cannot_run', READY_TO_RUN: 'ready_to_run', RUNNING: 'running' }
                  },
                  runtime: {
                    OnInstalledReason: { CHROME_UPDATE: 'chrome_update', INSTALL: 'install', SHARED_MODULE_UPDATE: 'shared_module_update', UPDATE: 'update' },
                    OnRestartRequiredReason: { APP_UPDATE: 'app_update', OS_UPDATE: 'os_update', PERIODIC: 'periodic' },
                    PlatformArch: { ARM: 'arm', ARM64: 'arm64', X86_32: 'x86-32', X86_64: 'x86-64' },
                    PlatformOs: { ANDROID: 'android', CROS: 'cros', LINUX: 'linux', MAC: 'mac', OPENBSD: 'openbsd', WIN: 'win' },
                    connect: function(){},
                    sendMessage: function(){}
                  },
                  loadTimes: function(){ return {}; },
                  csi: function(){ return { startE: Date.now(), onloadT: Date.now(), pageT: 120, tran: 15 }; }
                },
                configurable: true,
                enumerable: true
              });
            }

            // ৪. Client Hints (navigator.userAgentData) - WebView ব্র্যান্ড বাদ দিয়ে Google Chrome দেখানো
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
              getHighEntropyValues: function(hints){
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

            // ৫. Screen ও DPR ম্যাচিং
            def(window, 'devicePixelRatio', function(){ return DPR; });
            if(window.Screen && Screen.prototype){
              def(Screen.prototype, 'width', function(){ return SW; });
              def(Screen.prototype, 'height', function(){ return SH; });
              def(Screen.prototype, 'availWidth', function(){ return SW; });
              def(Screen.prototype, 'availHeight', function(){ return SH; });
              def(Screen.prototype, 'colorDepth', function(){ return 24; });
              def(Screen.prototype, 'pixelDepth', function(){ return 24; });
            }

            // ৬. Timezone ম্যাচিং
            try{
              var origDTF = Intl.DateTimeFormat;
              Intl.DateTimeFormat = function(locales, options){
                var opt = options ? Object.assign({}, options) : {};
                if(!opt.timeZone) opt.timeZone = TZ;
                return new origDTF(locales || LANG, opt);
              };
              Intl.DateTimeFormat.prototype = origDTF.prototype;
              Intl.DateTimeFormat.supportedLocalesOf = origDTF.supportedLocalesOf;
              Date.prototype.getTimezoneOffset = function(){ return TZ_OFF; };
            }catch(e){}

            // ৭. WebGL GPU Vendor / Renderer ম্যাচিং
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

            // ৮. হালকা Canvas নয়েজ (প্রতি প্রোফাইলের জন্য আলাদা কিন্তু স্থায়ী)
            if(window.HTMLCanvasElement && HTMLCanvasElement.prototype.toDataURL){
              var origToDataURL = HTMLCanvasElement.prototype.toDataURL;
              HTMLCanvasElement.prototype.toDataURL = function(){
                try{
                  var ctx = this.getContext('2d');
                  if(ctx && this.width > 0 && this.height > 0 && this.width <= 400 && this.height <= 400){
                    var img = ctx.getImageData(0, 0, 1, 1);
                    img.data[3] = (img.data[3] ^ (SEED & 1)) & 255;
                    ctx.putImageData(img, 0, 0);
                  }
                }catch(e){}
                return origToDataURL.apply(this, arguments);
              };
            }

            // ৯. Permissions API স্বাভাবিক রাখা
            if(navigator.permissions && navigator.permissions.query){
              var origQuery = navigator.permissions.query.bind(navigator.permissions);
              navigator.permissions.query = function(desc){
                if(desc && desc.name === 'notifications'){
                  return Promise.resolve({ state: 'prompt', onchange: null });
                }
                return origQuery(desc);
              };
            }
          }catch(e){}
        })();
        """.trimIndent()
    }
}
