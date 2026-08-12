/**
 * Módulo de Configurações.
 * Toda preferência é salva em localStorage com a chave "cfg_<nome>".
 * As preferências são aplicadas imediatamente ao mudar, e também
 * na inicialização da página (via inicializarConfiguracoes).
 */

import { getUsuarioLogado, logout } from './auth.js';
import { mostrarToast } from './toast.js';
import { usuariosApi } from './api.js';

const CHAVE_PREFIX = 'cfg_';
const PADROES = {
  tema: 'claro',
  compacto: false,
  idioma: 'pt-BR',
  formatoData: 'dd/MM/yyyy',
  notificacoes: true,
  alertaEstoque: true,
  alertaVencimento: true,
  duracaoToast: 4000,
  itensPagina: 10,
  autoRefresh: false,
  intervaloRefresh: 5
};

let timerAutoRefresh = null;

/* ============================================================
   API pública do módulo
   ============================================================ */

export function inicializarConfiguracoes() {
  aplicarTema(obter('tema'));
  aplicarModoCompacto(obter('compacto'));
  atualizarBotaoTopbar(obter('tema'));
}

export function obter(chave) {
  const salvo = localStorage.getItem(CHAVE_PREFIX + chave);
  if (salvo === null) return PADROES[chave];
  try {
    return JSON.parse(salvo);
  } catch {
    return salvo;
  }
}

export function salvar(chave, valor) {
  localStorage.setItem(CHAVE_PREFIX + chave, JSON.stringify(valor));
}

export function getNotificacoesAtivas() {
  return obter('notificacoes');
}

export function getDuracaoToast() {
  return obter('duracaoToast');
}

export function getItensPorPagina() {
  return obter('itensPagina');
}

/* ============================================================
   Preparar e configurar a view de Configurações
   ============================================================ */

export function prepararConfiguracoes() {
  preencherDadosUsuario();
  carregarValoresNaInterface();
  configurarEventosConfiguracoes();
}

function preencherDadosUsuario() {
  const usuario = getUsuarioLogado();
  if (!usuario) return;
  const roleLabel = { ADMIN: 'Administrador', FUNCIONARIO: 'Funcionário' };
  document.getElementById('cfg-nome-usuario').textContent = usuario.nome;
  document.getElementById('cfg-email-usuario').textContent = usuario.email;
  document.getElementById('cfg-role-usuario').textContent = roleLabel[usuario.role] || usuario.role;
}

function carregarValoresNaInterface() {
  // Tema
  const tema = obter('tema');
  document.getElementById('tema-claro').classList.toggle('ativo', tema === 'claro');
  document.getElementById('tema-escuro').classList.toggle('ativo', tema === 'escuro');

  // Toggles
  document.getElementById('cfg-compacto').checked = obter('compacto');
  document.getElementById('cfg-notificacoes').checked = obter('notificacoes');
  document.getElementById('cfg-alerta-estoque').checked = obter('alertaEstoque');
  document.getElementById('cfg-alerta-vencimento').checked = obter('alertaVencimento');
  document.getElementById('cfg-auto-refresh').checked = obter('autoRefresh');

  // Selects
  document.getElementById('cfg-idioma').value = obter('idioma');
  document.getElementById('cfg-formato-data').value = obter('formatoData');
  document.getElementById('cfg-duracao-toast').value = obter('duracaoToast');
  document.getElementById('cfg-itens-pagina').value = obter('itensPagina');
  document.getElementById('cfg-intervalo-refresh').value = obter('intervaloRefresh');

  // Mostrar/ocultar intervalo de auto-refresh
  document.getElementById('linha-intervalo-refresh').style.display =
      obter('autoRefresh') ? 'flex' : 'none';
}

