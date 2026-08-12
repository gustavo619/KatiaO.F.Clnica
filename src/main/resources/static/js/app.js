import { exigirLogin, getUsuarioLogado, logout, iniciarMonitorSessao } from './auth.js';
import { dashboardApi, produtosApi, graficosApi, movimentacoesApi, pacientesApi, relatoriosApi, lotesApi, usuariosApi, consultasApi, exameAnexosApi, agendaApi } from './api.js';
import { mostrarToast } from './toast.js';
import { inicializarConfiguracoes, prepararConfiguracoes, getItensPorPagina, alternarTema } from './configuracoes.js';

exigirLogin();
iniciarMonitorSessao();

const formatoMoeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

const STATUS_VISUAL = {
  NORMAL: { classe: 'status-ok', texto: 'Em estoque' },
  ESTOQUE_BAIXO: { classe: 'status-low', texto: 'Baixo' },
  PROXIMO_VALIDADE: { classe: 'status-proximo', texto: 'Vence em breve' },
  VENCIDO: { classe: 'status-vencido', texto: 'Vencido' }
};

const CATEGORIA_LABEL = {
  INJETAVEIS: 'Injetáveis',
  MATERIAL_DESCARTAVEL: 'Material Descartável',
  HIGIENE_LIMPEZA: 'Higiene/Limpeza',
  MEDICAMENTOS: 'Medicamentos',
  COSMETICOS: 'Cosméticos'
};

const TIPO_MOVIMENTACAO_LABEL = {
  ENTRADA: '📥 Entrada',
  SAIDA: '📤 Saída'
};

const SEXO_LABEL = { MASCULINO: 'Masculino', FEMININO: 'Feminino', OUTRO: 'Outro' };
const ESTADO_CIVIL_LABEL = {
  SOLTEIRO: 'Solteiro(a)', CASADO: 'Casado(a)', DIVORCIADO: 'Divorciado(a)',
  VIUVO: 'Viúvo(a)', UNIAO_ESTAVEL: 'União estável'
};
const TIPO_SANGUINEO_LABEL = {
  A_POSITIVO: 'A+', A_NEGATIVO: 'A-', B_POSITIVO: 'B+', B_NEGATIVO: 'B-',
  AB_POSITIVO: 'AB+', AB_NEGATIVO: 'AB-', O_POSITIVO: 'O+', O_NEGATIVO: 'O-'
};

// Cache em memória da última listagem carregada — evita refazer a
// requisição a cada tecla digitada na busca.
let produtosCache = [];
let graficoFluxo = null;
let graficoVendas = null;
let graficoFluxoMensal = null;
let graficoMenosVendidos = null;
let graficoValorCategoria = null;
let graficoEstoqueCategoria = null;
let graficoVencimento = null;

document.addEventListener('DOMContentLoaded', () => {
  inicializarConfiguracoes();
  exibirUsuarioLogado();
  configurarEventos();
  carregarTudo();
});

function exibirUsuarioLogado() {
  const usuario = getUsuarioLogado();
  const elemento = document.getElementById('usuario-logado');
  if (usuario && elemento) {
    elemento.innerHTML = `<svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="3.5"/><path d="M4.5 20c.8-4 3.6-6 7.5-6s6.7 2 7.5 6"/></svg>${usuario.nome.split(' ')[0]}`;
  }
}

async function carregarTudo() {
  await Promise.all([
    carregarDashboard(),
    carregarProdutos(),
    carregarGraficos()
  ]);
}

/* ============================================================
   DASHBOARD (cards + alertas)
   ============================================================ */

async function carregarDashboard() {
  marcarCardsCarregando(true);
  try {
    const dados = await dashboardApi.obterIndicadores();

    document.getElementById('card-total-produtos').textContent = dados.totalProdutos;
    document.getElementById('card-itens-baixa').textContent = dados.produtosEstoqueBaixo;
    document.getElementById('card-entradas-mes').textContent = dados.entradasDoMes;
    document.getElementById('card-valor-estoque').textContent = formatoMoeda.format(dados.valorTotalEstoque);
    document.getElementById('card-vencidos').textContent = dados.produtosVencidos;
    document.getElementById('card-vence-30').textContent = dados.produtosProximosDoVencimento;
    document.getElementById('card-vence-60').textContent = dados.produtosVencimento60Dias;
    document.getElementById('card-vence-90').textContent = dados.produtosVencimento90Dias;
    document.getElementById('card-total-pacientes').textContent = dados.totalPacientes;
    document.getElementById('card-consultas-hoje').textContent = dados.consultasHoje;
    document.getElementById('card-consultas-mes').textContent = dados.consultasMes;

    renderAlertas(dados);
  } catch (erro) {
    mostrarToast('Não foi possível carregar os indicadores do dashboard.', 'erro');
    console.error(erro);
  } finally {
    marcarCardsCarregando(false);
  }
}

function marcarCardsCarregando(carregando) {
  ['card-total-produtos', 'card-itens-baixa', 'card-entradas-mes', 'card-valor-estoque',
   'card-vencidos', 'card-vence-30', 'card-vence-60', 'card-vence-90',
   'card-total-pacientes', 'card-consultas-hoje', 'card-consultas-mes'].forEach(id => {
    document.getElementById(id)?.classList.toggle('skeleton', carregando);
  });
}

function renderAlertas(dados) {
  const secao = document.getElementById('secao-alertas');
  if (!secao) return;

  const alertas = [];

  if (dados.produtosEstoqueBaixo > 0) {
    alertas.push(`<div class="alert warning">⚠️ ${dados.produtosEstoqueBaixo} produto(s) com estoque baixo</div>`);
  }
  if (dados.produtosVencidos > 0) {
    alertas.push(`<div class="alert warning">🚫 ${dados.produtosVencidos} lote(s) vencido(s)</div>`);
  }
  if (dados.produtosProximosDoVencimento > 0) {
    alertas.push(`<div class="alert warning">⏰ ${dados.produtosProximosDoVencimento} lote(s) próximos do vencimento</div>`);
  }
  if (alertas.length === 0) {
    alertas.push(`<div class="alert success">✅ Nenhum alerta no momento — estoque sob controle</div>`);
  }

  secao.innerHTML = alertas.join('');
}

/* ============================================================
   TABELA DE PRODUTOS
   ============================================================ */

async function carregarProdutos() {
  const corpo = document.getElementById('tabela-produtos-body');
  corpo.innerHTML = linhasEsqueleto(3);

  try {
    produtosCache = await produtosApi.listar();
    renderTabela(produtosCache);
  } catch (erro) {
    corpo.innerHTML = `<tr><td colspan="6" class="tabela-vazia">Erro ao carregar produtos.</td></tr>`;
    mostrarToast('Não foi possível carregar a lista de produtos.', 'erro');
    console.error(erro);
  }
}

function linhasEsqueleto(qtd) {
  return Array.from({ length: qtd }).map(() => `
    <tr>
      <td class="skeleton">produto</td>
      <td class="skeleton">categoria</td>
      <td class="skeleton">0</td>
      <td class="skeleton">status</td>
      <td class="skeleton">preço</td>
      <td class="skeleton">ações</td>
    </tr>
  `).join('');
}

function renderTabela(lista) {
  const corpo = document.getElementById('tabela-produtos-body');

  if (!lista.length) {
    corpo.innerHTML = `<tr><td colspan="6" class="tabela-vazia">Nenhum produto encontrado.</td></tr>`;
    return;
  }

  corpo.innerHTML = lista.map(produto => {
    const status = STATUS_VISUAL[produto.status] || STATUS_VISUAL.NORMAL;
    return `
      <tr data-id="${produto.id}">
        <td>${escapeHtml(produto.nome)}</td>
        <td>${CATEGORIA_LABEL[produto.categoria] || produto.categoria}</td>
        <td>${produto.quantidadeAtual}</td>
        <td><span class="status ${status.classe}">${status.texto}</span></td>
        <td>${formatoMoeda.format(produto.valorUnitario)}</td>
        <td class="actions">
          <button class="acao-btn acao-editar" data-id="${produto.id}" title="Editar">✏️</button>
          <button class="acao-btn acao-excluir" data-id="${produto.id}" title="Excluir">🗑️</button>
        </td>
      </tr>
    `;
  }).join('');
}

function escapeHtml(texto) {
  const div = document.createElement('div');
  div.textContent = texto;
  return div.innerHTML;
}

function filtrarProdutos(termo) {
  const termoLower = termo.trim().toLowerCase();
  if (!termoLower) return produtosCache;
  return produtosCache.filter(p => p.nome.toLowerCase().includes(termoLower));
}

/* ============================================================
   MODAL DE CADASTRO / EDIÇÃO
   ============================================================ */

function abrirModal(produto = null) {
  const modal = document.getElementById('modal-produto');
  const titulo = document.getElementById('modal-titulo');
  const form = document.getElementById('form-produto');

  form.reset();
  document.getElementById('produto-id').value = produto?.id || '';
  titulo.textContent = produto ? 'Editar Produto' : 'Cadastrar Novo Produto';

  if (produto) {
    document.getElementById('campo-nome').value = produto.nome;
    document.getElementById('campo-categoria').value = produto.categoria;
    document.getElementById('campo-unidade').value = produto.unidadeMedida;
    document.getElementById('campo-estoque-minimo').value = produto.estoqueMinimo;
    document.getElementById('campo-valor-unitario').value = produto.valorUnitario;
  }

  modal.style.display = 'flex';
}

function fecharModal() {
  document.getElementById('modal-produto').style.display = 'none';
}

async function salvarProduto(evento) {
  evento.preventDefault();

  const id = document.getElementById('produto-id').value;
  const dto = {
    nome: document.getElementById('campo-nome').value.trim(),
    categoria: document.getElementById('campo-categoria').value,
    unidadeMedida: document.getElementById('campo-unidade').value,
    estoqueMinimo: Number(document.getElementById('campo-estoque-minimo').value),
    valorUnitario: Number(document.getElementById('campo-valor-unitario').value)
  };

  const botaoSalvar = document.getElementById('btn-salvar-produto');
  botaoSalvar.disabled = true;
  botaoSalvar.textContent = 'Salvando...';

  try {
    if (id) {
      await produtosApi.atualizar(id, dto);
      mostrarToast('Produto atualizado com sucesso.', 'sucesso');
    } else {
      await produtosApi.criar(dto);
      mostrarToast('Produto cadastrado com sucesso.', 'sucesso');
    }
    fecharModal();
    await Promise.all([carregarProdutos(), carregarDashboard()]);
  } catch (erro) {
    mostrarToast(erro.message || 'Erro ao salvar produto.', 'erro');
    console.error(erro);
  } finally {
    botaoSalvar.disabled = false;
    botaoSalvar.textContent = 'Salvar Produto';
  }
}

