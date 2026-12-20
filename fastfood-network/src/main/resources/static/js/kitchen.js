import { post } from './api.js';
import { badge, button, element, formatDate } from './ui.js';
import { orderLines } from './orderLines.js';

const stageNames = {
  DRAFT: 'Черновик',
  QUEUED: 'В очереди',
  COOKING: 'Готовится',
  READY: 'Готов',
  COMPLETED: 'Выдан',
  CANCELLED: 'Отменён',
};

function timeline(history) {
  const log = element('p', '');
  for (const { time, stage } of history) {
    const date = formatDate(time.slice(0, 10));
    if (log.childNodes.length) log.append(document.createElement('br'));
    log.append(`${date} ${time.slice(11, 16)} · ${stageNames[stage]}`);
  }
  return log;
}

function orderCard(id, order, save) {
  const path = 'orders/' + id;
  const title = element('div', 'line',
    element('h2', '', '№ ' + id),
    badge(stageNames[order.stage], order.stage !== 'READY'),
  );

  function readiness(code, line) {
    if (line.ready) return badge('Готово');
    if (order.stage !== 'COOKING') return null;
    return button('Готово', () => save(() => post(path + '/ready', { code })), 'soft');
  }

  const actions = element('div', 'row');
  const cancel = () => save(() => post(path + '/cancel'));
  switch (order.stage) {
    case 'QUEUED':
      actions.append(
        button('Начать готовить', () => save(() => post(path + '/start'))),
        button('Отменить', cancel, 'danger'),
      );
      break;
    case 'COOKING':
      actions.append(button('Отменить', cancel, 'light'));
      break;
    case 'READY':
      actions.append(button('Выдать заказ', () =>
        save(() => post(path + '/complete'), 'Заказ выдан'),
      ));
      break;
  }

  return element('section', 'panel', title, orderLines(order, readiness), timeline(order.history), actions);
}

function board(orders, save) {
  if (!orders.length) {
    return element('div', 'panel empty', 'Здесь пока нет заказов');
  }
  const cards = orders.reverse().map(([id, order]) => orderCard(id, order, save));
  return element('div', 'grid', ...cards);
}

export function kitchenPage({ orders }, { save }) {
  const active = Object.entries(orders).filter(([, order]) =>
    ['QUEUED', 'COOKING', 'READY'].includes(order.stage),
  );
  return board(active, save);
}

export function historyPage({ orders }, { save }) {
  return board(Object.entries(orders), save);
}
