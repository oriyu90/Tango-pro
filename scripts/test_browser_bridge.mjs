import assert from "node:assert/strict";
import fs from "node:fs";
import vm from "node:vm";

const bridgeSource = fs.readFileSync(new URL("../webApp/src/wasmJsMain/resources/browser-bridge.js", import.meta.url), "utf8");

const createBridge = (initialVoices, extras = {}) => {
  let voices = initialVoices;
  const spoken = [];
  const listeners = new Map();
  const speechSynthesis = {
    cancelCount: 0,
    speaking: false,
    pending: false,
    paused: false,
    resumeCount: 0,
    resume() { this.resumeCount += 1; this.paused = false; },
    cancel() { this.cancelCount += 1; this.speaking = false; this.pending = false; },
    getVoices() { return voices; },
    speak(utterance) { spoken.push(utterance); },
    addEventListener(type, listener) { listeners.set(type, listener); },
    removeEventListener(type, listener) {
      if (listeners.get(type) === listener) listeners.delete(type);
    },
  };
  class SpeechSynthesisUtterance {
    constructor(text) {
      this.text = text;
      this.lang = "";
      this.voice = null;
      this.volume = 1;
      this.rate = 1;
      this.pitch = 1;
    }
  }
  const window = { speechSynthesis, ...extras.window };
  const context = vm.createContext({
    window,
    SpeechSynthesisUtterance,
    navigator: {},
    document: { getElementById: () => null },
    addEventListener: () => {},
    setTimeout,
    clearTimeout,
    setInterval,
    clearInterval,
    URL,
    Blob,
    File: class File extends Blob {},
    TextEncoder,
    TextDecoder,
    Uint8Array,
    Uint32Array,
    DataView,
    Response,
    DecompressionStream,
    console,
    ...extras.globals,
  });
  vm.runInContext(bridgeSource, context, { filename: "browser-bridge.js" });
  return {
    bridge: window.tangoProBridge,
    speechSynthesis,
    spoken,
    loadVoices(nextVoices) {
      voices = nextVoices;
      listeners.get("voiceschanged")?.();
    },
  };
};

const english = { name: "English", lang: "en-US", default: false, localService: true };
const englishDefault = { name: "English default", lang: "en_US", default: true, localService: false };
const british = { name: "British", lang: "en-GB", default: true, localService: true };
const japanese = { name: "Japanese", lang: "ja-JP", default: true, localService: true };
const portugueseBR = { name: "Portuguese Brazil", lang: "pt-BR", default: false, localService: true };
const portuguesePT = { name: "Portuguese Portugal", lang: "pt-PT", default: true, localService: true };

{
  const test = createBridge([japanese, british, english, englishDefault]);
  test.bridge.speak("hello", "en-US", 2);
  assert.equal(test.spoken.length, 1);
  assert.equal(test.spoken[0].voice, englishDefault, "exact default locale should win");
  assert.equal(test.spoken[0].lang, "en_US");
  assert.equal(test.spoken[0].volume, 1);
  assert.equal(test.spoken[0].rate, 1);
  assert.equal(test.spoken[0].pitch, 1);
  assert.equal(test.speechSynthesis.cancelCount, 0, "idle speech must not cancel (Chromium drops cancel+speak)");
}

{
  const test = createBridge([japanese, british]);
  test.bridge.speak("hello", "en-US", 0.5);
  assert.equal(test.spoken[0].voice, british, "same-language voice should be the final compatible fallback");
  assert.equal(test.spoken[0].lang, "en-GB");
}

{
  // Voices exist but none matches: report no-voice instead of speaking
  // with only a lang tag, which Chromium forks silently drop.
  const test = createBridge([japanese]);
  const statuses = [];
  test.bridge.speak("bonjour", "fr-FR", -1, status => statuses.push(status));
  assert.equal(test.spoken.length, 0, "an unrelated voice must never be forced");
  assert.deepEqual(statuses, ["no-voice"]);
}

{
  // A bare language code is canonicalized before voice matching.
  const test = createBridge([english]);
  test.bridge.speak("hello", "en", 0.5);
  assert.equal(test.spoken[0].voice, english);
  assert.equal(test.spoken[0].lang, "en-US");
}

{
  const test = createBridge([]);
  test.bridge.speak("こんにちは", "ja-JP", 0.8);
  assert.equal(test.spoken.length, 0, "speech should wait while the browser is loading voices");
  test.loadVoices([english, japanese]);
  assert.equal(test.spoken.length, 1);
  assert.equal(test.spoken[0].voice, japanese);
}


