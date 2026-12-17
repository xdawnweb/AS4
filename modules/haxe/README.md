# Haxe libraries

The Haxe modules provide:

- `as4.animation.Tween` and `Easing` for finite, clamped animation interpolation.
- `as4.game.FixedStepGameLoop` for deterministic fixed-step updates with a
  bounded catch-up budget.
- `as4.geometry` for finite 3D vectors, validated triangle meshes, a
  position-only Wavefront OBJ reader, and an ASCII PLY writer. OBJ polygons
  with three or more vertices are triangulated as a fan; positive and
  relative negative vertex indices are supported.

Run its executable tests from the repository root with Haxe 4.3.7 or newer:

```sh
haxe -cp modules/haxe/src -cp modules/haxe/test -main TestMain --interp
```

The game-loop and tween libraries are foundational APIs, not a renderer,
complete game engine, editor, or animation timeline. No graphics backend or
GPU support is claimed.

The shared HaxeUI geometry workbench is in [`ui/README.md`](ui/README.md). It
is compiled into the TypeScript/Theia extension and calls the Julia service
through the extension host for mesh analysis and ASCII STL conversion. The
OpenFL project is an optional desktop compatibility scaffold; it does not
provide complete AS3 binary or library compatibility.

## Haxe-native SWC and FXPL package engine

The package engine under `src/as4/packaging/` implements archive I/O, source indexing, manifest validation, package creation, listing, extraction, source replacement, and source removal. SWC packages use ZIP. New FXPL v2 packages use a 7z container with LZMA2 compression. FXPL v1 7z/LZMA2 and transitional ZIP FXPL archives remain readable. FXPL creation and editing require the 7-Zip command-line tool; set `AS4_7Z_BIN` if its executable is not named `7z`.

Run `haxe -cp modules/haxe/src --run as4.packaging.PackageManagerMain list path/to/library.swc` from the repository root. Supported operations include `create-swc`, `create-fxpl`, `list`, `validate`, `extract`, `put`, and `remove`.


## Haxe's architectural ownership

Haxe remains responsible for cross-platform libraries, animation, games,
graphics/geometry and its defined SWF/AVM2 backend work. The SWC and FXPL
archive formats are Haxe-owned subsystems: archive I/O, package validation,
listing, extraction and source-entry mutation stay in Haxe. This does not
move the AS4 compiler front end, semantic analysis, Java language server or
authoritative runtime out of Java. HaxeUI is used for reusable embedded
workbench views, while TypeScript continues to own Theia and IDE integration.
