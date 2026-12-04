'use strict';

/* =========================================================================
   Sistema Hospitalar - Front-end (Sprint 3)
   Cada página declara <body data-page="..."> e este arquivo executa a função
   correspondente, que conversa com a API REST do Spring Boot (mesma origem).
   ========================================================================= */

/* ---------- utilitários ---------- */

const $ = (seletor, raiz = document) => raiz.querySelector(seletor);
const $$ = (seletor, raiz = document) => [...raiz.querySelectorAll(seletor)];
const params = new URLSearchParams(location.search);

const esc = (valor) => String(valor ?? '').replace(/[&<>"']/g, (c) => ({
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
}[c]));

const pad = (n) => String(n).padStart(2, '0');

function hoje() {
  const d = new Date();
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

/** '2026-11-19' -> '19/11/2026' (sem usar Date, para evitar fuso horário) */
function fmtData(iso) {
  if (!iso) return '—';
  const [a, m, d] = iso.split('-');
  return `${d}/${m}/${a}`;
}

/** '09:30:00' -> '09:30' */
const fmtHora = (hora) => (hora ? hora.slice(0, 5) : '—');

function calcularIdade(iso) {
  if (!iso) return null;
  const [a, m, d] = iso.split('-').map(Number);
  const agora = new Date();
  let idade = agora.getFullYear() - a;
  const fezAniversario = (agora.getMonth() + 1 > m)
    || (agora.getMonth() + 1 === m && agora.getDate() >= d);
  if (!fezAniversario) idade--;
  return idade;
}

/* ---------- rótulos dos enums do backend ---------- */

const STATUS_CONSULTA = {
  AGENDADA: ['Agendada', 'badge-info'],
  CONFIRMADA: ['Confirmada', 'badge-info'],
  EM_ATENDIMENTO: ['Em atendimento', 'badge-warn'],
  CONCLUIDA: ['Concluída', 'badge-ok'],
  CANCELADA: ['Cancelada', 'badge-danger'],
  NAO_COMPARECEU: ['Não compareceu', 'badge-muted'],
};
const STATUS_FINAIS = ['CONCLUIDA', 'CANCELADA', 'NAO_COMPARECEU'];

const TIPO_PROFISSIONAL = {
  CLINICO_GERAL: 'Clínico geral',
  ESPECIALISTA: 'Especialista',
  CIRURGIAO: 'Cirurgião',
};
const ESPECIALIDADE = {
  CARDIOLOGIA: 'Cardiologia',
  NEUROLOGIA: 'Neurologia',
  ORTOPEDIA: 'Ortopedia',
};
const TIPO_QUARTO = {
  ENFERMARIA: 'Enfermaria',
  APARTAMENTO: 'Apartamento',
  UTI: 'UTI',
};
const TIPO_CONSULTA = { ROTINA: 'Rotina', ESPECIALIZADA: 'Especializada' };

function areaProfissional(p) {
  if (!p) return '—';
  if (p.tipo === 'ESPECIALISTA') return ESPECIALIDADE[p.especialidade] || '—';
  if (p.tipo === 'CIRURGIAO') return p.areaAtuacao || 'Cirurgia';
  return 'Clínica geral';
}

const nomeProfissional = (p) => (p ? p.nome : '—');
const rotuloProfissional = (p) => `${p.nome} — ${areaProfissional(p)}`;

function badgeConsulta(status) {
  const [texto, classe] = STATUS_CONSULTA[status] || [status, 'badge-muted'];
  return `<span class="badge ${classe}">${esc(texto)}</span>`;
}

/* ---------- comunicação com a API ---------- */

async function api(caminho, metodo = 'GET', corpo) {
  const opcoes = { method: metodo, headers: {} };
  if (corpo !== undefined) {
    opcoes.headers['Content-Type'] = 'application/json';
    opcoes.body = JSON.stringify(corpo);
  }

  let resposta;
  try {
    resposta = await fetch(caminho, opcoes);
  } catch (e) {
    throw new Error('Não foi possível se comunicar com o servidor. '
      + 'Verifique se o backend está em execução.');
  }

  if (resposta.status === 204) return null;

  const texto = await resposta.text();
  let dados = null;
  try { dados = texto ? JSON.parse(texto) : null; } catch (e) { /* sem JSON */ }

  if (!resposta.ok) {
    const erro = new Error(dados?.mensagem || `Erro ${resposta.status} ao processar a requisição.`);
    erro.detalhes = dados?.detalhes || [];
    erro.status = resposta.status;
    throw erro;
  }
  return dados;
}

/* ---------- mensagens para o usuário ---------- */

function mostrarMensagem(texto, tipo = 'danger', detalhes = []) {
  let area = $('#mensagens');
  if (!area) {
    area = document.createElement('div');
    area.id = 'mensagens';
    $('main').prepend(area);
  }
  const caixa = document.createElement('div');
  caixa.className = `alert alert-${tipo}`;
  caixa.setAttribute('role', 'alert');
  caixa.innerHTML = esc(texto)
    + (detalhes.length ? `<ul>${detalhes.map((d) => `<li>${esc(d)}</li>`).join('')}</ul>` : '');
  area.replaceChildren(caixa);
  window.scrollTo({ top: 0, behavior: 'smooth' });
  if (tipo === 'ok') setTimeout(() => caixa.remove(), 4500);
}

const mostrarErro = (e) => mostrarMensagem(e.message, 'danger', e.detalhes || []);

/** Guarda uma mensagem para ser exibida na próxima página (após salvar). */
function lembrarMensagem(texto) {
  try { sessionStorage.setItem('mensagem', texto); } catch (e) { /* ignora */ }
}

function exibirMensagemPendente() {
  try {
    const texto = sessionStorage.getItem('mensagem');
    if (texto) {
      sessionStorage.removeItem('mensagem');
      mostrarMensagem(texto, 'ok');
    }
  } catch (e) { /* ignora */ }
}

/* ---------- peças reutilizáveis ---------- */

const linhaVazia = (colunas, texto) =>
  `<tr><td colspan="${colunas}" class="vazio">${esc(texto)}</td></tr>`;

function opcoes(lista, rotulo, textoInicial) {
  const inicial = textoInicial !== undefined
    ? `<option value="">${esc(textoInicial)}</option>` : '';
  return inicial + lista.map((item) =>
    `<option value="${esc(item.id)}">${esc(rotulo(item))}</option>`).join('');
}

async function excluirRegistro(url, descricao, aposExcluir) {
  if (!confirm(`Deseja realmente excluir ${descricao}?`)) return;
  try {
    await api(url, 'DELETE');
    await aposExcluir();
    mostrarMensagem('Registro excluído com sucesso.', 'ok');
  } catch (e) {
    mostrarErro(e);
  }
}

const valorDe = (id) => $(`#${id}`).value.trim();

function definirTitulos(breadcrumb, titulo, botao) {
  if ($('#breadcrumb-atual')) $('#breadcrumb-atual').textContent = breadcrumb;
  if ($('#titulo')) $('#titulo').textContent = titulo;
  if (botao && $('#botao-salvar')) $('#botao-salvar').textContent = botao;
}

/** Liga o envio do formulário (com validação HTML5 do navegador). */
function aoEnviar(acao) {
  const form = $('#formulario');
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const botao = $('#botao-salvar');
    botao.disabled = true;
    try {
      await acao();
    } catch (e) {
      mostrarErro(e);
    } finally {
      botao.disabled = false;
    }
  });
}

