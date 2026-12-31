package com.ronnyapps.ronnybrowser.media

object MediaSnifferScript {
    val SNIFFER_JS = """
        (function() {
            if (window.__ronnySnifferInstalled) {
                if (window.__ronnyScanMedia) window.__ronnyScanMedia();
                return;
            }
            window.__ronnySnifferInstalled = true;

            var reportedUrls = {};
            var drmFlagged = false;

            var blockedHosts = [
                'youtube.com', 'youtu.be', 'm.youtube.com', 'netflix.com',
                'primevideo.com', 'hotstar.com', 'jiocinema.com', 'disneyplus.com',
                'hulu.com', 'max.com', 'sonyliv.com', 'zee5.com'
            ];

            function isBlockedDomain() {
                try {
                    var host = (location.hostname || '').toLowerCase().replace(/^www\./, '');
                    var path = (location.pathname || '').toLowerCase();
                    for (var i = 0; i < blockedHosts.length; i++) {
                        var b = blockedHosts[i];
                        if (host === b || host.slice(-(b.length + 1)) === '.' + b) return true;
                    }
                    if ((host === 'amazon.com' || host.indexOf('.amazon.') !== -1) && path.indexOf('/gp/video') === 0) {
                        return true;
                    }
                } catch (e) {}
                return false;
            }

            // Detect DRM / Widevine / EME gracefully without breaking playback
            if (navigator.requestMediaKeySystemAccess) {
                var origEme = navigator.requestMediaKeySystemAccess.bind(navigator);
                navigator.requestMediaKeySystemAccess = function(keySystem, configs) {
                    drmFlagged = true;
                    try {
                        if (window.RonnyMediaBridge && window.RonnyMediaBridge.onDrmDetected) {
                            window.RonnyMediaBridge.onDrmDetected(String(keySystem || 'eme'));
                        }
                    } catch (e) {}
                    return origEme(keySystem, configs);
                };
            }

            // Minimal inline CSS: NO inline download button and NO duplicate controls!
            // Keeps only double-tap seek ripples and fullscreen native-control suppression.
            function injectMinimalInlineCss() {
                if (document.getElementById('__ronny_vc_style')) return;
                var style = document.createElement('style');
                style.id = '__ronny_vc_style';
                style.textContent = [
                    '.__ronny_vc_host { position: relative !important; }',
                    '.__ronny_vc_layer { position: absolute; inset: 0; pointer-events: none; z-index: 2147483000; opacity: 0; transition: opacity 0.24s cubic-bezier(0.22,1,0.36,1); font-family: -apple-system, Roboto, sans-serif; box-sizing: border-box; }',
                    '.__ronny_vc_layer.is-visible { opacity: 1; }',
                    '.__ronny_ripple { position: absolute; top: 50%; transform: translateY(-50%); background: rgba(12,14,20,0.78); color: #fff; padding: 7px 13px; border-radius: 999px; font-size: 12px; font-weight: 700; pointer-events: none; opacity: 0; transition: opacity 0.18s ease; }',
                    '.__ronny_ripple.left { left: 14px; }',
                    '.__ronny_ripple.right { right: 14px; }',
                    '.__ronny_ripple.show { opacity: 1; }',
                    'html.__ronny_fs_suppress video::-webkit-media-controls { display: none !important; opacity: 0 !important; pointer-events: none !important; }',
                    'html.__ronny_fs_suppress video::-webkit-media-controls-enclosure { display: none !important; opacity: 0 !important; pointer-events: none !important; }',
                    'html.__ronny_fs_suppress video::-webkit-media-controls-panel { display: none !important; }'
                ].join('\n');
                (document.head || document.documentElement).appendChild(style);
            }

            function buildPayload(url, kind, poster, durationSec, width, height) {
                return JSON.stringify({
                    url: url || '',
                    kind: kind || 'video',
                    title: document.title || '',
                    poster: poster || '',
                    durationMs: (durationSec && isFinite(durationSec)) ? Math.round(durationSec * 1000) : 0,
                    width: width || 0,
                    height: height || 0,
                    drm: drmFlagged
                });
            }

            function reportMedia(url, kind, poster, durationSec, width, height) {
                if (isBlockedDomain()) return;
                if (!url || typeof url !== 'string') return;
                if (url.indexOf('blob:') === 0 || url.indexOf('data:') === 0) return;
                try {
                    url = new URL(url, document.baseURI).href;
                } catch (e) {}
                if (url.indexOf('http') !== 0) return;
                if (reportedUrls[url]) return;
                reportedUrls[url] = true;

                try {
                    if (window.RonnyMediaBridge && window.RonnyMediaBridge.onMediaFound) {
                        window.RonnyMediaBridge.onMediaFound(buildPayload(url, kind, poster, durationSec, width, height));
                    }
                } catch (e) {}
            }

            function attachMinimalInlineHooks(video) {
                if (!video || video.__ronnyControllerAttached) return;
                var rect = video.getBoundingClientRect();
                if (rect.width > 0 && rect.width < 180 && rect.height > 0 && rect.height < 100) return;
                var parent = video.parentElement;
                if (!parent) return;

                video.__ronnyControllerAttached = true;
                injectMinimalInlineCss();

                var cs = window.getComputedStyle(parent);
                if (cs.position === 'static') {
                    parent.classList.add('__ronny_vc_host');
                }

                var layer = document.createElement('div');
                layer.className = '__ronny_vc_layer';

                var leftRipple = document.createElement('div');
                leftRipple.className = '__ronny_ripple left';
                leftRipple.textContent = '-10s';
                var rightRipple = document.createElement('div');
                rightRipple.className = '__ronny_ripple right';
                rightRipple.textContent = '+10s';

                layer.appendChild(leftRipple);
                layer.appendChild(rightRipple);
                parent.appendChild(layer);

                // Clean double-tap left/right (-10s / +10s) seek hook without cluttering inline videos
                var lastTapTime = 0;
                var lastTapSide = '';
                var rippleTimer = null;
                video.addEventListener('pointerup', function(ev) {
                    if (document.fullscreenElement || document.webkitFullscreenElement) return;
                    var now = Date.now();
                    var r = video.getBoundingClientRect();
                    var relX = (ev.clientX - r.left) / Math.max(1, r.width);
                    var side = relX < 0.40 ? 'left' : (relX > 0.60 ? 'right' : 'mid');
                    if (now - lastTapTime < 280 && side === lastTapSide && side !== 'mid') {
                        var delta = side === 'right' ? 10 : -10;
                        var dur = isFinite(video.duration) ? video.duration : 1e9;
                        video.currentTime = Math.max(0, Math.min(dur, (video.currentTime || 0) + delta));
                        var targetEl = side === 'right' ? rightRipple : leftRipple;
                        layer.classList.add('is-visible');
                        targetEl.classList.add('show');
                        if (rippleTimer) clearTimeout(rippleTimer);
                        rippleTimer = setTimeout(function() {
                            leftRipple.classList.remove('show');
                            rightRipple.classList.remove('show');
                            layer.classList.remove('is-visible');
                        }, 650);
                        lastTapTime = 0;
                    } else {
                        lastTapTime = now;
                        lastTapSide = side;
                    }
                }, { passive: true });

                document.addEventListener('fullscreenchange', function() {
                    if (document.fullscreenElement) layer.classList.remove('is-visible');
                });
            }

            function inspectElement(el) {
                if (!el) return;
                var tag = (el.tagName || '').toUpperCase();
                var isAudio = tag === 'AUDIO';
                var poster = el.poster || '';
                var dur = el.duration || 0;
                var w = el.videoWidth || 0;
                var h = el.videoHeight || 0;

                if (el.currentSrc) reportMedia(el.currentSrc, isAudio ? 'audio' : 'video', poster, dur, w, h);
                if (el.src) reportMedia(el.src, isAudio ? 'audio' : 'video', poster, dur, w, h);
                var sources = el.querySelectorAll ? el.querySelectorAll('source') : [];
                for (var i = 0; i < sources.length; i++) {
                    var s = sources[i];
                    if (s && s.src) reportMedia(s.src, isAudio ? 'audio' : 'video', poster, dur, w, h);
                }
                if (!isAudio) {
                    attachMinimalInlineHooks(el);
                }
            }

            function bindListeners(el) {
                if (!el || el.__ronnyBound) return;
                el.__ronnyBound = true;
                ['play', 'loadedmetadata', 'canplay', 'playing'].forEach(function(ev) {
                    el.addEventListener(ev, function() { inspectElement(el); }, { passive: true });
                });
            }

            window.__ronnyScanMedia = function() {
                var nodes = document.querySelectorAll('video, audio');
                for (var i = 0; i < nodes.length; i++) {
                    bindListeners(nodes[i]);
                    inspectElement(nodes[i]);
                }
            };

            window.__ronnyScanMedia();

            var moTimer = null;
            var observer = new MutationObserver(function(mutations) {
                var shouldScan = false;
                for (var i = 0; i < mutations.length; i++) {
                    var added = mutations[i].addedNodes;
                    for (var j = 0; j < added.length; j++) {
                        var n = added[j];
                        if (n && n.nodeType === 1) {
                            if (n.tagName === 'VIDEO' || n.tagName === 'AUDIO' || n.tagName === 'SOURCE' ||
                                (n.querySelector && n.querySelector('video, audio'))) {
                                shouldScan = true;
                                break;
                            }
                        }
                    }
                    if (shouldScan) break;
                }
                if (shouldScan) {
                    if (moTimer) clearTimeout(moTimer);
                    moTimer = setTimeout(function() {
                        moTimer = null;
                        window.__ronnyScanMedia();
                    }, 350);
                }
            });

            if (document.documentElement) {
                observer.observe(document.documentElement, { childList: true, subtree: true });
            }
        })();
    """.trimIndent()

