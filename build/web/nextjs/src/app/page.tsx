"use client";

import { useState } from "react";

const sample = 'let message = "Hello, AS4";\nprint(message);';
const apiBase = process.env.NEXT_PUBLIC_AS4_API_URL || "https://xdawnweb.github.io/api";
const theiaUrl = process.env.NEXT_PUBLIC_AS4_THEIA_URL;

type ConsoleTool = "java" | "julia";

export default function Home() {
  const [source, setSource] = useState(sample);
  const [output, setOutput] = useState("AS4 web environment ready. Choose a console command.");
  const [activeTool, setActiveTool] = useState<ConsoleTool>("java");
  const [busy, setBusy] = useState(false);
  const [analysis, setAnalysis] = useState("Julia geometry analysis is ready.");

  async function run(tool: ConsoleTool, action: "check" | "run" | "info") {
    setActiveTool(tool);
    setBusy(true);
    setOutput(`$ ${tool} ${action}\nConnecting to F# / ASP.NET Core…`);
    try {
      const response = await fetch(`${apiBase}/console/${tool}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ action, source })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || data.title || `HTTP ${response.status}`);
      setOutput(data.output || JSON.stringify(data, null, 2));
    } catch (error) {
      setOutput(`Backend connection failed. Make sure the F# / ASP.NET Core host is running at this deployment's /api endpoint.\n\n${String(error)}`);
    } finally {
      setBusy(false);
    }
  }

  async function runJuliaAnalysis() {
    setBusy(true);
    setAnalysis("Sending sample triangle mesh to Julia…");
    try {
      const response = await fetch(`${apiBase}/analysis/mesh`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          vertices: [[0, 0, 0], [1, 0, 0], [0, 1, 0]],
          faces: [[1, 2, 3]]
        })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || data.title || `HTTP ${response.status}`);
      setAnalysis(JSON.stringify(data, null, 2));
    } catch (error) {
      setAnalysis(`Julia analysis service unavailable. Start modules/julia/bin/as4-julia-service.jl on the backend host.\n\n${String(error)}`);
    } finally {
      setBusy(false);
    }
  }
  return <main className="shell">
    <header>
      <div className="brand"><span className="mark">α</span><div><b>Xdawn ActionScript 4</b><small>WEB DEVELOPMENT ENVIRONMENT</small></div></div>
      <span className="status">NEXT.JS · F# · ASP.NET CORE</span>
    </header>

    <section className="intro">
      <p className="eyebrow">XDawn / ACTIONSCRIPT 4.0</p>
      <h1>One workspace.<br/><em>Two integrated layers.</em></h1>
      <p className="sub">TypeScript and Next.js power the browser IDE; F# and ASP.NET Core connect the editor to the Java compiler and Julia analysis service.</p>
    </section>

    {theiaUrl ? <section className="theia">
      <div className="panehead"><span>◈ &nbsp; AS4 full workbench · Eclipse Theia</span><a href={theiaUrl} target="_blank" rel="noreferrer">Open separately ↗</a></div>
      <iframe title="Xdawn AS4 Theia browser IDE" src={theiaUrl} />
    </section> : <section className="theia-placeholder">
      <div><b>Eclipse Theia browser workbench</b><p>The repository's TypeScript IDE, AS4 language extension and F# workspace tools are built in the same web pipeline. Configure <code>NEXT_PUBLIC_AS4_THEIA_URL</code> to embed the running Theia server here.</p></div>
      <span className="status">THEIA BUILD TARGET</span>
    </section>}

    <section className="workspace">
      <div className="editor">
        <div className="panehead"><span>◈ &nbsp; AS4 source editor</span><span>hello.as4</span></div>
        <textarea spellCheck={false} value={source} onChange={event => setSource(event.target.value)} aria-label="AS4 source editor"/>
      </div>
      <div className="terminal">
        <div className="panehead"><span>⌘ &nbsp; {activeTool.toUpperCase()} console</span><span>{busy ? "RUNNING…" : "READY"}</span></div>
        <pre>{output}</pre>
      </div>
    </section>

    <section className="analysis">
      <div className="panehead"><span>∑ &nbsp; Julia analysis console</span><span>NUMERICAL / GEOMETRY SERVICE</span></div>
      <div className="analysis-body">
        <p>Run a real mesh-analysis request through F# / ASP.NET Core to the Julia service. Julia is used for numerical and geometry analysis, not as an AS4 source compiler.</p>
        <button disabled={busy} onClick={runJuliaAnalysis}>Analyze sample triangle</button>
        <pre>{analysis}</pre>
      </div>
    </section>

    <section className="actions">
      <div><b>Compiler and analysis consoles</b><small>Commands are sent to the F# API; the backend invokes the existing host-language tools.</small></div>
      <div className="buttons">
        <button disabled={busy} onClick={() => run("java", "check")}>Java · Check</button>
        <button disabled={busy} onClick={() => run("java", "run")}>Java · Run</button>
        <button disabled={busy} onClick={() => run("java", "info")}>Java · Help</button>
        <button disabled={busy} onClick={() => run("julia", "info")}>Julia · Service status</button>
      </div>
    </section>

    <section className="modules">
      <div><b>Browser IDE</b><p>Next.js · TypeScript · Eclipse Theia · AS4 language extension</p></div>
      <div><b>Integrated backend</b><p>F# · ASP.NET Core · Java AS4 compiler · Julia numerical service</p></div>
      <div><b>Build targets</b><p>All repository libraries and frameworks · SWF · SWC · FXPL</p></div>
    </section>
    <footer>XDawn AS4 · Web build · {new Date().getFullYear()}</footer>
  </main>;
}