async function excluirProduto(id) {
  const produto = produtosCache.find(p => String(p.id) === String(id));
  const confirmou = window.confirm(`Excluir o produto "${produto?.nome || ''}"? Esta ação pode ser revertida apenas pelo administrador.`);
  if (!confirmou) return;

  try {
    await produtosApi.excluir(id);
    mostrarToast('Produto excluído.', 'sucesso');
    await Promise.all([carregarProdutos(), carregarDashboard()]);
  } catch (erro) {
    mostrarToast(erro.message || 'Erro ao excluir produto.', 'erro');
    console.error(erro);
  }
}

/* ============================================================
   GRÁFICOS (Chart.js)
   ============================================================ */

async function carregarGraficos() {
  try {
    const [fluxo, maisVendidos, fluxoMensal, menosVendidos, categorias, vencimento] = await Promise.all([
      graficosApi.fluxoSemanal(),
      graficosApi.produtosMaisVendidos(5),
      graficosApi.fluxoMensal(),
      graficosApi.produtosMenosVendidos(5),
      graficosApi.categorias(),
      graficosApi.proximosVencimento()
    ]);
    renderGraficoFluxo(fluxo);
    renderGraficoVendas(maisVendidos);
    renderGraficoFluxoMensal(fluxoMensal);
    renderGraficoMenosVendidos(menosVendidos);
    renderGraficosCategoria(categorias);
    renderGraficoVencimento(vencimento);
  } catch (erro) {
    mostrarToast('Não foi possível carregar os gráficos.', 'erro');
    console.error(erro);
  }
}

function renderGraficoFluxo(dados) {
  const canvas = document.getElementById('fluxoChart');
  if (!canvas) return;

  const labels = dados.map(d => new Date(d.data).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' }));

  const config = {
    type: 'line',
    data: {
      labels,
      datasets: [
        { label: 'Entradas', data: dados.map(d => d.entradas), borderColor: '#16a34a', backgroundColor: 'rgba(22,163,74,.12)', tension: .35, fill: true },
        { label: 'Saídas', data: dados.map(d => d.saidas), borderColor: '#ff4f87', backgroundColor: 'rgba(255,79,135,.12)', tension: .35, fill: true }
      ]
    },
    options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }
  };

  if (graficoFluxo) {
    graficoFluxo.data = config.data;
    graficoFluxo.update();
  } else {
    graficoFluxo = new Chart(canvas, config);
  }
}

function renderGraficoVendas(dados) {
  const canvas = document.getElementById('vendasChart');
  if (!canvas) return;

  const config = {
    type: 'bar',
    data: {
      labels: dados.map(d => d.produtoNome),
      datasets: [{
        label: 'Quantidade vendida',
        data: dados.map(d => d.quantidadeVendida),
        backgroundColor: '#ff7aa5',
        borderRadius: 8
      }]
    },
    options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } }
  };

  if (graficoVendas) {
    graficoVendas.data = config.data;
    graficoVendas.update();
  } else {
    graficoVendas = new Chart(canvas, config);
  }
}

function renderGraficoFluxoMensal(dados) {
  const canvas = document.getElementById('fluxoMensalChart');
  if (!canvas) return;

  const config = {
    type: 'line',
    data: {
      labels: dados.map(d => d.mes),
      datasets: [
        { label: 'Entradas', data: dados.map(d => d.entradas), borderColor: '#16a34a', backgroundColor: 'rgba(22,163,74,.1)', tension: .35, fill: true },
        { label: 'Saídas', data: dados.map(d => d.saidas), borderColor: '#ff4f87', backgroundColor: 'rgba(255,79,135,.1)', tension: .35, fill: true }
      ]
    },
    options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }
  };

  if (graficoFluxoMensal) { graficoFluxoMensal.data = config.data; graficoFluxoMensal.update(); }
  else graficoFluxoMensal = new Chart(canvas, config);
}

function renderGraficoMenosVendidos(dados) {
  const canvas = document.getElementById('menosVendidosChart');
  if (!canvas) return;

  const config = {
    type: 'bar',
    data: {
      labels: dados.map(d => d.produtoNome),
      datasets: [{ label: 'Quantidade vendida', data: dados.map(d => d.quantidadeVendida), backgroundColor: '#ffb1ca', borderRadius: 8 }]
    },
    options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } }
  };

  if (graficoMenosVendidos) { graficoMenosVendidos.data = config.data; graficoMenosVendidos.update(); }
  else graficoMenosVendidos = new Chart(canvas, config);
}

const CORES_CATEGORIA = ['#ff4f87', '#ff8ab5', '#ff6ea3', '#ffb1ca', '#d6336c'];

function renderGraficosCategoria(dados) {
  const canvasValor = document.getElementById('valorCategoriaChart');
  const canvasEstoque = document.getElementById('estoqueCategoriaChart');
  if (!canvasValor || !canvasEstoque) return;

  const labels = dados.map(d => CATEGORIA_LABEL[d.categoria] || d.categoria);

  const configValor = {
    type: 'doughnut',
    data: { labels, datasets: [{ data: dados.map(d => d.valorTotal), backgroundColor: CORES_CATEGORIA }] },
    options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }
  };

  const configEstoque = {
    type: 'bar',
    data: { labels, datasets: [{ label: 'Unidades em estoque', data: dados.map(d => d.quantidadeTotal), backgroundColor: '#ff7aa5', borderRadius: 8 }] },
    options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } }
  };

  if (graficoValorCategoria) { graficoValorCategoria.data = configValor.data; graficoValorCategoria.update(); }
  else graficoValorCategoria = new Chart(canvasValor, configValor);

  if (graficoEstoqueCategoria) { graficoEstoqueCategoria.data = configEstoque.data; graficoEstoqueCategoria.update(); }
  else graficoEstoqueCategoria = new Chart(canvasEstoque, configEstoque);
}

function renderGraficoVencimento(dados) {
  const canvas = document.getElementById('vencimentoChart');
  if (!canvas) return;

  if (!dados.length) {
    canvas.parentElement.innerHTML = '<p class="tabela-vazia">Nenhum lote vencendo nos próximos 30 dias. ✅</p>';
    return;
  }

  const config = {
    type: 'bar',
    data: {
      labels: dados.map(d => `${d.produtoNome} (${d.numeroLote})`),
      datasets: [{
        label: 'Dias restantes',
        data: dados.map(d => d.diasRestantes),
        backgroundColor: dados.map(d => d.diasRestantes <= 7 ? '#dc2626' : '#f59e0b'),
        borderRadius: 8
      }]
    },
    options: {
      indexAxis: 'y',
      responsive: true,
      maintainAspectRatio: false,
      plugins: { legend: { display: false } }
    }
  };

  if (graficoVencimento) { graficoVencimento.data = config.data; graficoVencimento.update(); }
  else graficoVencimento = new Chart(canvas, config);
}

/* ============================================================
   NAVEGAÇÃO ENTRE TELAS
   ============================================================ */

function configurarNavegacao() {
  document.querySelectorAll('.menu a[data-view]').forEach(link => {
    link.addEventListener('click', (e) => {
      e.preventDefault();
      const view = link.dataset.view;

      document.querySelectorAll('.menu a').forEach(a => a.classList.remove('active'));
      link.classList.add('active');

      document.querySelectorAll('.view').forEach(secao => secao.classList.add('view-oculta'));
      document.getElementById(`view-${view}`)?.classList.remove('view-oculta');

      if (view === 'entrada') prepararFormularioEntrada();
      if (view === 'saida') prepararFormularioSaida();
      if (view === 'historico') prepararHistorico();
      if (view === 'relatorios') prepararRelatorios();
      if (view === 'validades') prepararValidades();
      if (view === 'pacientes') prepararPacientes();
      if (view === 'agenda') prepararAgenda();
      if (view === 'configuracoes') prepararConfiguracoes();
    });
  });
}

/* ============================================================
   ENTRADA DE ESTOQUE
   ============================================================ */

async function prepararFormularioEntrada() {
  await popularSelectProdutos(document.getElementById('entrada-produto'));
}

async function registrarEntrada(evento) {
  evento.preventDefault();

  const dto = {
    produtoId: Number(document.getElementById('entrada-produto').value),
    quantidade: Number(document.getElementById('entrada-quantidade').value),
    numeroLote: document.getElementById('entrada-lote').value.trim(),
    dataValidade: document.getElementById('entrada-validade').value,
    dataFabricacao: document.getElementById('entrada-fabricacao').value || null,
    fabricante: document.getElementById('entrada-fabricante').value.trim(),
    fornecedor: document.getElementById('entrada-fornecedor').value.trim() || null,
    registroAnvisa: document.getElementById('entrada-anvisa').value.trim() || null,
    valor: Number(document.getElementById('entrada-valor').value),
    motivo: document.getElementById('entrada-motivo').value.trim() || null
  };

  const botao = document.getElementById('btn-registrar-entrada');
  botao.disabled = true;
  botao.textContent = 'Registrando...';

  try {
    await movimentacoesApi.registrarEntrada(dto);
    mostrarToast('Entrada registrada com sucesso.', 'sucesso');
    document.getElementById('form-entrada').reset();
    await Promise.all([carregarDashboard(), carregarProdutos()]);
  } catch (erro) {
    mostrarToast(erro.message || 'Erro ao registrar entrada.', 'erro');
    console.error(erro);
  } finally {
    botao.disabled = false;
    botao.textContent = 'Registrar Entrada';
  }
}

/* ============================================================
   SAÍDA DE ESTOQUE
   ============================================================ */

async function prepararFormularioSaida() {
  await Promise.all([
    popularSelectProdutos(document.getElementById('saida-produto')),
    popularSelectPacientes(document.getElementById('saida-paciente'))
  ]);
}

async function registrarSaida(evento) {
  evento.preventDefault();

  const pacienteId = document.getElementById('saida-paciente').value;
  const dto = {
    produtoId: Number(document.getElementById('saida-produto').value),
    quantidade: Number(document.getElementById('saida-quantidade').value),
    pacienteId: pacienteId ? Number(pacienteId) : null,
    motivo: document.getElementById('saida-motivo').value.trim() || null
  };

  const botao = document.getElementById('btn-registrar-saida');
  botao.disabled = true;
  botao.textContent = 'Registrando...';

  try {
    await movimentacoesApi.registrarSaida(dto);
    mostrarToast('Saída registrada com sucesso.', 'sucesso');
    document.getElementById('form-saida').reset();
    await Promise.all([carregarDashboard(), carregarProdutos()]);
  } catch (erro) {
    mostrarToast(erro.message || 'Erro ao registrar saída.', 'erro');
    console.error(erro);
  } finally {
    botao.disabled = false;
    botao.textContent = 'Registrar Saída';
  }
}