    val PAUSE_AND_GET_VIDEO_INFO_JS = """
        (function() {
            var fs = document.fullscreenElement || document.webkitFullscreenElement;
            var v = (fs && fs.tagName === 'VIDEO') ? fs : (fs && fs.querySelector ? fs.querySelector('video') : null);
            if (!v) {
                var all = Array.prototype.slice.call(document.querySelectorAll('video'));
                all.sort(function(a, b) {
                    var ap = a.paused ? 0 : 1;
                    var bp = b.paused ? 0 : 1;
                    if (ap !== bp) return bp - ap;
                    return (b.clientWidth * b.clientHeight) - (a.clientWidth * a.clientHeight);
                });
                v = all[0];
            }
            if (!v) return '0|0|';
            var cur = Math.round((v.currentTime || 0) * 1000);
            var dur = Math.round((isFinite(v.duration) ? v.duration : 0) * 1000);
            var src = v.currentSrc || v.src || '';
            try { v.pause(); } catch (e) {}
            return cur + '|' + dur + '|' + src;
        })();
    """.trimIndent()

    fun hitTestElementJs(cssX: Float, cssY: Float): String = """
        (function() {
            try {
                var el = document.elementFromPoint($cssX, $cssY);
                if (!el) return '';
                var video = (el.tagName === 'VIDEO') ? el : (el.closest ? el.closest('video') : null);
                if (!video) {
                    var vids = document.querySelectorAll('video');
                    for (var i = 0; i < vids.length; i++) {
                        var r = vids[i].getBoundingClientRect();
                        if ($cssX >= r.left && $cssX <= r.right && $cssY >= r.top && $cssY <= r.bottom && r.width >= 100 && r.height >= 70) {
                            video = vids[i];
                            break;
                        }
                    }
                }
                if (video) {
                    return JSON.stringify({
                        type: 'video',
                        url: video.currentSrc || video.src || '',
                        poster: video.poster || '',
                        durationMs: (video.duration && isFinite(video.duration)) ? Math.round(video.duration * 1000) : 0,
                        width: video.videoWidth || 0,
                        height: video.videoHeight || 0
                    });
                }
            } catch (e) {}
            return '';
        })();
    """.trimIndent()

