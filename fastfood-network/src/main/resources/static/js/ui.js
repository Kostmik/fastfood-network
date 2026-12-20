export function formatMoney(amount) {
  return amount.toLocaleString('ru-RU') + ' ₽';
}

export function formatDate(isoDate) {
  return isoDate.split('-').reverse().join('.');
}

// Строки добавляются как текст, поэтому названия из API не интерпретируются как HTML.
export function element(tag, className, ...children) {
  const node = document.createElement(tag);
  node.className = className;
  node.append(...children.filter(child => child != null));
  return node;
}

export function button(label, onClick, className = '') {
  const control = element('button', className, label);
  control.type = 'button';
  control.addEventListener('click', onClick);
  return control;
}

export function badge(label, warning = false) {
  return element('span', warning ? 'badge warn' : 'badge', label);
}

export function form(fields, submitLabel, onSubmit) {
  const submit = element('button', '', submitLabel);
  const form = element('form', '', ...fields, submit);
  form.addEventListener('submit', event => {
    event.preventDefault();
    onSubmit(Object.fromEntries(new FormData(form)));
  });
  return form;
}

export function select(name, options, selected) {
  const field = document.createElement('select');
  field.name = name;
  field.setAttribute('aria-label', name === 'product' ? 'Продукт' : 'Поставщик');
  for (const value of options) {
    field.add(new Option(value, value, false, value === selected));
  }
  return field;
}

export function weightInput(allowZero = false) {
  const field = document.createElement('input');
  Object.assign(field, {
    type: 'number', name: 'kg', className: 'qty', placeholder: 'кг',
    min: allowZero ? '0' : '0.001', max: '100000', step: '0.001', required: true,
  });
  field.setAttribute('aria-label', 'Количество в кг');
  return field;
}

export function dateField(label, name, value = '', min = '') {
  const field = document.createElement('input');
  Object.assign(field, { type: 'date', name, value, min, required: true });
  return element('label', '', label, field);
}

export function nameField(label, placeholder) {
  const input = document.createElement('input');
  Object.assign(input, { name: 'name', placeholder, required: true, maxLength: 80 });
  return element('label', '', label, input);
}

let notificationTimer;

export function notify(message) {
  const toast = document.querySelector('#toast');
  clearTimeout(notificationTimer);
  toast.textContent = message;
  toast.hidden = false;
  notificationTimer = setTimeout(() => { toast.hidden = true; }, 4000);
}