{
  // While speaking, a new request cancels and speaks after a short delay.
  const test = createBridge([english]);
  test.speechSynthesis.speaking = true;
  const statuses = [];
  test.bridge.speak("again", "en-US", 0.5, status => statuses.push(status));
  assert.equal(test.speechSynthesis.cancelCount, 1);
  assert.equal(test.spoken.length, 0, "speech after cancel should be delayed");
  await new Promise(resolve => setTimeout(resolve, 120));
  assert.equal(test.spoken.length, 1);
  test.spoken[0].onstart();
  assert.deepEqual(statuses, [""], "start should report success");
}

{
  // Engine errors are reported instead of failing silently.
  const test = createBridge([english]);
  const statuses = [];
  test.bridge.speak("hello", "en-US", 0.5, status => statuses.push(status));
  test.spoken[0].onerror({ error: "language-unavailable" });
  assert.deepEqual(statuses, ["no-voice"]);
}

{
  // Our own cancellation is not reported as a failure.
  const test = createBridge([english]);
  const statuses = [];
  test.bridge.speak("hello", "en-US", 0.5, status => statuses.push(status));
  test.spoken[0].onerror({ error: "interrupted" });
  assert.deepEqual(statuses, [""]);
}

{
  // End without start means nothing was spoken: report, do not succeed.
  const test = createBridge([english]);
  const statuses = [];
  test.bridge.speak("hello", "en-US", 0.5, status => statuses.push(status));
  test.spoken[0].onend();
  assert.deepEqual(statuses, ["not-started"]);
}

{
  // speaking=true with no start event (silent engine) still reports.
  const test = createBridge([english]);
  test.speechSynthesis.speak = utterance => {
    test.spoken.push(utterance);
    test.speechSynthesis.speaking = true;
  };
  const statuses = [];
  test.bridge.speak("hello", "en-US", 0.5, status => statuses.push(status));
  await new Promise(resolve => setTimeout(resolve, 3300));
  assert.deepEqual(statuses, ["not-started"]);
  assert.equal(test.speechSynthesis.cancelCount, 1, "stuck utterance should be cancelled");
}

{
  // Pause before start, resume after the watchdog deadline: the stuck
  // utterance must still be reported instead of hanging forever.
  const test = createBridge([english]);
  const statuses = [];
  test.bridge.speakAndWait("hello", "en-US", 0.5, status => statuses.push(status));
  test.bridge.pauseSpeech();
  await new Promise(resolve => setTimeout(resolve, 3300));
  assert.deepEqual(statuses, [], "paused speech must not time out");
  test.bridge.resumeSpeech();
  await new Promise(resolve => setTimeout(resolve, 3300));
  assert.deepEqual(statuses, ["not-started"]);
}

{
  const test = createBridge([japanese, english]);
  const info = test.bridge.speechInfo();
  assert.match(info, /voices: 2/);
  assert.match(info, /en-US: English \(en-US\)/);
  assert.match(info, /fr-FR: —/);
  assert.match(info, /pt-BR: —/, "diagnostics must include the pt-BR line");
}

{
  // Portuguese: a bare "pt" canonicalizes to pt-BR and the exact
  // pt-BR voice wins over a pt-PT voice.
  const test = createBridge([japanese, portuguesePT, portugueseBR]);
  test.bridge.speak("obrigado", "pt", 0.5);
  assert.equal(test.spoken.length, 1);
  assert.equal(test.spoken[0].voice, portugueseBR);
  assert.equal(test.spoken[0].lang, "pt-BR");

  const info = test.bridge.speechInfo();
  assert.match(info, /pt-BR: Portuguese Brazil \(pt-BR\)/);
}

{
  // Portuguese fallback: with only a pt-PT voice, a pt-BR request
  // still speaks with the same-language voice.
  const test = createBridge([japanese, portuguesePT]);
  test.bridge.speak("obrigado", "pt-BR", 0.5);
  assert.equal(test.spoken.length, 1);
  assert.equal(test.spoken[0].voice, portuguesePT);
  assert.equal(test.spoken[0].lang, "pt-PT");
}