/* ============================================================
   SELECTS COMPARTILHADOS (produto / paciente)
   ============================================================ */

async function popularSelectProdutos(select) {
  if (!select) return;
  if (!produtosCache.length) {
    try { produtosCache = await produtosApi.listar(); } catch (erro) { console.error(erro); }
  }
  const valorAtual = select.value;
  select.innerHTML = produtosCache
      .filter(p => p.ativo)
      .map(p => `<option value="${p.id}">${escapeHtml(p.nome)}</option>`)
      .join('');
  if (valorAtual) select.value = valorAtual;
}

async function popularSelectPacientes(select) {
  if (!select) return;
  try {
    const pacientes = await pacientesApi.listar();
    select.innerHTML = '<option value="">— Não vincular a um paciente —</option>'
        + pacientes.map(p => `<option value="${p.id}">${escapeHtml(p.nome)}</option>`).join('');
  } catch (erro) {
    mostrarToast('Não foi possível carregar a lista de pacientes.', 'erro');
    console.error(erro);
  }
}

/* ============================================================
   HISTÓRICO DE MOVIMENTAÇÕES
   ============================================================ */

async function prepararHistorico() {
  await popularSelectProdutos(document.getElementById('historico-filtro-produto'));
  // O select de histórico tem uma opção extra ("Todos os produtos") que
  // popularSelectProdutos não conhece — adiciona de volta no topo.
  const select = document.getElementById('historico-filtro-produto');
  select.insertAdjacentHTML('afterbegin', '<option value="">Todos os produtos</option>');
  select.value = '';

  await carregarHistorico();
}

async function carregarHistorico() {
  const corpo = document.getElementById('tabela-historico-body');
  corpo.innerHTML = `<tr><td colspan="8" class="tabela-vazia">Carregando...</td></tr>`;

  const filtros = {
    produtoId: document.getElementById('historico-filtro-produto').value || undefined,
    tipo: document.getElementById('historico-filtro-tipo').value || undefined,
    dataInicio: document.getElementById('historico-filtro-inicio').value || undefined,
    dataFim: document.getElementById('historico-filtro-fim').value || undefined
  };

  try {
    const movimentos = await movimentacoesApi.listarHistorico(filtros);

    if (!movimentos.length) {
      corpo.innerHTML = `<tr><td colspan="8" class="tabela-vazia">Nenhuma movimentação encontrada para o filtro selecionado.</td></tr>`;
      return;
    }

    corpo.innerHTML = movimentos.map(m => `
      <tr>
        <td>${new Date(m.dataMovimentacao).toLocaleString('pt-BR')}</td>
        <td>${TIPO_MOVIMENTACAO_LABEL[m.tipo] || m.tipo}</td>
        <td>${escapeHtml(m.produtoNome)}</td>
        <td>${m.quantidade}</td>
        <td>${escapeHtml(m.usuarioNome || '—')}</td>
        <td>${escapeHtml(m.pacienteNome || '—')}</td>
        <td>${formatoMoeda.format(m.valor || 0)}</td>
        <td>${escapeHtml(m.motivo || '—')}</td>
      </tr>
    `).join('');
  } catch (erro) {
    corpo.innerHTML = `<tr><td colspan="8" class="tabela-vazia">Erro ao carregar histórico.</td></tr>`;
    mostrarToast('Não foi possível carregar o histórico.', 'erro');
    console.error(erro);
  }
}

/* ============================================================
   RELATÓRIOS
   ============================================================ */

let periodoAtual = 'HOJE';

function prepararRelatorios() {
  carregarRelatorio();
}

function obterFiltroAtual() {
  const filtro = { periodo: periodoAtual };
  if (periodoAtual === 'PERSONALIZADO') {
    filtro.dataInicio = document.getElementById('relatorio-data-inicio').value;
    filtro.dataFim = document.getElementById('relatorio-data-fim').value;
  }
  return filtro;
}

async function carregarRelatorio() {
  const filtro = obterFiltroAtual();

  if (filtro.periodo === 'PERSONALIZADO' && (!filtro.dataInicio || !filtro.dataFim)) {
    return; // aguarda o usuário preencher as duas datas antes de consultar
  }

  document.getElementById('relatorio-resumo-cards').innerHTML = cardEsqueleto(5);
  document.getElementById('relatorio-destaques').innerHTML = cardEsqueleto(6);
  document.getElementById('tabela-relatorio-itens').innerHTML =
      `<tr><td colspan="6" class="tabela-vazia">Carregando...</td></tr>`;

  try {
    const relatorio = await relatoriosApi.gerar(filtro);
    renderRelatorio(relatorio);
  } catch (erro) {
    document.getElementById('relatorio-resumo-cards').innerHTML = '';
    document.getElementById('relatorio-destaques').innerHTML = '';
    document.getElementById('tabela-relatorio-itens').innerHTML =
        `<tr><td colspan="6" class="tabela-vazia">Erro ao gerar relatório.</td></tr>`;
    mostrarToast(erro.message || 'Erro ao gerar relatório.', 'erro');
    console.error(erro);
  }
}

function cardEsqueleto(qtd) {
  return Array.from({ length: qtd })
      .map(() => `<div class="destaque-card skeleton">carregando</div>`)
      .join('');
}

function renderRelatorio(r) {
  const formatoData = (iso) => new Date(iso).toLocaleDateString('pt-BR');
  document.getElementById('relatorio-periodo-label').textContent =
      `Período: ${formatoData(r.periodoInicio)} a ${formatoData(r.periodoFim)}`;

  document.getElementById('relatorio-resumo-cards').innerHTML = [
    indicador('Entradas no período', r.entradasPeriodo, 'unidades'),
    indicador('Saídas no período', r.saidasPeriodo, 'unidades'),
    indicador('Valor investido', formatoMoeda.format(r.valorInvestido)),
    indicador('Faturamento estimado', formatoMoeda.format(r.valorFaturado)),
    indicador('Lucro estimado', formatoMoeda.format(r.lucroEstimado), null, r.lucroEstimado < 0)
  ].join('');

  document.getElementById('relatorio-destaques').innerHTML = [
    destaqueCard('Produto mais vendido', r.produtoMaisVendido, 'un.'),
    destaqueCard('Produto menos vendido', r.produtoMenosVendido, 'un.'),
    destaqueCard('Maior lucro', r.produtoMaiorLucro, 'R$', true),
    destaqueCard('Menor margem', r.produtoMenorMargem, '%'),
    destaqueCard('Parado em estoque', r.produtoParado, 'un.'),
    destaqueCard('Em prejuízo', r.produtoPrejuizo, 'R$', true, true)
  ].join('');

  const corpo = document.getElementById('tabela-relatorio-itens');
  if (!r.itens.length) {
    corpo.innerHTML = `<tr><td colspan="6" class="tabela-vazia">Nenhuma saída registrada no período.</td></tr>`;
  } else {
    corpo.innerHTML = r.itens.map(item => `
      <tr>
        <td>${escapeHtml(item.produtoNome)}</td>
        <td>${item.quantidadeVendida}</td>
        <td>${formatoMoeda.format(item.valorFaturado)}</td>
        <td>${formatoMoeda.format(item.custoTotal)}</td>
        <td>${formatoMoeda.format(item.lucro)}</td>
        <td>${item.margemPercentual}%</td>
      </tr>
    `).join('');
  }
}

function indicador(label, valor, sufixo = null, negativo = false) {
  return `
    <div class="destaque-card ${negativo ? 'negativo' : ''}">
      <h4>${label}</h4>
      <p>${valor}${sufixo ? ' ' + sufixo : ''}</p>
    </div>
  `;
}

function destaqueCard(label, destaque, unidade, ehMonetario = false, ehAlertaSeExistir = false) {
  if (!destaque) {
    return `<div class="destaque-card"><h4>${label}</h4><p>—</p></div>`;
  }

  const numero = destaque.quantidade != null
      ? `${destaque.quantidade} ${unidade}`
      : ehMonetario ? formatoMoeda.format(destaque.valor) : `${destaque.valor}${unidade}`;

  return `
    <div class="destaque-card ${ehAlertaSeExistir ? 'negativo' : ''}">
      <h4>${label}</h4>
      <p>${escapeHtml(destaque.produtoNome)}</p>
      <span class="sub">${numero}${destaque.detalhe ? ' · ' + escapeHtml(destaque.detalhe) : ''}</span>
    </div>
  `;
}

function configurarEventosRelatorio() {
  document.querySelectorAll('.periodo-btn').forEach(botao => {
    botao.addEventListener('click', () => {
      document.querySelectorAll('.periodo-btn').forEach(b => b.classList.remove('periodo-ativo'));
      botao.classList.add('periodo-ativo');
      periodoAtual = botao.dataset.periodo;

      const blocoPersonalizado = document.getElementById('relatorio-periodo-personalizado');
      blocoPersonalizado.style.display = periodoAtual === 'PERSONALIZADO' ? 'grid' : 'none';

      if (periodoAtual !== 'PERSONALIZADO') carregarRelatorio();
    });
  });

  document.getElementById('relatorio-data-inicio').addEventListener('change', carregarRelatorio);
  document.getElementById('relatorio-data-fim').addEventListener('change', carregarRelatorio);

  document.getElementById('btn-exportar-pdf').addEventListener('click', async (e) => {
    await exportarRelatorio(e.currentTarget, relatoriosApi.exportarPdf, 'PDF');
  });
  document.getElementById('btn-exportar-excel').addEventListener('click', async (e) => {
    await exportarRelatorio(e.currentTarget, relatoriosApi.exportarExcel, 'Excel');
  });
}

async function exportarRelatorio(botao, funcaoExportar, rotulo) {
  const textoOriginal = botao.textContent;
  botao.disabled = true;
  botao.textContent = 'Gerando...';
  try {
    await funcaoExportar(obterFiltroAtual());
    mostrarToast(`${rotulo} gerado com sucesso.`, 'sucesso');
  } catch (erro) {
    mostrarToast(erro.message || `Erro ao gerar ${rotulo}.`, 'erro');
    console.error(erro);
  } finally {
    botao.disabled = false;
    botao.textContent = textoOriginal;
  }
}

/* ============================================================
   CONTROLE DE VALIDADES
   ============================================================ */

let lotesCache = [];
let ordenacaoValidadeAsc = true;

