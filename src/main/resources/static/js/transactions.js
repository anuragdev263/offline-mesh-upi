function renderTransactions() {
  const rows = paymentSession.map(tx => {
    const ref = transactionReference(tx);
    const sender = tx.sender?.vpa || tx.senderVpa || "—";
    const receiver = tx.receiver?.vpa || tx.receiverVpa || "—";
    const created = tx.createdAt ? new Date(tx.createdAt).toLocaleString() : "This session";
    return `<tr><td title="${escapeHtml(ref)}">${escapeHtml(String(ref).slice(0,16) || "—")}</td><td>${escapeHtml(sender)}</td><td>${escapeHtml(receiver)}</td><td>₹${escapeHtml(tx.amount)}</td><td>${statusBadge(tx.status || "PENDING")}</td><td>${escapeHtml(created)}</td><td>${ref ? `<button class="btn secondary small" data-settle-reference="${escapeHtml(ref)}">Settle</button>` : "—"}</td></tr>`;
  }).join("");
  $("transactionRows").innerHTML = rows || '<tr><td colspan="7" class="empty">No payments created in this session.</td></tr>';
}
document.addEventListener("click", async event => {
  const button = event.target.closest("[data-settle-reference]");
  if (!button) return;
  const ref = button.dataset.settleReference; button.disabled = true;
  try {
    const tx = await API.post(`/api/payments/${encodeURIComponent(ref)}/settle`, {});
    const i = paymentSession.findIndex(x => String(transactionReference(x)) === String(ref));
    if (i >= 0) paymentSession[i] = tx;
    renderTransactions(); logActivity(`Settlement response received for ${ref}: ${tx.status || "unknown status"}.`, "success");
    showToast("Settlement request completed."); await refreshDashboard();
  } catch (err) { button.disabled = false; showToast(err.message, true); logActivity(`Settlement failed: ${err.message}`, "error"); }
});
$("clearActivity").addEventListener("click", () => { activityItems = []; renderActivity(); });