function desabilitarFormulario() {
  $$('#formulario input, #formulario select, #formulario textarea')
    .forEach((campo) => { campo.disabled = true; });
  const botao = $('#botao-salvar');
  if (botao) botao.hidden = true;
}

/* =========================================================================
   PAINEL
   ========================================================================= */

async function paginaPainel() {
  const [pacientes, consultas, internacoes, quartos] = await Promise.all([
    api('/pacientes'), api('/consultas'), api('/internacoes'), api('/quartos'),
  ]);
  const dia = hoje();

  $('#subtitulo').textContent = `Visão geral do hospital hoje, ${fmtData(dia)}`;

  const consultasHoje = consultas.filter((c) => c.data === dia);
  const realizadas = consultasHoje.filter((c) => c.statusConsulta === 'CONCLUIDA').length;
  const ativas = internacoes.filter((i) => !i.dataEfetivaAlta);
  const totalLeitos = quartos.reduce((soma, q) => soma + q.capacidadeMaxima, 0);
  const ocupados = quartos.reduce((soma, q) => soma + q.ocupacaoAtual, 0);

  $('#stat-pacientes').textContent = pacientes.length;
  $('#stat-consultas').textContent = consultasHoje.length;
  $('#hint-consultas').textContent = `${realizadas} já realizadas`;
  $('#stat-internacoes').textContent = ativas.length;
  $('#stat-leitos').textContent = Math.max(totalLeitos - ocupados, 0);
  $('#hint-leitos').textContent = `de ${totalLeitos} leitos no total`;

  const proximas = consultas
    .filter((c) => !STATUS_FINAIS.includes(c.statusConsulta) && c.data >= dia)
    .sort((a, b) => `${a.data}${a.horario}`.localeCompare(`${b.data}${b.horario}`))
    .slice(0, 5);

  $('#proximas-consultas').innerHTML = proximas.length
    ? proximas.map((c) => `<tr>
        <td>${fmtData(c.data)} ${fmtHora(c.horario)}</td>
        <td>${esc(c.paciente?.nome)}</td>
        <td>${esc(nomeProfissional(c.profissionalResponsavel))}</td>
        <td>${badgeConsulta(c.statusConsulta)}</td></tr>`).join('')
    : linhaVazia(4, 'Nenhuma consulta pendente.');

  const altas = internacoes.filter((i) => i.dataPrevistaAlta === dia || i.dataEfetivaAlta === dia);

  $('#altas-previstas').innerHTML = altas.length
    ? altas.map((i) => `<tr>
        <td>${esc(i.paciente?.nome)}</td>
        <td>${esc(i.quarto?.numero)}</td>
        <td>${fmtData(i.dataEntrada)}</td>
        <td>${i.dataEfetivaAlta
          ? '<span class="badge badge-ok">Alta realizada</span>'
          : '<span class="badge badge-warn">Alta prevista</span>'}</td></tr>`).join('')
    : linhaVazia(4, 'Nenhuma alta prevista para hoje.');
}

/* =========================================================================
   PACIENTES
   ========================================================================= */