{
  // Portuguese with no compatible voice reports no-voice (the app
  // surfaces this once per language) instead of speaking silently.
  const test = createBridge([japanese, english]);
  const statuses = [];
  test.bridge.speakAndWait("obrigado", "pt-BR", 0.5, status => statuses.push(status));
  assert.equal(test.spoken.length, 0);
  assert.deepEqual(statuses, ["no-voice"]);
}

{
  // speakAndWait reports completion only after the utterance ends.
  const test = createBridge([english, japanese]);
  const statuses = [];
  test.bridge.speakAndWait("hello", "en-US", 0.5, status => statuses.push(status));
  assert.equal(test.spoken.length, 1);
  test.spoken[0].onstart();
  assert.deepEqual(statuses, [], "start alone must not complete speakAndWait");
  test.spoken[0].onend();
  assert.deepEqual(statuses, [""]);
}

{
  // speakAndWait surfaces missing voices and cancellation.
  const test = createBridge([japanese]);
  const statuses = [];
  test.bridge.speakAndWait("bonjour", "fr-FR", 0.5, status => statuses.push(status));
  assert.deepEqual(statuses, ["no-voice"]);

  const test2 = createBridge([english]);
  const statuses2 = [];
  test2.bridge.speakAndWait("hello", "en-US", 0.5, status => statuses2.push(status));
  test2.spoken[0].onstart();
  test2.bridge.stopSpeech();
  assert.equal(test2.speechSynthesis.cancelCount, 1);
  test2.spoken[0].onerror({ error: "canceled" });
  assert.deepEqual(statuses2, ["canceled"]);
}

{
  // pause/resume and media-session/keep-alive guards never throw when
  // the browser lacks those APIs (test context has neither).
  const test = createBridge([english]);
  test.speechSynthesis.pause = function () { this.paused = true; };
  test.bridge.pauseSpeech();
  assert.equal(test.speechSynthesis.paused, true);
  test.bridge.resumeSpeech();
  assert.equal(test.speechSynthesis.paused, false);
  test.bridge.setMediaSession("term", "meaning", "album", true, () => {});
  test.bridge.clearMediaSession();
  test.bridge.setPlaybackKeepAlive(true, true);
  test.bridge.setPlaybackKeepAlive(false, false);
}

{
  // PWA install guards: without beforeinstallprompt / navigator.install
  // (e.g. Safari) the state is "unavailable" and prompting is a no-op
  // that reports back instead of throwing.
  const test = createBridge([english]);
  assert.equal(test.bridge.installState(), "unavailable");
  const outcomes = [];
  test.bridge.promptInstall(outcome => outcomes.push(outcome));
  assert.deepEqual(outcomes, ["unavailable"]);
}

{
  // Sound effects: bundled SFX Kit files are fetched once, decoded,
  // and started at each file's sync.at offset with the slider volume
  // mapped so 50% is unity gain. Volume 0 and unknown kinds are silent.
  const started = [];
  const fetched = [];
  class FakeAudioContext {
    constructor() { this.state = "running"; this.currentTime = 0; this.destination = {}; }
    resume() { return Promise.resolve(); }
    decodeAudioData(buffer) { return Promise.resolve({ duration: 1.102, byteLength: buffer.byteLength }); }
    createBufferSource() {
      const source = {
        buffer: null,
        connect(node) { return node; },
        disconnect() {},
        start(when, offset) { started.push({ when, offset, gain: this._gain }); },
      };
      return source;
    }
    createGain() {
      const gain = { gain: { setValueAtTime(value) { gain.value = value; } }, connect(node) { return node; }, disconnect() {} };
      return gain;
    }
  }
  const test = createBridge([english], {
    window: { AudioContext: FakeAudioContext },
    globals: {
      fetch: url => {
        fetched.push(url);
        return Promise.resolve({ ok: true, arrayBuffer: () => Promise.resolve(new ArrayBuffer(8)) });
      },
    },
  });
  test.bridge.playSoundEffect("timeout", 0.5);
  test.bridge.playSoundEffect("correct", 0);
  test.bridge.playSoundEffect("nope", 0.5);
  await new Promise(resolve => setTimeout(resolve, 10));
  assert.equal(started.length, 1, "only the audible known effect plays");
  assert.equal(started[0].offset, 0.139, "playback starts at sync.at so the sync point lands on the event");
  assert.ok(fetched.some(url => url.endsWith("sounds/timeout.wav")), "bundled sound file is fetched");
  assert.equal(fetched.length, 6, "all six bundled sounds preload together");
}

console.log("Browser bridge tests: PASS");
