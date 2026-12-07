// Tiện ích dùng chung cho home.js và admin.js
window.Shop = (() => {
  const esc = s => String(s ?? '').replace(/[&<>"']/g,
    c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const money = n => Number(n || 0).toLocaleString('vi-VN') + ' ₫';
  const imgTag = (file, cls) => file
    ? `<img src="/images/${encodeURIComponent(file)}" class="${cls}" alt="" onerror="this.style.visibility='hidden'">`
    : `<div class="${cls}"></div>`;

  // REST: server trả {status, message, body}
  async function rest(url, opt) {
    const res = await fetch(url, opt);
    const json = await res.json().catch(() => ({}));
    if (!res.ok || json.status === false) throw new Error(json.message || ('HTTP ' + res.status));
    return json.body;
  }

  // GraphQL: một endpoint /graphql
  async function gql(query, variables = {}) {
    const res = await fetch('/graphql', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ query, variables })
    });
    const json = await res.json();
    if (json.errors && json.errors.length) throw new Error(json.errors[0].message);
    return json.data;
  }
  return { esc, money, imgTag, rest, gql };
})();