function classificarVencimento(lote) {
  const hoje = new Date();
  hoje.setHours(0, 0, 0, 0);
  const validade = new Date(lote.dataValidade);
  const diasRestantes = Math.round((validade - hoje) / (1000 * 60 * 60 * 24));

  if (lote.status === 'VENCIDO' || diasRestantes < 0) {
    return { cor: 'VERMELHO', classe: 'status-vermelho', texto: 'Vencido', diasRestantes };
  }
  if (diasRestantes <= 30) {
    return { cor: 'LARANJA', classe: 'status-laranja', texto: 'Até 30 dias', diasRestantes };
  }
  if (diasRestantes <= 90) {
    return { cor: 'AMARELO', classe: 'status-amarelo', texto: 'Até 90 dias', diasRestantes };
  }
  return { cor: 'VERDE', classe: 'status-verde', texto: 'Mais de 90 dias', diasRestantes };
}

async function prepararValidades() {
  const corpo = document.getElementById('tabela-validades-body');
  corpo.innerHTML = `<tr><td colspan="8" class="tabela-vazia">Carregando...</td></tr>`;

  try {
    lotesCache = await lotesApi.listar();
    lotesCache.sort((a, b) => new Date(a.dataValidade) - new Date(b.dataValidade));
    renderTabelaValidades(lotesCache);
  } catch (erro) {
    corpo.innerHTML = `<tr><td colspan="8" class="tabela-vazia">Erro ao carregar lotes.</td></tr>`;
    mostrarToast('Não foi possível carregar o controle de validades.', 'erro');
    console.error(erro);
  }
}

function renderTabelaValidades(lista) {
  const corpo = document.getElementById('tabela-validades-body');

  if (!lista.length) {
    corpo.innerHTML = `<tr><td colspan="8" class="tabela-vazia">Nenhum lote encontrado.</td></tr>`;
    return;
  }

  corpo.innerHTML = lista.map(lote => {
    const v = classificarVencimento(lote);
    const dias = v.diasRestantes < 0 ? `${Math.abs(v.diasRestantes)} dias atrás` : `${v.diasRestantes} dias`;
    return `
      <tr data-id="${lote.id}">
        <td>${escapeHtml(lote.produtoNome)}</td>
        <td>${escapeHtml(lote.numeroLote)}</td>
        <td>${escapeHtml(lote.fabricante || '—')}</td>
        <td>${lote.quantidadeAtual}</td>
        <td>${new Date(lote.dataValidade).toLocaleDateString('pt-BR')}</td>
        <td>${dias}</td>
        <td><span class="status ${v.classe}">${v.texto}</span></td>
        <td class="actions">
          <button class="acao-btn acao-visualizar-lote" data-id="${lote.id}" title="Visualizar">👁️</button>
        </td>
      </tr>
    `;
  }).join('');
}

function aplicarFiltrosValidades() {
  const termo = document.getElementById('validades-busca').value.trim().toLowerCase();
  const statusFiltro = document.getElementById('validades-filtro-status').value;

  let lista = lotesCache.filter(lote => {
    const correspondeBusca = !termo
        || lote.produtoNome.toLowerCase().includes(termo)
        || lote.numeroLote.toLowerCase().includes(termo);
    const correspondeStatus = !statusFiltro || classificarVencimento(lote).cor === statusFiltro;
    return correspondeBusca && correspondeStatus;
  });

  lista = [...lista].sort((a, b) => {
    const diff = new Date(a.dataValidade) - new Date(b.dataValidade);
    return ordenacaoValidadeAsc ? diff : -diff;
  });

  renderTabelaValidades(lista);
}

function abrirModalLote(lote) {
  const conteudo = document.getElementById('conteudo-modal-lote');
  const v = classificarVencimento(lote);

  const campo = (label, valor) => `<div class="item"><label>${label}</label><span>${valor || '—'}</span></div>`;

  conteudo.innerHTML = [
    campo('Produto', escapeHtml(lote.produtoNome)),
    campo('Número do Lote', escapeHtml(lote.numeroLote)),
    campo('Status', `<span class="status ${v.classe}">${v.texto}</span>`),
    campo('Quantidade Disponível', lote.quantidadeAtual),
    campo('Data de Fabricação', lote.dataFabricacao ? new Date(lote.dataFabricacao).toLocaleDateString('pt-BR') : null),
    campo('Data de Validade', new Date(lote.dataValidade).toLocaleDateString('pt-BR')),
    campo('Fabricante', escapeHtml(lote.fabricante || '')),
    campo('Fornecedor', escapeHtml(lote.fornecedor || '')),
    campo('Registro ANVISA', escapeHtml(lote.registroAnvisa || '')),
    campo('Preço de Compra (unitário)', formatoMoeda.format(lote.precoCompra))
  ].join('');

  document.getElementById('modal-lote').style.display = 'flex';
}

function fecharModalLote() {
  document.getElementById('modal-lote').style.display = 'none';
}

function configurarEventosValidades() {
  document.getElementById('validades-busca').addEventListener('input', aplicarFiltrosValidades);
  document.getElementById('validades-filtro-status').addEventListener('change', aplicarFiltrosValidades);

  document.getElementById('th-ordenar-validade').addEventListener('click', () => {
    ordenacaoValidadeAsc = !ordenacaoValidadeAsc;
    aplicarFiltrosValidades();
  });

  document.getElementById('tabela-validades-body').addEventListener('click', (e) => {
    const botao = e.target.closest('.acao-visualizar-lote');
    if (!botao) return;
    const lote = lotesCache.find(l => String(l.id) === String(botao.dataset.id));
    if (lote) abrirModalLote(lote);
  });

  document.getElementById('btn-fechar-modal-lote').addEventListener('click', fecharModalLote);
  document.getElementById('modal-lote').addEventListener('click', (e) => {
    if (e.target.id === 'modal-lote') fecharModalLote();
  });
}

/* ============================================================
   PACIENTES
   ============================================================ */

let pacientesCacheGestao = [];
let paginaAtualPacientes = 0;
let totalPaginasPacientes = 1;

async function prepararPacientes() {
  paginaAtualPacientes = 0;
  await carregarPacientesGestao();
}

async function carregarPacientesGestao() {
  const corpo = document.getElementById('tabela-pacientes-body');
  corpo.innerHTML = `<tr><td colspan="6" class="tabela-vazia">Carregando...</td></tr>`;

  const filtros = {
    busca: document.getElementById('pacientes-busca').value.trim() || undefined,
    ativo: document.getElementById('pacientes-filtro-status').value,
    page: paginaAtualPacientes,
    size: getItensPorPagina()
  };

  try {
    const pagina = await pacientesApi.buscar(filtros);
    pacientesCacheGestao = pagina.content;
    totalPaginasPacientes = pagina.totalPages || 1;
    renderTabelaPacientes(pacientesCacheGestao);
    atualizarPaginacao();
  } catch (erro) {
    corpo.innerHTML = `<tr><td colspan="6" class="tabela-vazia">Erro ao carregar pacientes.</td></tr>`;
    mostrarToast('Não foi possível carregar a lista de pacientes.', 'erro');
    console.error(erro);
  }
}

function renderTabelaPacientes(lista) {
  const corpo = document.getElementById('tabela-pacientes-body');

  if (!lista.length) {
    corpo.innerHTML = `<tr><td colspan="6" class="tabela-vazia">Nenhum paciente encontrado.</td></tr>`;
    return;
  }

  corpo.innerHTML = lista.map(p => `
    <tr data-id="${p.id}">
      <td>${escapeHtml(p.nome)}</td>
      <td>${escapeHtml(p.cpf || '—')}</td>
      <td>${escapeHtml(p.celular || p.telefone || '—')}</td>
      <td>${escapeHtml(p.convenio || '—')}</td>
      <td><span class="status ${p.ativo ? 'status-ok' : 'status-vencido'}">${p.ativo ? 'Ativo' : 'Inativo'}</span></td>
      <td class="actions">
        <button class="acao-btn acao-whatsapp-paciente" data-id="${p.id}" title="Conversar pelo WhatsApp">💬</button>
        <button class="acao-btn acao-historico-paciente" data-id="${p.id}" data-nome="${escapeHtml(p.nome)}" title="Histórico Clínico">📋</button>
        <button class="acao-btn acao-editar-paciente" data-id="${p.id}" title="Editar">✏️</button>
        <button class="acao-btn acao-excluir-paciente" data-id="${p.id}" title="Excluir">🗑️</button>
      </td>
    </tr>
  `).join('');
}

/**
 * Normaliza um telefone cadastrado (com ou sem +55, com espaços,
 * parênteses, hífens etc.) para o formato só-dígitos com código do país
 * que a URL do WhatsApp (wa.me) espera. Ex.: "(44) 99999-9999" -> "5544999999999".
 */
function normalizarNumeroWhatsApp(numero) {
  let digitos = numero.replace(/\D/g, '');
  digitos = digitos.replace(/^0+/, ''); // remove zeros à esquerda (ex.: prefixo internacional "00")
  if (!digitos.startsWith('55')) {
    digitos = '55' + digitos;
  }
  return digitos;
}

function abrirConversaWhatsApp(paciente) {
  const numero = (paciente.celular || paciente.telefone || '').trim();

  if (!numero) {
    mostrarToast('Este paciente não possui um número de telefone cadastrado.', 'erro');
    return;
  }

  const numeroNormalizado = normalizarNumeroWhatsApp(numero);
  window.open(`https://wa.me/${numeroNormalizado}`, '_blank', 'noopener');
}

function atualizarPaginacao() {
  document.getElementById('paginacao-info').textContent =
      `Página ${paginaAtualPacientes + 1} de ${totalPaginasPacientes}`;
  document.getElementById('btn-pagina-anterior').disabled = paginaAtualPacientes <= 0;
  document.getElementById('btn-pagina-proxima').disabled = paginaAtualPacientes >= totalPaginasPacientes - 1;
}