async function paginaPacientes() {
  let lista = [];
  const tabela = $('#tabela');
  const busca = $('#busca');

  const desenhar = () => {
    const termo = busca.value.trim().toLowerCase();
    const filtrados = lista.filter((p) =>
      [p.nome, p.cpf, p.email].some((v) => (v || '').toLowerCase().includes(termo)));

    tabela.innerHTML = filtrados.length
      ? filtrados.map((p) => `<tr>
          <td>${esc(p.nome)}</td><td>${esc(p.cpf)}</td>
          <td>${fmtData(p.dataNascimento)}</td>
          <td>${esc(p.telefone)}</td><td>${esc(p.email)}</td>
          <td class="actions">
            <a href="historico.html?id=${p.id}" class="btn btn-sm">Histórico</a>
            <a href="paciente-form.html?id=${p.id}" class="btn btn-sm">Editar</a>
            <button type="button" class="btn btn-sm btn-danger"
              data-excluir="${p.id}" data-nome="${esc(p.nome)}">Excluir</button>
          </td></tr>`).join('')
      : linhaVazia(6, 'Nenhum paciente encontrado.');

    $('#contagem').textContent = `Mostrando ${filtrados.length} de ${lista.length} paciente(s)`;
  };

  const carregar = async () => { lista = await api('/pacientes'); desenhar(); };

  busca.addEventListener('input', desenhar);
  tabela.addEventListener('click', (ev) => {
    const botao = ev.target.closest('[data-excluir]');
    if (botao) {
      excluirRegistro(`/pacientes/${botao.dataset.excluir}`,
        `o paciente ${botao.dataset.nome}`, carregar);
    }
  });

  await carregar();
}

async function paginaPacienteForm() {
  const id = params.get('id');

  if (id) {
    const p = await api(`/pacientes/${id}`);
    definirTitulos('Editar', 'Editar Paciente', 'Salvar alterações');
    $('#nome').value = p.nome || '';
    $('#cpf').value = p.cpf || '';
    $('#nascimento').value = p.dataNascimento || '';
    $('#telefone').value = p.telefone || '';
    $('#email').value = p.email || '';
    const e = p.endereco || {};
    $('#cep').value = e.cep || '';
    $('#logradouro').value = e.logradouro || '';
    $('#numero').value = e.numero ?? '';
    $('#bairro').value = e.bairro || '';
    $('#cidade').value = e.cidade || '';
    $('#estado').value = e.estado || '';
  }

  aoEnviar(async () => {
    const corpo = {
      nome: valorDe('nome'),
      cpf: valorDe('cpf'),
      dataNascimento: $('#nascimento').value,
      telefone: valorDe('telefone'),
      email: valorDe('email'),
      endereco: {
        logradouro: valorDe('logradouro'),
        numero: Number($('#numero').value || 0),
        bairro: valorDe('bairro'),
        cidade: valorDe('cidade'),
        estado: valorDe('estado').toUpperCase(),
        cep: valorDe('cep'),
      },
    };

    if (id) await api(`/pacientes/${id}`, 'PUT', corpo);
    else await api('/pacientes', 'POST', corpo);

    lembrarMensagem('Paciente salvo com sucesso.');
    location.href = 'pacientes.html';
  });
}

/* =========================================================================
   PROFISSIONAIS
   ========================================================================= */

async function paginaProfissionais() {
  let lista = [];
  const tabela = $('#tabela');
  const busca = $('#busca');
  const filtro = $('#filtro-area');

  const desenhar = () => {
    const termo = busca.value.trim().toLowerCase();
    const area = filtro.value;

    const filtrados = lista.filter((p) => {
      const combinaTexto = [p.nome, p.registroProfissional]
        .some((v) => (v || '').toLowerCase().includes(termo));
      const combinaArea = !area || p.tipo === area || p.especialidade === area;
      return combinaTexto && combinaArea;
    });

    tabela.innerHTML = filtrados.length
      ? filtrados.map((p) => `<tr>
          <td>${esc(p.nome)}</td><td>${esc(p.registroProfissional)}</td>
          <td>${esc(TIPO_PROFISSIONAL[p.tipo] || p.tipo)}</td>
          <td>${esc(areaProfissional(p))}</td>
          <td>${esc(p.telefone)}</td><td>${esc(p.email)}</td>
          <td class="actions">
            <a href="consultas.html?profissional=${p.id}" class="btn btn-sm">Agenda</a>
            <a href="profissional-form.html?id=${p.id}" class="btn btn-sm">Editar</a>
            <button type="button" class="btn btn-sm btn-danger"
              data-excluir="${p.id}" data-nome="${esc(p.nome)}">Excluir</button>
          </td></tr>`).join('')
      : linhaVazia(7, 'Nenhum profissional encontrado.');

    $('#contagem').textContent = `Mostrando ${filtrados.length} de ${lista.length} profissional(is)`;
  };

  const carregar = async () => { lista = await api('/profissionais'); desenhar(); };

  busca.addEventListener('input', desenhar);
  filtro.addEventListener('change', desenhar);
  tabela.addEventListener('click', (ev) => {
    const botao = ev.target.closest('[data-excluir]');
    if (botao) {
      excluirRegistro(`/profissionais/${botao.dataset.excluir}`,
        `o profissional ${botao.dataset.nome}`, carregar);
    }
  });

  await carregar();
}

