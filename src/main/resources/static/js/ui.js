function $(id) { return document.getElementById(id); }
function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, ch => ({ "&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;" }[ch]));
}
function showToast(message, error = false) {
  const el = $("toast"); el.textContent = message; el.className = `toast show${error ? " error" : ""}`;
  clearTimeout(showToast.timer); showToast.timer = setTimeout(() => el.className = "toast", 3200);
}
function setConnection(ok, detail = "") {
  $("connectionLabel").textContent = ok ? "Connected" : "Unavailable";
  $("connectionLabel").style.color = ok ? "var(--green)" : "var(--red)";
  $("connectionDot").className = `dot ${ok ? "online" : "offline"}`;
  $("connectionDetail").textContent = detail || (ok ? "API responding on localhost:8083" : "Could not reach backend");
}
function logActivity(message, type = "info") {
  const item = { time: new Date(), message, type };
  activityItems.unshift(item); activityItems = activityItems.slice(0, 100);
  renderActivity();
}
function renderActivity() {
  const html = activityItems.length ? activityItems.map(x => `<div class="activity-item"><span class="activity-time">${x.time.toLocaleTimeString()}</span><span class="activity-message ${x.type}">${escapeHtml(x.message)}</span></div>`).join("") : '<div class="empty">No activity yet.</div>';
  $("activityStream").innerHTML = html;
  $("recentActivity").innerHTML = activityItems.slice(0, 4).map(x => `<div class="activity-item"><span class="activity-time">${x.time.toLocaleTimeString()}</span><span class="activity-message ${x.type}">${escapeHtml(x.message)}</span></div>`).join("") || '<div class="empty">No activity yet.</div>';
}
function statusBadge(value) {
  const text = String(value ?? "UNKNOWN").toUpperCase();
  const cls = ["SETTLED","ACTIVE","ONLINE","TRUE"].includes(text) ? "" : ["PENDING"].includes(text) ? "pending" : ["FAILED","REJECTED","OFFLINE","FALSE"].includes(text) ? "offline" : "";
  return `<span class="status ${cls}">${escapeHtml(text)}</span>`;
}
let activityItems = [];
let accountCache = [];
let deviceCache = [];
let paymentSession = [];
