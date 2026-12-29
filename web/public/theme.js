try {
  const { theme, scale } = JSON.parse(localStorage.getItem('ihsan-web-v1') || '{}');
  if ([100, 110, 125].includes(scale)) document.documentElement.style.fontSize = scale + '%';
  document.documentElement.dataset.theme = theme === 'dark' ? 'dark' : 'light';
} catch {
  document.documentElement.dataset.theme = 'light';
}
