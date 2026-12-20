import { element, formatMoney } from './ui.js';

export function orderLines(order, renderControls) {
  const content = document.createDocumentFragment();
  let total = 0;

  for (const [code, line] of Object.entries(order.lines)) {
    const { dish, quantity } = line;
    total += dish.price * quantity;
    const price = element('p', '', quantity + ' × ' + formatMoney(dish.price));
    const description = element('div', '', dish.name, price);
    content.append(element('div', 'line', description, renderControls(code, line)));
  }

  content.append(element('div', 'line divider',
    element('b', '', 'Итого'),
    element('h2', '', formatMoney(total)),
  ));
  return content;
}