    fun blobToBase64BridgeJs(reqId: String, blobUrl: String, fileName: String, mimeType: String): String {
        val safeUrl = org.json.JSONObject.quote(blobUrl)
        val safeName = org.json.JSONObject.quote(fileName)
        val safeMime = org.json.JSONObject.quote(mimeType)
        val safeId = org.json.JSONObject.quote(reqId)
        return """
            (function() {
                var reqId = $safeId;
                var url = $safeUrl;
                var name = $safeName;
                var mime = $safeMime;
                function sendDataUrl(dataUrl) {
                    try {
                        var comma = dataUrl.indexOf(',');
                        var b64 = comma >= 0 ? dataUrl.slice(comma + 1) : dataUrl;
                        var chunkSize = 200000;
                        if (b64.length === 0) {
                            window.RonnyMediaBridge.onBlobError(reqId, 'Empty file');
                            return;
                        }
                        for (var off = 0; off < b64.length; off += chunkSize) {
                            var part = b64.slice(off, off + chunkSize);
                            var isLast = (off + chunkSize) >= b64.length;
                            window.RonnyMediaBridge.onBlobChunk(reqId, name, mime, part, isLast);
                        }
                    } catch (e) {
                        if (window.RonnyMediaBridge && window.RonnyMediaBridge.onBlobError) {
                            window.RonnyMediaBridge.onBlobError(reqId, String(e));
                        }
                    }
                }
                if (url.indexOf('data:') === 0) {
                    sendDataUrl(url);
                } else {
                    fetch(url).then(function(r) { return r.blob(); }).then(function(b) {
                        if (b.size > 30 * 1024 * 1024) {
                            window.RonnyMediaBridge.onBlobError(reqId, 'Blob file too large (>30 MB)');
                            return;
                        }
                        var reader = new FileReader();
                        reader.onloadend = function() { sendDataUrl(String(reader.result || '')); };
                        reader.onerror = function() { window.RonnyMediaBridge.onBlobError(reqId, 'Read failed'); };
                        reader.readAsDataURL(b);
                    }).catch(function(err) {
                        window.RonnyMediaBridge.onBlobError(reqId, String(err));
                    });
                }
            })();
        """.trimIndent()
    }

