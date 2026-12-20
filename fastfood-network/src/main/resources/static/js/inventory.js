import { post } from './api.js';
import { badge, button, element, form, formatDate, nameField, weightInput } from './ui.js';
import { editButton, openEditor } from './catalogDialog.js';

function batchDetails(path, key, batch, today, save) {
  const expired = batch.expiry < today;
  const title = element('div', 'line',
    element('b', '', `Партия ${key} · ${batch.kg} кг`),
    badge('До ' + formatDate(batch.expiry), expired),
  );
  const section = element('div', 'divider stack', title);
  if (expired && batch.kg > 0) {
    const discard = () => save(() => post(path + '/discard', { key }));
    section.append(button('Списать просрочку', discard, 'danger'));
  }

  const count = ({ kg }) => save(() => post(path + '/count', { key, kg }));
  const details = element('details', '',
    element('summary', '', 'Инвентаризация'),
    document.createElement('br'),
    form([weightInput(true)], 'Сохранить факт', count),
  );
  if (batch.counted != null) {
    details.open = true;
    const adjust = () => save(() => post(path + '/adjust', { key }));
    details.append(
      document.createElement('br'),
      `Подсчитано ${batch.counted} кг `,
      button('Применить', adjust, 'soft'),
    );
  }
  section.append(details);
  return section;
}

function stockCard(id, stock, today, { save, navigate }) {
  const path = 'stocks/' + id;
  function editProduct() {
    const name = nameField('Название продукта', 'Название');
    name.querySelector('input').value = stock.product;
    openEditor({
      title: 'Редактирование продукта',
      name: stock.product,
      path,
      fields: [name],
      deletionNote: 'Продукт исчезнет со склада и из списка закупки. Все партии и остатки можно вернуть из архива.',
      save,
    });
  }
  const header = element('div', 'line',
    element('h2', '', stock.product),
    element('div', 'row', badge(stock.available + ' кг', stock.critical),
      editButton('Изменить продукт «' + stock.product + '»', editProduct)),
  );
  const card = element('section', 'panel', header);
  if (stock.critical) {
    card.append(element('div', 'line',
      badge('Критический запас', true),
      button('Перейти к закупке', () => navigate('purchases', stock.product), 'warm'),
    ));
  }

  const consume = params => save(() => post(path + '/consume', params));
  card.append(form([weightInput()], 'Расход', consume));
  for (const [key, batch] of Object.entries(stock.batches)) {
    card.append(batchDetails(path, key, batch, today, save));
  }
  return card;
}

function productArchive(products, save) {
  const entries = Object.entries(products);
  if (!entries.length) return null;
  const archive = element('details', 'panel', element('summary', '', 'Архив продуктов · ' + entries.length));
  for (const [id, name] of entries) {
    const restore = () => save(() => post('stocks/' + id + '/restore'), 'Продукт восстановлен');
    archive.append(element('div', 'line', name, button('Восстановить', restore, 'soft')));
  }
  return archive;
}

export function inventoryPage({ stocks, limit, today, archivedProducts }, context) {
  const grid = element('div', 'grid');
  const byPriority = Object.entries(stocks).sort(([, a], [, b]) => b.critical - a.critical);
  for (const [id, stock] of byPriority) {
    grid.append(stockCard(id, stock, today, context));
  }
  const description = `Пригодный запас · критический уровень ≤ ${limit} кг · расход по FEFO`;
  return element('div', 'stack', element('p', '', description), grid,
    productArchive(archivedProducts, context.save));
}
