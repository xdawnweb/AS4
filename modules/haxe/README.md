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