    private const val FIND_ACTIVE_VIDEO_JS = """
        function __findV() {
            var fs = document.fullscreenElement || document.webkitFullscreenElement;
            var v = (fs && fs.tagName === 'VIDEO') ? fs : (fs && fs.querySelector ? fs.querySelector('video') : null);
            if (!v) {
                var all = Array.prototype.slice.call(document.querySelectorAll('video'));
                all.sort(function(a, b) {
                    var ap = a.paused ? 0 : 1;
                    var bp = b.paused ? 0 : 1;
                    if (ap !== bp) return bp - ap;
                    return (b.clientWidth * b.clientHeight) - (a.clientWidth * a.clientHeight);
                });
                v = all[0];
            }
            return v;
        }
    """

    fun setFullscreenControlsSuppressedJs(suppress: Boolean): String = """
        (function() {
            $FIND_ACTIVE_VIDEO_JS
            var root = document.documentElement;
            var v = __findV();
            if (${if (suppress) "true" else "false"}) {
                if (root) root.classList.add('__ronny_fs_suppress');
                var all = document.querySelectorAll('video');
                for (var i = 0; i < all.length; i++) {
                    var el = all[i];
                    if (el.hasAttribute('controls')) {
                        el.__ronnyHadControls = true;
                        el.removeAttribute('controls');
                    }
                }
            } else {
                if (root) root.classList.remove('__ronny_fs_suppress');
                var all2 = document.querySelectorAll('video');
                for (var j = 0; j < all2.length; j++) {
                    var el2 = all2[j];
                    if (el2.__ronnyHadControls) {
                        el2.setAttribute('controls', '');
                        el2.__ronnyHadControls = false;
                    }
                    el2.style.objectFit = '';
                }
                if (v && v.__ronnyHadControls) {
                    v.setAttribute('controls', '');
                    v.__ronnyHadControls = false;
                }
            }
        })();
    """.trimIndent()

