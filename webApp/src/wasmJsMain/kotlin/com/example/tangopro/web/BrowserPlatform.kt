package com.example.tangopro.web

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(callback) => window.tangoProBridge.acquireDatabaseLock(callback)")
external fun acquireDatabaseLock(callback: (Boolean) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.registerServiceWorker()")
external fun registerServiceWorker()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(callback) => window.tangoProBridge.requestPersistentStorage(callback)")
external fun requestPersistentStorage(callback: (Boolean) -> Unit)

// "state:cached:total:usageMb", state = ready | partial | unavailable.
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(callback) => window.tangoProBridge.offlineStatus(callback)")
external fun offlineStatus(callback: (String) -> Unit)

// PWA install state: "installed", "prompt", "install-api", or
// "unavailable" (Safari: manual Add to Home Screen only).
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.installState()")
external fun pwaInstallState(): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(callback) => window.tangoProBridge.promptInstall(callback)")
external fun promptPwaInstall(callback: (String) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(accept, callback) => window.tangoProBridge.pickTextFile(accept, callback)")
external fun pickTextFile(accept: String, callback: (String, String) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(callback) => window.tangoProBridge.pickStudyArchive(callback)")
external fun pickStudyArchive(callback: (String, String) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(filename, entriesJson) => window.tangoProBridge.createStudyArchive(filename, entriesJson)")
external fun createStudyArchive(filename: String, entriesJson: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(text, callback) => crypto.subtle.digest('SHA-256', new TextEncoder().encode(text)).then(hash => callback(Array.from(new Uint8Array(hash), byte => byte.toString(16).padStart(2, '0')).join(''), '')).catch(error => callback('', String(error?.message || error)))")
private external fun directHashTextAsync(text: String, callback: (String, String) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(filename, text, mime) => window.tangoProBridge.downloadText(filename, text, mime)")
external fun downloadText(filename: String, text: String, mime: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(filename, text, mime) => window.tangoProBridge.shareTextFile(filename, text, mime)")
external fun shareTextFile(filename: String, text: String, mime: String)

// Run directly from the button click so browsers retain the user activation.
// Keep the study tab open and prevent the destination from accessing its opener.
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(url) => { window.open(url, '_blank', 'noopener,noreferrer'); }")
external fun openExternalWebsite(url: String)

@OptIn(ExperimentalWasmJsInterop::class)
// The callback reports "" once speech starts, or a failure status such as
// "no-voice", "unsupported", "not-started", or "error:<name>".
@JsFun("(text, language, volume, callback) => window.tangoProBridge.speak(text, language, volume, callback)")
external fun speak(text: String, language: String, volume: Double, callback: (String) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
// Like speak(), but the callback fires when the utterance finished (""),
// failed ("no-voice", "not-started", "error:<name>", "unsupported"), or
// was cancelled/superseded ("canceled"). Playlists chain on this.
@JsFun("(text, language, volume, callback) => window.tangoProBridge.speakAndWait(text, language, volume, callback)")
external fun speakAndWait(text: String, language: String, volume: Double, callback: (String) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.stopSpeech()")
external fun stopSpeech()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.pauseSpeech()")
external fun pauseSpeech()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.resumeSpeech()")
external fun resumeSpeech()

@OptIn(ExperimentalWasmJsInterop::class)
// Media Session metadata + lock-screen controls. The callback receives
// "play", "pause", "stop", "previoustrack", or "nexttrack".
@JsFun("(title, artist, album, playing, callback) => window.tangoProBridge.setMediaSession(title, artist, album, playing, callback)")
external fun setMediaSession(title: String, artist: String, album: String, playing: Boolean, callback: (String) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.clearMediaSession()")
external fun clearMediaSession()

@OptIn(ExperimentalWasmJsInterop::class)
// sessionActive keeps a silent audio element playing so the OS treats
// the page as playing media; wakeActive holds a screen Wake Lock.
@JsFun("(sessionActive, wakeActive) => window.tangoProBridge.setPlaybackKeepAlive(sessionActive, wakeActive)")
external fun setPlaybackKeepAlive(sessionActive: Boolean, wakeActive: Boolean)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.speechInfo()")
external fun speechInfo(): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(correct, volume) => window.tangoProBridge.playTone(correct, volume)")
external fun playTone(correct: Boolean, volume: Double)

@OptIn(ExperimentalWasmJsInterop::class)
// kind: correct | wrong | timeout | tick | complete | tap
// (SFX Kit sounds bundled under sounds/, CC0; see sounds/README.md)
@JsFun("(kind, volume) => window.tangoProBridge.playSoundEffect(kind, volume)")
external fun playSoundEffect(kind: String, volume: Double)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.preloadSoundEffects()")
external fun preloadSoundEffects()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(key) => window.tangoProBridge.getSetting(key)")
external fun getSetting(key: String): String?

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(key, value) => window.tangoProBridge.setSetting(key, value)")
external fun setSetting(key: String, value: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.browserLanguages()")
external fun browserLanguages(): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(epochMillis, locale) => window.tangoProBridge.formatDateTime(epochMillis, locale)")
external fun formatDateTime(epochMillis: Double, locale: String): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.prefersDarkTheme()")
external fun prefersDarkTheme(): Boolean

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(callback) => window.tangoProBridge.onSystemThemeChange(callback)")
external fun onSystemThemeChange(callback: (Boolean) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(dark) => window.tangoProBridge.applyTheme(dark)")
external fun applyTheme(dark: Boolean)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.tangoProBridge.removeLoading()")
external fun removeLoading()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(fileName, callback) => window.tangoProBridge.loadBundledText(fileName, callback)")
external fun loadBundledText(fileName: String, callback: (String, String) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => Date.now()")
external fun epochMillis(): Double

suspend fun fetchBundledCsv(fileName: String): String = suspendCoroutine { continuation ->
    loadBundledText(fileName) { text, error ->
        if (error.isBlank()) continuation.resume(text)
        else continuation.resumeWithException(WebError("bundled-load-failed", error))
    }
}

suspend fun sha256(text: String): String = suspendCoroutine { continuation ->
    directHashTextAsync(text) { hash, error ->
        if (error.isBlank()) continuation.resume(hash)
        else continuation.resumeWithException(WebError("sha256-failed", error))
    }
}
