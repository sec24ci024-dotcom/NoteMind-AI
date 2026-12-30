import { useState } from "react"
import { BookOpen, Check, Copy, FileText, Menu, Sparkles, X, ArrowUpRight, Library } from "lucide-react"
import { notes } from "./notes"

function LibraryList({ selected, onSelect }) {
  return <nav aria-label="Sample documents" className="p-5">
    <h2 className="mb-5 flex items-center gap-3">Library <small>{notes.length}</small></h2>
    <p className="caption">Sample documents</p>
    {notes.map(note => <button className="doc" key={note.file}
      aria-pressed={note === selected} onClick={() => onSelect(note)}>
      <FileText size={18} color="#bc493a" />{note.file}
      {note === selected && <Check size={17} className="ml-auto text-emerald-700"/>}
    </button>)}
  </nav>
}

function Source({ note, close }) {
  return <aside className="reader">
    <div className="bar"><strong>{note.file}</strong>
      <button aria-label="Close source" onClick={close}><X size={20}/></button>
    </div>
    <article className="paper">
      <div className="caption">Sample excerpt · Page {note.page}</div>
      <h2>{note.title}</h2>
      <p>{note.before}</p>
      <p><mark>{note.quote}</mark></p>
      <p>{note.after}</p>
      {note.code && <div className="diagram"><span>Plan</span>↑<span>StudentPlan</span></div>}
    </article>
  </aside>
}

export default function App() {
  const [note, setNote] = useState(notes[0])
  const [panel, setPanel] = useState(() => window.innerWidth >= 1050 ? "source" : "")
  const [copyLabel, setCopyLabel] = useState("Copy")

  function choose(next) {
    setNote(next)
    setCopyLabel("Copy")
    if (window.innerWidth < 1050) setPanel("")
  }

  async function copyAnswer() {
    try {
      await navigator.clipboard.writeText(note.answer + " (" + note.file + ", p. " + note.page + ")")
      setCopyLabel("Copied")
    } catch {
      setCopyLabel("Select text to copy")
    }
  }

  return <div className="shell" onKeyDown={e => { if (e.key === "Escape") setPanel("") }}>
    <header className="bar">
      <button className="mobile" aria-label="Open library" onClick={() => setPanel("library")}><Menu/></button>
      <h1 className="flex items-center gap-3"><BookOpen size={30}/>NoteMind AI</h1>
      <small className="ml-auto">Preview</small>
      <span className="avatar">B</span>
    </header>
    <div className="workspace">
      <section className={"library " + (panel === "library" ? "open" : "")}>
        <button className="mobile float-right m-5" aria-label="Close library" onClick={() => setPanel("")}><X/></button>
        <LibraryList selected={note} onSelect={choose}/>
      </section>
      <main>
        <div className="bar"><h2>Study room</h2>
          <button className="swap" onClick={() => {
            choose(notes[(notes.indexOf(note) + 1) % notes.length])
          }}>Next example <ArrowUpRight size={16}/></button>
        </div>
        <div className="conversation" key={note.file}>
          <p className="bubble">{note.question}</p>
          <h2 className="flex items-center gap-3"><span className="spark"><Sparkles size={19}/></span>{note.heading}</h2>
          <p className="my-5">{note.answer}</p>
          {note.code && <pre><b>Plan</b> p = <em>new</em> StudentPlan();{"\n"}p.price();  <i>// 800</i></pre>}
          <div className="mt-6 flex items-center justify-between gap-2 flex-wrap">
            <button className="cite" onClick={() => setPanel("source")}>
              <FileText size={17}/>{note.file} · Page {note.page}
            </button>
            <button className="swap" onClick={copyAnswer}><Copy size={15}/>{copyLabel}</button>
          </div>
        </div>
        <div className="tip"><Library size={18}/>Choose a sample document, then open its citation to check the highlighted passage.</div>
      </main>
      {panel === "source" && <Source note={note} close={() => setPanel("")}/>}
    </div>
  </div>
}