    fun seekActiveVideoJs(deltaSeconds: Int): String = """
        (function() {
            $FIND_ACTIVE_VIDEO_JS
            var v = __findV();
            if (v) {
                var dur = isFinite(v.duration) ? v.duration : 1e9;
                v.currentTime = Math.max(0, Math.min(dur, (v.currentTime || 0) + ($deltaSeconds)));
                return v.currentTime;
            }
            return -1;
        })();
    """.trimIndent()

    fun seekToMsActiveVideoJs(targetMs: Long): String = """
        (function() {
            $FIND_ACTIVE_VIDEO_JS
            var v = __findV();
            if (v) {
                var dur = isFinite(v.duration) ? v.duration : 1e9;
                v.currentTime = Math.max(0, Math.min(dur, ($targetMs) / 1000.0));
                return v.currentTime;
            }
            return -1;
        })();
    """.trimIndent()

    val TOGGLE_PLAY_PAUSE_VIDEO_JS = """
        (function() {
            $FIND_ACTIVE_VIDEO_JS
            var v = __findV();
            if (!v) return '';
            if (v.paused) {
                v.play().catch(function(){});
                return 'playing';
            } else {
                v.pause();
                return 'paused';
            }
        })();
    """.trimIndent()

    fun setActiveVideoSpeedJs(speed: Float): String = """
        (function() {
            $FIND_ACTIVE_VIDEO_JS
            var v = __findV();
            if (v) v.playbackRate = $speed;
        })();
    """.trimIndent()

    fun setActiveVideoObjectFitJs(fit: String): String = """
        (function() {
            $FIND_ACTIVE_VIDEO_JS
            var v = __findV();
            if (v) v.style.objectFit = '$fit';
        })();
    """.trimIndent()

    fun queryActiveVideoStateJs(): String = """
        (function() {
            $FIND_ACTIVE_VIDEO_JS
            var v = __findV();
            if (!v) return '';
            var cur = Math.round((v.currentTime || 0) * 1000);
            var dur = Math.round((isFinite(v.duration) ? v.duration : 0) * 1000);
            var paused = v.paused ? '1' : '0';
            var rate = v.playbackRate || 1.0;
            return cur + '|' + dur + '|' + paused + '|' + rate;
        })();
    """.trimIndent()

    val RESET_VIEWPORT_ZOOM_JS = """
        (function() {
            try {
                document.documentElement.style.zoom = '';
                if (document.body) document.body.style.zoom = '';
                var meta = document.querySelector('meta[name="viewport"]');
                if (meta) {
                    var orig = meta.getAttribute('data-ronny-orig-vp') || meta.getAttribute('content') || 'width=device-width, initial-scale=1.0';
                    if (!meta.getAttribute('data-ronny-orig-vp')) meta.setAttribute('data-ronny-orig-vp', orig);
                    var normalized = orig.replace(/initial-scale\s*=\s*[^,]+/i, 'initial-scale=1.0');
                    if (normalized.indexOf('initial-scale') === -1) normalized += ', initial-scale=1.0';
                    meta.setAttribute('content', normalized);
                }
                var maxY = Math.max(0, (document.documentElement.scrollHeight || 0) - window.innerHeight);
                var safeY = Math.min(Math.max(0, window.scrollY || 0), maxY);
                window.scrollTo(0, safeY);
                if (window.visualViewport && window.visualViewport.scale > 1.05) {
                    window.scrollTo(0, safeY);
                }
            } catch (e) {}
        })();
    """.trimIndent()