function configurarEventosConfiguracoes() {
  // Botões de tema
  document.getElementById('tema-claro').addEventListener('click', () => mudarTema('claro'));
  document.getElementById('tema-escuro').addEventListener('click', () => mudarTema('escuro'));

  // Toggles
  criarListenerToggle('cfg-compacto', 'compacto', (v) => aplicarModoCompacto(v));
  criarListenerToggle('cfg-notificacoes', 'notificacoes');
  criarListenerToggle('cfg-alerta-estoque', 'alertaEstoque');
  criarListenerToggle('cfg-alerta-vencimento', 'alertaVencimento');
  criarListenerToggle('cfg-auto-refresh', 'autoRefresh', (v) => {
    document.getElementById('linha-intervalo-refresh').style.display = v ? 'flex' : 'none';
    gerenciarAutoRefresh(v);
  });

  // Selects
  criarListenerSelect('cfg-idioma', 'idioma');
  criarListenerSelect('cfg-formato-data', 'formatoData');
  criarListenerSelect('cfg-duracao-toast', 'duracaoToast', Number);
  criarListenerSelect('cfg-itens-pagina', 'itensPagina', Number);
  criarListenerSelect('cfg-intervalo-refresh', 'intervaloRefresh', Number, () => {
    if (obter('autoRefresh')) gerenciarAutoRefresh(true);
  });

  // Conta
  document.getElementById('btn-alterar-senha').addEventListener('click', abrirModalSenha);
  document.getElementById('btn-logout-config').addEventListener('click', () => {
    if (window.confirm('Deseja realmente sair?')) logout();
  });

  // Outros
  document.getElementById('btn-ajuda').addEventListener('click', abrirModalAjuda);
  document.getElementById('btn-resetar-config').addEventListener('click', resetarConfiguracoes);

  // Modais
  document.getElementById('btn-cancelar-senha').addEventListener('click', fecharModalSenha);
  document.getElementById('modal-senha').addEventListener('click', (e) => {
    if (e.target.id === 'modal-senha') fecharModalSenha();
  });
  document.getElementById('form-senha').addEventListener('submit', salvarSenha);

  document.getElementById('btn-fechar-ajuda').addEventListener('click', fecharModalAjuda);
  document.getElementById('modal-ajuda').addEventListener('click', (e) => {
    if (e.target.id === 'modal-ajuda') fecharModalAjuda();
  });
}

/* ============================================================
   Helpers de binding
   ============================================================ */

function criarListenerToggle(elementoId, chave, callback = null) {
  document.getElementById(elementoId).addEventListener('change', (e) => {
    salvar(chave, e.target.checked);
    if (callback) callback(e.target.checked);
    mostrarMsgSalvo();
  });
}

function criarListenerSelect(elementoId, chave, conversor = (v) => v, callback = null) {
  document.getElementById(elementoId).addEventListener('change', (e) => {
    salvar(chave, conversor(e.target.value));
    if (callback) callback(conversor(e.target.value));
    mostrarMsgSalvo();
  });
}

/* ============================================================
   Aplicadores de configuração
   ============================================================ */

function mudarTema(tema) {
  salvar('tema', tema);
  aplicarTema(tema);
  document.getElementById('tema-claro')?.classList.toggle('ativo', tema === 'claro');
  document.getElementById('tema-escuro')?.classList.toggle('ativo', tema === 'escuro');
  atualizarBotaoTopbar(tema);
  mostrarMsgSalvo();
}

function aplicarTema(tema) {
  document.body.classList.toggle('tema-escuro', tema === 'escuro');
}

/**
 * Alterna claro/escuro a partir de qualquer lugar da tela (usado pelo
 * atalho de tema na topbar, sempre visível, sem precisar abrir Configurações).
 */
export function alternarTema() {
  const atual = obter('tema');
  const novo = atual === 'escuro' ? 'claro' : 'escuro';
  salvar('tema', novo);
  aplicarTema(novo);
  document.getElementById('tema-claro')?.classList.toggle('ativo', novo === 'claro');
  document.getElementById('tema-escuro')?.classList.toggle('ativo', novo === 'escuro');
  atualizarBotaoTopbar(novo);
}