async function paginaProfissionalForm() {
  const id = params.get('id');
  const categoria = $('#categoria');

  const atualizarCampos = () => {
    $('#campo-especialidade').hidden = categoria.value !== 'ESPECIALISTA';
    $('#campo-area').hidden = categoria.value !== 'CIRURGIAO';
    $('#especialidade').required = categoria.value === 'ESPECIALISTA';
    $('#area').required = categoria.value === 'CIRURGIAO';
  };
  categoria.addEventListener('change', atualizarCampos);
  atualizarCampos();

  if (id) {
    const p = await api(`/profissionais/${id}`);
    definirTitulos('Editar', 'Editar Profissional da Saúde', 'Salvar alterações');
    categoria.value = p.tipo;
    categoria.disabled = true; // o backend não permite trocar a categoria
    $('#nome').value = p.nome || '';
    $('#registro').value = p.registroProfissional || '';
    $('#telefone').value = p.telefone || '';
    $('#email').value = p.email || '';
    $('#especialidade').value = p.especialidade || '';
    $('#area').value = p.areaAtuacao || '';
    atualizarCampos();
  }

  aoEnviar(async () => {
    const tipo = categoria.value;
    const corpo = {
      tipo,
      nome: valorDe('nome'),
      registroProfissional: valorDe('registro'),
      telefone: valorDe('telefone'),
      email: valorDe('email'),
      especialidade: tipo === 'ESPECIALISTA' ? ($('#especialidade').value || null) : null,
      areaAtuacaoCirurgica: tipo === 'CIRURGIAO' ? valorDe('area') : null,
    };

    if (id) await api(`/profissionais/${id}`, 'PUT', corpo);
    else await api('/profissionais', 'POST', corpo);

    lembrarMensagem('Profissional salvo com sucesso.');
    location.href = 'profissionais.html';
  });
}

/* =========================================================================
   CONSULTAS
   ========================================================================= */

function acoesDaConsulta(c) {
  const botao = (acao, texto, extra = '') =>
    `<button type="button" class="btn btn-sm ${extra}" data-acao="${acao}" data-id="${c.id}">${texto}</button>`;

  switch (c.statusConsulta) {
    case 'AGENDADA':
      return `<a href="consulta-form.html?id=${c.id}" class="btn btn-sm">Editar</a>`
        + botao('confirmar', 'Confirmar')
        + botao('cancelar', 'Cancelar', 'btn-danger')
        + botao('nao-compareceu', 'Faltou');
    case 'CONFIRMADA':
      return botao('iniciar', 'Iniciar')
        + botao('cancelar', 'Cancelar', 'btn-danger')
        + botao('nao-compareceu', 'Faltou');
    case 'EM_ATENDIMENTO':
      return botao('realizar', 'Concluir');
    default:
      return `<a href="consulta-form.html?id=${c.id}" class="btn btn-sm">Ver</a>`;
  }
}

async function paginaConsultas() {
  let lista = [];
  const tabela = $('#tabela');
  const filtroProfissional = $('#filtro-profissional');
  let consultaAtual = null;

  const profissionais = await api('/profissionais');
  filtroProfissional.innerHTML = opcoes(profissionais, rotuloProfissional, 'Todos os profissionais');
  if (params.get('profissional')) filtroProfissional.value = params.get('profissional');

  $('#filtro-status').innerHTML = '<option value="">Todas as situações</option>'
    + Object.entries(STATUS_CONSULTA)
      .map(([valor, [texto]]) => `<option value="${valor}">${texto}</option>`).join('');

  const desenhar = () => {
    const termo = $('#busca').value.trim().toLowerCase();
    const data = $('#filtro-data').value;
    const prof = filtroProfissional.value;
    const status = $('#filtro-status').value;

    const filtradas = lista
      .filter((c) => (c.paciente?.nome || '').toLowerCase().includes(termo))
      .filter((c) => !data || c.data === data)
      .filter((c) => !prof || String(c.profissionalResponsavel?.id) === prof)
      .filter((c) => !status || c.statusConsulta === status)
      .sort((a, b) => `${a.data}${a.horario}`.localeCompare(`${b.data}${b.horario}`));

    tabela.innerHTML = filtradas.length
      ? filtradas.map((c) => `<tr>
          <td>${fmtData(c.data)}</td><td>${fmtHora(c.horario)}</td>
          <td>${esc(c.paciente?.nome)}</td>
          <td>${esc(nomeProfissional(c.profissionalResponsavel))}</td>
          <td>${esc(TIPO_CONSULTA[c.tipo] || c.tipo)}${c.especialidade
            ? ` · ${esc(ESPECIALIDADE[c.especialidade])}` : ''}</td>
          <td>${esc(c.motivo)}</td>
          <td>${badgeConsulta(c.statusConsulta)}</td>
          <td class="actions">${acoesDaConsulta(c)}</td></tr>`).join('')
      : linhaVazia(8, 'Nenhuma consulta encontrada.');

    $('#contagem').textContent = `Mostrando ${filtradas.length} de ${lista.length} consulta(s)`;
  };

  const carregar = async () => { lista = await api('/consultas'); desenhar(); };

  ['input', 'change'].forEach((evento) => {
    $('#busca').addEventListener(evento, desenhar);
    $('#filtro-data').addEventListener(evento, desenhar);
    filtroProfissional.addEventListener(evento, desenhar);
    $('#filtro-status').addEventListener(evento, desenhar);
  });
  $('#limpar-filtros').addEventListener('click', () => {
    $('#busca').value = '';
    $('#filtro-data').value = '';
    filtroProfissional.value = '';
    $('#filtro-status').value = '';
    desenhar();
  });

  const dialogo = $('#dialogo-observacoes');

  tabela.addEventListener('click', async (ev) => {
    const botao = ev.target.closest('[data-acao]');
    if (!botao) return;

    const { acao, id } = botao.dataset;

    if (acao === 'realizar') {
      consultaAtual = id;
      $('#observacoes').value = '';
      dialogo.showModal();
      return;
    }

    if (acao === 'cancelar' && !confirm('Deseja realmente cancelar esta consulta?')) return;

    try {
      await api(`/consultas/${id}/${acao}`, 'PATCH');
      await carregar();
      mostrarMensagem('Situação da consulta atualizada.', 'ok');
    } catch (e) {
      mostrarErro(e);
    }
  });

  $('#cancelar-observacoes').addEventListener('click', () => dialogo.close());

  $('#form-observacoes').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    try {
      await api(`/consultas/${consultaAtual}/realizar`, 'PATCH',
        { observacoes: $('#observacoes').value });
      dialogo.close();
      await carregar();
      mostrarMensagem('Consulta concluída com sucesso.', 'ok');
    } catch (e) {
      dialogo.close();
      mostrarErro(e);
    }
  });

  await carregar();
}

