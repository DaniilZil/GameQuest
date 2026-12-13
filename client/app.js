"use strict";

const element = id => document.getElementById(id);
const api = location.port === "5500" ? "http://localhost:8080/api" : "/api";
const dialog = element("editor");
const authForm = element("auth-form");
const attemptForm = element("attempt-form");
const questForm = element("quest-form");
const confirmForm = element("confirm-form");
let session = JSON.parse(sessionStorage.getItem("session"));
let quests = [];
let selectedQuest;
let selectedAttempt;
let signingUp;
let onConfirm;
let refreshSequence = 0;

function notify(message, failure = false) {
  const target = element(dialog.open && failure ? "error" : "notice");
  target.hidden = !message;
  target.classList.toggle("failure", failure);
  target.textContent = message;
}

function setSession(value) {
  session = value;
  if (session) sessionStorage.setItem("session", JSON.stringify(session));
  else sessionStorage.removeItem("session");
  element("login").hidden = element("signup").hidden = Boolean(session);
  element("logout").hidden = element("refresh").hidden = !session;
  element("new-quest").hidden = session?.account.role !== "ADMIN";
  element("identity").textContent = session ? session.account.username : "";
  element("history").replaceChildren();
  renderBoard(quests);
}

async function request(path, method = "GET", body) {
  const headers = {};
  if (body) headers["Content-Type"] = "application/json";
  if (session) headers.Authorization = "Bearer " + session.token;
  let response;
  try {
    response = await fetch(api + path, {method, headers, body: JSON.stringify(body)});
  } catch {
    throw new Error("Cannot reach the API. Check that the server is running on port 8080.");
  }
  if (response.status === 204) return;
  const result = await response.json();
  if (!response.ok) {
    if (response.status === 401 && session) {
      dialog.close();
      setSession(null);
      showGuest();
    }
    const details = result.fieldErrors?.map(field => field.field + ": " + field.message).join("; ");
    throw new Error(response.status + " · " + result.message + (details ? " — " + details : ""));
  }
  return result;
}

function showDialog(content, title, hint = "") {
  for (const panel of dialog.querySelectorAll("form, #quest-history")) panel.hidden = panel !== content;
  element("dialog-title").textContent = title;
  element("hint").textContent = hint;
  element("error").hidden = true;
  if (!dialog.open) dialog.showModal();
  content.querySelector("input")?.focus();
}

function showAuth(signup = false, quest = null) {
  signingUp = signup;
  selectedQuest = quest;
  authForm.reset();
  authForm.elements.password.autocomplete = signup ? "new-password" : "current-password";
  const title = signup ? "Sign up" : "Log in";
  authForm.querySelector("button").textContent = title;
  showDialog(authForm, title, quest ? "Log in to record a score for " + quest.title + "." : "");
}

function showAttempt(quest, attempt = null) {
  if (!session) return showAuth(false, quest);
  selectedQuest = quest;
  selectedAttempt = attempt;
  attemptForm.elements.score.value = attempt?.score ?? "";
  attemptForm.elements.completed.checked = attempt?.completed ?? false;
  showDialog(attemptForm, attempt ? "Edit attempt" : "Add attempt",
    quest.title + " · Passing score " + quest.passingScore + "/100");
}

function showQuest(quest = null) {
  selectedQuest = quest;
  questForm.reset();
  if (quest) {
    for (const field of ["title", "difficulty", "passingScore", "rewardPoints"]) {
      questForm.elements[field].value = quest[field];
    }
  }
  showDialog(questForm, quest ? "Edit quest" : "New quest");
}

function confirmDeletion(label, path) {
  onConfirm = () => request(path, "DELETE");
  showDialog(confirmForm, "Delete " + label + "?", "This action cannot be undone.");
}

function messageBox(text) {
  const p = document.createElement("p");
  p.className = "empty";
  p.textContent = text;
  return p;
}

function renderBoard(list) {
  const board = element("board");
  board.replaceChildren();
  if (!list.length) board.append(messageBox("No quests match this selection."));
  for (const quest of list) {
    const card = element("quest-card").content.cloneNode(true);
    card.querySelector("h3").textContent = quest.title;
    const badge = card.querySelector(".difficulty");
    badge.classList.add(quest.difficulty);
    badge.textContent = quest.difficulty;
    card.querySelector(".pass").textContent = quest.passingScore + "/100";
    card.querySelector(".points").textContent = quest.rewardPoints;
    card.querySelector(".record").onclick = () => showAttempt(quest);
    card.querySelector(".view").onclick = async () => {
      try {
        const attempts = await request("/quests/" + quest.id + "/attempts");
        const panel = element("quest-history");
        renderAttempts(panel, attempts, true);
        showDialog(panel, quest.title, "All players · " + attempts.length + " attempts");
      } catch (error) { notify(error.message, true); }
    };
    if (session?.account.role === "ADMIN") {
      card.querySelector(".admin").hidden = false;
      card.querySelector(".edit").onclick = () => showQuest(quest);
      card.querySelector(".delete").onclick = () => confirmDeletion(quest.title, "/quests/" + quest.id);
    }
    board.append(card);
  }
}

