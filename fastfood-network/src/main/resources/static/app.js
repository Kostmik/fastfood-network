import { loadState } from './js/api.js';
import { badge, button, formatDate, notify } from './js/ui.js';
import { ordersPage } from './js/orders.js';
import { kitchenPage, historyPage } from './js/kitchen.js';
import { purchasesPage } from './js/purchases.js';
import { inventoryPage } from './js/inventory.js';
import { reportPage } from './js/report.js';

const pages = {
  orders: { label: 'Заказы', render: ordersPage },
  kitchen: { label: 'Кухня', title: 'Кухонная доска', render: kitchenPage },
  history: { label: 'История', title: 'История заказов', render: historyPage },
  purchases: { label: 'Закупки', render: purchasesPage },
  inventory: { label: 'Склад', render: inventoryPage },
  report: { label: 'Отчёт', title: 'Выданные заказы', render: reportPage },
};

let currentPage = 'orders';
let state;
let preferredProduct;
let newProductId;
let loadingVersion = 0;
let saving = false;

function navigate(page, product) {
  preferredProduct = product;
  currentPage = page;
  refresh();
}

function selectProduct(id) {
  newProductId = id;
}

function renderNavigation() {
  const shortageCount = Object.values(state.stocks).filter(stock => stock.critical).length;
  const navigation = document.querySelector('nav');
  navigation.replaceChildren();

  for (const [key, page] of Object.entries(pages)) {
    const link = button(page.label, () => navigate(key), key === currentPage ? 'active' : '');
    const icon = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    const use = document.createElementNS(icon.namespaceURI, 'use');
    use.setAttribute('href', 'images/navigation.svg#' + key);
    icon.append(use);
    link.prepend(icon);
    if (key === 'inventory' && shortageCount > 0) {
      link.append(badge(shortageCount, true));
    }
    navigation.append(link);
  }
}

function render() {
  const page = pages[currentPage];
  renderNavigation();
  document.querySelector('#date').textContent = 'Ресторан 01   /   ' + formatDate(state.today);
  document.querySelector('h1').textContent = page.title ?? page.label;
  const content = page.render(state, { save, navigate, render, preferredProduct, selectProduct });
  document.querySelector('#view').replaceChildren(content);
}

async function refresh() {
  const version = ++loadingVersion;
  try {
    const snapshot = await loadState();
    if (version !== loadingVersion) return;
    state = snapshot;
    if (newProductId != null) {
      preferredProduct = state.stocks[newProductId]?.product;
      newProductId = null;
    }
    render();
  } catch (error) {
    notify(error.message);
  }
}

async function save(operation, successMessage, { keepFormOnError = false } = {}) {
  if (saving) return;
  saving = true;
  let refreshNeeded = true;
  try {
    await operation();
    if (successMessage) notify(successMessage);
  } catch (error) {
    notify(error.message);
    refreshNeeded = !keepFormOnError;
  } finally {
    if (refreshNeeded) await refresh();
    saving = false;
  }
}

document.querySelector('#refresh').addEventListener('click', refresh);
refresh();