async function paginaConsultaForm() {
  const id = params.get('id');
  const [pacientes, profissionais] = await Promise.all([api('/pacientes'), api('/profissionais')]);

  const selPaciente = $('#paciente');
  const selProfissional = $('#profissional');
  const selTipo = $('#tipo');

  selPaciente.innerHTML = opcoes(pacientes, (p) => `${p.nome} - ${p.cpf}`, 'Selecione o paciente...');

  const atualizarProfissionais = () => {
    const tipo = selTipo.value;
    const exigido = tipo === 'ROTINA' ? 'CLINICO_GERAL' : tipo === 'ESPECIALIZADA' ? 'ESPECIALISTA' : null;
    const elegiveis = profissionais.filter((p) => p.tipo === exigido);

    selProfissional.innerHTML = opcoes(elegiveis, rotuloProfissional,
      exigido ? 'Selecione o profissional...' : 'Escolha primeiro o tipo de consulta');
    selProfissional.disabled = !exigido;
    $('#dica-tipo').textContent = tipo === 'ROTINA'
      ? 'Consultas de rotina são realizadas por médicos clínicos gerais.'
      : tipo === 'ESPECIALIZADA'
        ? 'Consultas especializadas usam a especialidade do médico escolhido.'
        : '';
  };
  selTipo.addEventListener('change', atualizarProfissionais);
  atualizarProfissionais();

  let consulta = null;
  if (id) {
    consulta = await api(`/consultas/${id}`);
    definirTitulos('Editar', 'Editar Consulta', 'Salvar alterações');
    selTipo.value = consulta.tipo;
    atualizarProfissionais();
    selPaciente.value = consulta.paciente?.id;
    selProfissional.value = consulta.profissionalResponsavel?.id;
    $('#data').value = consulta.data || '';
    $('#horario').value = (consulta.horario || '').slice(0, 5);
    $('#motivo').value = consulta.motivo || '';

    if (consulta.statusConsulta !== 'AGENDADA') {
      definirTitulos('Detalhes', 'Detalhes da Consulta');
      $('#bloco-situacao').hidden = false;
      $('#situacao').innerHTML = badgeConsulta(consulta.statusConsulta);
      $('#bloco-observacoes').hidden = false;
      $('#observacoes').value = consulta.observacoesMedicas || '';
      desabilitarFormulario();
    } else {
      // só data, horário e motivo podem mudar em consultas agendadas
      [selTipo, selPaciente, selProfissional].forEach((campo) => { campo.disabled = true; });
    }
  }

  aoEnviar(async () => {
    const corpo = {
      tipo: selTipo.value,
      data: $('#data').value,
      horario: $('#horario').value,
      motivo: valorDe('motivo'),
      pacienteId: Number(consulta ? consulta.paciente.id : selPaciente.value),
      profissionalId: Number(consulta ? consulta.profissionalResponsavel.id : selProfissional.value),
      especialidade: null,
    };

    if (corpo.tipo === 'ESPECIALIZADA') {
      const medico = profissionais.find((p) => p.id === corpo.profissionalId);
      corpo.especialidade = medico?.especialidade || null;
    }

    if (id) await api(`/consultas/${id}`, 'PUT', corpo);
    else await api('/consultas', 'POST', corpo);

    lembrarMensagem('Consulta salva com sucesso.');
    location.href = 'consultas.html';
  });
}

/* =========================================================================
   INTERNAÇÕES
   ========================================================================= */

