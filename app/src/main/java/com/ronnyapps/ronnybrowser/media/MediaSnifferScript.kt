package com.ronnyapps.ronnybrowser.media

object MediaSnifferScript {
    val SNIFFER_JS = """
        (function() {
            if (window.__ronnySnifferInstalled) {
                window.__ronnyScanMedia && window.__ronnyScanMedia();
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
                        if (window.RonnyMediaBridge && window.RonnyMediaBridge.onDrmDetected) {
                            window.RonnyMediaBridge.onDrmDetected(String(keySystem || 'eme'));
                        }
                    } catch (e) {}
                    return origEme(keySystem, configs);
                };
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
                        var payload = JSON.stringify({
                            url: url,
                            kind: kind || 'video',
                            title: document.title || '',
                            poster: poster || '',
                            durationMs: (durationSec && isFinite(durationSec)) ? Math.round(durationSec * 1000) : 0,
                            width: width || 0,
                            height: height || 0,
                            drm: drmFlagged
                        });
                        window.RonnyMediaBridge.onMediaFound(payload);
                    }
                } catch (e) {}
            }

            function inspectElement(el) {
                if (!el) return;
                var tag = (el.tagName || '').toUpperCase();
                var isAudio = tag === 'AUDIO';
                var poster = el.poster || '';
                var dur = el.duration || 0;
                var w = el.videoWidth || 0;
                var h = el.videoHeight || 0;

                if (el.currentSrc) {
                    reportMedia(el.currentSrc, isAudio ? 'audio' : 'video', poster, dur, w, h);
                }
                if (el.src) {
                    reportMedia(el.src, isAudio ? 'audio' : 'video', poster, dur, w, h);
                }
                var sources = el.querySelectorAll ? el.querySelectorAll('source') : [];
                for (var i = 0; i < sources.length; i++) {
                    var s = sources[i];
                    if (s && s.src) {
                        reportMedia(s.src, isAudio ? 'audio' : 'video', poster, dur, w, h);
                    }
                }
            }

            function bindListeners(el) {
                if (!el || el.__ronnyBound) return;
                el.__ronnyBound = true;
                var events = ['play', 'loadedmetadata', 'canplay', 'playing'];
                events.forEach(function(ev) {
                    el.addEventListener(ev, function() {
                        inspectElement(el);
                    }, { passive: true });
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

    val FORCE_DARK_CSS_JS = """
        (function() {
            var id = '__ronny_force_dark_style';
            var existing = document.getElementById(id);
            if (existing) return;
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
}
