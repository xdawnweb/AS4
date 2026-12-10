# AS4 Windows build environment (JScript)

This Windows Script Host JScript helper reads Windows environment settings and
locates executable files on `PATH`. It never launches a process or edits the
environment. It is an optional Windows-only host utility; it is not loaded by
the AS4 compiler, language server, or runtime.

Run its smoke test from Command Prompt with:

```bat
cscript //nologo test\smoke.js
```

The public API is available as `AS4WindowsBuildEnvironment` after loading
`src\as4-windows-build-environment.js`.
