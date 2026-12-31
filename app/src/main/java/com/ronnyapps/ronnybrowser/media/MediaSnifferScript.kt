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

            // Detect DRM / Widevine / EME gracefully without breaking playback
            if (navigator.requestMediaKeySystemAccess) {
                var origEme = navigator.requestMediaKeySystemAccess.bind(navigator);
                navigator.requestMediaKeySystemAccess = function(keySystem, configs) {
                    drmFlagged = true;
                    try {
                        var dlBtns = document.querySelectorAll('.__ronny_dl_btn');
                        for (var i = 0; i < dlBtns.length; i++) dlBtns[i].style.display = 'none';
                        if (window.RonnyMediaBridge && window.RonnyMediaBridge.onDrmDetected) {
                            window.RonnyMediaBridge.onDrmDetected(String(keySystem || 'eme'));
                        }
                    } catch (e) {}
                    return origEme(keySystem, configs);
                };
            }

            // Inject scoped CSS for the inline on-page video controller
            function injectControllerCss() {
                if (document.getElementById('__ronny_vc_style')) return;
                var style = document.createElement('style');
                style.id = '__ronny_vc_style';
                style.textContent = [
                    '.__ronny_vc_host { position: relative !important; }',
                    '.__ronny_vc_layer { position: absolute; inset: 0; pointer-events: none; z-index: 2147483000; display: flex; flex-direction: column; justify-content: space-between; opacity: 0; transition: opacity 0.22s ease; font-family: -apple-system, Roboto, sans-serif; box-sizing: border-box; }',
                    '.__ronny_vc_layer.is-visible { opacity: 1; }',
                    '.__ronny_vc_top { display: flex; justify-content: flex-end; align-items: center; padding: 8px 10px; background: linear-gradient(to bottom, rgba(0,0,0,0.58), transparent); }',
                    '.__ronny_dl_btn { pointer-events: auto; display: inline-flex; align-items: center; gap: 5px; background: rgba(12,14,20,0.78); backdrop-filter: blur(8px); -webkit-backdrop-filter: blur(8px); color: #fff; border: 1px solid rgba(255,255,255,0.22); border-radius: 999px; padding: 6px 11px; font-size: 11px; font-weight: 600; cursor: pointer; line-height: 1; }',
                    '.__ronny_dl_btn:active { transform: scale(0.94); }',
                    '.__ronny_vc_center { display: flex; align-items: center; justify-content: center; }',
                    '.__ronny_play_btn { pointer-events: auto; width: 48px; height: 48px; border-radius: 50%; background: rgba(10,12,18,0.68); border: 1px solid rgba(255,255,255,0.28); display: flex; align-items: center; justify-content: center; color: #fff; padding: 0; cursor: pointer; }',
                    '.__ronny_vc_bottom { display: flex; align-items: center; gap: 8px; padding: 6px 10px 8px; background: linear-gradient(to top, rgba(0,0,0,0.72), transparent); color: #fff; font-size: 11px; }',
                    '.__ronny_seek { pointer-events: auto; flex: 1; height: 3px; accent-color: #ffffff; cursor: pointer; margin: 0; }',
                    '.__ronny_time { font-variant-numeric: tabular-nums; white-space: nowrap; font-size: 10.5px; opacity: 0.92; }',
                    '.__ronny_fs_btn { pointer-events: auto; width: 28px; height: 28px; border: none; border-radius: 6px; background: transparent; color: #fff; display: flex; align-items: center; justify-content: center; padding: 0; cursor: pointer; }',
                    '.__ronny_ripple { position: absolute; top: 50%; transform: translateY(-50%); background: rgba(12,14,20,0.76); color: #fff; padding: 8px 14px; border-radius: 999px; font-size: 12px; font-weight: 700; pointer-events: none; opacity: 0; transition: opacity 0.18s ease; }',
                    '.__ronny_ripple.left { left: 14px; }',
                    '.__ronny_ripple.right { right: 14px; }',
                    '.__ronny_ripple.show { opacity: 1; }'
                ].join('\n');
                (document.head || document.documentElement).appendChild(style);
            }

            function fmtTime(sec) {
                if (!sec || !isFinite(sec) || sec < 0) return '0:00';
                sec = Math.floor(sec);
                var h = Math.floor(sec / 3600);
                var m = Math.floor((sec % 3600) / 60);
                var s = sec % 60;
                var ss = s < 10 ? '0' + s : '' + s;
                if (h > 0) return h + ':' + (m < 10 ? '0' + m : m) + ':' + ss;
                return m + ':' + ss;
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

            function attachInlineController(video) {
                if (!video || video.__ronnyControllerAttached) return;
                // Only attach to reasonably sized video players (skip tiny animated thumbnails/icons)
                var rect = video.getBoundingClientRect();
                if (rect.width > 0 && rect.width < 180 && rect.height > 0 && rect.height < 100) return;
                var parent = video.parentElement;
                if (!parent) return;

                video.__ronnyControllerAttached = true;
                injectControllerCss();

                var cs = window.getComputedStyle(parent);
                if (cs.position === 'static') {
                    parent.classList.add('__ronny_vc_host');
                }

                var layer = document.createElement('div');
                layer.className = '__ronny_vc_layer';

                var topBar = document.createElement('div');
                topBar.className = '__ronny_vc_top';

                var dlBtn = document.createElement('button');
                dlBtn.type = 'button';
                dlBtn.className = '__ronny_dl_btn';
                dlBtn.innerHTML = '<svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor"><path d="M5 20h14v-2H5v2zM19 9h-4V3H9v6H5l7 7 7-7z"/></svg><span>Download</span>';
                if (drmFlagged) dlBtn.style.display = 'none';
                dlBtn.addEventListener('click', function(ev) {
                    ev.stopPropagation();
                    ev.preventDefault();
                    try {
                        var src = video.currentSrc || video.src || '';
                        if (window.RonnyMediaBridge && window.RonnyMediaBridge.onRequestDownload) {
                            window.RonnyMediaBridge.onRequestDownload(
                                buildPayload(src, 'video', video.poster || '', video.duration || 0, video.videoWidth || 0, video.videoHeight || 0)
                            );
                        }
                    } catch (e) {}
                });
                topBar.appendChild(dlBtn);

                var centerRow = document.createElement('div');
                centerRow.className = '__ronny_vc_center';
                var playBtn = document.createElement('button');
                playBtn.type = 'button';
                playBtn.className = '__ronny_play_btn';
                var playSvg = '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>';
                var pauseSvg = '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>';
                playBtn.innerHTML = video.paused ? playSvg : pauseSvg;
                playBtn.addEventListener('click', function(ev) {
                    ev.stopPropagation();
                    ev.preventDefault();
                    if (video.paused) video.play().catch(function(){});
                    else video.pause();
                    showBriefly();
                });
                centerRow.appendChild(playBtn);

                var bottomBar = document.createElement('div');
                bottomBar.className = '__ronny_vc_bottom';
                var curLbl = document.createElement('span');
                curLbl.className = '__ronny_time';
                curLbl.textContent = '0:00';
                var seek = document.createElement('input');
                seek.type = 'range';
                seek.className = '__ronny_seek';
                seek.min = '0';
                seek.max = '1000';
                seek.value = '0';
                var durLbl = document.createElement('span');
                durLbl.className = '__ronny_time';
                durLbl.textContent = '0:00';
                var fsBtn = document.createElement('button');
                fsBtn.type = 'button';
                fsBtn.className = '__ronny_fs_btn';
                fsBtn.innerHTML = '<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"/></svg>';
                fsBtn.addEventListener('click', function(ev) {
                    ev.stopPropagation();
                    ev.preventDefault();
                    var fn = video.requestFullscreen || video.webkitRequestFullscreen || video.webkitEnterFullscreen;
                    if (fn) {
                        try { fn.call(video); } catch (e) {}
                    }
                });

                bottomBar.appendChild(curLbl);
                bottomBar.appendChild(seek);
                bottomBar.appendChild(durLbl);
                bottomBar.appendChild(fsBtn);

                var leftRipple = document.createElement('div');
                leftRipple.className = '__ronny_ripple left';
                leftRipple.textContent = '-10s';
                var rightRipple = document.createElement('div');
                rightRipple.className = '__ronny_ripple right';
                rightRipple.textContent = '+10s';

                layer.appendChild(topBar);
                layer.appendChild(centerRow);
                layer.appendChild(bottomBar);
                layer.appendChild(leftRipple);
                layer.appendChild(rightRipple);
                parent.appendChild(layer);

                var hideTimer = null;
                function showBriefly() {
                    if (document.fullscreenElement || document.webkitFullscreenElement) {
                        layer.classList.remove('is-visible');
                        return;
                    }
                    layer.classList.add('is-visible');
                    if (hideTimer) clearTimeout(hideTimer);
                    if (!video.paused) {
                        hideTimer = setTimeout(function() {
                            layer.classList.remove('is-visible');
                        }, 2500);
                    }
                }

                function updateProgress() {
                    var dur = isFinite(video.duration) && video.duration > 0 ? video.duration : 0;
                    curLbl.textContent = fmtTime(video.currentTime);
                    durLbl.textContent = fmtTime(dur);
                    if (dur > 0 && !seek.__dragging) {
                        seek.value = String(Math.round((video.currentTime / dur) * 1000));
                    }
                    playBtn.innerHTML = video.paused ? playSvg : pauseSvg;
                }

                seek.addEventListener('pointerdown', function(ev) { ev.stopPropagation(); seek.__dragging = true; });
                seek.addEventListener('pointerup', function(ev) { ev.stopPropagation(); seek.__dragging = false; });
                seek.addEventListener('click', function(ev) { ev.stopPropagation(); });
                seek.addEventListener('input', function(ev) {
                    ev.stopPropagation();
                    var dur = isFinite(video.duration) && video.duration > 0 ? video.duration : 0;
                    if (dur > 0) {
                        var t = (parseFloat(seek.value) / 1000) * dur;
                        video.currentTime = t;
                        curLbl.textContent = fmtTime(t);
                    }
                    showBriefly();
                });

                // Double-tap left/right seek directly on inline video
                var lastTapTime = 0;
                var lastTapSide = '';
                var rippleTimer = null;
                video.addEventListener('pointerup', function(ev) {
                    if (document.fullscreenElement || document.webkitFullscreenElement) return;
                    var now = Date.now();
                    var r = video.getBoundingClientRect();
                    var relX = (ev.clientX - r.left) / Math.max(1, r.width);
                    var side = relX < 0.42 ? 'left' : (relX > 0.58 ? 'right' : 'mid');
                    if (now - lastTapTime < 280 && side === lastTapSide && side !== 'mid') {
                        var delta = side === 'right' ? 10 : -10;
                        var dur = isFinite(video.duration) ? video.duration : 1e9;
                        video.currentTime = Math.max(0, Math.min(dur, (video.currentTime || 0) + delta));
                        var targetEl = side === 'right' ? rightRipple : leftRipple;
                        targetEl.classList.add('show');
                        if (rippleTimer) clearTimeout(rippleTimer);
                        rippleTimer = setTimeout(function() {
                            leftRipple.classList.remove('show');
                            rightRipple.classList.remove('show');
                        }, 650);
                        lastTapTime = 0;
                    } else {
                        lastTapTime = now;
                        lastTapSide = side;
                        showBriefly();
                    }
                }, { passive: true });

                ['play', 'pause', 'timeupdate', 'loadedmetadata', 'playing'].forEach(function(ev) {
                    video.addEventListener(ev, function() {
                        updateProgress();
                        if (ev === 'play' || ev === 'pause') showBriefly();
                    }, { passive: true });
                });

                document.addEventListener('fullscreenchange', function() {
                    if (document.fullscreenElement) layer.classList.remove('is-visible');
                });
                updateProgress();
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
                    attachInlineController(el);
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
                if (shouldScan) window.__ronnyScanMedia();
            });

            if (document.documentElement) {
                observer.observe(document.documentElement, { childList: true, subtree: true });
            }
        })();
    """.trimIndent()

    fun seekActiveVideoJs(deltaSeconds: Int): String = """
        (function() {
            var fs = document.fullscreenElement || document.webkitFullscreenElement;
            var v = (fs && fs.tagName === 'VIDEO') ? fs : null;
            if (!v && fs && fs.querySelector) {
                v = fs.querySelector('video');
            }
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
            if (v) {
                var dur = isFinite(v.duration) ? v.duration : 1e9;
                v.currentTime = Math.max(0, Math.min(dur, (v.currentTime || 0) + ($deltaSeconds)));
                return v.currentTime;
            }
            return -1;
        })();
    """.trimIndent()

    fun queryActiveVideoProgressJs(): String = """
        (function() {
            var fs = document.fullscreenElement || document.webkitFullscreenElement;
            var v = (fs && fs.tagName === 'VIDEO') ? fs : (fs && fs.querySelector ? fs.querySelector('video') : null);
            if (!v) {
                var all = Array.prototype.slice.call(document.querySelectorAll('video'));
                v = all.sort(function(a, b) { return (b.clientWidth * b.clientHeight) - (a.clientWidth * a.clientHeight); })[0];
            }
            if (!v) return '';
            return Math.round((v.currentTime || 0) * 1000) + '|' + Math.round(((isFinite(v.duration) ? v.duration : 0)) * 1000);
        })();
    """.trimIndent()

    val FORCE_DARK_CSS_JS = """
        (function() {
            var id = '__ronny_force_dark_style';
            if (document.getElementById(id)) return;
            var style = document.createElement('style');
            style.id = id;
            style.textContent = [
                'html { filter: invert(0.92) hue-rotate(180deg) !important; background: #0a0c12 !important; }',
                'img, video, picture, canvas, iframe, svg image, [style*="background-image"] { filter: invert(1) hue-rotate(180deg) !important; }'
            ].join('\n');
            (document.head || document.documentElement).appendChild(style);
        })();
    """.trimIndent()

    val REMOVE_FORCE_DARK_CSS_JS = """
        (function() {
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
                    // Walk up only while container still strictly encapsulates the notice banner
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
                    // 1) Attribute / role hints for Google SafeSearch lock notices
                    var attrNodes = document.querySelectorAll('[data-attrid*="safesearch" i], [aria-label*="SafeSearch is locked" i]');
                    for (var i = 0; i < attrNodes.length; i++) {
                        attrNodes[i].classList.add('__ronny_ss_hidden');
                    }
                    // 2) Targeted text-node scan inside compact banner elements
                    var candidates = document.querySelectorAll('div, section, aside, p, span');
                    for (var j = 0; j < candidates.length; j++) {
                        var el = candidates[j];
                        if (el.classList.contains('__ronny_ss_hidden') || protectedIds[el.id] || protectedTags[el.tagName]) continue;
                        var txt = (el.textContent || '').trim();
                        if (!looksLikeSafeSearchNotice(txt)) continue;
                        // Prefer compact leaf-ish match, then walk up to exact banner card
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