async function paginaInternacoes() {
  let lista = [];
  const tabela = $('#tabela');
  const dialogo = $('#dialogo-alta');
  let internacaoAtual = null;

  const desenhar = () => {
    const termo = $('#busca').value.trim().toLowerCase();
    const situacao = $('#filtro-situacao').value;

    const filtradas = lista
      .filter((i) => (i.paciente?.nome || '').toLowerCase().includes(termo)
        || String(i.quarto?.numero ?? '').includes(termo))
      .filter((i) => !situacao
        || (situacao === 'ATIVAS' ? !i.dataEfetivaAlta : !!i.dataEfetivaAlta));

    tabela.innerHTML = filtradas.length
      ? filtradas.map((i) => {
        const ativa = !i.dataEfetivaAlta;
        return `<tr>
          <td>${esc(i.paciente?.nome)}</td>
          <td>${esc(nomeProfissional(i.profissionalResponsavel))}</td>
          <td>${esc(i.quarto?.numero)}</td>
          <td>${fmtData(i.dataEntrada)}</td>
          <td>${fmtData(i.dataPrevistaAlta)}</td>
          <td>${fmtData(i.dataEfetivaAlta)}</td>
          <td>${ativa ? '<span class="badge badge-warn">Internado</span>'
            : '<span class="badge badge-ok">Alta</span>'}</td>
          <td class="actions">${ativa
            ? `<a href="internacao-form.html?id=${i.id}" class="btn btn-sm">Editar</a>
               <button type="button" class="btn btn-sm" data-alta="${i.id}">Dar alta</button>`
            : `<a href="internacao-form.html?id=${i.id}" class="btn btn-sm">Ver</a>
               <button type="button" class="btn btn-sm btn-danger" data-excluir="${i.id}"
                 data-nome="${esc(i.paciente?.nome)}">Excluir</button>`}
          </td></tr>`;
      }).join('')
      : linhaVazia(8, 'Nenhuma internação encontrada.');

    const ativas = lista.filter((i) => !i.dataEfetivaAlta).length;
    $('#contagem').textContent =
      `Mostrando ${filtradas.length} de ${lista.length} internação(ões) (${ativas} ativas)`;
  };

  const carregar = async () => { lista = await api('/internacoes'); desenhar(); };

  $('#busca').addEventListener('input', desenhar);
  $('#filtro-situacao').addEventListener('change', desenhar);

  tabela.addEventListener('click', (ev) => {
    const alta = ev.target.closest('[data-alta]');
    if (alta) {
      internacaoAtual = alta.dataset.alta;
      $('#data-alta').value = hoje();
      dialogo.showModal();
      return;
    }
    const excluir = ev.target.closest('[data-excluir]');
    if (excluir) {
      excluirRegistro(`/internacoes/${excluir.dataset.excluir}`,
        `a internação de ${excluir.dataset.nome}`, carregar);
    }
  });

  $('#cancelar-alta').addEventListener('click', () => dialogo.close());

  $('#form-alta').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    try {
      await api(`/internacoes/${internacaoAtual}/alta?data=${encodeURIComponent($('#data-alta').value)}`, 'PATCH');
      dialogo.close();
      await carregar();
      mostrarMensagem('Alta registrada com sucesso.', 'ok');
    } catch (e) {
      dialogo.close();
      mostrarErro(e);
    }
  });

  await carregar();
}

async function paginaInternacaoForm() {
  const id = params.get('id');
  const [pacientes, profissionais, quartos] = await Promise.all([
    api('/pacientes'), api('/profissionais'), api('/quartos'),
  ]);

  const rotuloQuarto = (q) => {
    const livres = q.capacidadeMaxima - q.ocupacaoAtual;
    return `${q.numero} - ${q.andar}º andar · ${TIPO_QUARTO[q.tipo] || q.tipo} `
      + `(${livres} de ${q.capacidadeMaxima} leitos livres)`;
  };

  $('#paciente').innerHTML = opcoes(pacientes, (p) => `${p.nome} - ${p.cpf}`, 'Selecione o paciente...');
  $('#profissional').innerHTML = opcoes(profissionais, rotuloProfissional, 'Selecione o profissional...');
  $('#quarto').innerHTML = opcoes(
    quartos.filter((q) => q.ocupacaoAtual < q.capacidadeMaxima), rotuloQuarto, 'Selecione o quarto...');

  let internacao = null;
  if (id) {
    internacao = await api(`/internacoes/${id}`);
    const ativa = !internacao.dataEfetivaAlta;
    definirTitulos(ativa ? 'Editar' : 'Detalhes',
      ativa ? 'Editar Internação' : 'Detalhes da Internação', 'Salvar alterações');

    // garante que o quarto atual apareça mesmo que esteja lotado
    $('#quarto').innerHTML = opcoes([internacao.quarto], rotuloQuarto);
    $('#paciente').value = internacao.paciente?.id;
    $('#profissional').value = internacao.profissionalResponsavel?.id;
    $('#quarto').value = internacao.quarto?.id;
    $('#entrada').value = internacao.dataEntrada || '';
    $('#prevista').value = internacao.dataPrevistaAlta || '';
    $('#observacoes').value = internacao.observacoes || '';

    if (internacao.dataEfetivaAlta) {
      $('#bloco-efetiva').hidden = false;
      $('#efetiva').value = internacao.dataEfetivaAlta;
    }

    // só datas e observações podem mudar após registrar a internação
    ['paciente', 'profissional', 'quarto'].forEach((campo) => { $(`#${campo}`).disabled = true; });
    if (!ativa) desabilitarFormulario();
  }

  aoEnviar(async () => {
    const corpo = {
      dataEntrada: $('#entrada').value,
      dataPrevistaAlta: $('#prevista').value,
      observacoes: $('#observacoes').value.trim(),
      pacienteId: Number(internacao ? internacao.paciente.id : $('#paciente').value),
      profissionalId: Number(internacao ? internacao.profissionalResponsavel.id : $('#profissional').value),
      quartoId: Number(internacao ? internacao.quarto.id : $('#quarto').value),
    };

    if (id) await api(`/internacoes/${id}`, 'PUT', corpo);
    else await api('/internacoes', 'POST', corpo);

    lembrarMensagem('Internação salva com sucesso.');
    location.href = 'internacoes.html';
  });
}