function abrirModalPaciente(paciente = null) {
  const modal = document.getElementById('modal-paciente');
  const form = document.getElementById('form-paciente');
  form.reset();

  document.getElementById('paciente-id').value = paciente?.id || '';
  document.getElementById('modal-paciente-titulo').textContent = paciente ? 'Editar Paciente' : 'Cadastrar Novo Paciente';

  if (paciente) {
    document.getElementById('paciente-nome').value = paciente.nome || '';
    document.getElementById('paciente-cpf').value = paciente.cpf || '';
    document.getElementById('paciente-rg').value = paciente.rg || '';
    document.getElementById('paciente-nascimento').value = paciente.dataNascimento || '';
    document.getElementById('paciente-sexo').value = paciente.sexo || '';
    document.getElementById('paciente-estado-civil').value = paciente.estadoCivil || '';
    document.getElementById('paciente-telefone').value = paciente.telefone || '';
    document.getElementById('paciente-celular').value = paciente.celular || '';
    document.getElementById('paciente-email').value = paciente.email || '';
    document.getElementById('paciente-endereco').value = paciente.endereco || '';
    document.getElementById('paciente-cidade').value = paciente.cidade || '';
    document.getElementById('paciente-estado').value = paciente.estado || '';
    document.getElementById('paciente-cep').value = paciente.cep || '';
    document.getElementById('paciente-convenio').value = paciente.convenio || '';
    document.getElementById('paciente-carteirinha').value = paciente.numeroCarteirinha || '';
    document.getElementById('paciente-tipo-sanguineo').value = paciente.tipoSanguineo || '';
    document.getElementById('paciente-alergias').value = paciente.alergias || '';
    document.getElementById('paciente-doencas').value = paciente.doencasPreExistentes || '';
    document.getElementById('paciente-contato-emergencia').value = paciente.contatoEmergencia || '';
    document.getElementById('paciente-observacoes').value = paciente.observacoes || '';
  }

  modal.style.display = 'flex';
}

function fecharModalPaciente() {
  document.getElementById('modal-paciente').style.display = 'none';
}

function valorOuNulo(id) {
  const valor = document.getElementById(id).value.trim();
  return valor || null;
}

async function salvarPaciente(evento) {
  evento.preventDefault();

  const id = document.getElementById('paciente-id').value;
  const dto = {
    nome: document.getElementById('paciente-nome').value.trim(),
    cpf: valorOuNulo('paciente-cpf'),
    rg: valorOuNulo('paciente-rg'),
    dataNascimento: valorOuNulo('paciente-nascimento'),
    sexo: valorOuNulo('paciente-sexo'),
    estadoCivil: valorOuNulo('paciente-estado-civil'),
    telefone: valorOuNulo('paciente-telefone'),
    celular: valorOuNulo('paciente-celular'),
    email: valorOuNulo('paciente-email'),
    endereco: valorOuNulo('paciente-endereco'),
    cidade: valorOuNulo('paciente-cidade'),
    estado: valorOuNulo('paciente-estado'),
    cep: valorOuNulo('paciente-cep'),
    convenio: valorOuNulo('paciente-convenio'),
    numeroCarteirinha: valorOuNulo('paciente-carteirinha'),
    tipoSanguineo: valorOuNulo('paciente-tipo-sanguineo'),
    alergias: valorOuNulo('paciente-alergias'),
    doencasPreExistentes: valorOuNulo('paciente-doencas'),
    contatoEmergencia: valorOuNulo('paciente-contato-emergencia'),
    observacoes: valorOuNulo('paciente-observacoes')
  };

  const botao = document.getElementById('btn-salvar-paciente');
  botao.disabled = true;
  botao.textContent = 'Salvando...';

  try {
    if (id) {
      await pacientesApi.atualizar(id, dto);
      mostrarToast('Paciente atualizado com sucesso.', 'sucesso');
    } else {
      await pacientesApi.criar(dto);
      mostrarToast('Paciente cadastrado com sucesso.', 'sucesso');
    }
    fecharModalPaciente();
    await carregarPacientesGestao();
  } catch (erro) {
    mostrarToast(erro.message || 'Erro ao salvar paciente.', 'erro');
    console.error(erro);
  } finally {
    botao.disabled = false;
    botao.textContent = 'Salvar Paciente';
  }
}

async function excluirPaciente(id) {
  const paciente = pacientesCacheGestao.find(p => String(p.id) === String(id));
  const confirmou = window.confirm(`Excluir o paciente "${paciente?.nome || ''}"? O histórico clínico será preservado.`);
  if (!confirmou) return;

  try {
    await pacientesApi.excluir(id);
    mostrarToast('Paciente excluído.', 'sucesso');
    await carregarPacientesGestao();
  } catch (erro) {
    mostrarToast(erro.message || 'Erro ao excluir paciente.', 'erro');
    console.error(erro);
  }
}

function configurarEventosPacientes() {
  document.getElementById('btn-novo-paciente').addEventListener('click', () => abrirModalPaciente());
  document.getElementById('btn-cancelar-paciente').addEventListener('click', fecharModalPaciente);
  document.getElementById('modal-paciente').addEventListener('click', (e) => {
    if (e.target.id === 'modal-paciente') fecharModalPaciente();
  });
  document.getElementById('form-paciente').addEventListener('submit', salvarPaciente);

  let debounceBusca;
  document.getElementById('pacientes-busca').addEventListener('input', () => {
    clearTimeout(debounceBusca);
    debounceBusca = setTimeout(() => { paginaAtualPacientes = 0; carregarPacientesGestao(); }, 350);
  });
  document.getElementById('pacientes-filtro-status').addEventListener('change', () => {
    paginaAtualPacientes = 0;
    carregarPacientesGestao();
  });

  document.getElementById('btn-pagina-anterior').addEventListener('click', () => {
    if (paginaAtualPacientes > 0) { paginaAtualPacientes--; carregarPacientesGestao(); }
  });
  document.getElementById('btn-pagina-proxima').addEventListener('click', () => {
    if (paginaAtualPacientes < totalPaginasPacientes - 1) { paginaAtualPacientes++; carregarPacientesGestao(); }
  });

  document.getElementById('tabela-pacientes-body').addEventListener('click', (e) => {
    const botaoEditar = e.target.closest('.acao-editar-paciente');
    const botaoExcluir = e.target.closest('.acao-excluir-paciente');
    const botaoHistorico = e.target.closest('.acao-historico-paciente');
    const botaoWhatsapp = e.target.closest('.acao-whatsapp-paciente');

    if (botaoEditar) {
      const paciente = pacientesCacheGestao.find(p => String(p.id) === String(botaoEditar.dataset.id));
      if (paciente) abrirModalPaciente(paciente);
    }
    if (botaoExcluir) excluirPaciente(botaoExcluir.dataset.id);
    if (botaoHistorico) abrirHistoricoClinico(botaoHistorico.dataset.id, botaoHistorico.dataset.nome);
    if (botaoWhatsapp) {
      const paciente = pacientesCacheGestao.find(p => String(p.id) === String(botaoWhatsapp.dataset.id));
      if (paciente) abrirConversaWhatsApp(paciente);
    }
  });
}

/* ============================================================
   HISTÓRICO CLÍNICO (TIMELINE)
   ============================================================ */

let pacienteTimelineAtual = null;

function abrirHistoricoClinico(pacienteId, nomePaciente) {
  pacienteTimelineAtual = { id: pacienteId, nome: nomePaciente };

  document.querySelectorAll('.menu a').forEach(a => a.classList.remove('active'));
  document.querySelectorAll('.view').forEach(secao => secao.classList.add('view-oculta'));
  document.getElementById('view-historico-clinico').classList.remove('view-oculta');
  document.getElementById('timeline-paciente-nome').textContent = `Histórico Clínico — ${nomePaciente}`;

  carregarTimeline();
}

async function carregarTimeline() {
  const container = document.getElementById('timeline-consultas');
  container.innerHTML = `<p class="consulta-vazia">Carregando...</p>`;

  try {
    const consultas = await consultasApi.listarTimeline(pacienteTimelineAtual.id);
    renderTimeline(consultas);
  } catch (erro) {
    container.innerHTML = `<p class="consulta-vazia">Erro ao carregar o histórico.</p>`;
    mostrarToast('Não foi possível carregar o histórico clínico.', 'erro');
    console.error(erro);
  }
}

function renderTimeline(consultas) {
  const container = document.getElementById('timeline-consultas');

  if (!consultas.length) {
    container.innerHTML = `<p class="consulta-vazia">Nenhuma consulta registrada para este paciente ainda.</p>`;
    return;
  }

  container.innerHTML = `<div class="timeline">${consultas.map(consultaParaCardHtml).join('')}</div>`;

  container.querySelectorAll('.consulta-card-header').forEach(header => {
    header.addEventListener('click', () => header.closest('.consulta-card').classList.toggle('expandido'));
  });

  hidratarImagensExame(container);
}

/**
 * As imagens de exame exigem Authorization Bearer, então não dá pra usar
 * a URL direto num <img src>. Aqui a gente busca cada uma como blob
 * autenticado e só então preenche o <img>, já com os manipuladores de
 * clique (ampliar) e exclusão ligados.
 */
function hidratarImagensExame(container) {
  container.querySelectorAll('.anexo-thumb').forEach(async (thumb) => {
    const img = thumb.querySelector('img');
    const caminho = thumb.dataset.url;

    try {
      img.src = await exameAnexosApi.buscarImagemComoUrl(caminho);
    } catch (erro) {
      console.error(erro);
      return;
    }

    img.addEventListener('click', () => abrirImagemExameAmpliada(img.src, thumb.dataset.nome));

    const btnRemover = thumb.querySelector('.btn-remover-anexo');
    btnRemover.addEventListener('click', async (e) => {
      e.stopPropagation();
      if (!window.confirm('Excluir esta imagem de exame? Essa ação não pode ser desfeita.')) return;

      const consultaId = thumb.dataset.consultaId;
      const anexoId = thumb.dataset.anexoId;
      try {
        await exameAnexosApi.excluir(consultaId, anexoId);
        thumb.remove();
        mostrarToast('Imagem do exame excluída.', 'sucesso');
      } catch (erro) {
        mostrarToast(erro.message || 'Não foi possível excluir a imagem.', 'erro');
        console.error(erro);
      }
    });
  });
}

function abrirImagemExameAmpliada(src, nome) {
  document.getElementById('modal-imagem-exame-src').src = src;
  document.getElementById('modal-imagem-exame-nome').textContent = nome || '';
  document.getElementById('modal-imagem-exame').style.display = 'flex';
}

