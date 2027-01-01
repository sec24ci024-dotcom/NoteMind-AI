// No browser storage. The browser handles Spring's session cookie.
async function request(url, options) {
  try {
    const res = await fetch(url, {
      cache: "no-store", credentials: "same-origin", redirect: "error", ...options,
    })
    if (res.status >= 500) throw Error()
    return res
  } catch {
    throw Error("Cannot reach NoteMind. Check Spring Boot on port 8081 and retry.")
  }
}

export async function currentUser() {
  const res = await request("/api/me")
  if (res.status === 401) return null
  if (!res.ok) throw Error("Unable to check your session.")
  const data = await res.json()
  if (!data.username) throw Error("Missing account name.")
  return data.username
}

export async function submitAccount(action, values = {}) {
  // Login and logout can rotate the token. Ask for a fresh one before every change.
  const token = await request("/auth/csrf")
  if (!token.ok) throw Error("Cannot verify the request. Refresh this page.")
  const { header, token: value } = await token.json()
  if (!header || !value) throw Error("Missing request token. Refresh this page.")
  const form = action === "login" || action === "logout"
  const res = await request("/auth/" + action, {
    method: "POST",
    headers: {
      [header]: value,
      "Content-Type": form ? "application/x-www-form-urlencoded" : "application/json",
    },
    body: form ? new URLSearchParams(values) : JSON.stringify(values),
  })
  if (res.status === 403) throw Error("Session expired. Refresh and try again.")
  if (res.status === 401) throw Error("Check your username and password.")
  if (form && res.status === 204) return
  if (res.status === 400) {
    const data = await res.json()
    throw Error(data.message || "Check your details and try again.")
  }
  if (form || !res.ok) throw Error("Request failed. Please try again.")
  const data = await res.json()
  if (!data.code) throw Error("Recovery code missing. Check your account before retrying.")
  return data.code
}
