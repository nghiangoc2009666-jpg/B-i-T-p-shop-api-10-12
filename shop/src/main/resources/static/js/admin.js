// CRUD + tìm kiếm + phân trang cho Category / Product.
// body[data-mode] = "rest" (mục 4) hoặc "graphql" (mục 5); hai chế độ dùng chung giao diện.
(() => {
  const { esc, money, imgTag, rest, gql } = Shop;
  const mode = document.body.dataset.mode;
  const pageName = document.body.dataset.page;
  const SIZE = 5;
  const $ = id => document.getElementById(id);
  const enc = encodeURIComponent;

  const PRODUCT_FIELDS = 'productId productName unitPrice discount quantity status images description category { categoryId categoryName }';

  // ---------------- Tầng gọi API (hai kiểu, cùng giao diện hàm) ----------------
  const API = {
    rest: {
      categories: () => rest('/api/category'),
      categoryPage: (k, p) => rest(`/api/category/search?keyword=${enc(k)}&page=${p}&size=${SIZE}`),
      categorySave: f => {
        const fd = new FormData();
        fd.append('categoryName', f.name);
        if (f.file) fd.append('icon', f.file);
        if (f.id) { fd.append('categoryId', f.id); return rest('/api/category/updateCategory', { method: 'PUT', body: fd }); }
        return rest('/api/category/addCategory', { method: 'POST', body: fd });
      },
      categoryDelete: id => rest(`/api/category/deleteCategory?categoryId=${id}`, { method: 'DELETE' }),

      productPage: (k, p) => rest(`/api/product/search?keyword=${enc(k)}&page=${p}&size=${SIZE}`),
      productSave: f => {
        const fd = new FormData();
        fd.append('productName', f.name);
        fd.append('unitPrice', f.price);
        fd.append('discount', f.discount);
        fd.append('quantity', f.qty);
        fd.append('status', f.status);
        fd.append('description', f.desc);
        fd.append('categoryId', f.categoryId);
        if (f.file) fd.append('imageFile', f.file);
        if (f.id) { fd.append('productId', f.id); return rest('/api/product/updateProduct', { method: 'PUT', body: fd }); }
        return rest('/api/product/addProduct', { method: 'POST', body: fd });
      },
      productDelete: id => rest(`/api/product/deleteProduct?productId=${id}`, { method: 'DELETE' })
    },

    graphql: {
      categories: async () => (await gql('{ categories { categoryId categoryName } }')).categories,
      categoryPage: async (k, p) => (await gql(
        `query($k: String, $p: Int, $s: Int) { categoriesPage(keyword: $k, page: $p, size: $s) {
           totalPages number totalElements content { categoryId categoryName icon } } }`,
        { k, p, s: SIZE })).categoriesPage,
      categorySave: f => {
        const category = { categoryName: f.name, icon: f.iconName || null };
        return f.id
          ? gql('mutation($id: ID!, $c: CategoryInput!) { updateCategory(id: $id, category: $c) { categoryId } }', { id: f.id, c: category })
          : gql('mutation($c: CategoryInput!) { createCategory(category: $c) { categoryId } }', { c: category });
      },
      categoryDelete: id => gql('mutation($id: ID!) { deleteCategory(id: $id) }', { id }),

      productPage: async (k, p) => (await gql(
        `query($k: String, $p: Int, $s: Int) { productsPage(keyword: $k, page: $p, size: $s) {
           totalPages number totalElements content { ${PRODUCT_FIELDS} } } }`,
        { k, p, s: SIZE })).productsPage,
      productSave: f => {
        const product = {
          productName: f.name, unitPrice: parseFloat(f.price), discount: parseFloat(f.discount || 0),
          quantity: parseInt(f.qty, 10), status: parseInt(f.status, 10), description: f.desc,
          images: f.imageName || null, categoryId: f.categoryId
        };
        return f.id
          ? gql('mutation($id: ID!, $p: ProductInput!) { updateProduct(id: $id, product: $p) { productId } }', { id: f.id, p: product })
          : gql('mutation($p: ProductInput!) { createProduct(product: $p) { productId } }', { p: product });
      },
      productDelete: id => gql('mutation($id: ID!) { deleteProduct(id: $id) }', { id })
    }
  }[mode];

  // ---------------- Trạng thái + UI chung ----------------
  const state = { keyword: '', page: 0, rows: [] };
  const modal = new bootstrap.Modal($('formModal'));
  const alertBox = $('alert');

  function showError(e) { alertBox.textContent = e.message; alertBox.classList.remove('d-none'); }
  function clearError() { alertBox.classList.add('d-none'); $('formError').textContent = ''; }

  function renderPager(totalPages, number) {
    let html = '';
    const item = (label, p, disabled, active) =>
      `<li class="page-item ${disabled ? 'disabled' : ''} ${active ? 'active' : ''}"><a class="page-link" href="#" data-p="${p}">${label}</a></li>`;
    html += item('«', number - 1, number === 0);
    for (let i = 0; i < totalPages; i++) html += item(i + 1, i, false, i === number);
    html += item('»', number + 1, number >= totalPages - 1);
    $('pager').innerHTML = totalPages > 0 ? html : '';
  }

  $('pager').addEventListener('click', ev => {
    ev.preventDefault();
    const a = ev.target.closest('a[data-p]');
    if (!a || a.parentElement.classList.contains('disabled')) return;
    state.page = parseInt(a.dataset.p, 10);
    load();
  });

  $('searchForm').addEventListener('submit', ev => {
    ev.preventDefault();
    state.keyword = $('keyword').value.trim();
    state.page = 0;
    load();
  });

  $('rows').addEventListener('click', async ev => {
    const btn = ev.target.closest('button[data-act]');
    if (!btn) return;
    const id = btn.dataset.id;
    if (btn.dataset.act === 'edit') {
      openForm(state.rows.find(r => String(r[idField]) === id));
    } else if (btn.dataset.act === 'del' && confirm('Bạn chắc chắn muốn xóa?')) {
      try {
        await (pageName === 'category' ? API.categoryDelete(id) : API.productDelete(id));
        // xóa phần tử cuối của trang -> lùi 1 trang
        if (state.rows.length === 1 && state.page > 0) state.page--;
        load();
      } catch (e) { showError(e); }
    }
  });

  $('btnAdd').addEventListener('click', () => openForm(null));

  const idField = pageName === 'category' ? 'categoryId' : 'productId';

  async function load() {
    try {
      clearError();
      const res = await (pageName === 'category' ? API.categoryPage(state.keyword, state.page)
                                                  : API.productPage(state.keyword, state.page));
      state.rows = res.content;
      if (pageName === 'category') renderCategoryRows(res.content); else renderProductRows(res.content);
      renderPager(res.totalPages, res.number);
    } catch (e) { showError(e); }
  }

  const actions = id => `
    <button class="btn btn-sm btn-outline-warning" data-act="edit" data-id="${esc(id)}">Sửa</button>
    <button class="btn btn-sm btn-outline-danger" data-act="del" data-id="${esc(id)}">Xóa</button>`;

  function renderCategoryRows(list) {
    $('rows').innerHTML = list.length ? list.map(c => `
      <tr><td>${esc(c.categoryId)}</td><td>${imgTag(c.icon, 'thumb')}</td>
          <td>${esc(c.categoryName)}</td><td>${actions(c.categoryId)}</td></tr>`).join('')
      : '<tr><td colspan="4" class="text-muted">Không có dữ liệu</td></tr>';
  }

  function renderProductRows(list) {
    $('rows').innerHTML = list.length ? list.map(p => `
      <tr><td>${esc(p.productId)}</td><td>${imgTag(p.images, 'thumb')}</td>
          <td>${esc(p.productName)}</td><td>${money(p.unitPrice)}</td><td>${esc(p.quantity)}</td>
          <td>${esc(p.category ? p.category.categoryName : '')}</td><td>${actions(p.productId)}</td></tr>`).join('')
      : '<tr><td colspan="7" class="text-muted">Không có dữ liệu</td></tr>';
  }

  // ---------------- Form thêm / sửa ----------------
  async function openForm(row) {
    clearError();
    $('modalTitle').textContent = (row ? 'Sửa ' : 'Thêm ') + (pageName === 'category' ? 'Category' : 'Product');
    $('f_id').value = row ? row[idField] : '';
    if (pageName === 'category') {
      $('f_name').value = row ? row.categoryName : '';
      if ($('f_file')) $('f_file').value = '';
      if ($('f_iconName')) $('f_iconName').value = row && row.icon ? row.icon : '';
    } else {
      try { await fillCategorySelect(row && row.category ? row.category.categoryId : ''); }
      catch (e) { showError(e); return; }
      $('f_name').value = row ? row.productName : '';
      $('f_price').value = row ? row.unitPrice : '';
      $('f_discount').value = row ? row.discount : 0;
      $('f_qty').value = row ? row.quantity : 1;
      $('f_status').value = row ? row.status : 1;
      $('f_desc').value = row && row.description ? row.description : '';
      if ($('f_file')) $('f_file').value = '';
      if ($('f_imageName')) $('f_imageName').value = row && row.images ? row.images : '';
    }
    modal.show();
  }

  async function fillCategorySelect(selected) {
    const list = await API.categories();
    $('f_category').innerHTML = list.map(c =>
      `<option value="${esc(c.categoryId)}" ${String(c.categoryId) === String(selected) ? 'selected' : ''}>${esc(c.categoryName)}</option>`).join('');
  }

  $('form').addEventListener('submit', async ev => {
    ev.preventDefault();
    $('formError').textContent = '';
    const id = $('f_id').value;
    try {
      if (pageName === 'category') {
        await API.categorySave({
          id, name: $('f_name').value,
          file: $('f_file') ? $('f_file').files[0] : null,
          iconName: $('f_iconName') ? $('f_iconName').value.trim() : ''
        });
      } else {
        await API.productSave({
          id, name: $('f_name').value, price: $('f_price').value, discount: $('f_discount').value,
          qty: $('f_qty').value, status: $('f_status').value, desc: $('f_desc').value,
          categoryId: $('f_category').value,
          file: $('f_file') ? $('f_file').files[0] : null,
          imageName: $('f_imageName') ? $('f_imageName').value.trim() : ''
        });
      }
      modal.hide();
      load();
    } catch (e) { $('formError').textContent = e.message; }
  });

  load();
})();
