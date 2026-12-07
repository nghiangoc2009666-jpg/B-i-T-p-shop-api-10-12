// Trang home: dùng GraphQL để lấy danh mục + sản phẩm
(() => {
  const { esc, money, imgTag, gql } = Shop;
  const grid = document.getElementById('productGrid');
  const catBox = document.getElementById('categoryList');
  const title = document.getElementById('title');
  const alertBox = document.getElementById('alert');

  const PRODUCT = 'productId productName unitPrice discount quantity images description category { categoryName }';

  function fail(e) { alertBox.textContent = e.message; alertBox.classList.remove('d-none'); }

  function renderProducts(list) {
    alertBox.classList.add('d-none');
    if (!list.length) { grid.innerHTML = '<p class="text-muted">Chưa có sản phẩm.</p>'; return; }
    grid.innerHTML = list.map(p => `
      <div class="col-6 col-lg-4">
        <div class="card h-100">
          ${imgTag(p.images, 'card-img-top')}
          <div class="card-body">
            <h6 class="card-title">${esc(p.productName)}</h6>
            <div class="text-muted small">${esc(p.category ? p.category.categoryName : '')}</div>
            <div class="price">${money(p.unitPrice)}</div>
            ${p.discount > 0 ? `<div class="old-price">Giảm ${money(p.discount)}</div>` : ''}
            <div class="small">Còn ${p.quantity}</div>
          </div>
        </div>
      </div>`).join('');
  }

  async function showAll() {
    title.textContent = 'Tất cả sản phẩm';
    try {
      const d = await gql(`{ products { ${PRODUCT} } }`);      // đã sắp theo giá tăng dần ở server
      renderProducts(d.products);
    } catch (e) { fail(e); }
  }

  async function showCategory(id, name) {
    title.textContent = 'Danh mục: ' + name;
    try {
      const d = await gql(`query($id: ID!) { productsByCategory(categoryId: $id) { ${PRODUCT} } }`, { id });
      renderProducts(d.productsByCategory);
    } catch (e) { fail(e); }
  }

  async function init() {
    try {
      const d = await gql('{ categories { categoryId categoryName } }');
      catBox.innerHTML = `<button class="list-group-item list-group-item-action active" data-id="">Tất cả</button>` +
        d.categories.map(c => `<button class="list-group-item list-group-item-action" data-id="${esc(c.categoryId)}">${esc(c.categoryName)}</button>`).join('');
      catBox.addEventListener('click', ev => {
        const b = ev.target.closest('button'); if (!b) return;
        catBox.querySelectorAll('button').forEach(x => x.classList.remove('active'));
        b.classList.add('active');
        b.dataset.id ? showCategory(b.dataset.id, b.textContent) : showAll();
      });
    } catch (e) { fail(e); }
    showAll();
  }
  init();
})();
