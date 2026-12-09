try {
  const theme = JSON.parse(localStorage.getItem('ihsan-web-v1') || '{}').theme;
  document.documentElement.dataset.theme = theme === 'dark' ? 'dark' : 'light';
} catch {
  document.documentElement.dataset.theme = 'light';
}
