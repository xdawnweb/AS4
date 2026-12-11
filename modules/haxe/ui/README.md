# HaxeUI workbench

The shared workbench controls and Wavefront OBJ parsing are written in
`modules/haxe/src/as4/ui` and `modules/haxe/src/as4/geometry`.
The HTML5 entry point is compiled into the TypeScript/Theia language extension
and sends requests through the extension host, which proxies them to the local
Julia HTTP service. This keeps the browser UI from accessing arbitrary network
hosts directly.

## Web IDE build

Install Haxe 4.3.7+, then install the HaxeUI HTML5 backend:

```sh
haxelib install haxeui-core 1.7.0
haxelib install haxeui-html5 1.7.0
npm run build --prefix ide/theia
```

The Theia build invokes `haxe` to compile
`modules/haxe/ui/web/GeometryWorkbench.hx` into the extension's generated
`media/geometry-workbench.js`.

## Native OpenFL target

The `openfl/project.xml` uses the same shared view source and the OpenFL HaxeUI
backend. Install OpenFL and the HaxeUI OpenFL backend, then run:

```sh
haxelib install openfl
haxelib install lime
haxelib install haxeui-core 1.7.0
haxelib install haxeui-openfl 1.7.0
cd modules/haxe/ui/openfl
haxelib run openfl test neko
```

OpenFL supplies a Haxe implementation of Flash-style APIs and is an
ActionScript-3-oriented compatibility layer; this is not binary compatibility
with Adobe Flash libraries. The native OpenFL target is a scaffold and must be
built/tested per platform before platform support is claimed. In the current
development environment, the generated OpenFL Haxe build exits with `Stack
overflow`; the native target is therefore not verified yet.
