"use strict";
const $ = selector => document.querySelector(selector);
let mode = "login";
const screens = {
  login: ["Welcome back", "Log in to your study room.", "Log in"],
  register: ["Create account", "Choose a username and a password for your private library.", "Create account"],
  reset: ["Reset password", "Use your saved recovery code to set a new password. This signs you out on other devices.", "Reset password"]
};

function screen(next) {
  mode = next;
  const login = mode === "login";
  const [heading, intro, action] = screens[mode];
  document.title = action + " · NoteMind AI";
  $("h1").textContent = heading;
  $("#intro").textContent = intro;
  $("#submit").textContent = action;
  $("#passLabel").textContent = mode === "reset" ? "New password" : "Password";
  $("#forgot").hidden = !login;
  $("#repeat").hidden = $("#length").hidden = login;
  $("#rules").hidden = mode !== "register";
  $("#recovery").hidden = mode !== "reset";
  $("#code").required = mode === "reset";
  $("#confirm").required = !login;
  $("#password").autocomplete = login ? "current-password" : "new-password";
  $("#password").minLength = login ? 1 : 15;
  $("#password").type = "password";
  $("#show").textContent = "Show";
  $("#code").value = $("#password").value = $("#confirm").value = "";
  $("#error").textContent = $("#secret").textContent = "";
  $("#prompt").textContent = login ? "New to NoteMind?" : "";
  $("#switch").textContent = login ? "Create account" : "Back to login";
  $("#saved").hidden = true;
  $("form").hidden = $("#links").hidden = false;
}
$("#switch").onclick = () => screen(mode === "login" ? "register" : "login");
$("#forgot").onclick = () => screen("reset");
$("#show").onclick = () => {
  const visible = $("#password").type === "text";
  $("#password").type = visible ? "password" : "text";
  $("#show").textContent = visible ? "Show" : "Hide";
};
$("#ack").onchange = () => $("#continue").disabled = !$("#ack").checked;
$("#continue").onclick = () => screen("login");
window.addEventListener("pageshow", event => { if (event.persisted) location.reload(); });

$("form").onsubmit = async event => {
  event.preventDefault();
  const username = $("#username").value.trim().toLowerCase();
  const password = $("#password").value;
  const code = $("#code").value.trim();
  const login = mode === "login";
  if (!login && password !== $("#confirm").value) {
    $("#error").textContent = "Passwords do not match.";
    return;
  }
  const controls = document.querySelectorAll("form button,form input,#switch");
  controls.forEach(c => c.disabled = true);
  $("#error").textContent = "";
  try {
    const csrf = await (await fetch("/auth/csrf",{cache:"no-store"})).json();
    const res = await fetch("/auth/" + mode, {
      method:"POST",
      headers:{[csrf.header]:csrf.token, "Content-Type":login ?
          "application/x-www-form-urlencoded" : "application/json"},
      body:login ? new URLSearchParams({username,password}) : JSON.stringify({username,password,code})
    });
    if (res.status === 403) throw Error("Session expired. Please try again.");
    if (login) {
      if (res.status !== 204) throw Error("Login failed. Check your username and password.");
      location.replace("/");
      return;
    }
    const result = await res.json();
    if (!res.ok || !result.code) throw Error(result.message || "Please try again.");
    $("form").hidden = $("#links").hidden = true;
    $("#saved").hidden = false;
    $("#ack").checked = false;
    $("#continue").disabled = true;
    $("h1").textContent = "Save your recovery code";
    $("#intro").textContent = "Keep this in a password manager. It appears only once and replaces any earlier code. Without it, you cannot reset a forgotten password.";
    $("#secret").textContent = result.code;
    $("#password").value = $("#confirm").value = $("#code").value = "";
  } catch (error) {
    $("#error").textContent = error.message;
  } finally {
    controls.forEach(c => c.disabled = false);
  }
};
screen("login");
