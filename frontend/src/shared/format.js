// Небольшие функции форматирования, общие для страниц.

export function isoDate(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

export function daysAgo(count) {
  const date = new Date();
  date.setDate(date.getDate() - count);
  return date;
}

export const PRIORITIES = [
  { key: 'LOW', title: 'Low' },
  { key: 'MEDIUM', title: 'Medium' },
  { key: 'HIGH', title: 'High' },
  { key: 'HIGHEST', title: 'Highest' },
];

export function priorityTitle(key) {
  const found = PRIORITIES.find((item) => item.key === key);
  return found ? found.title : key;
}
