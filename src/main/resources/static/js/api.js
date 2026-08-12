import { getToken, logout } from './auth.js';

// Aponta explicitamente para a API. Usar URL absoluta (em vez de relativa)
// é proposital: mesmo que o HTML seja aberto de outro lugar (Live Server,
// file://, uma cópia separada dos arquivos, etc.), as chamadas continuam
// indo para a API certa em vez de silenciosamente baterem no host errado.
// Se um dia publicar em outro host/porta, troque aqui.
const BASE_URL = 'http://localhost:8080';

/**
 * Wrapper único de fetch para toda a aplicação:
 * - injeta automaticamente o header Authorization quando há token;
 * - converte o corpo de erro do backend ({ mensagem, campos }) em Error;
 * - se a API responder 401 fora do login, derruba a sessão e manda pro login
 *   (token expirado/ inválido).
 */
async function apiRequest(path, { method = 'GET', body, autenticado = true } = {}) {
  const headers = { 'Content-Type': 'application/json' };

  if (autenticado) {
    const token = getToken();
    if (token) headers['Authorization'] = `Bearer ${token}`;
  }

  const resposta = await fetch(`${BASE_URL}${path}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined
  });

  if (resposta.status === 204) return null;

  const dados = await resposta.json().catch(() => null);

  if (!resposta.ok) {
    if (resposta.status === 401 && autenticado) {
      logout('expirada');
    }
    const mensagem = dados?.mensagem || 'Erro inesperado ao comunicar com o servidor.';
    const erro = new Error(mensagem);
    erro.campos = dados?.campos;
    erro.status = resposta.status;
    throw erro;
  }

  return dados;
}

export const authApi = {
  /**
   * POST /auth/login — autenticado: false porque ainda não existe token
   * nessa etapa (é justamente o login que vai gerar um).
   */
  login(email, senha) {
    return apiRequest('/auth/login', {
      method: 'POST',
      body: { email, senha },
      autenticado: false
    });
  }
};

export const dashboardApi = {
  obterIndicadores() {
    return apiRequest('/dashboard');
  }
};

export const produtosApi = {
  listar() {
    return apiRequest('/produtos');
  },
  buscarPorId(id) {
    return apiRequest(`/produtos/${id}`);
  },
  criar(dto) {
    return apiRequest('/produtos', { method: 'POST', body: dto });
  },
  atualizar(id, dto) {
    return apiRequest(`/produtos/${id}`, { method: 'PUT', body: dto });
  },
  excluir(id) {
    return apiRequest(`/produtos/${id}`, { method: 'DELETE' });
  }
};

export const graficosApi = {
  fluxoSemanal() {
    return apiRequest('/dashboard/graficos/fluxo-semanal');
  },
  fluxoMensal() {
    return apiRequest('/dashboard/graficos/fluxo-mensal');
  },
  produtosMaisVendidos(limite = 5) {
    return apiRequest(`/dashboard/graficos/produtos-mais-vendidos?limite=${limite}`);
  },
  produtosMenosVendidos(limite = 5) {
    return apiRequest(`/dashboard/graficos/produtos-menos-vendidos?limite=${limite}`);
  },
  categorias() {
    return apiRequest('/dashboard/graficos/categorias');
  },
  proximosVencimento() {
    return apiRequest('/dashboard/graficos/proximos-vencimento');
  }
};

export const movimentacoesApi = {
  registrarEntrada(dto) {
    return apiRequest('/movimentacoes/entrada', { method: 'POST', body: dto });
  },
  registrarSaida(dto) {
    return apiRequest('/movimentacoes/saida', { method: 'POST', body: dto });
  },
  listarHistorico({ produtoId, tipo, dataInicio, dataFim } = {}) {
    const params = new URLSearchParams();
    if (produtoId) params.set('produtoId', produtoId);
    if (tipo) params.set('tipo', tipo);
    if (dataInicio) params.set('dataInicio', dataInicio);
    if (dataFim) params.set('dataFim', dataFim);
    const query = params.toString();
    return apiRequest(`/movimentacoes${query ? `?${query}` : ''}`);
  }
};

export const pacientesApi = {
  /** Lista simples (ativos), usada no select da tela de Saída. */
  listar() {
    return apiRequest('/pacientes');
  },
  /** Busca paginada/filtrada, usada na tela de gestão de pacientes. */
  buscar({ busca, ativo, page = 0, size = 10 } = {}) {
    const params = new URLSearchParams({ page, size, sort: 'nome,asc' });
    if (busca) params.set('busca', busca);
    if (ativo !== undefined && ativo !== '') params.set('ativo', ativo);
    return apiRequest(`/pacientes/busca?${params.toString()}`);
  },
  buscarPorId(id) {
    return apiRequest(`/pacientes/${id}`);
  },
  criar(dto) {
    return apiRequest('/pacientes', { method: 'POST', body: dto });
  },
  atualizar(id, dto) {
    return apiRequest(`/pacientes/${id}`, { method: 'PUT', body: dto });
  },
  excluir(id) {
    return apiRequest(`/pacientes/${id}`, { method: 'DELETE' });
  }
};

export const lotesApi = {
  listar() {
    return apiRequest('/lotes');
  }
};

export const usuariosApi = {
  listar() {
    return apiRequest('/usuarios');
  },
  alterarSenha(id, dto) {
    return apiRequest(`/usuarios/${id}/senha`, { method: 'PUT', body: dto });
  }
};

export const consultasApi = {
  listarTimeline(pacienteId) {
    return apiRequest(`/pacientes/${pacienteId}/consultas`);
  },
  criar(pacienteId, dto) {
    return apiRequest(`/pacientes/${pacienteId}/consultas`, { method: 'POST', body: dto });
  }
};

export const agendaApi = {
  listar(inicio, fim) {
    return apiRequest(`/agenda/consultas?inicio=${inicio}&fim=${fim}`);
  },
  criar(dto) {
    return apiRequest('/agenda/consultas', { method: 'POST', body: dto });
  },
  atualizar(consultaId, dto) {
    return apiRequest(`/agenda/consultas/${consultaId}`, { method: 'PATCH', body: dto });
  }
};

/**
 * Anexos de imagem de exame. Usa fetch "cru" (não o apiRequest genérico)
 * porque upload é multipart/form-data e download é binário — os dois
 * fogem do padrão JSON do resto da API. Mesmo assim, todo request carrega
 * o Authorization Bearer, então o arquivo nunca fica público.
 */
export const exameAnexosApi = {
  listar(consultaId) {
    return apiRequest(`/consultas/${consultaId}/anexos`);
  },

  async upload(consultaId, arquivos) {
    const formData = new FormData();
    for (const arquivo of arquivos) formData.append('arquivos', arquivo);

    const token = getToken();
    const resposta = await fetch(`${BASE_URL}/consultas/${consultaId}/anexos`, {
      method: 'POST',
      headers: token ? { Authorization: `Bearer ${token}` } : {},
      body: formData
    });

    if (!resposta.ok) {
      const dados = await resposta.json().catch(() => null);
      if (resposta.status === 401) logout('expirada');
      throw new Error(dados?.mensagem || 'Não foi possível enviar os exames.');
    }

    return resposta.json();
  },

  /** Retorna uma URL de blob local (revogável) pronta pra usar em <img src>, já autenticada. */
  async buscarImagemComoUrl(caminho) {
    const token = getToken();
    const resposta = await fetch(`${BASE_URL}${caminho}`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {}
    });

    if (!resposta.ok) {
      if (resposta.status === 401) logout('expirada');
      throw new Error('Não foi possível carregar a imagem do exame.');
    }

    const blob = await resposta.blob();
    return URL.createObjectURL(blob);
  },

  excluir(consultaId, anexoId) {
    return apiRequest(`/consultas/${consultaId}/anexos/${anexoId}`, { method: 'DELETE' });
  }
};

function montarQuery({ periodo, dataInicio, dataFim } = {}) {
  const params = new URLSearchParams();
  if (periodo) params.set('periodo', periodo);
  if (dataInicio) params.set('dataInicio', dataInicio);
  if (dataFim) params.set('dataFim', dataFim);
  return params.toString();
}

/**
 * Download de arquivo binário (PDF/Excel) — não usa apiRequest porque a
 * resposta não é JSON. Lê o nome do arquivo do header Content-Disposition
 * (o backend já manda isso) e dispara o download no navegador.
 */
async function baixarArquivo(path) {
  const headers = {};
  const token = getToken();
  if (token) headers['Authorization'] = `Bearer ${token}`;

  const resposta = await fetch(`${BASE_URL}${path}`, { headers });

  if (!resposta.ok) {
    let mensagem = 'Não foi possível gerar o arquivo.';
    try {
      const dados = await resposta.json();
      mensagem = dados?.mensagem || mensagem;
    } catch { /* corpo não era JSON, mantém mensagem padrão */ }
    if (resposta.status === 401) logout('expirada');
    throw new Error(mensagem);
  }

  const blob = await resposta.blob();
  const disposition = resposta.headers.get('Content-Disposition') || '';
  const nomeArquivo = disposition.match(/filename="?([^"]+)"?/)?.[1] || 'relatorio';

  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = nomeArquivo;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

export const relatoriosApi = {
  gerar(filtros) {
    return apiRequest(`/relatorios?${montarQuery(filtros)}`);
  },
  exportarPdf(filtros) {
    return baixarArquivo(`/relatorios/exportar/pdf?${montarQuery(filtros)}`);
  },
  exportarExcel(filtros) {
    return baixarArquivo(`/relatorios/exportar/excel?${montarQuery(filtros)}`);
  }
};

// Exportado para reaproveitamento por outros módulos.
export { apiRequest, BASE_URL };
