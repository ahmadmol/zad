try {
  const { theme, scale } = JSON.parse(localStorage.getItem('ihsan-web-v1') || '{}');
  if ([100, 110, 125].includes(scale)) document.documentElement.style.fontSize = scale + '%';
  const dark = theme === 'dark' || (theme === 'system' && matchMedia('(prefers-color-scheme: dark)').matches);
  document.documentElement.dataset.theme = dark ? 'dark' : 'light';
} catch {
  document.documentElement.dataset.theme = 'light';
}
