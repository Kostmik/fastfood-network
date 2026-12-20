import { post } from './api.js';
import { badge, button, element, formatMoney } from './ui.js';
import { dishEditor, editDish } from './dishEditor.js';
import { editButton } from './catalogDialog.js';
import { orderLines } from './orderLines.js';

let selectedDraft;

function menuCard(dish, addDish) {
  const image = document.createElement('img');
  image.src = 'images/' + dish.image + '.svg';
  image.alt = '';

  const card = button('', addDish, 'tile');
  card.append(
    element('div', 'art ' + dish.image, image),
    element('strong', '', dish.name),
    element('span', 'line', formatMoney(dish.price), element('span', 'plus', '+')),
  );
  return card;
}

function draftSelector(drafts, render) {
  const selector = element('select', 'full');
  selector.setAttribute('aria-label', 'Текущий заказ');
  for (const [id] of drafts) {
    selector.add(new Option('Заказ № ' + id, id, false, id === selectedDraft));
  }
  selector.addEventListener('change', () => {
    selectedDraft = selector.value;
    render();
  });
  return selector;
}

function quantityControls(quantity, change) {
  return element('div', 'row',
    button('−', () => change(-1), 'tiny light'),
    quantity,
    button('+', () => change(1), 'tiny soft'),
  );
}

export function ordersPage({ orders, menu }, { save, render }) {
  const drafts = Object.entries(orders).filter(([, order]) => order.stage === 'DRAFT').reverse();
  if (!drafts.some(([id]) => id === selectedDraft)) {
    selectedDraft = drafts[0]?.[0];
  }
  const order = orders[selectedDraft];

  async function createDraft() {
    selectedDraft = String(await post('orders'));
  }

  function changeQuantity(code, delta) {
    const quantity = (order?.lines[code]?.quantity ?? 0) + delta;
    save(async () => {
      if (!order) await createDraft();
      await post(`orders/${selectedDraft}/edit`, { code, quantity });
    });
  }

  const catalog = element('div', 'catalog');
  for (const [code, dish] of Object.entries(menu)) {
    const card = menuCard(dish, () => changeQuantity(code, 1));
    const edit = editButton('Изменить блюдо «' + dish.name + '»', () => editDish(code, dish, save));
    catalog.append(element('div', 'menu-entry', card, edit));
  }
  const header = element('div', 'line',
    element('h2', '', 'Меню'),
    button('＋ Новый заказ', () => save(createDraft), 'warm'),
  );

  const title = element('div', 'line', element('h2', '', 'Текущий заказ'));
  const cart = element('section', 'panel', title);
  if (order) {
    title.append(badge('Черновик', true));
    cart.append(draftSelector(drafts, render));
  }

  if (order && Object.keys(order.lines).length) {
    cart.append(orderLines(order, (code, line) => {
      const current = menu[code];
      if (!current) {
        return button('Убрать из заказа', () => changeQuantity(code, -line.quantity), 'danger');
      }
      if (current.price !== line.dish.price || current.name !== line.dish.name) {
        const label = 'Обновить: ' + current.name + ' · ' + formatMoney(current.price);
        return button(label, () => changeQuantity(code, 0), 'warm');
      }
      return quantityControls(line.quantity, delta => changeQuantity(code, delta));
    }));
  } else {
    cart.append(element('div', 'empty',
      element('h3', '', 'Заказ пока пуст'),
      element('p', '', 'Выберите блюдо в меню'),
    ));
  }

  if (order) {
    const path = 'orders/' + selectedDraft;
    const submit = () => save(() => post(path + '/submit'), 'Заказ передан на кухню');
    const cancel = () => save(() => post(path + '/cancel'));
    cart.append(
      button('Передать на кухню', submit, 'full'),
      button('Отменить', cancel, 'light full'),
    );
  }
  return element('div', 'pos', element('section', 'stack', header, dishEditor(save), catalog), cart);
}
