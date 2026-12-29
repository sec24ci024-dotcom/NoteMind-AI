"use strict";

const $ = selector => document.querySelector(selector);
const field = $("#question");
const form = $("form");
let busy = false;

// Display filenames, answers and citations as text, never as HTML.
function element(tag, text, className = "") {
  const node = document.createElement(tag);
  node.textContent = text;
  node.className = className;
  return node;
}

async function api(path, options = {}) {
  const response = await sessionFetch("/api/" + path, options);
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    throw new Error(data?.message || "Request failed (HTTP " + response.status + ").");
  }
  if (!data) throw new Error("Expected JSON from Spring Boot.");
  return data;
}

// Prevent duplicate uploads, chat requests and deletion during processing.
function lock(value) {
  busy = value;
  document.querySelectorAll("button:not(#toggle)").forEach(b => b.disabled = value);
  field.readOnly = value;
}

async function loadDocuments() {
  try {
    const docs = await api("documents");
    $("#docs").replaceChildren();
    $("#hint").textContent = docs.length
      ? "Search all your uploaded notes and check the cited pages."
      : "Open the library and upload a text-based PDF to begin.";
    $("#ideas").hidden = !docs.some(doc => doc.fileName === "sample.pdf");
    if (!docs.length) $("#docs").textContent = "No PDFs yet.";
    for (const doc of docs) {
      const row = element("div", "", "doc row");
      const info = element("div", "");
      info.append(element("b", doc.fileName), element("small", doc.totalChunks + " chunks"));
      const remove = element("button", "Delete", "remove");
      remove.setAttribute("aria-label", "Delete " + doc.fileName);
      remove.disabled = busy;
      remove.onclick = () => {
        if (confirm("Delete " + doc.fileName + " and all its stored chunks? This cannot be undone.")) {
          changeLibrary("documents/" + doc.id, { method: "DELETE" }, "Deleting…");
        }
      };
      row.append(info, remove);
      $("#docs").append(row);
    }
  } catch (error) {
    $("#hint").textContent = "Could not load documents. Check Spring Boot and refresh the library.";
    $("#notice").textContent = error.message;
  }
}

async function changeLibrary(path, options, message) {
  if (busy) return;
  lock(true);
  $("#notice").textContent = message;
  try {
    if (path) {
      const result = await api(path, options);
      $("#notice").textContent = result.message;
    }
    await loadDocuments();
  } catch (error) {
    $("#notice").textContent = error.message;
  } finally {
    lock(false);
  }
}

// FormData sends the multipart field expected by PdfController.
function upload(files) {
  if (busy || !files.length) return;
  const file = files[0];
  if (files.length !== 1 || !/\.pdf$/i.test(file.name) ||
      file.size === 0 || file.size > 100 * 1024 * 1024) {
    $("#notice").textContent = "Choose one nonempty PDF up to 100 MB.";
    return;
  }
  const body = new FormData();
  body.append("file", file);
  changeLibrary("pdf/upload", { method: "POST", body }, "Reading PDF and generating embeddings…");
}

$("#upload").onclick = () => $("#file").click();
$("#file").onchange = event => {
  upload(event.target.files);
  event.target.value = "";
};
$("#drop").ondragover = event => {
  event.preventDefault();
  $("#drop").classList.add("active");
};
$("#drop").ondragleave = () => $("#drop").classList.remove("active");
$("#drop").ondrop = event => {
  event.preventDefault();
  $("#drop").classList.remove("active");
  upload(event.dataTransfer.files);
};
$("#toggle").onclick = () => {
  const open = $("#library").classList.toggle("open");
  $("#toggle").setAttribute("aria-expanded", String(open));
};
$("#refresh").onclick = () => changeLibrary(null, {}, "");

function message(author, text, style) {
  const bubble = element("article", "", style);
  bubble.append(element("b", author), element("p", text));
  $("#messages").append(bubble);
  bubble.scrollIntoView({ block: "end" });
  return bubble;
}

form.onsubmit = async event => {
  event.preventDefault();
  const question = field.value.trim();
  if (busy || !question) return;
  lock(true);
  $("#welcome").hidden = true;
  field.value = "";
  message("You", question, "user");
  const reply = message("NoteMind AI", "Checking your notes…", "pending");
  try {
    const data = await api("chat", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ question })
    });
    reply.querySelector("p").textContent = data.answer;
    for (const citation of data.citations || []) {
      const label = citation.fileName + " · Page " + citation.pageNumber;
      reply.append(element("span", label, "source"));
    }
  } catch (error) {
    reply.querySelector("p").textContent = "Could not get an answer. " + error.message;
    field.value = question;
  } finally {
    reply.classList.remove("pending");
    lock(false);
    reply.scrollIntoView({ block: "nearest" });
    field.focus({ preventScroll: true });
  }
};

field.onkeydown = event => {
  if (event.key === "Enter" && !event.shiftKey && !event.isComposing) {
    event.preventDefault();
    form.requestSubmit();
  }
};
document.querySelectorAll("#ideas button").forEach(button => {
  button.onclick = () => {
    field.value = button.textContent;
    field.focus();
  };
});
$("#reset").onclick = () => {
  $("#messages").replaceChildren();
  $("#welcome").hidden = false;
  field.value = "";
  field.focus();
};
changeLibrary(null, {}, "");

async function sessionFetch(url, options = {}) {
  const headers = new Headers(options.headers);
  if (options.method && options.method !== "GET") {
    const csrf = await (await fetch("/auth/csrf", {cache:"no-store"})).json();
    headers.set(csrf.header, csrf.token);
  }
  const response = await fetch(url, {cache:"no-store", ...options, headers});
  if (response.status === 401 || response.status === 403) {
    location.replace("/login.html");
    throw Error("Please log in again.");
  }
  return response;
}
api("me").then(user => $("#account").textContent = user.username)
  .catch(() => $("#account").textContent = "Account unavailable");
$("#logout").onclick = async () => {
  try {
    const result = await sessionFetch("/auth/logout", {method:"POST"});
    if (result.status !== 204) throw Error();
    location.replace("/login.html");
  } catch {
    $("#account").textContent = "Logout failed. Try again.";
  }
};
window.addEventListener("pageshow", event => { if (event.persisted) location.reload(); });
