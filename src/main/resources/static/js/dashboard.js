function accountVpa(a) { return a.vpa ?? a.virtualPaymentAddress ?? ""; }
function accountName(a) { return a.holderName ?? a.name ?? accountVpa(a); }
function accountBalance(a) { return a.balance ?? "0.00"; }
async function loadAccounts() {
  const data = await API.get("/api/accounts");
  accountCache = Array.isArray(data) ? data : (data?.content || data?.accounts || []);
  $("statAccounts").textContent = accountCache.length;
  $("accountRows").innerHTML = accountCache.length ? accountCache.map(a => `<tr><td>${escapeHtml(accountName(a))}</td><td>${escapeHtml(accountVpa(a))}</td><td>₹${escapeHtml(accountBalance(a))}</td><td>${statusBadge(a.active === false ? "INACTIVE" : "ACTIVE")}</td></tr>`).join("") : '<tr><td colspan="4" class="empty">No accounts registered.</td></tr>';
  const options = accountCache.map(a => `<option value="${escapeHtml(accountVpa(a))}">${escapeHtml(accountVpa(a))}</option>`).join("");
  $("senderVpa").innerHTML = '<option value="">Select sender</option>' + options;
  $("receiverVpa").innerHTML = '<option value="">Select receiver</option>' + options;
  $("packetSender").value ||= accountVpa(accountCache[0] || {});
  $("packetReceiver").value ||= accountVpa(accountCache[1] || {});
}
async function loadDevices() {
  const data = await API.get("/api/mesh/devices");
  deviceCache = Array.isArray(data) ? data : (data?.content || data?.devices || []);
  const online = deviceCache.filter(d => d.online === true).length;
  const copies = deviceCache.reduce((sum,d) => sum + Number(d.packetCount || 0), 0);
  $("statDevices").textContent = deviceCache.length;
  $("statOnline").textContent = online;
  $("statCopies").textContent = copies;
  const opts = deviceCache.map(d => `<option value="${escapeHtml(d.deviceCode)}">${escapeHtml(d.deviceCode)}${d.online ? " · online" : " · offline"}</option>`).join("");
  ["paymentDevice","packetDevice","gossipSource","gossipTarget"].forEach(id => {
    const el = $(id); const previous = el.value;
    el.innerHTML = '<option value="">Select device</option>' + opts;
    if ([...el.options].some(o => o.value === previous)) el.value = previous;
  });
  const list = deviceCache.length ? deviceCache.map(d => deviceRow(d, false)).join("") : '<div class="empty">No devices registered.</div>';
  $("overviewDevices").innerHTML = deviceCache.slice(0,5).map(d => deviceRow(d, false)).join("") || '<div class="empty">No devices registered.</div>';
  $("deviceManagementList").innerHTML = deviceCache.map(d => deviceRow(d, true)).join("") || '<div class="empty">No devices registered.</div>';
  renderMeshVisual("topology");
  renderMeshVisual("overviewMeshTopology");
}
function deviceRow(d, controls) {
  return `<div class="device-row"><div class="device-main"><strong>${escapeHtml(d.deviceName || d.deviceCode)}</strong><small>${escapeHtml(d.deviceCode)} · ${d.bridge ? "Bridge" : "Standard device"} · ${Number(d.packetCount || 0)} packets</small></div><div class="device-meta">${statusBadge(d.online ? "ONLINE" : "OFFLINE")}${controls ? `<button class="btn secondary small" data-device-toggle="${escapeHtml(d.deviceCode)}" data-online="${!d.online}">${d.online ? "Set offline" : "Set online"}</button>` : ""}</div></div>`;
}
async function refreshDashboard() {
  try {
    await Promise.all([loadAccounts(), loadDevices()]);
    setConnection(true, "GET /api/accounts · GET /api/mesh/devices");
    logActivity("Dashboard data refreshed from accounts and devices APIs.", "success");
  } catch (err) {
    setConnection(false, err.message);
    showToast(err.message, true);
    logActivity(`Dashboard refresh failed: ${err.message}`, "error");
  }
}