function consultaParaCardHtml(c) {
  const data = new Date(c.dataConsulta + 'T' + c.horario).toLocaleString('pt-BR', {
    day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit'
  });

  const secaoLista = (titulo, itens, render) => !itens?.length ? '' : `
    <div class="consulta-secao">
      <h4>${titulo}</h4>
      <ul>${itens.map(render).join('')}</ul>
    </div>
  `;

  const secaoTexto = (titulo, valor) => !valor ? '' : `
    <div class="consulta-secao"><h4>${titulo}</h4><p>${escapeHtml(valor)}</p></div>
  `;

  return `
    <div class="consulta-card">
      <div class="consulta-card-header">
        <div class="consulta-card-titulo">
          <strong>${data} — ${escapeHtml(c.medicoNome)}</strong>
          <span>${escapeHtml(c.especialidade || 'Especialidade não informada')} · ${escapeHtml(c.tipoAtendimento || c.status)}</span>
        </div>
        <span class="status status-ok">${c.status}</span>
      </div>
      <div class="consulta-card-corpo">

        <div class="consulta-secao">
          <h4>Anamnese</h4>
          ${c.queixaPrincipal ? `<p><strong>Queixa principal:</strong> ${escapeHtml(c.queixaPrincipal)}</p>` : ''}
          ${c.historiaDoencaAtual ? `<p><strong>História da doença atual:</strong> ${escapeHtml(c.historiaDoencaAtual)}</p>` : ''}
          ${c.sintomas ? `<p><strong>Sintomas:</strong> ${escapeHtml(c.sintomas)}</p>` : ''}
        </div>

        <div class="consulta-secao">
          <h4>Avaliação</h4>
          ${c.diagnostico ? `<p><strong>Diagnóstico:</strong> ${escapeHtml(c.diagnostico)}${c.cid ? ' (CID ' + escapeHtml(c.cid) + ')' : ''}</p>` : ''}
          ${c.observacoesClinicas ? `<p><strong>Observações:</strong> ${escapeHtml(c.observacoesClinicas)}</p>` : ''}
        </div>

        ${secaoLista('Prescrição', c.prescricoes, p => `<li>💊 ${escapeHtml(p.medicamento)}${p.posologia ? ' — ' + escapeHtml(p.posologia) : ''}${p.tempoTratamento ? ' · ' + escapeHtml(p.tempoTratamento) : ''}</li>`)}
        ${secaoLista('Exames', c.exames, e => `<li>🧪 ${escapeHtml(e.nomeExame)}${e.resultado ? ' — ' + escapeHtml(e.resultado) : ' (solicitado, sem resultado ainda)'}</li>`)}
        ${!c.anexosExames?.length ? '' : `
          <div class="consulta-secao">
            <h4>Imagens dos Exames</h4>
            <div class="anexos-grid">
              ${c.anexosExames.map(a => `
                <div class="anexo-thumb" data-consulta-id="${c.id}" data-anexo-id="${a.id}" data-url="${a.url}" data-nome="${escapeHtml(a.nomeOriginal)}">
                  <img alt="${escapeHtml(a.nomeOriginal)}">
                  <button type="button" class="btn-remover-anexo" title="Excluir imagem">✕</button>
                  <span class="anexo-nome">${escapeHtml(a.nomeOriginal)}</span>
                </div>
              `).join('')}
            </div>
          </div>
        `}
        ${secaoLista('Procedimentos', c.procedimentos, p => `<li>🩹 ${escapeHtml(p.descricao)}</li>`)}
        ${secaoLista('Materiais Consumidos', c.materiaisConsumidos, m => `<li>📦 ${escapeHtml(m.produtoNome)} — ${m.quantidade} unidade(s)</li>`)}

        ${c.dataRetorno ? secaoTexto('Retorno', `${new Date(c.dataRetorno).toLocaleDateString('pt-BR')}${c.recomendacoesRetorno ? ' — ' + c.recomendacoesRetorno : ''}`) : ''}
        ${secaoTexto('Observações', c.observacoes)}

      </div>
    </div>
  `;
}

/* ---------- Modal Nova Consulta ---------- */

/** Arquivos de imagem de exame selecionados mas ainda não enviados (a consulta precisa existir primeiro, então o upload só acontece depois de salvar). */
let imagensExamePendentes = [];

async function abrirModalConsulta() {
  document.getElementById('form-consulta').reset();
  document.getElementById('consulta-data').value = new Date().toISOString().slice(0, 10);
  ['lista-prescricoes', 'lista-exames', 'lista-procedimentos', 'lista-materiais'].forEach(id => {
    document.getElementById(id).innerHTML = '';
  });

  imagensExamePendentes = [];
  document.getElementById('preview-imagens-exame').innerHTML = '';
  document.getElementById('input-imagens-exame').value = '';

  await popularSelectMedicos();

  document.getElementById('modal-consulta').style.display = 'flex';
}

function fecharModalConsulta() {
  document.getElementById('modal-consulta').style.display = 'none';
}

async function popularSelectMedicos() {
  const select = document.getElementById('consulta-medico');
  try {
    const usuarios = await usuariosApi.listar();
    select.innerHTML = usuarios.map(u => `<option value="${u.id}">${escapeHtml(u.nome)}</option>`).join('');
  } catch (erro) {
    mostrarToast('Não foi possível carregar a lista de médicos/usuários.', 'erro');
    console.error(erro);
  }
}

function criarLinhaDinamica(containerId, camposHtml) {
  const container = document.getElementById(containerId);
  const linha = document.createElement('div');
  linha.className = 'linha-dinamica';
  linha.innerHTML = camposHtml + `<button type="button" class="btn-remover-linha" title="Remover">✕</button>`;
  linha.querySelector('.btn-remover-linha').addEventListener('click', () => linha.remove());
  container.appendChild(linha);
}

function adicionarLinhaPrescricao() {
  criarLinhaDinamica('lista-prescricoes', `
    <input type="text" class="campo-medicamento" placeholder="Medicamento">
    <input type="text" class="campo-posologia" placeholder="Posologia">
    <input type="text" class="campo-tempo-tratamento" placeholder="Tempo de tratamento">
  `);
}

function adicionarLinhaExame() {
  criarLinhaDinamica('lista-exames', `
    <input type="text" class="campo-nome-exame" placeholder="Exame solicitado">
    <input type="text" class="campo-resultado-exame" placeholder="Resultado (se já houver)">
  `);
}

const TIPOS_IMAGEM_ACEITOS = ['image/jpeg', 'image/png', 'image/jpg'];
const TAMANHO_MAXIMO_IMAGEM_BYTES = 8 * 1024 * 1024; // 8MB, mesmo limite do backend

function selecionarImagensExame(evento) {
  const arquivos = Array.from(evento.target.files || []);

  for (const arquivo of arquivos) {
    if (!TIPOS_IMAGEM_ACEITOS.includes(arquivo.type)) {
      mostrarToast(`"${arquivo.name}" não é uma imagem JPG/PNG válida.`, 'erro');
      continue;
    }
    if (arquivo.size > TAMANHO_MAXIMO_IMAGEM_BYTES) {
      mostrarToast(`"${arquivo.name}" excede o limite de 8MB.`, 'erro');
      continue;
    }
    imagensExamePendentes.push(arquivo);
  }

  evento.target.value = '';
  renderPreviewImagensPendentes();
}

function renderPreviewImagensPendentes() {
  const container = document.getElementById('preview-imagens-exame');

  container.innerHTML = imagensExamePendentes.map((arquivo, indice) => `
    <div class="anexo-thumb" data-indice="${indice}">
      <img src="${URL.createObjectURL(arquivo)}" alt="${escapeHtml(arquivo.name)}">
      <button type="button" class="btn-remover-anexo" title="Remover">✕</button>
      <span class="anexo-nome">${escapeHtml(arquivo.name)}</span>
    </div>
  `).join('');

  container.querySelectorAll('.anexo-thumb').forEach(thumb => {
    const indice = Number(thumb.dataset.indice);
    thumb.querySelector('img').addEventListener('click', () => abrirImagemExameAmpliada(thumb.querySelector('img').src, imagensExamePendentes[indice].name));
    thumb.querySelector('.btn-remover-anexo').addEventListener('click', () => {
      imagensExamePendentes.splice(indice, 1);
      renderPreviewImagensPendentes();
    });
  });
}

function adicionarLinhaProcedimento() {
  criarLinhaDinamica('lista-procedimentos', `
    <input type="text" class="campo-descricao-procedimento" placeholder="Descrição do procedimento">
  `);
}

function adicionarLinhaMaterial() {
  const opcoesProduto = produtosCache.filter(p => p.ativo)
      .map(p => `<option value="${p.id}">${escapeHtml(p.nome)}</option>`).join('');
  criarLinhaDinamica('lista-materiais', `
    <select class="campo-material-produto">${opcoesProduto}</select>
    <input type="number" class="campo-material-quantidade" min="1" value="1" placeholder="Quantidade">
  `);
}

function coletarLinhas(containerId, mapeador) {
  return Array.from(document.getElementById(containerId).children).map(mapeador).filter(Boolean);
}

async function salvarConsulta(evento) {
  evento.preventDefault();

  const dto = {
    usuarioId: Number(document.getElementById('consulta-medico').value),
    especialidade: document.getElementById('consulta-especialidade').value.trim() || null,
    tipoAtendimento: document.getElementById('consulta-tipo-atendimento').value.trim() || null,
    dataConsulta: document.getElementById('consulta-data').value,
    horario: document.getElementById('consulta-horario').value,
    status: document.getElementById('consulta-status').value,
    queixaPrincipal: document.getElementById('consulta-queixa').value.trim() || null,
    historiaDoencaAtual: document.getElementById('consulta-historia').value.trim() || null,
    sintomas: document.getElementById('consulta-sintomas').value.trim() || null,
    diagnostico: document.getElementById('consulta-diagnostico').value.trim() || null,
    cid: document.getElementById('consulta-cid').value.trim() || null,
    observacoesClinicas: document.getElementById('consulta-obs-clinicas').value.trim() || null,
    dataRetorno: document.getElementById('consulta-data-retorno').value || null,
    recomendacoesRetorno: document.getElementById('consulta-recomendacoes').value.trim() || null,
    observacoes: document.getElementById('consulta-observacoes').value.trim() || null,
    prescricoes: coletarLinhas('lista-prescricoes', linha => {
      const medicamento = linha.querySelector('.campo-medicamento').value.trim();
      if (!medicamento) return null;
      return {
        medicamento,
        posologia: linha.querySelector('.campo-posologia').value.trim() || null,
        tempoTratamento: linha.querySelector('.campo-tempo-tratamento').value.trim() || null
      };
    }),
    exames: coletarLinhas('lista-exames', linha => {
      const nomeExame = linha.querySelector('.campo-nome-exame').value.trim();
      if (!nomeExame) return null;
      return { nomeExame, resultado: linha.querySelector('.campo-resultado-exame').value.trim() || null };
    }),
    procedimentos: coletarLinhas('lista-procedimentos', linha => {
      const descricao = linha.querySelector('.campo-descricao-procedimento').value.trim();
      return descricao ? { descricao } : null;
    }),
    materiaisConsumidos: coletarLinhas('lista-materiais', linha => {
      const produtoId = linha.querySelector('.campo-material-produto').value;
      const quantidade = Number(linha.querySelector('.campo-material-quantidade').value);
      return produtoId && quantidade > 0 ? { produtoId: Number(produtoId), quantidade } : null;
    })
  };

  const botao = document.getElementById('btn-salvar-consulta');
  botao.disabled = true;
  botao.textContent = 'Salvando...';

  try {
    const consultaCriada = await consultasApi.criar(pacienteTimelineAtual.id, dto);

    if (imagensExamePendentes.length) {
      try {
        await exameAnexosApi.upload(consultaCriada.id, imagensExamePendentes);
      } catch (erroUpload) {
        // A consulta já foi salva; um erro aqui não deve passar a impressão de que tudo falhou.
        mostrarToast(erroUpload.message || 'Consulta salva, mas houve erro ao enviar as imagens dos exames.', 'erro');
        console.error(erroUpload);
      }
    }

    mostrarToast('Consulta registrada com sucesso.', 'sucesso');
    fecharModalConsulta();
    await Promise.all([carregarTimeline(), carregarDashboard()]);
  } catch (erro) {
    mostrarToast(erro.message || 'Erro ao registrar consulta.', 'erro');
    console.error(erro);
  } finally {
    botao.disabled = false;
    botao.textContent = 'Salvar Consulta';
  }
}

