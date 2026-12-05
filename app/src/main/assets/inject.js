/**
 * LXPlayer 注入脚本 —— 桥接 lxserver web 播放器与 Android 原生层。
 *
 * 设计依据（lxserver main 分支 public/music/app.js，v2.0.0）：
 *  - 音频元素：<audio id="audio-player">（index.html:4964）
 *  - 全局控制函数：window.togglePlay/playNext/playPrev（app.js:6862-6882 挂载）
 *  - 当前歌曲元数据：window.currentPlayingSong（app.js:4353 切歌时更新）
 *  - 无自定义事件总线，靠监听 <audio> 原生事件（app.js:5115-5232）
 *
 * 该脚本在 AndroidWebView.onPageFinished 后由原生注入。
 * 原生通过 @JavascriptInterface (JsBridge) 接收回调，反向控制通过 evaluateJavascript。
 */
(function () {
    'use strict';
    if (window.__lxplayerInjected) return; // 幂等：避免重复注入
    window.__lxplayerInjected = true;

    /** 安全调用 Android 桥（注入完成前 / 页面刷新瞬间可能不存在）。 */
    function post(fn, args) {
        try {
            var b = window.AndroidBridge;
            if (b && typeof b[fn] === 'function') b[fn].apply(b, args);
        } catch (e) { /* 忽略：JS 接口在主线程，偶发竞态 */ }
    }

    /** 诊断日志（打到 Android logcat，TAG=JsBridge）。 */
    function dbg(msg) {
        try { if (window.AndroidBridge && window.AndroidBridge.log) window.AndroidBridge.log(msg); } catch (e) {}
    }

    /** 适配 lxserver 的封面字段兜底逻辑（复刻 app.js getImgUrl）。 */
    function getArtwork(song) {
        if (!song) return '';
        var a = song.meta && (song.meta.picUrl || song.meta.img || song.meta.pic);
        return a || song.img || song.pic || song.picUrl || song.picture
            || (song.album && (song.album.picUrl || song.album.img || song.album.pic))
            || (song.al && (song.al.picUrl || song.al.img || song.al.pic))
            || '';
    }

    /** 构造当前播放快照，序列化为 JSON 传给原生层。 */
    function snapshot() {
        var audio = document.getElementById('audio-player');
        var s = window.currentPlayingSong || {};
        var artwork = getArtwork(s);
        // 相对地址补全为绝对地址（便于原生下载封面）
        if (artwork && artwork.indexOf('http') !== 0) {
            try { artwork = new URL(artwork, location.origin).href; } catch (e) {}
        }
        return {
            title: s.name || '',
            artist: s.singer || '',
            album: s.albumName || '',
            artwork: artwork,
            duration: audio ? (audio.duration || 0) : 0,
            position: audio ? (audio.currentTime || 0) : 0,
            paused: audio ? audio.paused : true
        };
    }

    // ---------- 后台播放保活（暂时禁用，排查白屏问题）----------
    // 原方案：劫持 createMediaElementSource 让音频走 <audio> 直出。
    // 现在先禁用以排除它对页面加载的影响，验证通过后再决定是否启用。
    function installBackgroundAudioPatch() {
        dbg('installBackgroundAudioPatch: SKIPPED (disabled for debugging)');
    }

    installBackgroundAudioPatch();

    // ---------- 暗色模式适配 ----------
    // lxserver 有 setAppearance('light'|'dark'|'system') 函数，'system' 模式用 matchMedia 判断。
    // 但 Android WebView 不把系统暗色模式传递给 matchMedia，所以需要原生侧注入。
    // 通过 JsBridge.isDarkMode() 获取系统暗色状态，直接调 setAppearance。
    function applyAppearance() {
        try {
            var isDark = window.AndroidBridge && window.AndroidBridge.isDarkMode ? window.AndroidBridge.isDarkMode() : false;
            if (window.setAppearance && typeof window.setAppearance === 'function') {
                window.setAppearance(isDark ? 'dark' : 'light', false);
                dbg('applyAppearance: setAppearance(' + (isDark ? 'dark' : 'light') + ')');
            }
        } catch (e) { dbg('applyAppearance error: ' + e.message); }
    }
    // 页面加载后延迟执行（等 lxserver 的 initTheme 先跑完）
    setTimeout(applyAppearance, 1000);

    // ---------- 布局修复：lxserver 的 flex 高度链在 Android WebView 里会断裂 ----------
    // 现象：main 高度坍缩为 0，主体内容不可见，只剩底部播放栏。
    //
    // 根因（已确认，通过 lxserver 源码 /server/public/music/index.html）：
    //   <body class="h-screen flex flex-col overflow-hidden">
    //     <div class="flex flex-1 overflow-hidden">
    //       <main class="flex-1 ...">          ← 高度=0
    //       ...
    //     </div>
    //     <footer class="fixed bottom-0">      ← 逃逸文档流，始终可见
    //
    //   h-screen = height:100vh，在 Android WebView 中 100vh 解析为 0。
    //   body 高度=0 + overflow:hidden → 裁剪所有子元素（包括 main）。
    //   footer 是 position:fixed → 脱离文档流 → 不受 body 裁剪 → 可见。
    //
    //   之前给 main 设 626px 也没用：main 的祖先（div、body）高度仍为 0 +
    //   overflow:hidden，main 被裁剪。devtools 显示 mainH:626 是 DOM 值，
    //   但视觉上被祖先 overflow:hidden 裁掉了。
    //
    // 修复：给 body（和 html）设显式像素高度，覆盖 h-screen(100vh)。
    //   flex 链自然传递：body(H) → div.flex-1 → main.flex-1 → 全部正确。
    function applyLayoutFix() {
        try {
            var H = window.innerHeight;
            if (H < 1) { dbg('layoutFix: innerHeight=' + H + ', skipping'); return; }

            // 修根：html + body 都设显式像素高度，覆盖 100vh
            document.documentElement.style.setProperty('height', H + 'px', 'important');
            document.documentElement.style.setProperty('min-height', H + 'px', 'important');
            document.body.style.setProperty('height', H + 'px', 'important');
            document.body.style.setProperty('min-height', H + 'px', 'important');

            // 诊断：验证 flex 链是否已传递
            var main = document.querySelector('main');
            var mainH = main ? main.getBoundingClientRect().height : -1;
            var bodyH = document.body.getBoundingClientRect().height;
            dbg('layoutFix: H=' + H + ' bodyH=' + bodyH + ' mainH=' + mainH);
        } catch (e) { dbg('layoutFix error: ' + e.message); }
    }

    function installLayoutFix() {
        applyLayoutFix();
        window.addEventListener('resize', function () { setTimeout(applyLayoutFix, 100); });
        window.addEventListener('orientationchange', function () { setTimeout(applyLayoutFix, 200); });
        // 兜底：Tailwind CDN (tailwindcss.js) 是运行时 JIT，可能在 onPageFinished 后
        // 才扫描 DOM 生成 h-screen 的 CSS。用定时器确保覆盖生效。
        var checks = 0;
        var timer = setInterval(function () {
            checks++;
            var bodyH = document.body.getBoundingClientRect().height;
            // body 高度坍缩（< 100px 说明 100vh 仍未被覆盖或被重置）→ 重新修
            if (bodyH > 0 && bodyH < 100) {
                applyLayoutFix();
                dbg('layoutFix: re-applied (body was collapsed, bodyH=' + bodyH + ')');
            }
            if (checks > 30) clearInterval(timer); // 15 秒后停止
        }, 500);
        dbg('layoutFix installed');
    }

    installLayoutFix();

    // ---------- 监听 <audio> 事件，回调原生 ----------
    function attach() {
        var audio = document.getElementById('audio-player');
        dbg('attach: audio=' + (audio ? 'found' : 'NOT found') + ', readyState=' + (audio ? audio.readyState : 'n/a'));
        if (!audio || audio.__lxBound) return;
        audio.__lxBound = true;

        // 播放/暂停状态（携带快照）
        audio.addEventListener('play', function () {
            dbg('audio.play: src=' + (audio.src || '').slice(0, 60));
            post('onPlayState', [true, JSON.stringify(snapshot())]);
        });
        audio.addEventListener('pause', function () {
            dbg('audio.pause');
            post('onPlayState', [false, JSON.stringify(snapshot())]);
        });
        audio.addEventListener('error', function () {
            dbg('audio.ERROR: code=' + (audio.error ? audio.error.code : 'unknown') + ' src=' + (audio.src || '').slice(0, 80));
        });
        audio.addEventListener('abort', function () { dbg('audio.abort'); });
        audio.addEventListener('stalled', function () { dbg('audio.stalled'); });
        // 新歌元数据就绪（duration 可用、封面/标题已更新）
        audio.addEventListener('loadedmetadata', function () {
            dbg('audio.loadedmetadata: dur=' + audio.duration);
            post('onMetadata', [JSON.stringify(snapshot())]);
        });
        audio.addEventListener('durationchange', function () {
            post('onMetadata', [JSON.stringify(snapshot())]);
        });
        // 进度（节流到 ~2次/秒，避免淹没原生层）
        var lastT = 0;
        audio.addEventListener('timeupdate', function () {
            var now = Date.now();
            if (now - lastT < 500) return;
            lastT = now;
            post('onProgress', [audio.currentTime || 0, audio.duration || 0]);
        });
        // 播完
        audio.addEventListener('ended', function () {
            dbg('audio.ended');
            post('onEnded', []);
        });
        post('onInjected', []);
        dbg('attach done: events bound. currentPlayingSong=' + (window.currentPlayingSong ? window.currentPlayingSong.name : 'null'));
    }

    // ---------- 通知原生层当前页面状态（密码页 vs 播放器页）----------
    // 密码页没有 audio-player 元素，播放器页有。用这个信号控制原生 UI。
    var lastReportedState = '';
    function reportPageState() {
        var hasAudio = !!document.getElementById('audio-player');
        var state = hasAudio ? 'player' : 'password';
        if (state !== lastReportedState) {
            lastReportedState = state;
            post('onPageState', [state]);
            dbg('reportPageState: ' + state);
        }
    }

    dbg('inject start: location=' + location.href + ' audioExists=' + !!document.getElementById('audio-player'));
    reportPageState(); // 初始状态
    attach();
    // DOM 可能尚未就绪，用 MutationObserver 兜底等 <audio> 出现
    if (!document.getElementById('audio-player')) {
        dbg('audio not present yet, setting up MutationObserver');
        var obs = new MutationObserver(function () {
            if (document.getElementById('audio-player')) {
                dbg('MutationObserver: audio appeared');
                reportPageState(); // 进入播放器页
                attach();
                obs.disconnect();
            }
        });
        obs.observe(document.documentElement, { childList: true, subtree: true });
    }

    // ---------- 主动推送：不等 audio 事件，定期向原生同步状态 ----------
    // 解决"鸡生蛋"问题：通知需要播放状态才显示，但状态需要用户先点播放。
    // 主动推送确保页面加载后、用户操作前，原生侧就有元数据。
    // 同时自愈：app 回前台时 audio.paused 可能瞬间为 true（虚假 pause），通过 progress 是否前进判断真实状态。
    var lastCheckPos = -1;
    var lastCheckTime = 0;
    function pushSnapshot() {
        try {
            var snap = snapshot();
            if (snap.title || snap.duration > 0) {
                // 自愈：如果 audio.paused=true 但 position 在前进，说明是虚假 pause
                var now = Date.now();
                var isActuallyPlaying = !snap.paused;
                if (snap.paused && lastCheckPos >= 0 && lastCheckTime > 0) {
                    var posDelta = snap.position - lastCheckPos;
                    var timeDelta = (now - lastCheckTime) / 1000;
                    // position 前进了 >0.3 秒 → 其实在播
                    if (posDelta > 0.3 && timeDelta > 0.5) {
                        isActuallyPlaying = true;
                        dbg('pushSnapshot: HEALING false-pause (pos ' + lastCheckPos + '→' + snap.position + ' in ' + timeDelta.toFixed(1) + 's)');
                    }
                }
                lastCheckPos = snap.position;
                lastCheckTime = now;
                post('onPlayState', [isActuallyPlaying, JSON.stringify(snap)]);
                dbg('pushSnapshot: title=' + snap.title + ' dur=' + snap.duration + ' paused=' + snap.paused + ' reported=' + isActuallyPlaying);
            }
        } catch (e) { dbg('pushSnapshot error: ' + e.message); }
    }
    // 页面加载后 2 秒推一次（等 lxserver 初始化完）
    setTimeout(pushSnapshot, 2000);
    // 之后每 5 秒推一次（兜底，防止 audio 事件遗漏 + 自愈虚假 pause）
    setInterval(pushSnapshot, 5000);

    // ---------- 页面可见性变化时立即同步 ----------
    // app 切到前台时 lxserver SPA 的播放器状态可能混乱（position 跳帧、虚假 pause）。
    // 策略：延迟 1 秒后如果 audio 仍然是暂停状态，主动调 togglePlay 恢复播放。
    // 这解决 lxserver SPA 在后台被系统挂起后 audio 被暂停但用户预期仍在播放的问题。
    var visibilityHealTimer = null;
    document.addEventListener('visibilitychange', function () {
        if (!document.hidden) {
            dbg('visibilitychange: visible');
            // 立即推一次 snapshot
            setTimeout(pushSnapshot, 300);

            // 1.5 秒后检查：如果 audio 还是暂停的，但之前是播放状态，主动恢复
            if (visibilityHealTimer) clearTimeout(visibilityHealTimer);
            visibilityHealTimer = setTimeout(function () {
                var a = document.getElementById('audio-player');
                if (a && a.paused && a.readyState >= 2 && a.currentTime > 0) {
                    dbg('visibilitychange heal: audio still paused after 1.5s, calling togglePlay() to resume');
                    try { window.togglePlay && window.togglePlay(); } catch (e) { dbg('heal togglePlay error: ' + e.message); }
                }
                pushSnapshot();
            }, 1500);
        }
    });

    // ---------- 暴露给原生反向调用的全局控制接口 ----------
    window.LXPlayer = {
        togglePlay: function () { try { window.togglePlay && window.togglePlay(); } catch (e) {} },
        playNext:   function () { try { window.playNext && window.playNext(); } catch (e) {} },
        playPrev:   function () { try { window.playPrev && window.playPrev(); } catch (e) {} },
        seek: function (sec) {
            try {
                var a = document.getElementById('audio-player');
                if (a) a.currentTime = sec; // 比 window.seek() 可靠（后者基于鼠标坐标）
            } catch (e) {}
        },
        snapshot: snapshot
    };
})();
