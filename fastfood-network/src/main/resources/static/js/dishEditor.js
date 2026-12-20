import { post } from './api.js';
import { openEditor } from './catalogDialog.js';
import { element, form, nameField } from './ui.js';

const illustrations = {
  burger: 'Бургер',
  double: 'Двойной бургер',
  fries: 'Картофель фри',
  chicken: 'Наггетсы',
  cola: 'Кола',
  coffee: 'Кофе',
};

function imagePicker(selected = 'burger') {
  const gallery = element('fieldset', 'image-picker', element('legend', '', 'Изображение'));
  for (const [code, title] of Object.entries(illustrations)) {
    const radio = document.createElement('input');
    Object.assign(radio, { type: 'radio', name: 'image', value: code, checked: code === selected });
    const preview = document.createElement('img');
    preview.src = 'images/' + code + '.svg';
    preview.alt = title;
    const option = element('label', 'art ' + code, radio, preview);
    option.title = title;
    gallery.append(option);
  }
  return gallery;
}

function dishFields(dish = {}) {
  const name = nameField('Название блюда', 'Например, Чикенбургер');
  name.querySelector('input').value = dish.name ?? '';
  const price = document.createElement('input');
  Object.assign(price, { type: 'number', name: 'price', min: 1, step: 1, required: true });
  price.value = dish.price ?? '';
  return [
    name,
    element('label', '', 'Цена, ₽', price),
    imagePicker(dish.image),
  ];
}

export function editDish(code, dish, save) {
  openEditor({
    title: 'Редактирование блюда',
    name: dish.name,
    path: 'menu/' + code,
    fields: dishFields(dish),
    deletionNote: 'Блюдо исчезнет из меню. Оформленные заказы сохранят название и цену.',
    save,
  });
}

export function dishEditor(save) {
  const editor = form(dishFields(), 'Добавить в меню', dish => {
    save(() => post('menu', dish), 'Блюдо добавлено в меню', { keepFormOnError: true });
  });
  editor.className = 'catalog-form';
  return element('details', 'catalog-editor', element('summary', '', '＋ Новое блюдо'), editor);
}