/* =========================================================================
   QUARTOS
   ========================================================================= */

async function paginaQuartos() {
  let lista = [];
  const grade = $('#grade');

  const desenhar = () => {
    const andar = $('#filtro-andar').value;
    const situacao = $('#filtro-situacao').value;

    const filtrados = lista
      .filter((q) => !andar || String(q.andar) === andar)
      .filter((q) => !situacao || q.situacao === situacao)
      .sort((a, b) => a.numero - b.numero);

    grade.innerHTML = filtrados.length
      ? filtrados.map((q) => {
        const pct = Math.min(100, Math.round((q.ocupacaoAtual / q.capacidadeMaxima) * 100));
        const disponivel = q.situacao === 'DISPONIVEL';
        return `<div class="room">
          <div class="room-header"><span class="room-number">${esc(q.numero)}</span>
            <span class="badge ${disponivel ? 'badge-ok' : 'badge-danger'}">${disponivel ? 'Disponível' : 'Ocupado'}</span></div>
          <div class="hint">${esc(q.andar)}º andar · ${esc(TIPO_QUARTO[q.tipo] || q.tipo)}</div>
          <div class="bar"><span class="${pct >= 100 ? 'full' : ''}" style="width: ${pct}%"></span></div>
          <div class="hint">${q.ocupacaoAtual} de ${q.capacidadeMaxima} leitos ocupados</div>
          <div class="actions room-actions">
            <a href="quarto-form.html?id=${q.id}" class="btn btn-sm">Editar</a>
            <button type="button" class="btn btn-sm btn-danger" data-excluir="${q.id}"
              data-nome="${esc(q.numero)}">Excluir</button>
          </div></div>`;
      }).join('')
      : '<p class="vazio">Nenhum quarto encontrado.</p>';
  };

  const carregar = async () => {
    lista = await api('/quartos');
    const andarAtual = $('#filtro-andar').value;
    const andares = [...new Set(lista.map((q) => q.andar))].sort((a, b) => a - b);
    $('#filtro-andar').innerHTML = '<option value="">Todos os andares</option>'
      + andares.map((a) => `<option value="${a}">${a}º andar</option>`).join('');
    $('#filtro-andar').value = andarAtual;
    desenhar();
  };

  $('#filtro-andar').addEventListener('change', desenhar);
  $('#filtro-situacao').addEventListener('change', desenhar);
  grade.addEventListener('click', (ev) => {
    const botao = ev.target.closest('[data-excluir]');
    if (botao) {
      excluirRegistro(`/quartos/${botao.dataset.excluir}`,
        `o quarto ${botao.dataset.nome}`, carregar);
    }
  });

  await carregar();
}

async function paginaQuartoForm() {
  const id = params.get('id');

  if (id) {
    const q = await api(`/quartos/${id}`);
    definirTitulos('Editar', 'Editar Quarto', 'Salvar alterações');
    $('#numero').value = q.numero;
    $('#andar').value = q.andar;
    $('#capacidade').value = q.capacidadeMaxima;
    $('#tipo').value = q.tipo;
    $('#situacao').value = q.situacao;
  }

  aoEnviar(async () => {
    const corpo = {
      numero: Number($('#numero').value),
      andar: Number($('#andar').value),
      capacidadeMaxima: Number($('#capacidade').value),
      tipo: $('#tipo').value || null,
    };

    if (id) await api(`/quartos/${id}`, 'PUT', corpo);
    else await api('/quartos', 'POST', corpo);

    lembrarMensagem('Quarto salvo com sucesso.');
    location.href = 'quartos.html';
  });
}

/* =========================================================================
   HISTÓRICO DO PACIENTE
   ========================================================================= */