    /**
     * Natural, non-double-inverting smart dark mode.
     * - Relies first on native `prefers-color-scheme: dark` + `WebSettingsCompat.setAlgorithmicDarkeningAllowed`.
     * - NEVER applies CSS inversion on YouTube or any site already declaring/rendering dark mode
     *   (meta color-scheme, html[dark], data-theme="dark", dark root/body/app background, or light text).
     * - When CSS darkening IS needed on stubborn bright white pages, applies a soft charcoal palette
     *   (#121418 aesthetic) while preserving true colors on images, videos, SVGs, and canvases.
     */
    val FORCE_DARK_CSS_JS: String
        get() = smartDarkModeJs(forceApply = false)

    fun smartDarkModeJs(forceApply: Boolean): String = """
        (function() {
            var FORCE = ${if (forceApply) "true" else "false"};
            var styleId = '__ronny_force_dark_style';
            var style = document.getElementById(styleId);
            if (!style) {
                style = document.createElement('style');
                style.id = styleId;
                style.textContent = [
                    'html.__ronny_dark_active { filter: invert(0.90) hue-rotate(180deg) contrast(0.95) brightness(0.96) !important; background-color: #121418 !important; }',
                    'html.__ronny_dark_active img, html.__ronny_dark_active video, html.__ronny_dark_active picture, html.__ronny_dark_active canvas, html.__ronny_dark_active svg, html.__ronny_dark_active iframe { filter: invert(1) hue-rotate(180deg) contrast(1.04) brightness(1.03) !important; }',
                    'html.__ronny_dark_active picture img, html.__ronny_dark_active svg * { filter: none !important; }'
                ].join('\n');
                (document.head || document.documentElement).appendChild(style);
            }

            var nativeDarkHosts = [
                'youtube.com', 'm.youtube.com', 'music.youtube.com',
                'github.com', 'reddit.com', 'old.reddit.com',
                'x.com', 'twitter.com', 'discord.com', 'twitch.tv',
                'spotify.com', 'netflix.com', 'primevideo.com',
                'hotstar.com', 'disneyplus.com', 'hulu.com', 'max.com'
            ];

            function isNativeDarkHost() {
                try {
                    var h = (location.hostname || '').toLowerCase().replace(/^www\./, '');
                    for (var i = 0; i < nativeDarkHosts.length; i++) {
                        var b = nativeDarkHosts[i];
                        if (h === b || h.slice(-(b.length + 1)) === '.' + b) return true;
                    }
                } catch (e) {}
                return false;
            }

            function parseRgbLuminance(colorStr) {
                if (!colorStr || colorStr === 'transparent') return null;
                var m = colorStr.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([\d.]+))?\)/i);
                if (!m) return null;
                var a = m[4] !== undefined ? parseFloat(m[4]) : 1;
                if (a < 0.30) return null;
                return (0.299 * parseInt(m[1], 10) + 0.587 * parseInt(m[2], 10) + 0.114 * parseInt(m[3], 10));
            }

            function hasDarkAttribute(el) {
                if (!el) return false;
                if (el.hasAttribute('dark')) return true;
                var theme = (el.getAttribute('data-theme') || el.getAttribute('data-bs-theme') || el.getAttribute('data-color-mode') || '').toLowerCase();
                if (theme.indexOf('dark') !== -1 || theme.indexOf('night') !== -1 || theme.indexOf('dim') !== -1) return true;
                var cls = String(el.className || '').toLowerCase();
                if (/(^|\s)(dark|dark-mode|dark-theme|theme-dark|night-mode|yt-dark)(\s|$)/.test(cls)) return true;
                return false;
            }

            function pageDeclaresOrRendersDark() {
                var html = document.documentElement;
                var body = document.body;
                if (!html) return true;

                // 1. Known native dark-theme web apps when prefers-color-scheme: dark is active
                var prefersDark = false;
                try {
                    prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
                } catch (e) {}
                if (isNativeDarkHost() && prefersDark) return true;

                // 2. Explicit color-scheme meta or CSS property
                var csMeta = document.querySelector('meta[name="color-scheme"]');
                if (csMeta) {
                    var mc = (csMeta.getAttribute('content') || '').toLowerCase();
                    if (mc.indexOf('dark') !== -1 && (prefersDark || mc.indexOf('light') === -1)) return true;
                }
                var rootCs = (window.getComputedStyle(html).colorScheme || '').toLowerCase();
                if (rootCs === 'dark' || (rootCs.indexOf('dark') !== -1 && prefersDark)) return true;

                // 3. Explicit dark attributes / classes (YouTube sets html[dark], GitHub data-color-mode="dark", etc.)
                if (hasDarkAttribute(html) || hasDarkAttribute(body)) return true;

                // 4. Sample computed background AND foreground text luminance on html, body, and primary app roots
                var probes = [body, html];
                var appRoot = document.querySelector('ytd-app, #app, #root, main, #content, [role="main"]');
                if (appRoot) probes.push(appRoot);

                for (var i = 0; i < probes.length; i++) {
                    var p = probes[i];
                    if (!p) continue;
                    var cs = window.getComputedStyle(p);
                    var bgLum = parseRgbLuminance(cs.backgroundColor);
                    if (bgLum !== null && bgLum < 145) return true;
                    var fgLum = parseRgbLuminance(cs.color);
                    if (fgLum !== null && fgLum > 165) return true;
                }

                // 5. If body hasn't painted an opaque background yet during initial load/SPA hydration, wait safely
                var bodyBg = body ? parseRgbLuminance(window.getComputedStyle(body).backgroundColor) : null;
                var htmlBg = parseRgbLuminance(window.getComputedStyle(html).backgroundColor);
                if (bodyBg === null && htmlBg === null && document.readyState !== 'complete') return true;

                return false;
            }

            function evaluateDarkMode() {
                try {
                    var html = document.documentElement;
                    if (!html) return;
                    if (FORCE) {
                        html.classList.add('__ronny_dark_active');
                        return;
                    }
                    // Always re-check safely: if a site transitioned into dark mode (e.g. YouTube SPA), remove CSS inversion!
                    var hadClass = html.classList.contains('__ronny_dark_active');
                    if (hadClass) html.classList.remove('__ronny_dark_active');
                    if (!pageDeclaresOrRendersDark()) {
                        html.classList.add('__ronny_dark_active');
                    }
                } catch (e) {}
            }

            window.__ronnyEvalDarkMode = evaluateDarkMode;
            evaluateDarkMode();
            setTimeout(evaluateDarkMode, 450);

            if (!window.__ronnyDarkObserver) {
                var pending = null;
                window.__ronnyDarkObserver = new MutationObserver(function() {
                    if (pending) return;
                    pending = setTimeout(function() {
                        pending = null;
                        if (window.__ronnyEvalDarkMode) window.__ronnyEvalDarkMode();
                    }, 450);
                });
                if (document.documentElement) {
                    window.__ronnyDarkObserver.observe(document.documentElement, {
                        attributes: true,
                        attributeFilter: ['dark', 'data-theme', 'data-color-mode', 'data-bs-theme', 'class']
                    });
                }
            }
        })();
    """.trimIndent()