function configurarEventosHistoricoClinico() {
  document.getElementById('btn-voltar-pacientes').addEventListener('click', () => {
    document.querySelectorAll('.view').forEach(secao => secao.classList.add('view-oculta'));
    document.getElementById('view-pacientes').classList.remove('view-oculta');
  });

  document.getElementById('btn-nova-consulta').addEventListener('click', abrirModalConsulta);
  document.getElementById('btn-cancelar-consulta').addEventListener('click', fecharModalConsulta);
  document.getElementById('modal-consulta').addEventListener('click', (e) => {
    if (e.target.id === 'modal-consulta') fecharModalConsulta();
  });
  document.getElementById('form-consulta').addEventListener('submit', salvarConsulta);

  document.getElementById('btn-add-prescricao').addEventListener('click', adicionarLinhaPrescricao);
  document.getElementById('btn-add-exame').addEventListener('click', adicionarLinhaExame);
  document.getElementById('btn-add-procedimento').addEventListener('click', adicionarLinhaProcedimento);
  document.getElementById('btn-add-material').addEventListener('click', adicionarLinhaMaterial);

  document.getElementById('btn-anexar-imagem-exame').addEventListener('click', () => {
    document.getElementById('input-imagens-exame').click();
  });
  document.getElementById('input-imagens-exame').addEventListener('change', selecionarImagensExame);

  document.getElementById('btn-fechar-imagem-exame').addEventListener('click', () => {
    document.getElementById('modal-imagem-exame').style.display = 'none';
  });
  document.getElementById('modal-imagem-exame').addEventListener('click', (e) => {
    if (e.target.id === 'modal-imagem-exame') document.getElementById('modal-imagem-exame').style.display = 'none';
  });
}

/* ============================================================
   AGENDA
   ============================================================ */

let agendaModo = 'semana'; // 'dia' | 'semana' | 'mes'
let agendaDataRef = new Date();
let agendaConsultasCache = [];
let agendaConsultaEditandoId = null;
let agendaSlotSelecionado = null; // { data, horario } ao criar a partir de um slot vazio

const AGENDA_HORA_INICIO = 8;
const AGENDA_HORA_FIM = 19; // exclusivo
const AGENDA_DIAS_SEMANA = ['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom'];
const AGENDA_MESES = ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho', 'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro'];

function agendaGerarSlotsHorario() {
  const slots = [];
  for (let h = AGENDA_HORA_INICIO; h < AGENDA_HORA_FIM; h++) {
    slots.push(`${String(h).padStart(2, '0')}:00`);
    slots.push(`${String(h).padStart(2, '0')}:30`);
  }
  return slots;
}

function agendaFormatarDataISO(data) {
  return `${data.getFullYear()}-${String(data.getMonth() + 1).padStart(2, '0')}-${String(data.getDate()).padStart(2, '0')}`;
}

function agendaSegundaFeiraDaSemana(data) {
  const d = new Date(data);
  const dia = d.getDay(); // 0=domingo..6=sábado
  const diff = dia === 0 ? -6 : 1 - dia;
  d.setDate(d.getDate() + diff);
  d.setHours(0, 0, 0, 0);
  return d;
}

function agendaDomingoDaSemana(data) {
  const dom = agendaSegundaFeiraDaSemana(data);
  dom.setDate(dom.getDate() + 6);
  return dom;
}

function agendaCalcularIntervalo() {
  if (agendaModo === 'dia') {
    return { inicio: new Date(agendaDataRef), fim: new Date(agendaDataRef) };
  }
  if (agendaModo === 'semana') {
    return { inicio: agendaSegundaFeiraDaSemana(agendaDataRef), fim: agendaDomingoDaSemana(agendaDataRef) };
  }
  // mes: pega o mês inteiro, esticado até completar semanas cheias (pra grade ficar certinha)
  const primeiroDia = new Date(agendaDataRef.getFullYear(), agendaDataRef.getMonth(), 1);
  const ultimoDia = new Date(agendaDataRef.getFullYear(), agendaDataRef.getMonth() + 1, 0);
  return { inicio: agendaSegundaFeiraDaSemana(primeiroDia), fim: agendaDomingoDaSemana(ultimoDia) };
}

async function prepararAgenda() {
  await Promise.all([agendaPopularSelectPaciente(), agendaPopularSelectMedico()]);
  agendaAtualizarBotoesModo();
  await carregarAgenda();
}

async function agendaPopularSelectPaciente() {
  const select = document.getElementById('agenda-consulta-paciente');
  try {
    const pacientes = await pacientesApi.listar();
    select.innerHTML = pacientes.map(p => `<option value="${p.id}">${escapeHtml(p.nome)}</option>`).join('');
  } catch (erro) {
    console.error(erro);
  }
}

async function agendaPopularSelectMedico() {
  const select = document.getElementById('agenda-consulta-medico');
  try {
    const usuarios = await usuariosApi.listar();
    select.innerHTML = usuarios.map(u => `<option value="${u.id}">${escapeHtml(u.nome)}</option>`).join('');
  } catch (erro) {
    console.error(erro);
  }
}

function agendaAtualizarBotoesModo() {
  ['dia', 'semana', 'mes'].forEach(modo => {
    document.getElementById(`agenda-modo-${modo}`).classList.toggle('periodo-ativo', modo === agendaModo);
  });
}

async function carregarAgenda() {
  const container = document.getElementById('agenda-grade');
  const { inicio, fim } = agendaCalcularIntervalo();

  document.getElementById('agenda-periodo-label').textContent = agendaDescreverPeriodo(inicio, fim);
  container.innerHTML = `<p class="consulta-vazia">Carregando agenda...</p>`;

  try {
    agendaConsultasCache = await agendaApi.listar(agendaFormatarDataISO(inicio), agendaFormatarDataISO(fim));
    agendaRenderizar(inicio, fim);
  } catch (erro) {
    container.innerHTML = `<p class="consulta-vazia">Não foi possível carregar a agenda.</p>`;
    mostrarToast('Não foi possível carregar a agenda.', 'erro');
    console.error(erro);
  }
}

function agendaDescreverPeriodo(inicio, fim) {
  if (agendaModo === 'dia') {
    return inicio.toLocaleDateString('pt-BR', { weekday: 'long', day: '2-digit', month: 'long', year: 'numeric' });
  }
  if (agendaModo === 'semana') {
    return `${inicio.toLocaleDateString('pt-BR')} — ${fim.toLocaleDateString('pt-BR')}`;
  }
  return `${AGENDA_MESES[agendaDataRef.getMonth()]} de ${agendaDataRef.getFullYear()}`;
}

function agendaRenderizar(inicio, fim) {
  if (agendaModo === 'mes') {
    agendaRenderizarMes(inicio, fim);
  } else {
    agendaRenderizarGradeHorarios(inicio, fim);
  }
}

/** Usado tanto pra visão Dia (1 coluna) quanto Semana (7 colunas), já que a estrutura é a mesma grade de horários. */
function agendaRenderizarGradeHorarios(inicio, fim) {
  const container = document.getElementById('agenda-grade');
  const slots = agendaGerarSlotsHorario();

  const dias = [];
  const cursor = new Date(inicio);
  while (cursor <= fim) {
    dias.push(new Date(cursor));
    cursor.setDate(cursor.getDate() + 1);
  }

  const hojeISO = agendaFormatarDataISO(new Date());

  const cabecalho = dias.map(d => {
    const iso = agendaFormatarDataISO(d);
    const rotulo = agendaModo === 'dia'
        ? d.toLocaleDateString('pt-BR', { weekday: 'long' })
        : `${AGENDA_DIAS_SEMANA[d.getDay() === 0 ? 6 : d.getDay() - 1]} ${d.getDate()}`;
    return `<th${iso === hojeISO ? ' style="color:var(--pink-600);"' : ''}>${rotulo}</th>`;
  }).join('');

  const linhas = slots.map(horario => {
    const celulas = dias.map(d => {
      const iso = agendaFormatarDataISO(d);
      const consultasDoSlot = agendaConsultasCache.filter(c => c.dataConsulta === iso && c.horario.startsWith(horario));

      if (!consultasDoSlot.length) {
        return `<td><div class="agenda-slot-vazio" data-data="${iso}" data-horario="${horario}"></div></td>`;
      }

      const chips = consultasDoSlot.map(c => `
        <button type="button" class="agenda-chip status-${c.status.toLowerCase()}" data-id="${c.id}">
          <span class="agenda-chip-hora">${c.horario.slice(0, 5)}</span>${escapeHtml(c.pacienteNome)}
        </button>
      `).join('');

      return `<td>${chips}</td>`;
    }).join('');

    return `<tr><td class="agenda-hora-label">${horario}</td>${celulas}</tr>`;
  }).join('');

  container.innerHTML = `
    <table class="agenda-tabela">
      <thead><tr><th></th>${cabecalho}</tr></thead>
      <tbody>${linhas}</tbody>
    </table>
  `;

  agendaLigarEventosGrade(container);
}