async function paginaHistorico() {
  const [pacientes, consultas, internacoes] = await Promise.all([
    api('/pacientes'), api('/consultas'), api('/internacoes'),
  ]);

  let pacienteAtual = null;
  let aba = 'todos';

  const eventos = () => {
    const doPaciente = (item) => item.paciente?.id === pacienteAtual.id;

    const deConsultas = consultas.filter(doPaciente).map((c) => ({
      tipo: 'consulta',
      ordem: `${c.data}T${c.horario || '00:00'}`,
      html: `<li>
        <div class="date">${fmtData(c.data)} · ${fmtHora(c.horario)} · Consulta ${esc((TIPO_CONSULTA[c.tipo] || '').toLowerCase())}</div>
        <h3>${esc(c.motivo)} ${badgeConsulta(c.statusConsulta)}</h3>
        <p>${esc(c.profissionalResponsavel?.nome)} (${esc(areaProfissional(c.profissionalResponsavel))}).
          ${esc(c.observacoesMedicas || '')}</p></li>`,
    }));

    const deInternacoes = internacoes.filter(doPaciente).map((i) => ({
      tipo: 'internacao',
      ordem: `${i.dataEntrada}T00:00`,
      html: `<li class="internacao">
        <div class="date">${fmtData(i.dataEntrada)}${i.dataEfetivaAlta ? ` a ${fmtData(i.dataEfetivaAlta)}` : ''} · Internação · Quarto ${esc(i.quarto?.numero)}</div>
        <h3>Internação ${i.dataEfetivaAlta
          ? '<span class="badge badge-ok">Alta</span>'
          : '<span class="badge badge-warn">Internado</span>'}</h3>
        <p>${esc(i.profissionalResponsavel?.nome)} (${esc(areaProfissional(i.profissionalResponsavel))}).
          ${esc(i.observacoes || '')} Alta prevista para ${fmtData(i.dataPrevistaAlta)}.</p></li>`,
    }));

    return [...deConsultas, ...deInternacoes].sort((a, b) => b.ordem.localeCompare(a.ordem));
  };

  const desenharLinhaDoTempo = () => {
    const todos = eventos();
    const qtdConsultas = todos.filter((e) => e.tipo === 'consulta').length;
    const qtdInternacoes = todos.filter((e) => e.tipo === 'internacao').length;

    $('#aba-todos').textContent = `Todos (${todos.length})`;
    $('#aba-consultas').textContent = `Consultas (${qtdConsultas})`;
    $('#aba-internacoes').textContent = `Internações (${qtdInternacoes})`;

    $$('.tab').forEach((t) => t.classList.toggle('active', t.dataset.aba === aba));

    const exibidos = todos.filter((e) => aba === 'todos'
      || (aba === 'consultas' ? e.tipo === 'consulta' : e.tipo === 'internacao'));

    $('#linha-do-tempo').innerHTML = exibidos.length
      ? exibidos.map((e) => e.html).join('')
      : '<li class="vazio">Nenhum registro encontrado.</li>';
  };

  const mostrarPaciente = (p) => {
    pacienteAtual = p;
    aba = 'todos';

    const e = p.endereco;
    const endereco = e
      ? `${e.logradouro}, ${e.numero} - ${e.bairro}, ${e.cidade}/${e.estado}` : '—';
    const idade = calcularIdade(p.dataNascimento);

    $('#nome-paciente').textContent = p.nome;
    $('#info-paciente').innerHTML = `
      <div><dt>CPF</dt><dd>${esc(p.cpf)}</dd></div>
      <div><dt>Data de nascimento</dt><dd>${fmtData(p.dataNascimento)}${idade !== null ? ` (${idade} anos)` : ''}</dd></div>
      <div><dt>Telefone</dt><dd>${esc(p.telefone)}</dd></div>
      <div><dt>E-mail</dt><dd>${esc(p.email)}</dd></div>
      <div><dt>Endereço</dt><dd>${esc(endereco)}</dd></div>`;

    const info = p.historico?.informacoesRelevantes || [];
    $('#informacoes').hidden = info.length === 0;
    $('#lista-informacoes').innerHTML = info.map((i) => `<li>${esc(i)}</li>`).join('');

    $('#secao-paciente').hidden = false;
    $('#secao-historico').hidden = false;
    desenharLinhaDoTempo();
  };

  const buscar = () => {
    const termo = $('#busca').value.trim().toLowerCase();
    if (!termo) return;
    const encontrado = pacientes.find((p) =>
      (p.nome || '').toLowerCase().includes(termo) || (p.cpf || '').toLowerCase().includes(termo));

    if (encontrado) {
      $('#mensagens').replaceChildren();
      mostrarPaciente(encontrado);
    } else {
      $('#secao-paciente').hidden = true;
      $('#secao-historico').hidden = true;
      mostrarMensagem('Nenhum paciente encontrado para a busca informada.', 'warn');
    }
  };

  $('#botao-buscar').addEventListener('click', buscar);
  $('#busca').addEventListener('keydown', (ev) => {
    if (ev.key === 'Enter') { ev.preventDefault(); buscar(); }
  });
  $$('.tab').forEach((t) => t.addEventListener('click', () => {
    if (!pacienteAtual) return;
    aba = t.dataset.aba;
    desenharLinhaDoTempo();
  }));

  const idInicial = params.get('id');
  if (idInicial) {
    const p = pacientes.find((x) => String(x.id) === idInicial);
    if (p) { $('#busca').value = p.nome; mostrarPaciente(p); }
  }
}

/* =========================================================================
   INICIALIZAÇÃO
   ========================================================================= */

const PAGINAS = {
  painel: paginaPainel,
  pacientes: paginaPacientes,
  'paciente-form': paginaPacienteForm,
  profissionais: paginaProfissionais,
  'profissional-form': paginaProfissionalForm,
  consultas: paginaConsultas,
  'consulta-form': paginaConsultaForm,
  internacoes: paginaInternacoes,
  'internacao-form': paginaInternacaoForm,
  quartos: paginaQuartos,
  'quarto-form': paginaQuartoForm,
  historico: paginaHistorico,
};

document.addEventListener('DOMContentLoaded', () => {
  // formulários de busca/filtro não devem recarregar a página
  $$('form.toolbar').forEach((f) => f.addEventListener('submit', (ev) => ev.preventDefault()));

  exibirMensagemPendente();

  const iniciar = PAGINAS[document.body.dataset.page];
  if (iniciar) iniciar().catch(mostrarErro);
});
