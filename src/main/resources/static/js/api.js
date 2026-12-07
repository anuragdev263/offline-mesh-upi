const API = {
  async request(path, options = {}) {
    const config = { ...options, headers: { "Content-Type": "application/json", ...(options.headers || {}) } };
    const response = await fetch(path, config);
    const raw = await response.text();
    let data = null;
    try { data = raw ? JSON.parse(raw) : null; } catch { data = raw; }
    if (!response.ok) {
      const message = (data && (data.message || data.error || data.detail)) || (typeof data === "string" && data) || `HTTP ${response.status} ${response.statusText}`;
      throw new Error(message);
    }
    return data;
  },
  get(path) { return this.request(path); },
  post(path, body) { return this.request(path, { method: "POST", body: JSON.stringify(body) }); },
  put(path, body) { return this.request(path, { method: "PUT", body: JSON.stringify(body) }); }
};