    val REMOVE_FORCE_DARK_CSS_JS = """
        (function() {
            if (window.__ronnyDarkObserver) {
                try { window.__ronnyDarkObserver.disconnect(); } catch (e) {}
                window.__ronnyDarkObserver = null;
            }
            window.__ronnyEvalDarkMode = null;
            if (document.documentElement) {
                document.documentElement.classList.remove('__ronny_dark_active');
            }
            var existing = document.getElementById('__ronny_force_dark_style');
            if (existing && existing.parentNode) existing.parentNode.removeChild(existing);
        })();
    """.trimIndent()

    /**
     * Cleanly hides Google's "SafeSearch is locked off by safety settings applied to this browser."
     * notice banner via CSS + MutationObserver without altering search results, tabs, images,
     * or the safe=off URL state.
     */
    val HIDE_GOOGLE_SAFESEARCH_BANNER_JS = """
        (function() {
            if (window.__ronnySsBannerGuard) {
                if (window.__ronnyHideSsBanner) window.__ronnyHideSsBanner();
                return;
            }
            window.__ronnySsBannerGuard = true;

            var styleId = '__ronny_ss_hide_style';
            if (!document.getElementById(styleId)) {
                var st = document.createElement('style');
                st.id = styleId;
                st.textContent = '.__ronny_ss_hidden { display: none !important; height: 0 !important; margin: 0 !important; padding: 0 !important; overflow: hidden !important; }';
                (document.head || document.documentElement).appendChild(st);
            }

            var protectedIds = { search: 1, rso: 1, center_col: 1, main: 1, cnt: 1, top_nav: 1, rcnt: 1, res: 1, botstuff: 1 };
            var protectedTags = { BODY: 1, HTML: 1, MAIN: 1, HEADER: 1, NAV: 1 };

            function looksLikeSafeSearchNotice(text) {
                if (!text || text.length > 260) return false;
                var t = text.toLowerCase();
                return (t.indexOf('safesearch is locked off') !== -1) ||
                       (t.indexOf('safesearch is off') !== -1 && t.indexOf('safety settings') !== -1) ||
                       (t.indexOf('locked off by safety settings') !== -1);
            }

            function pickBannerContainer(el) {
                var cur = el;
                var best = el;
                for (var i = 0; i < 6 && cur && cur.parentElement; i++) {
                    var p = cur.parentElement;
                    if (!p || protectedTags[p.tagName] || protectedIds[p.id]) break;
                    var pText = (p.innerText || p.textContent || '').trim();
                    if (pText.length <= 280 && looksLikeSafeSearchNotice(pText)) {
                        var rect = p.getBoundingClientRect ? p.getBoundingClientRect() : null;
                        if (!rect || rect.height <= 140) {
                            best = p;
                            cur = p;
                            continue;
                        }
                    }
                    break;
                }
                return best;
            }

            window.__ronnyHideSsBanner = function() {
                try {
                    var attrNodes = document.querySelectorAll('[data-attrid*="safesearch" i], [aria-label*="SafeSearch is locked" i]');
                    for (var i = 0; i < attrNodes.length; i++) {
                        attrNodes[i].classList.add('__ronny_ss_hidden');
                    }
                    var candidates = document.querySelectorAll('div, section, aside, p, span');
                    for (var j = 0; j < candidates.length; j++) {
                        var el = candidates[j];
                        if (el.classList.contains('__ronny_ss_hidden') || protectedIds[el.id] || protectedTags[el.tagName]) continue;
                        var txt = (el.textContent || '').trim();
                        if (!looksLikeSafeSearchNotice(txt)) continue;
                        var hasChildMatch = false;
                        var children = el.children || [];
                        for (var k = 0; k < children.length; k++) {
                            if (looksLikeSafeSearchNotice((children[k].textContent || '').trim())) {
                                hasChildMatch = true;
                                break;
                            }
                        }
                        if (!hasChildMatch) {
                            pickBannerContainer(el).classList.add('__ronny_ss_hidden');
                        }
                    }
                } catch (e) {}
            };

            window.__ronnyHideSsBanner();
            var mo = new MutationObserver(function() { window.__ronnyHideSsBanner(); });
            if (document.documentElement) {
                mo.observe(document.documentElement, { childList: true, subtree: true });
            }
            document.addEventListener('DOMContentLoaded', window.__ronnyHideSsBanner, { once: true });
        })();
    """.trimIndent()
}
