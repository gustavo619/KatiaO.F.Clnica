/**
 * Gerenciamento de sessão do usuário logado.
 * Guarda o token JWT e os dados básicos do usuário no localStorage,
 * para sobreviver a recarregamentos de página.
 *
 * Sessão expira 2 horas após o LOGIN (não após a última atividade, e não
 * reinicia ao recarregar a página ou navegar). Isso é só a camada de
 * experiência do usuário (desloga e manda pro login com uma mensagem
 * clara); a segurança de verdade é o JWT em si, que o backend expira no
 * mesmo prazo (app.jwt.expiration-ms) e rejeita sozinho, independente do
 * que o JavaScript fizer.
 */

const CHAVE_TOKEN = 'token';
const CHAVE_USUARIO = 'usuario';
const CHAVE_LOGIN_EM = 'loginEm';
const CHAVE_MOTIVO_LOGOUT = 'motivoLogout';

export const SESSAO_DURACAO_MS = 7200000; // 2 horas

/**
 * Salva a sessão a partir da resposta de POST /auth/login:
 * { token, usuarioId, nome, email, role }
 */
export function salvarSessao(dadosLogin) {
  localStorage.setItem(CHAVE_TOKEN, dadosLogin.token);
  localStorage.setItem(CHAVE_USUARIO, JSON.stringify({
    id: dadosLogin.usuarioId,
    nome: dadosLogin.nome,
    email: dadosLogin.email,
    role: dadosLogin.role
  }));
  localStorage.setItem(CHAVE_LOGIN_EM, String(Date.now()));
}

export function getToken() {
  return localStorage.getItem(CHAVE_TOKEN);
}

export function getUsuarioLogado() {
  const raw = localStorage.getItem(CHAVE_USUARIO);
  return raw ? JSON.parse(raw) : null;
}

/** True se já passaram 2h desde o login (funciona mesmo se o navegador foi fechado e reaberto, pois lê do localStorage). */
export function sessaoExpirada() {
  const loginEm = Number(localStorage.getItem(CHAVE_LOGIN_EM));
  if (!loginEm) return false; // sem registro de login (ex.: sessão antiga antes dessa mudança) -> deixa o JWT decidir
  return (Date.now() - loginEm) > SESSAO_DURACAO_MS;
}

export function estaLogado() {
  if (!getToken()) return false;
  if (sessaoExpirada()) {
    logout('expirada');
    return false;
  }
  return true;
}

export function isAdmin() {
  const usuario = getUsuarioLogado();
  return usuario?.role === 'ADMIN';
}

/**
 * @param {string} [motivo] - se 'expirada', o login.html mostra a mensagem
 * de sessão expirada; qualquer outro valor (ou omitido) é logout normal/manual.
 */
export function logout(motivo) {
  localStorage.removeItem(CHAVE_TOKEN);
  localStorage.removeItem(CHAVE_USUARIO);
  localStorage.removeItem(CHAVE_LOGIN_EM);
  if (motivo === 'expirada') {
    localStorage.setItem(CHAVE_MOTIVO_LOGOUT, 'expirada');
  }
  window.location.href = 'login.html';
}

/** Lido pelo login.html para exibir "Sua sessão expirou..."; consome (remove) a flag para não reaparecer depois. */
export function consumirMotivoLogoutExpirado() {
  const motivo = localStorage.getItem(CHAVE_MOTIVO_LOGOUT);
  localStorage.removeItem(CHAVE_MOTIVO_LOGOUT);
  return motivo === 'expirada';
}

/**
 * Use no topo de páginas protegidas (ex.: estoque.html) para
 * redirecionar quem não estiver logado (ou com sessão de 2h vencida)
 * de volta para o login.
 */
export function exigirLogin() {
  if (!estaLogado()) {
    window.location.href = 'login.html';
  }
}

/**
 * Liga um verificador periódico da sessão (a cada 30s) enquanto a página
 * estiver aberta, para derrubar o usuário assim que completar 2h sem
 * precisar esperar a próxima chamada de API. Chame uma vez, em páginas
 * protegidas, logo após exigirLogin().
 */
export function iniciarMonitorSessao() {
  setInterval(() => {
    if (getToken() && sessaoExpirada()) {
      logout('expirada');
    }
  }, 30000);
}
