import { loadReport, post } from './api.js';
import { badge, button, dateField, element, form, formatMoney } from './ui.js';

let period;

function metric(label, value) {
  return element('div', 'panel',
    element('small', '', label),
    element('div', 'big', value),
  );
}

async function showResults(container, dates) {
  try {
    const report = await loadReport(dates);
    container.replaceChildren(
      metric('Заказов выдано', report.orders),
      metric('Общая сумма', formatMoney(report.amount)),
    );
  } catch (error) {
    container.textContent = error.message;
  }
}

export function reportPage({ today, pending }, { save, render }) {
  period ??= { from: today, to: today };
  const filters = form([
    dateField('С', 'from', period.from),
    dateField('По включительно', 'to', period.to),
  ], 'Показать', dates => {
    period = dates;
    render();
  });

  const results = element('div', 'grid', 'Загрузка…');
  showResults(results, period);

  function sync(replay) {
    save(() => post('sync', { replay }), 'Обработка выполнена');
  }

  const controls = element('div', 'row divider',
    badge('В очереди: ' + pending, pending > 0),
    button('Синхронизировать', () => sync(false), 'soft'),
    button('Повторить все события', () => sync(true), 'light'),
  );
  return element('section', 'panel',
    filters,
    results,
    element('p', '', 'По времени выдачи в Москве. Сумма заказов не означает выручку.'),
    controls,
    element('p', '', 'ClickHouse · отправка каждые 5 секунд. Нажмите «Обновить», чтобы увидеть свежие данные.'),
  );
}
