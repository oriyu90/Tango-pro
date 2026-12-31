(() => {
  const base = "/projects/tango-pro/web/";
  // PWA install: capture Chromium's deferred prompt so the in-app
  // settings button can offer installation. Safari has neither this
  // event nor navigator.install(); there the UI shows the manual
  // "Add to Home Screen" hint instead, and nothing here runs.
  let deferredInstallPrompt = null;
  let installCompleted = false;
  window.addEventListener?.("beforeinstallprompt", event => {
    event.preventDefault();
    deferredInstallPrompt = event;
  });
  window.addEventListener?.("appinstalled", () => {
    deferredInstallPrompt = null;
    installCompleted = true;
  });
  const isStandaloneDisplay = () =>
    installCompleted ||
    window.matchMedia?.("(display-mode: standalone)")?.matches === true ||
    navigator.standalone === true;
  let releaseDatabaseLock = null;
  let pendingSpeechCleanup = null;
  let speechRequestId = 0;
  let speechUserPaused = false;
  let keepAliveSession = false;
  let keepAliveWake = false;
  let wakeLockSentinel = null;
  let silentAudio = null;
  let silentAudioUrl = null;

  const normalizeLanguageTag = value => String(value || "")
    .trim()
    .replace(/_/g, "-")
    .toLowerCase();

  // Bare codes ("en") become the locale the app speaks ("en-US") so voice
  // matching and utterance.lang never depend on the caller's format.
  const canonicalSpeechLanguage = value => {
    const tag = normalizeLanguageTag(value);
    const bare = { en: "en-US", ja: "ja-JP", zh: "zh-CN", fr: "fr-FR", pt: "pt-BR" };
    return bare[tag] || String(value || "").trim();
  };

  const selectSpeechVoice = (voices, requestedLanguage) => {
    const requested = normalizeLanguageTag(requestedLanguage);
    const requestedBase = requested.split("-")[0];
    if (!requestedBase) return null;

    const compatible = Array.from(voices || []).filter(voice => {
      const language = normalizeLanguageTag(voice?.lang);
      return language === requested || language.split("-")[0] === requestedBase;
    });
    if (!compatible.length) return null;

    compatible.sort((left, right) => {
      const score = voice => {
        const language = normalizeLanguageTag(voice.lang);
        const exactLocale = language === requested;
        return (exactLocale ? 0 : 100) + (voice.default ? 0 : 10) + (voice.localService ? 0 : 1);
      };
      return score(left) - score(right);
    });
    return compatible[0];
  };

  // Keep a reference so the utterance is not garbage-collected mid-speech
  // (a long-standing Chromium bug can drop speech and its events).
  let currentUtterance = null;

  const speakWithAvailableVoice = (synth, text, language, volume, requestId, report, reportDone) => {
    if (requestId !== speechRequestId) return;
    const voices = synth.getVoices();
    const voice = selectSpeechVoice(voices, language);
    // Voices exist but none matches the requested language: speaking with
    // only utterance.lang set is silently dropped (or read in the wrong
    // language) by Chromium forks without network voices. Report instead.
    // An empty voice list still tries, since some browsers speak by lang
    // alone without ever listing voices.
    if (voices.length && !voice) { report?.("no-voice"); reportDone?.("no-voice"); return; }
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = voice?.lang || language;
    if (voice) utterance.voice = voice;
    utterance.volume = Math.max(0, Math.min(1, Number(volume) || 0));
    utterance.rate = 1;
    utterance.pitch = 1;
    currentUtterance = utterance;

    let started = false;
    let settled = false;
    let doneSettled = false;
    const settle = status => {
      if (settled || requestId !== speechRequestId) return;
      settled = true;
      report?.(status);
    };
    const settleDone = status => {
      if (doneSettled) return;
      doneSettled = true;
      clearInterval(watchdog);
      clearInterval(resumeTimer);
      // A superseded request reports "canceled" so playlist coroutines
      // waiting on completion never hang; the caller decides whether
      // that is a failure (it is not, when it cancelled on purpose).
      reportDone?.(requestId !== speechRequestId ? "canceled" : status);
    };
    utterance.onstart = () => { started = true; settle(""); };
    // An end without a start means nothing was actually spoken.
    utterance.onend = () => {
      const status = started ? "" : (voice ? "not-started" : "no-voice");
      settle(status);
      settleDone(status);
    };
    utterance.onerror = event => {
      const error = String(event?.error || "");
      // Our own cancel() of a previous utterance is not a failure.
      if (error === "interrupted" || error === "canceled") { settle(""); settleDone("canceled"); return; }
      const status = error === "language-unavailable" || error === "voice-unavailable"
        ? "no-voice" : `error:${error || "synthesis-failed"}`;
      settle(status);
      settleDone(status);
    };
    // Chromium network voices can stall after ~15s unless nudged with
    // pause()/resume(). Only nudge while actually speaking and never
    // fight a user-requested pause.
    const resumeTimer = setInterval(() => {
      if (started && !speechUserPaused && synth.speaking && !synth.paused) {
        try { synth.pause(); synth.resume(); } catch { /* engine gone */ }
      }
    }, 10000);
    resumeTimer.unref?.(); // Node test harness only; no-op in browsers
    // Some engines (e.g. Chromium forks without Google network voices and
    // without an OS speech service) accept the utterance and then never
    // speak, firing no event at all. Surface that instead of failing mute.
    // Note: synth.speaking is true on some engines even when no audio is
    // produced, so it must not suppress this check.
    // Poll instead of a single timeout: if the user pauses before speech
    // starts and resumes after the deadline, a one-shot watchdog would
    // already have fired (and done nothing), leaving playback stuck
    // forever with no notice. Count only unpaused time toward the limit.
    let watchdogWaitedMs = 0;
    const watchdog = setInterval(() => {
      if (started || settled || doneSettled || requestId !== speechRequestId) {
        clearInterval(watchdog);
        return;
      }
      if (speechUserPaused) return;
      watchdogWaitedMs += 250;
      if (watchdogWaitedMs >= 3000) {
        clearInterval(watchdog);
        try { synth.cancel(); } catch { /* already idle */ }
        const status = voice ? "not-started" : "no-voice";
        settle(status);
        settleDone(status);
      }
    }, 250);
    watchdog.unref?.(); // Node test harness only; no-op in browsers

    // Chromium can silently drop an utterance queued in the same tick as
    // cancel(), so only cancel when something is actually queued, and give
    // the engine a beat before speaking again. When idle, speak immediately
    // so the call stays inside the user gesture (required on iOS Safari).
    if (synth.paused && !speechUserPaused) synth.resume?.();
    if (synth.speaking || synth.pending) {
      synth.cancel();
      setTimeout(() => {
        if (requestId === speechRequestId) synth.speak(utterance);
      }, 60);
    } else {
      synth.speak(utterance);
    }
  };

  const waitForVoicesAndSpeak = (synth, text, language, volume, requestId, report, reportDone) => {
    const finish = () => {
      pendingSpeechCleanup?.();
      pendingSpeechCleanup = null;
      speakWithAvailableVoice(synth, text, language, volume, requestId, report, reportDone);
    };
    const onVoicesChanged = () => {
      if (synth.getVoices().length) finish();
    };
    const timer = setTimeout(finish, 2500);
    synth.addEventListener?.("voiceschanged", onVoicesChanged);
    pendingSpeechCleanup = () => {
      clearTimeout(timer);
      synth.removeEventListener?.("voiceschanged", onVoicesChanged);
    };
  };


  // Background playback support. speechSynthesis alone does not create a
  // media session, so lock-screen controls and "playing media" treatment
  // need a real (silent) audio element plus Media Session metadata.
  // This keeps the page eligible for background playback on Android
  // Chrome; iOS Safari may still suspend speech when locked, which the
  // app cannot override.
  const silentWavUrl = () => {
    if (silentAudioUrl) return silentAudioUrl;
    const sampleRate = 8000;
    const samples = sampleRate; // 1 second of silence, looped
    const bytes = new Uint8Array(44 + samples * 2);
    const view = new DataView(bytes.buffer);
    const writeAscii = (offset, text) => {
      for (let i = 0; i < text.length; i++) bytes[offset + i] = text.charCodeAt(i);
    };
    writeAscii(0, "RIFF"); view.setUint32(4, 36 + samples * 2, true);
    writeAscii(8, "WAVE"); writeAscii(12, "fmt ");
    view.setUint32(16, 16, true); view.setUint16(20, 1, true);
    view.setUint16(22, 1, true); view.setUint32(24, sampleRate, true);
    view.setUint32(28, sampleRate * 2, true); view.setUint16(32, 2, true);
    view.setUint16(34, 16, true); writeAscii(36, "data");
    view.setUint32(40, samples * 2, true);
    silentAudioUrl = URL.createObjectURL(new Blob([bytes], { type: "audio/wav" }));
    return silentAudioUrl;
  };

  const refreshKeepAlive = () => {
    try {
      if (keepAliveSession && typeof Audio === "function") {
        if (!silentAudio) {
          silentAudio = new Audio(silentWavUrl());
          silentAudio.loop = true;
          silentAudio.volume = 0.001;
        }
        silentAudio.play()?.catch?.(() => {});
      } else if (silentAudio) {
        silentAudio.pause();
      }
    } catch { /* keep-alive is best effort */ }
    try {
      if (keepAliveWake && navigator.wakeLock?.request && !wakeLockSentinel) {
        navigator.wakeLock.request("screen")
          .then(sentinel => {
            wakeLockSentinel = sentinel;
            sentinel.addEventListener?.("release", () => { wakeLockSentinel = null; });
            if (!keepAliveWake) { sentinel.release?.().catch?.(() => {}); wakeLockSentinel = null; }
          })
          .catch(() => {});
      } else if (!keepAliveWake && wakeLockSentinel) {
        wakeLockSentinel.release?.().catch?.(() => {});
        wakeLockSentinel = null;
      }
    } catch { /* wake lock is best effort */ }
  };

  const download = (blob, filename) => {
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = filename;
    anchor.rel = "noopener";
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  };

  const crcTable = (() => {
    const table = new Uint32Array(256);
    for (let n = 0; n < 256; n++) {
      let value = n;
      for (let k = 0; k < 8; k++) value = (value & 1) ? (0xedb88320 ^ (value >>> 1)) : (value >>> 1);
      table[n] = value >>> 0;
    }
    return table;
  })();
  const crc32 = bytes => {
    let value = 0xffffffff;
    for (const byte of bytes) value = crcTable[(value ^ byte) & 0xff] ^ (value >>> 8);
    return (value ^ 0xffffffff) >>> 0;
  };
  const u16 = value => [value & 255, (value >>> 8) & 255];
  const u32 = value => [value & 255, (value >>> 8) & 255, (value >>> 16) & 255, (value >>> 24) & 255];
  const concatBytes = chunks => {
    const output = new Uint8Array(chunks.reduce((sum, chunk) => sum + chunk.length, 0));
    let offset = 0;
    for (const chunk of chunks) { output.set(chunk, offset); offset += chunk.length; }
    return output;
  };
  const buildStoreZip = entries => {
    const encoder = new TextEncoder();
    const localChunks = [];
    const centralChunks = [];
    let offset = 0;
    for (const entry of entries) {
      const name = encoder.encode(entry.path);
      const content = encoder.encode(entry.text);
      const crc = crc32(content);
      const local = new Uint8Array([
        ...u32(0x04034b50), ...u16(20), ...u16(0x0800), ...u16(0), ...u16(0), ...u16(0),
        ...u32(crc), ...u32(content.length), ...u32(content.length), ...u16(name.length), ...u16(0),
        ...name, ...content
      ]);
      localChunks.push(local);
      centralChunks.push(new Uint8Array([
        ...u32(0x02014b50), ...u16(20), ...u16(20), ...u16(0x0800), ...u16(0), ...u16(0), ...u16(0),
        ...u32(crc), ...u32(content.length), ...u32(content.length), ...u16(name.length), ...u16(0), ...u16(0),
        ...u16(0), ...u16(0), ...u32(0), ...u32(offset), ...name
      ]));
      offset += local.length;
    }
    const central = concatBytes(centralChunks);
    const end = new Uint8Array([
      ...u32(0x06054b50), ...u16(0), ...u16(0), ...u16(entries.length), ...u16(entries.length),
      ...u32(central.length), ...u32(offset), ...u16(0)
    ]);
    return concatBytes([...localChunks, central, end]);
  };
  const inflateRaw = async bytes => {
    if (typeof DecompressionStream !== "function") throw new Error("このブラウザはZIP展開に対応していません。");
    const stream = new Blob([bytes]).stream().pipeThrough(new DecompressionStream("deflate-raw"));
    return new Uint8Array(await new Response(stream).arrayBuffer());
  };
  const parseZip = async buffer => {
    const bytes = new Uint8Array(buffer);
    const view = new DataView(buffer);
    let eocd = -1;
    for (let index = Math.max(0, bytes.length - 65557); index <= bytes.length - 22; index++) {
      if (view.getUint32(index, true) === 0x06054b50) eocd = index;
    }
    if (eocd < 0) throw new Error("ZIP終端がありません。");
    const count = view.getUint16(eocd + 10, true);
    if (count > 1001) throw new Error("ZIP内のファイル数が上限を超えています。");
    let centralOffset = view.getUint32(eocd + 16, true);
    const decoder = new TextDecoder("utf-8", { fatal: true });
    const seen = new Set();
    const entries = [];
    let total = 0;
    for (let index = 0; index < count; index++) {
      if (view.getUint32(centralOffset, true) !== 0x02014b50) throw new Error("ZIP中央ディレクトリが不正です。");
      const flags = view.getUint16(centralOffset + 8, true);
      const method = view.getUint16(centralOffset + 10, true);
      const compressedSize = view.getUint32(centralOffset + 20, true);
      const expandedSize = view.getUint32(centralOffset + 24, true);
      const nameLength = view.getUint16(centralOffset + 28, true);
      const extraLength = view.getUint16(centralOffset + 30, true);
      const commentLength = view.getUint16(centralOffset + 32, true);
      const externalAttributes = view.getUint32(centralOffset + 38, true);
      const localOffset = view.getUint32(centralOffset + 42, true);
      if (((externalAttributes >>> 16) & 0xf000) === 0xa000) throw new Error("symlink entryは使えません。");
      const path = decoder.decode(bytes.slice(centralOffset + 46, centralOffset + 46 + nameLength));
      if (!path || path.startsWith("/") || path.includes("\\") || path.split("/").some(part => !part || part === "." || part === "..")) throw new Error("ZIP entry pathが不正です。");
      if (seen.has(path)) throw new Error("ZIP内のファイル名が重複しています。");
      seen.add(path);
      if (expandedSize > 64 * 1024 * 1024) throw new Error("ZIP内のファイルが大きすぎます。");
      total += expandedSize;
      if (total > 256 * 1024 * 1024) throw new Error("ZIPの展開サイズが上限を超えています。");
      if (view.getUint32(localOffset, true) !== 0x04034b50) throw new Error("ZIP local headerが不正です。");
      const localNameLength = view.getUint16(localOffset + 26, true);
      const localExtraLength = view.getUint16(localOffset + 28, true);
      const dataOffset = localOffset + 30 + localNameLength + localExtraLength;
      const compressed = bytes.slice(dataOffset, dataOffset + compressedSize);
      let content;
      if (method === 0) content = compressed;
      else if (method === 8) content = await inflateRaw(compressed);
      else throw new Error(`未対応のZIP圧縮方式です (${method})。`);
      if (content.length !== expandedSize) throw new Error("ZIP展開サイズが一致しません。");
      entries.push({ path, text: decoder.decode(content) });
      centralOffset += 46 + nameLength + extraLength + commentLength;
    }
    return entries;
  };

  const readFileBuffer = file => typeof file.arrayBuffer === "function"
    ? file.arrayBuffer()
    : new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result);
        reader.onerror = () => reject(reader.error);
        reader.readAsArrayBuffer(file);
      });
  const readFileText = file => typeof file.text === "function"
    ? file.text()
    : readFileBuffer(file).then(buffer => new TextDecoder("utf-8").decode(buffer));

  let sharedAudioContext = null;
  const SOUND_EFFECTS = {
    correct: { file: "sounds/correct.wav", syncAt: 0 },
    wrong: { file: "sounds/wrong.wav", syncAt: 0 },
    timeout: { file: "sounds/timeout.wav", syncAt: 0.139 },
    tick: { file: "sounds/tick.wav", syncAt: 0.008 },
    complete: { file: "sounds/complete.wav", syncAt: 0 },
    tap: { file: "sounds/tap.wav", syncAt: 0.009 },
  };
  let soundBuffersPromise = null;
  const ensureAudioContext = () => {
    const AudioContext = window.AudioContext || window.webkitAudioContext;
    if (!AudioContext) return null;
    if (!sharedAudioContext || sharedAudioContext.state === "closed") {
      sharedAudioContext = new AudioContext();
    }
    return sharedAudioContext;
  };
  const ensureSoundBuffers = () => {
    if (soundBuffersPromise) return soundBuffersPromise;
    const context = ensureAudioContext();
    if (!context) return Promise.resolve({});
    soundBuffersPromise = (async () => {
      const buffers = {};
      await Promise.all(Object.entries(SOUND_EFFECTS).map(async ([kind, spec]) => {
        try {
          const response = await fetch(`${base}${spec.file}`);
          if (!response.ok) return;
          buffers[kind] = await context.decodeAudioData(await response.arrayBuffer());
        } catch { /* missing/undecodable: fallbackTone covers it */ }
      }));
      return buffers;
    })();
    return soundBuffersPromise;
  };
  const fallbackTone = (kind, volume) => {
    if (kind === "correct" || kind === "complete") window.tangoProBridge.playTone(true, volume);
    else if (kind === "wrong" || kind === "timeout") window.tangoProBridge.playTone(false, volume);
  };

  window.tangoProBridge = {
    acquireDatabaseLock(callback) {
      if (!navigator.locks?.request) {
        callback(true);
        return;
      }
      navigator.locks.request("tango-pro-web-database", { ifAvailable: true }, async lock => {
        if (!lock) {
          callback(false);
          return;
        }
        callback(true);
        await new Promise(resolve => { releaseDatabaseLock = resolve; });
      });
    },
    releaseDatabaseLock() {
      releaseDatabaseLock?.();
      releaseDatabaseLock = null;
    },
    registerServiceWorker() {
      if ("serviceWorker" in navigator) {
        navigator.serviceWorker.register(`${base}sw.js`, { scope: base }).catch(console.error);
      }
    },
    // "installed" | "prompt" (deferred beforeinstallprompt) |
    // "install-api" (navigator.install, Chrome/Edge 158+) | "unavailable"
    installState() {
      if (isStandaloneDisplay()) return "installed";
      if (deferredInstallPrompt) return "prompt";
      if (typeof navigator.install === "function") return "install-api";
      return "unavailable";
    },
    promptInstall(callback) {
      if (deferredInstallPrompt) {
        const promptEvent = deferredInstallPrompt;
        deferredInstallPrompt = null;
        try {
          promptEvent.prompt();
          Promise.resolve(promptEvent.userChoice)
            .then(choice => callback(choice?.outcome || "dismissed"))
            .catch(() => callback("dismissed"));
        } catch { callback("dismissed"); }
        return;
      }
      if (typeof navigator.install === "function") {
        // Must run inside the click handler's user activation; the
        // Kotlin side calls this directly from the button onClick.
        try {
          Promise.resolve(navigator.install())
            .then(() => { installCompleted = true; callback("accepted"); })
            .catch(() => callback("dismissed"));
        } catch { callback("dismissed"); }
        return;
      }
      callback("unavailable");
    },
    // Reports offline readiness as "state:cached:total:usageMb" where
    // state is ready | partial | unavailable. Missing assets are fetched
    // into the current build cache when online (repair), so opening the
    // settings card also completes an interrupted precache. This only
    // touches Cache Storage, never OPFS user data.
    offlineStatus(callback) {
      (async () => {
        try {
          if (!("caches" in window) || !("serviceWorker" in navigator)) return "unavailable:0:0:0";
          let build = null;
          const cachedInfo = await caches.match(`${base}build-info.json`);
          if (cachedInfo) { try { build = await cachedInfo.clone().json(); } catch {} }
          if (!build) {
            const response = await fetch(`${base}build-info.json`, { cache: "no-store" });
            if (!response.ok) return "unavailable:0:0:0";
            build = await response.json();
          }
          const shell = [base, `${base}index.html`, `${base}manifest.webmanifest`, `${base}browser-bridge.js`, `${base}build-info.json`];
          const assets = Array.isArray(build.assets) ? build.assets.map(path => `${base}${path}`) : [];
          const queryAssets = Array.isArray(build.queryAssets) ? build.queryAssets.flatMap(path => [
            `${base}${path}?vfs=opfs`, `${base}${path}?vfs=opfs-wl`]) : [];
          const expected = [...new Set([...shell, ...assets, ...queryAssets])];
          const cache = await caches.open(`tango-pro-web-${build.buildId}`);
          let cached = 0;
          for (const url of expected) {
            if (await cache.match(url)) { cached++; continue; }
            try {
              const response = await fetch(url, { cache: "no-store" });
              if (response.ok) { await cache.put(url, response); cached++; }
            } catch { /* offline or missing: counted as not ready */ }
          }
          let usageMb = 0;
          try {
            const estimate = await navigator.storage?.estimate?.();
            if (estimate?.usage) usageMb = Math.round(estimate.usage / 1048576);
          } catch {}
          const state = cached === expected.length ? "ready" : (cached > 0 ? "partial" : "unavailable");
          return `${state}:${cached}:${expected.length}:${usageMb}`;
        } catch { return "unavailable:0:0:0"; }
      })().then(callback).catch(() => callback("unavailable:0:0:0"));
    },
    requestPersistentStorage(callback) {
      if (!navigator.storage?.persist) {
        callback(false);
        return;
      }
      navigator.storage.persist().then(callback).catch(() => callback(false));
    },
    loadBundledText(fileName, callback) {
      fetch(`${base}bundled/${encodeURIComponent(fileName)}`)
        .then(response => {
          if (!response.ok) throw new Error(`HTTP ${response.status}`);
          return response.text();
        })
        .then(text => callback(text, ""))
        .catch(error => callback("", String(error?.message || error)));
    },
    pickTextFile(accept, callback) {
      const input = document.createElement("input");
      input.type = "file";
      input.accept = accept;
      input.style.display = "none";
      input.onchange = async () => {
        const file = input.files?.[0];
        input.remove();
        if (!file) return;
        callback(file.name, await readFileText(file));
      };
      document.body.appendChild(input);
      input.click();
    },
    pickStudyArchive(callback) {
      const input = document.createElement("input");
      input.type = "file";
      input.accept = ".zip,application/zip";
      input.style.display = "none";
      input.onchange = async () => {
        const file = input.files?.[0];
        input.remove();
        if (!file) return;
        try { callback(JSON.stringify(await parseZip(await readFileBuffer(file))), ""); }
        catch (error) { callback("", String(error?.message || error)); }
      };
      document.body.appendChild(input);
      input.click();
    },
    createStudyArchive(filename, entriesJson) {
      const entries = JSON.parse(entriesJson);
      download(new Blob([buildStoreZip(entries)], { type: "application/zip" }), filename);
    },
    downloadText(filename, text, mime) {
      download(new Blob([text], { type: mime }), filename);
    },
    async shareTextFile(filename, text, mime) {
      const file = new File([text], filename, { type: mime });
      if (navigator.share && navigator.canShare?.({ files: [file] })) {
        try {
          await navigator.share({ files: [file], title: filename });
          return;
        } catch (error) {
          if (error?.name === "AbortError") return;
        }
      }
      download(file, filename);
    },
    speak(text, language, volume, report) {
      this._speak(text, language, volume, report, null, true);
    },
    // Like speak(), but the callback fires once when the utterance has
    // finished (""), failed ("no-voice", "not-started", "error:…",
    // "unsupported"), or was superseded/cancelled ("canceled").
    // Playlists chain on this.
    speakAndWait(text, language, volume, reportDone) {
      // Playlist chaining must not clear a user pause between words.
      this._speak(text, language, volume, null, reportDone, false);
    },
    _speak(text, language, volume, report, reportDone, clearPause) {
      const synth = window.speechSynthesis;
      const normalizedText = String(text || "").trim();
      const normalizedLanguage = canonicalSpeechLanguage(language);
      if (!normalizedText || !normalizedLanguage) { report?.("error:empty"); reportDone?.("error:empty"); return; }
      if (!synth || typeof SpeechSynthesisUtterance !== "function") {
        report?.("unsupported");
        reportDone?.("unsupported");
        return;
      }

      speechRequestId += 1;
      const requestId = speechRequestId;
      if (clearPause) speechUserPaused = false;
      pendingSpeechCleanup?.();
      pendingSpeechCleanup = null;

      if (synth.getVoices().length) {
        speakWithAvailableVoice(synth, normalizedText, normalizedLanguage, volume, requestId, report, reportDone);
      } else {
        waitForVoicesAndSpeak(synth, normalizedText, normalizedLanguage, volume, requestId, report, reportDone);
      }
    },
    stopSpeech() {
      speechRequestId += 1;
      speechUserPaused = false;
      pendingSpeechCleanup?.();
      pendingSpeechCleanup = null;
      try { window.speechSynthesis?.cancel(); } catch { /* already idle */ }
    },
    pauseSpeech() {
      speechUserPaused = true;
      try { window.speechSynthesis?.pause(); } catch { /* not speaking */ }
    },
    resumeSpeech() {
      speechUserPaused = false;
      try { window.speechSynthesis?.resume(); } catch { /* not paused */ }
    },
    // Media Session: metadata + lock-screen / notification controls.
    // The callback receives "play", "pause", "stop", "previoustrack",
    // or "nexttrack".
    setMediaSession(title, artist, album, playing, callback) {
      try {
        const session = navigator.mediaSession;
        if (!session) return;
        if (typeof MediaMetadata === "function") {
          session.metadata = new MediaMetadata({
            title: String(title || ""),
            artist: String(artist || ""),
            album: String(album || ""),
          });
        }
        session.playbackState = playing ? "playing" : "paused";
        for (const action of ["play", "pause", "stop", "previoustrack", "nexttrack"]) {
          try { session.setActionHandler(action, () => callback?.(action)); }
          catch { /* action unsupported on this browser */ }
        }
      } catch { /* media session is best effort */ }
    },
    clearMediaSession() {
      try {
        const session = navigator.mediaSession;
        if (!session) return;
        session.metadata = null;
        session.playbackState = "none";
        for (const action of ["play", "pause", "stop", "previoustrack", "nexttrack"]) {
          try { session.setActionHandler(action, null); } catch { /* ignore */ }
        }
      } catch { /* media session is best effort */ }
    },
    // sessionActive: silent-audio keep-alive so the OS treats the page
    // as playing media. wakeActive: screen Wake Lock while playing.
    setPlaybackKeepAlive(sessionActive, wakeActive) {
      keepAliveSession = !!sessionActive;
      keepAliveWake = !!wakeActive;
      refreshKeepAlive();
    },
    // Human-readable diagnostics for the settings screen: how many voices
    // the browser exposes and which voice each study language would use.
    speechInfo() {
      const synth = window.speechSynthesis;
      if (!synth || typeof SpeechSynthesisUtterance !== "function") {
        return "speechSynthesis: unsupported";
      }
      const voices = synth.getVoices() || [];
      const lines = [`voices: ${voices.length}`];
      for (const language of ["en-US", "ja-JP", "zh-CN", "fr-FR", "pt-BR"]) {
        const voice = selectSpeechVoice(voices, language);
        lines.push(`${language}: ${voice ? `${voice.name} (${voice.lang})` : "—"}`);
      }
      const languages = [...new Set(voices.map(voice => voice.lang).filter(Boolean))].sort();
      if (languages.length) lines.push(`langs: ${languages.slice(0, 24).join(", ")}${languages.length > 24 ? ", …" : ""}`);
      return lines.join("\n");
    },
    // SFX Kit (wyzowl/sfx-kit v1.0.0, CC0-1.0) sounds bundled under
    // sounds/. Only the six used here are shipped; see
    // webApp/src/wasmJsMain/resources/sounds/README.md for the ids,
    // use_for/avoid_for rationale, and levels. syncAt is each file's
    // sync.at: playback starts at that offset so the sync point lands
    // on the on-screen event instead of trailing it.
    preloadSoundEffects() {
      ensureSoundBuffers();
    },
    playSoundEffect(kind, volume) {
      const spec = SOUND_EFFECTS[kind];
      if (!spec || !(volume > 0)) return;
      const context = ensureAudioContext();
      if (!context) return;
      if (context.state === "suspended") context.resume().catch(() => {});
      ensureSoundBuffers().then(buffers => {
        const buffer = buffers[kind];
        if (!buffer) { fallbackTone(kind, volume); return; }
        const source = context.createBufferSource();
        const gain = context.createGain();
        source.buffer = buffer;
        // The kit is loudness-unified as shipped, so the slider's 50%
        // default maps to unity gain and 100% to +6 dB (every bundled
        // file still peaks below 0 dBFS there). Relative levels
        // between sounds are the kit's, not re-normalized here.
        gain.gain.setValueAtTime(Math.min(volume, 1) * 2, context.currentTime);
        source.connect(gain).connect(context.destination);
        source.start(0, Math.min(spec.syncAt, Math.max(0, buffer.duration - 0.001)));
        source.onended = () => { source.disconnect(); gain.disconnect(); };
      }).catch(() => fallbackTone(kind, volume));
    },
    playTone(correct, volume) {
      const AudioContext = window.AudioContext || window.webkitAudioContext;
      if (!AudioContext || volume <= 0) return;
      if (!sharedAudioContext || sharedAudioContext.state === "closed") {
        sharedAudioContext = new AudioContext();
      }
      const context = sharedAudioContext;
      if (context.state === "suspended") context.resume().catch(() => {});
      const oscillator = context.createOscillator();
      const gain = context.createGain();
      oscillator.type = "sine";
      oscillator.frequency.setValueAtTime(correct ? 880 : 180, context.currentTime);
      gain.gain.setValueAtTime(Math.min(volume, 0.2), context.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.0001, context.currentTime + (correct ? 0.12 : 0.22));
      oscillator.connect(gain).connect(context.destination);
      oscillator.start();
      oscillator.stop(context.currentTime + (correct ? 0.12 : 0.22));
      oscillator.onended = () => { oscillator.disconnect(); gain.disconnect(); };
    },
    getSetting(key) {
      try { return localStorage.getItem(`tango-pro.${key}`); }
      catch { return null; }
    },
    setSetting(key, value) {
      try { localStorage.setItem(`tango-pro.${key}`, value); }
      catch { /* settings simply do not persist in this context */ }
    },
    browserLanguages() {
      try {
        const list = navigator.languages?.length ? navigator.languages : [navigator.language];
        return list.filter(Boolean).join(",");
      } catch { return ""; }
    },
    formatDateTime(epochMillis, locale) {
      try {
        return new Intl.DateTimeFormat(locale || undefined, {
          year: "numeric", month: "2-digit", day: "2-digit",
          hour: "2-digit", minute: "2-digit",
        }).format(new Date(Number(epochMillis)));
      } catch { return ""; }
    },
    prefersDarkTheme() {
      return typeof matchMedia === "function" &&
        matchMedia("(prefers-color-scheme: dark)").matches;
    },
    onSystemThemeChange(callback) {
      if (typeof matchMedia !== "function") return;
      const query = matchMedia("(prefers-color-scheme: dark)");
      const listener = (event) => callback(event.matches);
      if (typeof query.addEventListener === "function") query.addEventListener("change", listener);
      else if (typeof query.addListener === "function") query.addListener(listener);
    },
    applyTheme(dark) {
      document.documentElement.style.colorScheme = dark ? "dark" : "light";
      document.querySelectorAll('meta[name="theme-color"]').forEach((meta) => {
        meta.setAttribute("content", dark ? "#000000" : "#fafafa");
      });
    },
    removeLoading() { document.getElementById("loading")?.remove(); }
  };

  // Prime the voice list early: getVoices() is often empty on first call
  // and only fills in asynchronously, which would otherwise delay (and on
  // some browsers, outside the user gesture, silently drop) first speech.
  try {
    window.speechSynthesis?.getVoices();
    window.speechSynthesis?.addEventListener?.("voiceschanged", () => {
      window.speechSynthesis?.getVoices();
    });
  } catch { /* speech simply stays unavailable in this context */ }

  addEventListener("pagehide", () => window.tangoProBridge.releaseDatabaseLock());
  try {
    document.addEventListener?.("visibilitychange", () => {
      if (document.visibilityState === "visible" && keepAliveWake) refreshKeepAlive();
    });
  } catch { /* wake lock re-acquire is best effort */ }
})();
