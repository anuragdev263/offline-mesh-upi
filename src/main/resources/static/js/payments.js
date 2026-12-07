function newIdempotencyKey() { return (crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random().toString(16).slice(2)}`); }
function transactionReference(tx) { return tx.transactionReference ?? tx.reference ?? tx.id ?? ""; }
function renderPaymentResult(tx) {
  const reference = transactionReference(tx);
  $("paymentResult").innerHTML = `<h4>Payment instruction created</h4><p><b>Reference:</b> ${escapeHtml(reference || "Not returned")}</p><p><b>Status:</b> ${statusBadge(tx.status || "PENDING")}</p><p><b>Amount:</b> ₹${escapeHtml(tx.amount)}</p><p><b>Sender:</b> ${escapeHtml(tx.sender?.vpa || tx.senderVpa || $("senderVpa").value)}</p><p><b>Receiver:</b> ${escapeHtml(tx.receiver?.vpa || tx.receiverVpa || $("receiverVpa").value)}</p>`;
  $("settleLatestButton").disabled = !reference;
  $("settleLatestButton").dataset.reference = reference;
}
$("generateKey").addEventListener("click", () => $("idempotencyKey").value = newIdempotencyKey());
$("paymentForm").addEventListener("submit", async event => {
  event.preventDefault();
  const payload = {
    senderVpa: $("senderVpa").value,
    receiverVpa: $("receiverVpa").value,
    amount: Number($("paymentAmount").value),
    idempotencyKey: $("idempotencyKey").value.trim(),
    deviceCode: $("paymentDevice").value
  };
  if (!payload.deviceCode) return showToast("Select an originating device. It is required by the backend.", true);
  if (payload.senderVpa === payload.receiverVpa) return showToast("Sender and receiver must be different.", true);
  const button = $("createPaymentButton"); button.disabled = true;
  try {
    const tx = await API.post("/api/payments", payload);
    paymentSession.unshift(tx); renderPaymentResult(tx); renderTransactions();
    $("statPayments").textContent = paymentSession.length;
    logActivity(`Payment created: ₹${payload.amount} from ${payload.senderVpa} to ${payload.receiverVpa}.`, "success");
    showToast("Pending payment created successfully.");
    $("idempotencyKey").value = newIdempotencyKey();
    await refreshDashboard();
  } catch (err) {
    $("paymentResult").innerHTML = `<h4 class="error-text">Payment creation failed</h4><p>${escapeHtml(err.message)}</p>`;
    logActivity(`Payment creation failed: ${err.message}`, "error"); showToast(err.message, true);
  } finally { button.disabled = false; }
});
$("settleLatestButton").addEventListener("click", async () => {
  const ref = $("settleLatestButton").dataset.reference;
  if (!ref) return;
  $("settleLatestButton").disabled = true;
  try {
    const tx = await API.post(`/api/payments/${encodeURIComponent(ref)}/settle`, {});
    const i = paymentSession.findIndex(x => String(transactionReference(x)) === String(ref));
    if (i >= 0) paymentSession[i] = tx;
    renderPaymentResult(tx); renderTransactions();
    logActivity(`Settlement requested for ${ref}. Current status: ${tx.status || "response received"}.`, "success");
    showToast("Settlement request completed.");
    await refreshDashboard();
  } catch (err) {
    logActivity(`Settlement failed for ${ref}: ${err.message}`, "error"); showToast(err.message, true);
    $("settleLatestButton").disabled = false;
  }
});
