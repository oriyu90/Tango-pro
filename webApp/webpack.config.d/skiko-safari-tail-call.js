// Safari 27.2 (WebKit bug 329421 / 333250, Compose CMP-10986) mangles
// float arguments when a strict-mode JS function tail-calls a Wasm export
// through a rest/spread forwarder. Every skiko export wrapper has exactly
// that shape:
//
//   export let name = (...a) => (name = loadedWasm._["name"])(...a);
//
// so on Safari 27.2 the Compose canvas draws with corrupted float
// coordinates and the page stays white. A call inside try/catch is never
// a tail call, so rewriting the wrappers to
//
//   (...a) => { try { return (name = loadedWasm._["name"])(...a); }
//               catch (e) { throw e; } }
//
// avoids the buggy path without changing semantics on other browsers.
// The rewrite runs on the final emitted assets (after minification), so
// the minifier cannot simplify the try/catch away again. Remove this once
// supported Safari versions ship the WebKit fix.
//
// Karma's generated test webpack config has no output block; skip it the
// same way web-path.js does.
if (config.output) {
  const tailCallWrapper =
    /\(\.\.\.([A-Za-z_$][\w$]*)\)\s*=>\s*\(([A-Za-z_$][\w$]*\s*=\s*[^()]+)\)\(\.\.\.\1\)/g;
  config.plugins = config.plugins || [];
  config.plugins.push({
    apply(compiler) {
      const { Compilation, sources } = compiler.webpack;
      compiler.hooks.thisCompilation.tap("SkikoSafariTailCallFix", (compilation) => {
        compilation.hooks.processAssets.tap(
          {
            name: "SkikoSafariTailCallFix",
            stage: Compilation.PROCESS_ASSETS_STAGE_REPORT,
          },
          (assets) => {
            let rewritten = 0;
            for (const [name, source] of Object.entries(assets)) {
              if (!name.endsWith(".js")) continue;
              const original = source.source().toString();
              const fixed = original.replace(
                tailCallWrapper,
                "(...$1) => { try { return ($2)(...$1); } catch (__tangoSafariErr) { throw __tangoSafariErr; } }",
              );
              if (fixed !== original) {
                rewritten += (original.match(tailCallWrapper) || []).length;
                compilation.updateAsset(name, new sources.RawSource(fixed));
              }
            }
            // If skiko changes its wrapper shape this fix silently stops
            // applying and Safari goes white again; fail the build instead
            // so the pattern gets updated deliberately.
            if (rewritten === 0) {
              compilation.errors.push(
                new Error(
                  "SkikoSafariTailCallFix: no skiko tail-call wrappers found in emitted JS; " +
                    "the Safari 27.2 workaround no longer applies. Update the pattern or remove the fix.",
                ),
              );
            }
          },
        );
      });
    },
  });
}
