import { put, remove } from './api.js';
import { button, element, form } from './ui.js';

export function editButton(label, open) {
  const edit = button('✎', open, 'edit-button');
  edit.title = label;
  edit.setAttribute('aria-label', label);
  return edit;
}

export function openEditor({ title, name, path, fields, deletionNote, save }) {
  const dialog = element('dialog', 'catalog-dialog');
  dialog.setAttribute('aria-label', title);
  const error = element('p', 'dialog-error');
  error.setAttribute('role', 'alert');

  function commit(operation, message) {
    save(async () => {
      try {
        await operation();
        dialog.close();
      } catch (failure) {
        error.textContent = failure.message;
        throw failure;
      }
    }, message, { keepFormOnError: true });
  }

  const editor = form(fields, 'Сохранить', values =>
    commit(() => put(path, values), 'Изменения сохранены'),
  );
  editor.className = 'catalog-form';
  const cancel = button('Отмена', () => dialog.close(), 'light');

  function confirmRemoval() {
    error.textContent = '';
    const confirm = button('Подтвердить удаление', () =>
      commit(() => remove(path), 'Удалено: ' + name), 'danger',
    );
    dialog.replaceChildren(
      element('h2', '', 'Удалить «' + name + '»?'),
      element('p', '', deletionNote),
      element('div', 'row', cancel, confirm),
      error,
    );
    cancel.focus();
  }

  editor.append(cancel, button('Удалить', confirmRemoval, 'danger'));
  dialog.append(element('h2', '', title), editor, error);
  dialog.addEventListener('close', () => dialog.remove(), { once: true });
  document.body.append(dialog);
  dialog.showModal();
}
