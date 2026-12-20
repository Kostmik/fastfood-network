import { post } from './api.js';
import { badge, button, dateField, element, form, formatDate, nameField, select, weightInput } from './ui.js';

const stages = {
  DRAFT: 'Черновик',
  SENT: 'Отправлено',
  CONFIRMED: 'Подтверждено',
  REFUSED: 'Отказ поставщика',
  SHIPPED: 'В пути',
  ARRIVED: 'На проверке',
  PASSED: 'Проверка пройдена',
  FAILED: 'Отклонено',
  ACCEPTED: 'Оприходовано',
  RETURNED: 'Возвращено',
};

const actions = {
  DRAFT: { SENT: 'Отправить' },
  SENT: { CONFIRMED: 'Подтвердить', REFUSED: 'Отказ поставщика' },
  CONFIRMED: { SHIPPED: 'Отгрузить', REFUSED: 'Отказ поставщика' },
  SHIPPED: { ARRIVED: 'Прибыла' },
  ARRIVED: { PASSED: 'Проверка пройдена', FAILED: 'Отклонить' },
  PASSED: { ACCEPTED: 'Принять на склад', FAILED: 'Отклонить' },
  FAILED: { RETURNED: 'Вернуть поставщику' },
};

function purchaseCard(id, purchase, products, today, { save, preferredProduct }) {
  const path = 'purchases/' + id;
  const title = element('div', 'line',
    element('h3', '', `№ ${id} · ${purchase.supplier}`),
    badge(stages[purchase.stage], purchase.stage !== 'ACCEPTED'),
  );
  const card = element('section', 'panel', title);
  for (const { product, kg, expiry } of purchase.items) {
    card.append(element('p', '', `${product} · ${kg} кг · до ${formatDate(expiry)}`));
  }

  if (purchase.stage === 'DRAFT') {
    const fields = [
      element('label', '', 'Продукт', select('product', products, preferredProduct)),
      element('label', '', 'Вес, кг', weightInput()),
      dateField('Годен до', 'expiry', '', today),
    ];
    const itemForm = form(fields, 'Добавить', item => save(() => post(path + '/items', item)));
    itemForm.className = 'purchase-item';
    card.append(itemForm);
  }

  const controls = element('div', 'row divider');
  for (const [target, label] of Object.entries(actions[purchase.stage] ?? {})) {
    const negative = target === 'FAILED' || target === 'REFUSED';
    const advance = () => save(() => post(path + '/' + target));
    controls.append(button(label, advance, negative ? 'danger' : ''));
  }
  card.append(controls);
  return card;
}

function productEditor({ save, selectProduct }) {
  const name = nameField('Название продукта', 'Например, огурцы');
  const editor = form([name], 'Создать продукт', params => {
    save(async () => {
      const id = await post('stocks', params);
      selectProduct(id);
    }, 'Продукт добавлен в список закупки', { keepFormOnError: true });
  });
  editor.className = 'catalog-form';
  return element('details', 'catalog-editor',
    element('summary', '', '＋ Новый продукт'),
    editor,
    element('p', '', 'Остаток появится после приёмки поставки.'),
  );
}

export function purchasesPage({ suppliers, stocks, purchases, today }, context) {
  const supplier = select('supplier', suppliers);
  const create = params => context.save(() => post('purchases', params));
  const header = element('div', 'line',
    element('h2', '', 'Новая закупка'),
    form([supplier], 'Создать черновик', create),
  );

  const products = Object.values(stocks).map(stock => stock.product);
  const page = element('div', 'stack', element('section', 'panel', header, productEditor(context)));
  for (const [id, purchase] of Object.entries(purchases).reverse()) {
    page.append(purchaseCard(id, purchase, products, today, context));
  }
  return page;
}
