$("deviceForm").addEventListener("submit", async event => {
  event.preventDefault();
  const payload = { deviceCode: $("deviceCode").value.trim(), deviceName: $("deviceName").value.trim(), bridge: $("deviceBridge").checked };
  try {
    await API.post("/api/mesh/devices", payload);
    logActivity(`Device registered: ${payload.deviceCode}.`, "success"); showToast("Device registered.");
    $("deviceForm").reset(); await loadDevices();
  } catch (err) { logActivity(`Device registration failed: ${err.message}`, "error"); showToast(err.message, true); }
});
document.addEventListener("click", async event => {
  const button = event.target.closest("[data-device-toggle]");
  if (!button) return;
  const code = button.dataset.deviceToggle;
  const online = button.dataset.online === "true";
  button.disabled = true;
  try {
    await API.put(`/api/mesh/devices/${encodeURIComponent(code)}/status`, { online });
    logActivity(`Device ${code} marked ${online ? "online" : "offline"}.`, "success"); showToast("Device status updated.");
    await loadDevices();
  } catch (err) { logActivity(`Device status update failed: ${err.message}`, "error"); showToast(err.message, true); button.disabled = false; }
});
$("reloadDevices").addEventListener("click", async () => { try { await loadDevices(); showToast("Devices refreshed."); } catch(e) { showToast(e.message,true); } });
