function navigate(page) {
  document.querySelectorAll(".page").forEach(el => el.classList.toggle("active", el.id === `page-${page}`));
  document.querySelectorAll(".nav a").forEach(el => el.classList.toggle("active", el.dataset.page === page));
  const titles = { overview:"Network Operations Center", payments:"Payment simulator", network:"Mesh topology", devices:"Device management", packets:"Packet monitor", transactions:"Transaction ledger", activity:"Activity stream" };
  $("pageTitle").textContent = titles[page] || titles.overview;
  if (location.hash !== `#${page}`) history.replaceState(null, "", `#${page}`);
}
document.querySelectorAll(".nav a").forEach(a => a.addEventListener("click", e => { e.preventDefault(); navigate(a.dataset.page); }));
document.querySelectorAll("[data-goto]").forEach(a => a.addEventListener("click", e => { e.preventDefault(); navigate(a.dataset.goto); }));
$("refreshButton").addEventListener("click", refreshDashboard);
$("idempotencyKey").value = newIdempotencyKey();
const initialPage = location.hash.replace("#","") || "overview";
navigate(document.getElementById(`page-${initialPage}`) ? initialPage : "overview");
refreshDashboard();
