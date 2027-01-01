import { useEffect, useState } from "react"
import { BookOpen, Eye, EyeOff, ArrowRight, Sparkles, LogOut } from "lucide-react"
import { currentUser, submitAccount } from "./session"

const copy = {
  login: ["Welcome back", "Sign in to your study room.", "Sign in"],
  register: ["Create account", "Choose a username for your library.", "Create account"],
  reset: ["Reset password", "Use the recovery code you saved when you joined.", "Reset password"],
}

export default function AccountGate({ children }) {
  const [checking, setChecking] = useState(true)
  const [user, setUser] = useState(null)
  const [mode, setMode] = useState("login")
  const [name, setName] = useState("")
  const [secret, setSecret] = useState("")
  const [visible, setVisible] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState("")
  const [title, intro, action] = copy[mode]
  const login = mode === "login"

  useEffect(() => {
    let active = true
    currentUser().then(value => { if (active) setUser(value) })
      .catch(e => { if (active) setError(e.message) })
      .finally(() => { if (active) setChecking(false) })
    return () => { active = false }
  }, [])

  function switchTo(next) {
    setError("")
    setSecret("")
    setVisible(false)
    setMode(next)
  }

  async function submit(event) {
    event.preventDefault()
    if (busy) return
    const fields = new FormData(event.currentTarget)
    const password = fields.get("password")
    if (!login && password !== fields.get("confirm")) {
      setError("Passwords do not match.")
      return
    }
    const values = { username: name.trim().toLowerCase(), password }
    if (mode === "reset") values.code = fields.get("code").trim()
    setError("")
    setBusy(true)
    try {
      const code = await submitAccount(mode, values)
      if (login) {
        const username = await currentUser()
        if (!username) throw Error("Session unavailable. Check that cookies are enabled.")
        setUser(username)
      } else {
        setSecret(code)
      }
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  async function logout() {
    setBusy(true)
    setError("")
    try {
      await submitAccount("logout")
      setUser(null)
      setName("")
      switchTo("login")
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  if (checking) return <p role="status" className="p-8">Checking your session…</p>
  if (user) return <div className="signed">
    <div className="session-bar">
      <span>{user}</span>
      <span role="alert">{error}</span>
      <button onClick={logout} disabled={busy}><LogOut size={15}/>Sign out</button>
    </div>
    {children}
  </div>

  return <div className="gate">
    <aside className="brand">
      <h1><BookOpen size={30}/>NoteMind AI</h1>
      <div className="story">
        <div className="art" aria-hidden="true"><Sparkles/><BookOpen strokeWidth={1.15}/></div>
        <h2>Find the page<br/>behind the answer.</h2>
        <p>Ask a question and follow the citation back to your notes.</p>
      </div>
    </aside>
    <section className="entry">
      {secret ? <form onSubmit={e => { e.preventDefault(); switchTo("login") }}>
        <h2>Save your recovery code</h2>
        <p>Store it in a password manager now. This code appears once and replaces any previous code. You need it to reset a forgotten password.</p>
        <code>{secret}</code>
        <label className="ack"><input required type="checkbox"/> I saved my code privately.</label>
        <button className="primary">Continue to sign in</button>
      </form> :
      <form key={mode} onSubmit={submit} method="post">
        <h2>{title}</h2><p>{intro}</p>
        <fieldset disabled={busy}>
          <label>Username<input required name="username" autoComplete="username"
            value={name} onChange={e => setName(e.target.value)}
            pattern="[a-zA-Z0-9_]{3,32}" maxLength={32} title="3–32 letters, numbers or underscores"/></label>
          {mode === "register" && <p>3–32 letters, numbers or underscores</p>}
          {mode === "reset" && <label>Recovery code<input required type="password" name="code" autoComplete="off"/></label>}
          <label>{mode === "reset" ? "New password" : "Password"}
            <span className="password-box">
              <input required name="password" type={visible ? "text" : "password"}
                minLength={login ? 1 : 15} maxLength={128} autoComplete={login ? "current-password" : "new-password"}/>
              <button type="button" aria-label={visible ? "Hide password" : "Show password"} onClick={() => setVisible(!visible)}>
                {visible ? <EyeOff size={18}/> : <Eye size={18}/>}
              </button>
            </span>
          </label>
          {login ? <button type="button" className="forgot" onClick={() => switchTo("reset")}>Forgot password?</button> :
            <><p>Use 15–128 characters.</p>
            <label>Confirm password<input type="password" name="confirm" required autoComplete="new-password" maxLength={128}/></label></>}
          <div role="alert">{error}</div>
          <button className="primary" type="submit">{busy ? "Please wait…" : action}<ArrowRight size={17}/></button>
          <div className="switch">{login && "New to NoteMind? "}
            <button type="button" onClick={() => switchTo(login ? "register" : "login")}>{login ? "Create account" : "Back to sign in"}</button>
          </div>
        </fieldset>
      </form>}
    </section>
  </div>
}
