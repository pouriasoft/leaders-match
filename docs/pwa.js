// ثبت سرویس‌ورکر و دکمه نصب بازی
(function () {
  "use strict";
  if ("serviceWorker" in navigator) {
    window.addEventListener("load", function () {
      navigator.serviceWorker.register("sw.js").catch(function () {});
    });
  }

  var btn = document.getElementById("btnInstall");
  var hint = document.getElementById("installHint");
  if (!btn) return;

  var deferred = null;
  window.addEventListener("beforeinstallprompt", function (e) {
    e.preventDefault();
    deferred = e;
    btn.hidden = false;
  });
  btn.addEventListener("click", function () {
    if (!deferred) return;
    deferred.prompt();
    deferred.userChoice.then(function () {
      deferred = null;
      btn.hidden = true;
    });
  });
  window.addEventListener("appinstalled", function () { btn.hidden = true; });

  // آیفون/آیپد دکمه نصب خودکار ندارد؛ راهنمای دستی نشان بده
  var isIOS = /iphone|ipad|ipod/i.test(navigator.userAgent);
  var standalone = window.matchMedia("(display-mode: standalone)").matches ||
                   window.navigator.standalone === true;
  if (isIOS && !standalone && hint) {
    hint.hidden = false;
    hint.textContent = "برای نصب روی آیفون: دکمه اشتراک‌گذاری را بزن و «افزودن به صفحه اصلی» را انتخاب کن.";
  }
})();
