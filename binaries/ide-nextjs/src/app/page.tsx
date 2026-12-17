"use client";
import { useEffect, useState } from "react";
const starter = 'package;\n\nlet message: String = "Hello, Xdawn AS4";\ntrace(message);\n';
export default function Home() {
  const [source,setSource]=useState(starter);
  const [name,setName]=useState("Main.as4");
  const [saved,setSaved]=useState(false);
  useEffect(()=>{
    const draft=localStorage.getItem("as4.source");
    const file=localStorage.getItem("as4.filename");
    if(draft!==null) setSource(draft);
    if(file!==null) setName(file);
  },[]);
  function save(){
    localStorage.setItem("as4.source",source);
    localStorage.setItem("as4.filename",name);
    setSaved(true);
  }
  function exportFile(){
    const blob=new Blob([source],{type:"text/plain;charset=utf-8"});
    const url=URL.createObjectURL(blob);
    const a=document.createElement("a");
    a.href=url; a.download=name.endsWith(".as4")?name:name+".as4"; a.click();
    URL.revokeObjectURL(url);
  }
  return <main className="shell">
    <header><div className="brand"><b>α</b> Xdawn ActionScript 4</div><span className="offline">● OFFLINE</span></header>
    <section className="hero"><small>ANDROID EDITION</small><h1>Build anywhere.<br/><em>Even offline.</em></h1><p>TypeScript + Next.js editor hosted locally by Flutter. Drafts remain on this device.</p></section>
    <section className="editor">
      <div className="bar"><input aria-label="File name" value={name} onChange={e=>setName(e.target.value)}/><span>AS4 SOURCE · UTF-8</span></div>
      <textarea aria-label="AS4 source editor" autoCapitalize="off" autoCorrect="off" spellCheck={false} value={source} onChange={e=>{setSource(e.target.value);setSaved(false);}}/>
      <div className="bar foot"><span>{source.split("\n").length} lines</span><span>{saved?"Saved locally":"Unsaved"}</span></div>
    </section>
    <div className="actions"><button onClick={save}>Save locally</button><button className="secondary" onClick={exportFile}>Export .as4</button></div>
    <aside><b>Offline mode</b><p>This static IDE does not contact a server. Compiler invocation is provided by the Java console in the parent Android app; the local editor-to-compiler bridge is a subsequent integration step.</p></aside>
    <footer>XDawn AS4 · Android offline workspace</footer>
  </main>;
}