function actionButton(label, handler) {
  const button = document.createElement("button");
  button.textContent = label;
  button.onclick = handler;
  if (label === "Delete") button.className = "danger";
  return button;
}

function renderAttempts(target, attempts, byQuest = false) {
  if (!attempts.length) {
    target.replaceChildren(messageBox(byQuest ? "No attempts yet." : "Choose a quest to record your first attempt."));
    return;
  }
  const wrapper = document.createElement("div");
  wrapper.className = "table-wrap";
  const table = document.createElement("table");
  const heading = table.createTHead().insertRow();
  for (const title of [byQuest ? "Player" : "Quest", "Score", "Status", "Recorded", ""]) {
    const th = document.createElement("th");
    th.textContent = title;
    heading.append(th);
  }
  const body = table.createTBody();
  attempts.sort((a, b) => b.createdAt.localeCompare(a.createdAt) || b.id - a.id);
  for (const attempt of attempts) {
    const row = body.insertRow();
    const quest = quests.find(q => q.id === attempt.questId);
    row.insertCell().textContent = byQuest ? attempt.ownerUsername : quest?.title ?? "Quest #" + attempt.questId;
    row.insertCell().textContent = attempt.score + "/100";
    const tag = document.createElement("span");
    tag.textContent = attempt.completed ? "Completed" : "Incomplete";
    tag.className = attempt.completed ? "status complete" : "muted";
    row.insertCell().append(tag);
    row.insertCell().textContent = attempt.createdAt.slice(0, 16).replace("T", " ");
    const actions = row.insertCell();
    const path = "/attempts/" + attempt.id;
    const owner = session?.account.id === attempt.ownerId;
    if (owner) {
      actions.append(actionButton("Edit", async () => {
        try {
          const current = await request(path);
          showAttempt(quest ?? await request("/quests/" + current.questId), current);
        } catch (error) { notify(error.message, true); }
      }));
    }
    if (owner || session?.account.role === "ADMIN") {
      actions.append(actionButton("Delete", () => confirmDeletion("attempt #" + attempt.id, path)));
    }
  }
  wrapper.append(table);
  target.replaceChildren(wrapper);
}

function showGuest() {
  element("history").replaceChildren(messageBox("Log in to see your scores and record attempts."));
}

async function refresh() {
  const sequence = ++refreshSequence;
  const filter = element("filter").value;
  try {
    const [all, filtered, mine] = await Promise.all([
      request("/quests"),
      filter ? request("/quests?difficulty=" + filter) : null,
      session ? request("/attempts/mine") : null
    ]);
    if (sequence !== refreshSequence) return;
    quests = all;
    renderBoard(filtered ?? quests);
    if (mine && session) renderAttempts(element("history"), mine);
    else showGuest();
  } catch (error) {
    if (sequence === refreshSequence) notify(error.message, true);
  }
}

function onSubmit(form, save) {
  form.onsubmit = async event => {
    event.preventDefault();
    const button = form.querySelector("button");
    if (button.disabled) return;
    button.disabled = true;
    element("error").hidden = true;
    element("close").disabled = true;
    try {
      const message = await save(form.elements);
      dialog.close();
      notify(message);
      await refresh();
      if (form === authForm && selectedQuest && session) showAttempt(selectedQuest);
    } catch (error) {
      notify(error.message, true);
    } finally {
      button.disabled = false;
      element("close").disabled = false;
    }
  };
}

onSubmit(authForm, async fields => {
  const credentials = {username: fields.username.value.trim(), password: fields.password.value};
  if (signingUp) await request("/auth/signup", "POST", credentials);
  setSession(await request("/auth/login", "POST", credentials));
  authForm.reset();
  return "";
});

onSubmit(attemptForm, async fields => {
  const path = selectedAttempt ? "/attempts/" + selectedAttempt.id : "/quests/" + selectedQuest.id + "/attempts";
  const result = await request(path, selectedAttempt ? "PUT" : "POST",
    {score: fields.score.valueAsNumber, completed: fields.completed.checked});
  return selectedQuest.title + " · " + result.score + "/100 · Attempt saved";
});

onSubmit(questForm, async fields => {
  const path = selectedQuest ? "/quests/" + selectedQuest.id : "/quests";
  const result = await request(path, selectedQuest ? "PUT" : "POST", {
    title: fields.title.value.trim(), difficulty: fields.difficulty.value,
    passingScore: fields.passingScore.valueAsNumber, rewardPoints: fields.rewardPoints.valueAsNumber
  });
  element("filter").value = "";
  return result.title + " saved";
});

onSubmit(confirmForm, async () => {
  await onConfirm();
  return "Deleted successfully.";
});

element("login").onclick = () => showAuth();
element("signup").onclick = () => showAuth(true);
element("logout").onclick = () => {
  setSession(null);
  notify("");
  refresh();
};
element("new-quest").onclick = () => showQuest();
element("filter").onchange = element("refresh").onclick = () => {
  notify("");
  refresh();
};
element("close").onclick = () => dialog.close();
dialog.oncancel = event => {
  if (element("close").disabled) event.preventDefault();
};
setSession(session);
refresh();
