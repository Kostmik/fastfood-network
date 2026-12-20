async function request(path, method, params = {}) {
  const url = new URL('/api/' + path, location.origin);
  url.search = new URLSearchParams(params);

  const response = await fetch(url, { method });
  const body = await response.text();
  if (!response.ok) {
    const message = body.startsWith('{') ? 'Проверьте введённые данные' : body;
    throw new Error(message || 'Ошибка запроса');
  }
  return body ? JSON.parse(body) : null;
}

export function loadState() {
  return request('state', 'GET');
}

export function loadReport(period) {
  return request('report', 'GET', period);
}

export function post(path, params) {
  return request(path, 'POST', params);
}

export function put(path, params) {
  return request(path, 'PUT', params);
}

export function remove(path) {
  return request(path, 'DELETE');
}