function agendaRenderizarMes(inicio, fim) {
  const container = document.getElementById('agenda-grade');
  const hojeISO = agendaFormatarDataISO(new Date());
  const mesAtual = agendaDataRef.getMonth();

  const dias = [];
  const cursor = new Date(inicio);
  while (cursor <= fim) {
    dias.push(new Date(cursor));
    cursor.setDate(cursor.getDate() + 1);
  }

  const cabecalho = AGENDA_DIAS_SEMANA.map(d => `<div class="agenda-mes-cabecalho">${d}</div>`).join('');

  const celulas = dias.map(d => {
    const iso = agendaFormatarDataISO(d);
    const consultasDoDia = agendaConsultasCache
        .filter(c => c.dataConsulta === iso)
        .sort((a, b) => a.horario.localeCompare(b.horario));

    const foraDoMes = d.getMonth() !== mesAtual;
    const classes = ['agenda-mes-dia'];
    if (foraDoMes) classes.push('fora-do-mes');
    if (iso === hojeISO) classes.push('hoje');

    const chipsVisiveis = consultasDoDia.slice(0, 3).map(c => `
      <button type="button" class="agenda-chip status-${c.status.toLowerCase()}" data-id="${c.id}">${c.horario.slice(0, 5)} ${escapeHtml(c.pacienteNome)}</button>
    `).join('');
    const restante = consultasDoDia.length > 3 ? `<span class="anexo-nome">+${consultasDoDia.length - 3} mais</span>` : '';

    return `
      <div class="${classes.join(' ')}" data-data="${iso}">
        <div class="agenda-mes-dia-numero">${d.getDate()}</div>
        ${chipsVisiveis}
        ${restante}
      </div>
    `;
  }).join('');

  container.innerHTML = `<div class="agenda-mes-grade">${cabecalho}${celulas}</div>`;

  agendaLigarEventosGrade(container);

  // Clicar num dia do mês (fora de um chip específico) leva pra visão Dia daquele dia.
  container.querySelectorAll('.agenda-mes-dia').forEach(celula => {
    celula.addEventListener('click', (e) => {
      if (e.target.closest('.agenda-chip')) return;
      agendaDataRef = new Date(celula.dataset.data + 'T00:00:00');
      agendaModo = 'dia';
      agendaAtualizarBotoesModo();
      carregarAgenda();
    });
  });
}

function agendaLigarEventosGrade(container) {
  container.querySelectorAll('.agenda-slot-vazio').forEach(slot => {
    slot.addEventListener('click', () => agendaAbrirModal({ data: slot.dataset.data, horario: slot.dataset.horario }));
  });

  container.querySelectorAll('.agenda-chip').forEach(chip => {
    chip.addEventListener('click', (e) => {
      e.stopPropagation();
      const consulta = agendaConsultasCache.find(c => String(c.id) === String(chip.dataset.id));
      if (consulta) agendaAbrirModal(null, consulta);
    });
  });
}

/**
 * @param {{data:string, horario:string}|null} slot - preenchido ao clicar num horário vazio (criar nova).
 * @param {object|null} consultaExistente - preenchido ao clicar num chip já existente (editar/cancelar).
 */
function agendaAbrirModal(slot, consultaExistente) {
  agendaConsultaEditandoId = consultaExistente?.id || null;
  agendaSlotSelecionado = slot;

  const statusWrapper = document.getElementById('agenda-consulta-status-wrapper');
  const btnCancelar = document.getElementById('btn-cancelar-consulta-agenda');
  const selectPaciente = document.getElementById('agenda-consulta-paciente');

  document.getElementById('modal-agenda-titulo').textContent = consultaExistente ? 'Editar Consulta' : 'Nova Consulta';
  statusWrapper.style.display = consultaExistente ? 'block' : 'none';
  btnCancelar.style.display = consultaExistente && consultaExistente.status !== 'CANCELADA' ? 'inline-block' : 'none';

  if (consultaExistente) {
    selectPaciente.value = consultaExistente.pacienteId;
    selectPaciente.disabled = true; // não dá pra trocar o paciente de uma consulta já existente por aqui
    document.getElementById('agenda-consulta-medico').value = consultaExistente.usuarioId;
    document.getElementById('agenda-consulta-data').value = consultaExistente.dataConsulta;
    document.getElementById('agenda-consulta-horario').value = consultaExistente.horario.slice(0, 5);
    document.getElementById('agenda-consulta-especialidade').value = consultaExistente.especialidade || '';
    document.getElementById('agenda-consulta-tipo').value = consultaExistente.tipoAtendimento || '';
    document.getElementById('agenda-consulta-status').value = consultaExistente.status;
  } else {
    document.getElementById('form-agenda-consulta').reset();
    selectPaciente.disabled = false;
    document.getElementById('agenda-consulta-data').value = slot?.data || agendaFormatarDataISO(new Date());
    document.getElementById('agenda-consulta-horario').value = slot?.horario || '';
  }

  document.getElementById('modal-agenda-consulta').style.display = 'flex';
}

function agendaFecharModal() {
  document.getElementById('modal-agenda-consulta').style.display = 'none';
  document.getElementById('agenda-consulta-paciente').disabled = false;
  agendaConsultaEditandoId = null;
  agendaSlotSelecionado = null;
}

async function agendaSalvarConsulta(evento) {
  evento.preventDefault();

  const dto = {
    dataConsulta: document.getElementById('agenda-consulta-data').value,
    horario: document.getElementById('agenda-consulta-horario').value,
    especialidade: document.getElementById('agenda-consulta-especialidade').value.trim() || null,
    tipoAtendimento: document.getElementById('agenda-consulta-tipo').value.trim() || null
  };

  const botao = document.getElementById('btn-salvar-agenda-consulta');
  botao.disabled = true;
  botao.textContent = 'Salvando...';

  try {
    if (agendaConsultaEditandoId) {
      dto.status = document.getElementById('agenda-consulta-status').value;
      await agendaApi.atualizar(agendaConsultaEditandoId, dto);
      mostrarToast('Consulta atualizada.', 'sucesso');
    } else {
      dto.pacienteId = Number(document.getElementById('agenda-consulta-paciente').value);
      dto.usuarioId = Number(document.getElementById('agenda-consulta-medico').value);
      await agendaApi.criar(dto);
      mostrarToast('Consulta marcada com sucesso.', 'sucesso');
    }

    agendaFecharModal();
    await Promise.all([carregarAgenda(), carregarDashboard()]);
  } catch (erro) {
    mostrarToast(erro.message || 'Não foi possível salvar a consulta.', 'erro');
    console.error(erro);
  } finally {
    botao.disabled = false;
    botao.textContent = 'Salvar';
  }
}

async function agendaCancelarConsultaAtual() {
  if (!agendaConsultaEditandoId) return;
  if (!window.confirm('Cancelar esta consulta? O horário ficará livre novamente.')) return;

  try {
    await agendaApi.atualizar(agendaConsultaEditandoId, {
      dataConsulta: document.getElementById('agenda-consulta-data').value,
      horario: document.getElementById('agenda-consulta-horario').value,
      status: 'CANCELADA',
      especialidade: document.getElementById('agenda-consulta-especialidade').value.trim() || null,
      tipoAtendimento: document.getElementById('agenda-consulta-tipo').value.trim() || null
    });
    mostrarToast('Consulta cancelada.', 'sucesso');
    agendaFecharModal();
    await Promise.all([carregarAgenda(), carregarDashboard()]);
  } catch (erro) {
    mostrarToast(erro.message || 'Não foi possível cancelar a consulta.', 'erro');
    console.error(erro);
  }
}

function configurarEventosAgenda() {
  document.getElementById('agenda-modo-dia').addEventListener('click', () => { agendaModo = 'dia'; agendaAtualizarBotoesModo(); carregarAgenda(); });
  document.getElementById('agenda-modo-semana').addEventListener('click', () => { agendaModo = 'semana'; agendaAtualizarBotoesModo(); carregarAgenda(); });
  document.getElementById('agenda-modo-mes').addEventListener('click', () => { agendaModo = 'mes'; agendaAtualizarBotoesModo(); carregarAgenda(); });

  document.getElementById('agenda-hoje').addEventListener('click', () => { agendaDataRef = new Date(); carregarAgenda(); });

  document.getElementById('agenda-anterior').addEventListener('click', () => {
    if (agendaModo === 'dia') agendaDataRef.setDate(agendaDataRef.getDate() - 1);
    else if (agendaModo === 'semana') agendaDataRef.setDate(agendaDataRef.getDate() - 7);
    else agendaDataRef.setMonth(agendaDataRef.getMonth() - 1);
    carregarAgenda();
  });
  document.getElementById('agenda-proximo').addEventListener('click', () => {
    if (agendaModo === 'dia') agendaDataRef.setDate(agendaDataRef.getDate() + 1);
    else if (agendaModo === 'semana') agendaDataRef.setDate(agendaDataRef.getDate() + 7);
    else agendaDataRef.setMonth(agendaDataRef.getMonth() + 1);
    carregarAgenda();
  });

  document.getElementById('btn-nova-consulta-agenda').addEventListener('click', () => agendaAbrirModal(null, null));
  document.getElementById('btn-cancelar-agenda-consulta').addEventListener('click', agendaFecharModal);
  document.getElementById('modal-agenda-consulta').addEventListener('click', (e) => {
    if (e.target.id === 'modal-agenda-consulta') agendaFecharModal();
  });
  document.getElementById('form-agenda-consulta').addEventListener('submit', agendaSalvarConsulta);
  document.getElementById('btn-cancelar-consulta-agenda').addEventListener('click', agendaCancelarConsultaAtual);
}

/* ============================================================
   EVENTOS
   ============================================================ */

function configurarEventos() {
  configurarNavegacao();
  configurarEventosRelatorio();
  configurarEventosValidades();
  configurarEventosPacientes();
  configurarEventosHistoricoClinico();
  configurarEventosAgenda();

  document.getElementById('btn-logout').addEventListener('click', () => {
    if (window.confirm('Deseja realmente sair?')) logout();
  });

  document.getElementById('btn-tema-topbar').addEventListener('click', alternarTema);

  document.getElementById('btn-novo-produto').addEventListener('click', () => abrirModal());
  document.getElementById('btn-cancelar-produto').addEventListener('click', fecharModal);
  document.getElementById('modal-produto').addEventListener('click', (e) => {
    if (e.target.id === 'modal-produto') fecharModal();
  });
  document.getElementById('form-produto').addEventListener('submit', salvarProduto);

  document.getElementById('campo-busca').addEventListener('input', (e) => {
    renderTabela(filtrarProdutos(e.target.value));
  });

  document.getElementById('form-entrada').addEventListener('submit', registrarEntrada);
  document.getElementById('form-saida').addEventListener('submit', registrarSaida);
  document.getElementById('btn-filtrar-historico').addEventListener('click', carregarHistorico);

  // Delegação de evento: a tabela é redesenhada a cada carregamento,
  // então os listeners precisam estar no elemento pai fixo (tbody).
  document.getElementById('tabela-produtos-body').addEventListener('click', (e) => {
    const botaoEditar = e.target.closest('.acao-editar');
    const botaoExcluir = e.target.closest('.acao-excluir');

    if (botaoEditar) {
      const produto = produtosCache.find(p => String(p.id) === String(botaoEditar.dataset.id));
      if (produto) abrirModal(produto);
    }
    if (botaoExcluir) {
      excluirProduto(botaoExcluir.dataset.id);
    }
  });
}