/** Mantém o ícone do botão de tema na topbar (sol/lua) sincronizado com o tema atual. */
export function atualizarBotaoTopbar(tema = obter('tema')) {
  const btn = document.getElementById('btn-tema-topbar');
  if (!btn) return;

  btn.innerHTML = tema === 'escuro'
    ? '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="4.5"/><path d="M12 2.5v2M12 19.5v2M4.2 4.2l1.4 1.4M18.4 18.4l1.4 1.4M2.5 12h2M19.5 12h2M4.2 19.8l1.4-1.4M18.4 5.6l1.4-1.4"/></svg>'
    : '<svg viewBox="0 0 24 24"><path d="M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5Z"/></svg>';
  btn.title = tema === 'escuro' ? 'Mudar para tema claro' : 'Mudar para tema escuro';
}

function aplicarModoCompacto(ativo) {
  document.body.classList.toggle('modo-compacto', ativo);
}

function gerenciarAutoRefresh(ativar) {
  if (timerAutoRefresh) {
    clearInterval(timerAutoRefresh);
    timerAutoRefresh = null;
  }
  if (ativar) {
    const minutos = obter('intervaloRefresh');
    timerAutoRefresh = setInterval(() => {
      // Dispara evento customizado para que o app.js recarregue o dashboard
      window.dispatchEvent(new CustomEvent('autoRefreshDashboard'));
    }, minutos * 60 * 1000);
  }
}

/* ============================================================
   Modal Alterar Senha
   ============================================================ */

function abrirModalSenha() {
  document.getElementById('form-senha').reset();
  document.getElementById('modal-senha').style.display = 'flex';
}

function fecharModalSenha() {
  document.getElementById('modal-senha').style.display = 'none';
}

async function salvarSenha(e) {
  e.preventDefault();

  const usuario = getUsuarioLogado();
  if (!usuario) {
    mostrarToast('Sessão expirada. Faça login novamente.', 'erro');
    return;
  }

  const atual = document.getElementById('senha-atual').value;
  const nova = document.getElementById('senha-nova').value;
  const confirmar = document.getElementById('senha-confirmar').value;

  if (nova !== confirmar) {
    mostrarToast('As senhas não coincidem.', 'erro');
    return;
  }
  if (nova.length < 6) {
    mostrarToast('A nova senha deve ter pelo menos 6 caracteres.', 'erro');
    return;
  }

  const botao = e.target.querySelector('button[type="submit"]');
  const textoOriginal = botao.textContent;
  botao.disabled = true;
  botao.textContent = 'Salvando...';

  try {
    await usuariosApi.alterarSenha(usuario.id, { senhaAtual: atual, novaSenha: nova });
    mostrarToast('Senha alterada com sucesso.', 'sucesso');
    fecharModalSenha();
  } catch (erro) {
    mostrarToast(erro.message || 'Não foi possível alterar a senha.', 'erro');
    console.error(erro);
  } finally {
    botao.disabled = false;
    botao.textContent = textoOriginal;
  }
}

/* ============================================================
   Modal Ajuda
   ============================================================ */

function abrirModalAjuda() {
  document.getElementById('modal-ajuda').style.display = 'flex';
}

function fecharModalAjuda() {
  document.getElementById('modal-ajuda').style.display = 'none';
}

/* ============================================================
   Resetar configurações
   ============================================================ */

function resetarConfiguracoes() {
  if (!window.confirm('Restaurar todas as configurações para os valores padrão?')) return;

  Object.keys(PADROES).forEach(chave => {
    localStorage.removeItem(CHAVE_PREFIX + chave);
  });

  aplicarTema('claro');
  aplicarModoCompacto(false);
  gerenciarAutoRefresh(false);
  carregarValoresNaInterface();
  mostrarToast('Configurações restauradas para o padrão.', 'sucesso');
}

/* ============================================================
   Mensagem de salvo automático
   ============================================================ */

let timerMsgSalvo;
function mostrarMsgSalvo() {
  const msg = document.getElementById('config-salvo-msg');
  if (!msg) return;
  msg.style.display = 'block';
  clearTimeout(timerMsgSalvo);
  timerMsgSalvo = setTimeout(() => { msg.style.display = 'none'; }, 2500);
}