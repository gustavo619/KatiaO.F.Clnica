/**
 * Toast notifications. Requer um elemento <div id="toast-container"></div> na página.
 */
const ICONES = {
  sucesso: '✅',
  erro: '⚠️',
  info: 'ℹ️'
};

export function mostrarToast(mensagem, tipo = 'info', duracaoMs = 4000) {
  const container = document.getElementById('toast-container');
  if (!container) {
    console.warn('toast-container não encontrado na página; mensagem:', mensagem);
    return;
  }

  const toast = document.createElement('div');
  toast.className = `toast ${tipo}`;
  toast.innerHTML = `<span>${ICONES[tipo] || ICONES.info}</span><span>${mensagem}</span>`;
  container.appendChild(toast);

  setTimeout(() => {
    toast.classList.add('saindo');
    setTimeout(() => toast.remove(), 250);
  }, duracaoMs);
}
