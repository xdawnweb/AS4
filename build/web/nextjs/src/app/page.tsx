"use client";

import { useState } from "react";

const sample = 'let message = "Hello, AS4";\nprint(message);';

export default function Home() {
  const [source, setSource] = useState(sample);
  const [output, setOutput] = useState("Ready. Connect the ASP.NET Core service to run compiler commands.");
  const [busy, setBusy] = useState(false);

  async function run(tool: "java" | "julia", action: "check" | "run" | "info") {
    setBusy(true);
    setOutput(`Running ${tool} / ${action}…`);
    try {
      const base = process.env.NEXT_PUBLIC_AS4_API_URL || "";
      const response = await fetch(`${base}/api/console/${tool}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ action, source })
      });
      const data = await response.json();
      setOutput(data.output || data.error || JSON.stringify(data, null, 2));
    } catch (e) {
      setOutput(`Backend unavailable. Deploy the ASP.NET Core service and configure NEXT_PUBLIC_AS4_API_URL.\n${String(e)}`);
    } finally { setBusy(false); }
  }

  return <main className="shell">
    <header><div className="brand"><span className="mark">α</span><div><b>Xdawn ActionScript 4</b><small>WEB DEVELOPMENT ENVIRONMENT</small></div></div><span className="status">WEB IDE · PREVIEW</span></header>
    <section className="intro"><p className="eyebrow">XDawn / ACTIONSCRIPT 4.0</p><h1>Build the next generation<br/><em>of interactive software.</em></h1><p className="sub">A browser IDE built with TypeScript, Next.js and F# / ASP.NET Core.</p></section>
    <section className="workspace">
      <div className="editor"><div className="panehead"><span>◈ &nbsp; editor</span><span>hello.as4</span></div><textarea spellCheck={false} value={source} onChange={e=>setSource(e.target.value)} aria-label="AS4 source editor"/></div>
      <div className="terminal"><div className="panehead"><span>⌘ &nbsp; compiler console</span><span>JAVA · JULIA</span></div><pre>{output}</pre></div>
    </section>
    <section className="actions"><div><b>Compiler & analysis</b><small>Run Java compiler and Julia analysis tools through the secured backend.</small></div><div className="buttons"><button disabled={busy} onClick={()=>run("java","check")}>Java · Check</button><button disabled={busy} onClick={()=>run("java","run")}>Java · Run</button><button disabled={busy} onClick={()=>run("julia","info")}>Julia · Console</button></div></section>
    <section className="modules"><div><b>IDE foundation</b><p>Eclipse Theia · TypeScript · AS4 language extension</p></div><div><b>Server layer</b><p>F# · ASP.NET Core · Java compiler · Julia analysis</p></div><div><b>Build targets</b><p>Libraries · Frameworks · SWC · FXPL · SWF</p></div></section>
    <footer>XDawn AS4 · Experimental web build · {new Date().getFullYear()}</footer>
  </main>;
}