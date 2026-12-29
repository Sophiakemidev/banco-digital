const $ = (seletor) => document.querySelector(seletor);
const moeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const dataHora = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" });

const estado = {
  token: sessionStorage.getItem("token"),
  nome: sessionStorage.getItem("nome"),
  contas: [],
  contaAtual: null,
  extrato: { pagina: 0, de: "", ate: "" },
};

class ErroApi extends Error {
  constructor(problema, status) {
    super(problema.detail || "Não foi possível concluir a operação.");
    this.status = status;
    this.codigo = problema.codigo;
    this.campos = problema.campos || [];
  }
}

async function api(caminho, { metodo = "GET", corpo, cabecalhos = {} } = {}) {
  const resposta = await fetch(caminho, {
    method: metodo,
    headers: {
      ...(corpo ? { "Content-Type": "application/json" } : {}),
      ...(estado.token ? { Authorization: `Bearer ${estado.token}` } : {}),
      ...cabecalhos,
    },
    body: corpo,
  });
  const dados = await resposta.json().catch(() => ({}));
  if (resposta.status === 401 && estado.token) {
    sair("Sua sessão expirou. Entre novamente.");
  }
  if (!resposta.ok) throw new ErroApi(dados, resposta.status);
  return dados;
}

function valorParaApi(texto) {
  let limpo = texto.trim().replace(/\s|R\$/g, "");
  if (limpo.includes(",")) limpo = limpo.replace(/\./g, "").replace(",", ".");
  if (!/^\d+(\.\d{1,2})?$/.test(limpo) || Number(limpo) <= 0) return null;
  return limpo;
}

let temporizadorAviso;
function avisar(mensagem) {
  const aviso = $("#aviso");
  aviso.textContent = mensagem;
  aviso.classList.add("visivel");
  clearTimeout(temporizadorAviso);
  temporizadorAviso = setTimeout(() => aviso.classList.remove("visivel"), 3500);
}

function mostrarErro(form, erro) {
  form.querySelectorAll("[aria-invalid]").forEach((campo) => campo.removeAttribute("aria-invalid"));
  const campos = erro?.campos || [];
  campos.forEach(({ campo }) => form.elements[campo]?.setAttribute("aria-invalid", "true"));
  const detalhes = campos.map((c) => c.mensagem).join(" ");
  form.querySelector(".erro").textContent = erro ? detalhes || erro.message : "";
}

async function enviando(botao, acao) {
  const texto = botao.textContent;
  botao.disabled = true;
  botao.textContent = "Aguarde…";
  try {
    return await acao();
  } finally {
    botao.disabled = false;
    botao.textContent = texto;
  }
}

function mostrarTela(nome) {
  $("#tela-entrada").hidden = nome !== "entrada";
  $("#tela-painel").hidden = nome !== "painel";
}

function entrarCom({ token, cliente }) {
  estado.token = token;
  estado.nome = cliente.nome;
  sessionStorage.setItem("token", token);
  sessionStorage.setItem("nome", cliente.nome);
  abrirPainel();
}

function sair(mensagem) {
  estado.token = null;
  estado.contas = [];
  estado.contaAtual = null;
  sessionStorage.clear();
  mostrarTela("entrada");
  if (mensagem) $("#form-entrar .erro").textContent = mensagem;
}

function configurarEntrada() {
  const abas = [$("#aba-entrar"), $("#aba-cadastro")];
  abas.forEach((aba) =>
    aba.addEventListener("click", () => {
      abas.forEach((outra) => {
        const ativa = outra === aba;
        outra.setAttribute("aria-selected", ativa);
        outra.tabIndex = ativa ? 0 : -1;
        $("#" + outra.getAttribute("aria-controls")).hidden = !ativa;
      });
    }),
  );

  $("#preencher-demo").addEventListener("click", () => {
    const form = $("#form-entrar");
    form.email.value = "ana@exemplo.com";
    form.senha.value = "senha-demo-123";
    form.querySelector("[type=submit]").focus();
  });

  $("#form-entrar").addEventListener("submit", (evento) => {
    evento.preventDefault();
    const form = evento.target;
    enviando(form.querySelector("[type=submit]"), async () => {
      try {
        mostrarErro(form, null);
        const corpo = JSON.stringify({ email: form.email.value, senha: form.senha.value });
        entrarCom(await api("/auth/login", { metodo: "POST", corpo }));
      } catch (erro) {
        mostrarErro(form, erro);
      }
    });
  });

  $("#form-cadastro").addEventListener("submit", (evento) => {
    evento.preventDefault();
    const form = evento.target;
    enviando(form.querySelector("[type=submit]"), async () => {
      try {
        mostrarErro(form, null);
        const corpo = JSON.stringify({
          nome: form.nome.value,
          cpf: form.cpf.value.replace(/\D/g, ""),
          email: form.email.value,
          senha: form.senha.value,
        });
        entrarCom(await api("/auth/cadastro", { metodo: "POST", corpo }));
        avisar("Cadastro criado. Agora abra sua primeira conta.");
      } catch (erro) {
        mostrarErro(form, erro);
      }
    });
  });
}

async function abrirPainel() {
  mostrarTela("painel");
  $("#nome-cliente").textContent = estado.nome || "";
  await carregarContas();
}

async function carregarContas() {
  estado.contas = await api("/contas");
  if (!estado.contas.some((c) => c.numero === estado.contaAtual)) {
    estado.contaAtual = estado.contas[0]?.numero ?? null;
  }
  desenharContas();
  await desenharConta();
}

const nomeTipo = (tipo) => (tipo === "POUPANCA" ? "Poupança" : "Conta corrente");

function desenharContas() {
  const lista = $("#lista-contas");
  lista.replaceChildren(
    ...estado.contas.map((conta) => {
      const item = document.createElement("li");
      const botao = document.createElement("button");
      botao.className = "conta-item";
      botao.setAttribute("aria-current", conta.numero === estado.contaAtual);
      botao.innerHTML = `<small></small><strong></strong>`;
      botao.querySelector("small").textContent = `${nomeTipo(conta.tipo)} · ${conta.numero}`;
      botao.querySelector("strong").textContent = moeda.format(conta.saldo);
      botao.addEventListener("click", () => {
        estado.contaAtual = conta.numero;
        estado.extrato = { pagina: 0, de: "", ate: "" };
        desenharContas();
        desenharConta();
      });
      item.append(botao);
      return item;
    }),
  );
}

async function desenharConta() {
  const area = $("#conta-detalhe");
  const conta = estado.contas.find((c) => c.numero === estado.contaAtual);

  if (!conta) {
    area.innerHTML = `
      <div class="cartao vazio">
        <h3>Você ainda não tem uma conta</h3>
        <p>Abra uma conta corrente ou poupança para começar.</p>
        <button class="botao botao--primario" data-acao="nova-conta">
          <svg class="icone"><use href="#i-plus" /></svg>Abrir conta
        </button>
      </div>`;
    return;
  }

  area.innerHTML = `
    <div class="cartao saldo">
      <p class="saldo__conta"></p>
      <p class="saldo__rotulo">Saldo disponível</p>
      <p class="saldo__valor"></p>
      <div class="acoes">
        <button class="botao botao--primario" data-acao="transferir"><svg class="icone"><use href="#i-send" /></svg>Transferir</button>
        <button class="botao botao--secundario" data-acao="depositar"><svg class="icone"><use href="#i-in" /></svg>Depositar</button>
        <button class="botao botao--secundario" data-acao="sacar"><svg class="icone"><use href="#i-out" /></svg>Sacar</button>
      </div>
    </div>
    <div class="cartao extrato">
      <div class="extrato__topo">
        <h3>Extrato</h3>
        <form class="filtro" id="form-filtro">
          <label>De<input type="date" name="de" /></label>
          <label>Até<input type="date" name="ate" /></label>
          <button class="botao botao--secundario botao--pequeno">Filtrar</button>
        </form>
      </div>
      <p class="erro" id="erro-extrato" role="alert"></p>
      <ul class="movimentos" id="movimentos"></ul>
    </div>`;
  area.querySelector(".saldo__conta").textContent = `${nomeTipo(conta.tipo)} · Agência ${conta.agencia} · Conta ${conta.numero}`;
  area.querySelector(".saldo__valor").textContent = moeda.format(conta.saldo);

  const filtro = $("#form-filtro");
  filtro.de.value = estado.extrato.de;
  filtro.ate.value = estado.extrato.ate;
  filtro.addEventListener("submit", (evento) => {
    evento.preventDefault();
    estado.extrato = { pagina: 0, de: filtro.de.value, ate: filtro.ate.value };
    carregarExtrato();
  });

  await carregarExtrato();
}

const rotulos = {
  DEPOSITO: { texto: "Depósito", entrada: true, icone: "i-in" },
  SAQUE: { texto: "Saque", entrada: false, icone: "i-out" },
  TRANSFERENCIA_ENVIADA: { texto: "Transferência enviada", entrada: false, icone: "i-send" },
  TRANSFERENCIA_RECEBIDA: { texto: "Transferência recebida", entrada: true, icone: "i-in" },
};

async function carregarExtrato() {
  const { pagina, de, ate } = estado.extrato;
  const parametros = new URLSearchParams({ pagina, tamanho: 10 });
  if (de) parametros.set("de", de);
  if (ate) parametros.set("ate", ate);
  const lista = $("#movimentos");

  try {
    $("#erro-extrato").textContent = "";
    const extrato = await api(`/contas/${estado.contaAtual}/extrato?${parametros}`);

    if (extrato.transacoes.length === 0) {
      lista.innerHTML = `<li class="vazio"><p>Nenhuma movimentação neste período.</p></li>`;
      return;
    }

    lista.replaceChildren(
      ...extrato.transacoes.map((t) => {
        const tipo = rotulos[t.tipo];
        const item = document.createElement("li");
        item.className = `movimento ${tipo.entrada ? "movimento--entrada" : ""}`;
        item.innerHTML = `
          <span class="movimento__icone"><svg class="icone"><use href="#${tipo.icone}" /></svg></span>
          <span class="movimento__texto"><strong></strong><small></small></span>
          <span class="movimento__valor"><span></span><small></small></span>`;
        item.querySelector("strong").textContent = t.descricao || tipo.texto;
        item.querySelector(".movimento__texto small").textContent =
          `${t.descricao ? tipo.texto + " · " : ""}${dataHora.format(new Date(t.data))}`;
        item.querySelector(".movimento__valor span").textContent = `${tipo.entrada ? "+" : "−"} ${moeda.format(t.valor)}`;
        item.querySelector(".movimento__valor small").textContent = `saldo ${moeda.format(t.saldoApos)}`;
        return item;
      }),
    );

    if (extrato.totalPaginas > 1) {
      const paginacao = document.createElement("li");
      paginacao.className = "paginacao";
      paginacao.innerHTML = `
        <button class="botao botao--secundario botao--pequeno" data-pagina="-1">Anterior</button>
        <span></span>
        <button class="botao botao--secundario botao--pequeno" data-pagina="1">Próxima</button>`;
      paginacao.querySelector("span").textContent = `Página ${extrato.pagina + 1} de ${extrato.totalPaginas}`;
      paginacao.querySelector('[data-pagina="-1"]').disabled = extrato.pagina === 0;
      paginacao.querySelector('[data-pagina="1"]').disabled = extrato.pagina + 1 >= extrato.totalPaginas;
      paginacao.querySelectorAll("[data-pagina]").forEach((botao) =>
        botao.addEventListener("click", () => {
          estado.extrato.pagina += Number(botao.dataset.pagina);
          carregarExtrato();
        }),
      );
      lista.append(paginacao);
    }
  } catch (erro) {
    lista.replaceChildren();
    $("#erro-extrato").textContent = erro.message;
  }
}

const operacoes = {
  depositar: { titulo: "Depositar", botao: "Confirmar depósito", rota: "depositos", sucesso: "Depósito realizado." },
  sacar: { titulo: "Sacar", botao: "Confirmar saque", rota: "saques", sucesso: "Saque realizado." },
  transferir: { titulo: "Transferir", botao: "Confirmar transferência", sucesso: "Transferência realizada." },
};

let operacaoAtual = null;
let chaveIdempotencia = null;

function abrirOperacao(tipo) {
  operacaoAtual = tipo;
  const config = operacoes[tipo];
  const form = $("#form-operacao");
  form.reset();
  mostrarErro(form, null);
  $("#janela-titulo").textContent = config.titulo;
  $("#janela-subtitulo").textContent = `Da conta ${estado.contaAtual}`;
  $("#confirmar-operacao").textContent = config.botao;
  $("#campo-destino").hidden = tipo !== "transferir";

  chaveIdempotencia = tipo === "transferir" ? crypto.randomUUID() : null;
  const chave = $("#chave-operacao");
  chave.hidden = !chaveIdempotencia;
  chave.textContent = chaveIdempotencia ? `Chave da operação: ${chaveIdempotencia.slice(0, 8)}` : "";

  $("#janela-operacao").showModal();
  (tipo === "transferir" ? form.destino : form.valor).focus();
}

async function confirmarOperacao(evento) {
  evento.preventDefault();
  const form = evento.target;
  const valor = valorParaApi(form.valor.value);
  if (!valor) {
    mostrarErro(form, { campos: [{ campo: "valor", mensagem: "Informe um valor maior que zero, com até 2 casas decimais." }] });
    return;
  }
  const descricao = form.descricao.value.trim();
  const descricaoJson = descricao ? `,"descricao":${JSON.stringify(descricao)}` : "";

  await enviando($("#confirmar-operacao"), async () => {
    try {
      mostrarErro(form, null);
      if (operacaoAtual === "transferir") {
        const destino = form.destino.value.replace(/\D/g, "");
        await api("/transferencias", {
          metodo: "POST",
          cabecalhos: { "Idempotency-Key": chaveIdempotencia },
          corpo: `{"contaOrigem":"${estado.contaAtual}","contaDestino":"${destino}","valor":${valor}${descricaoJson}}`,
        });
      } else {
        await api(`/contas/${estado.contaAtual}/${operacoes[operacaoAtual].rota}`, {
          metodo: "POST",
          corpo: `{"valor":${valor}${descricaoJson}}`,
        });
      }
      $("#janela-operacao").close();
      avisar(operacoes[operacaoAtual].sucesso);
      estado.extrato.pagina = 0;
      await carregarContas();
    } catch (erro) {
      if (erro.campos.some((c) => c.campo === "contaDestino")) erro.campos.push({ campo: "destino", mensagem: "" });
      if (erro.codigo === "CONTA_DESTINO_NAO_ENCONTRADA" || erro.codigo === "MESMA_CONTA") {
        form.destino.setAttribute("aria-invalid", "true");
      }
      mostrarErro(form, erro);
    }
  });
}

async function abrirConta(evento) {
  evento.preventDefault();
  const form = evento.target;
  await enviando(form.querySelector("[type=submit]"), async () => {
    try {
      mostrarErro(form, null);
      const conta = await api("/contas", { metodo: "POST", corpo: JSON.stringify({ tipo: form.tipo.value }) });
      $("#janela-conta").close();
      estado.contaAtual = conta.numero;
      avisar(`Conta ${conta.numero} aberta.`);
      await carregarContas();
    } catch (erro) {
      mostrarErro(form, erro);
    }
  });
}

function iniciar() {
  configurarEntrada();
  $("#sair").addEventListener("click", () => sair());
  $("#form-operacao").addEventListener("submit", confirmarOperacao);
  $("#form-conta").addEventListener("submit", abrirConta);
  $("#nova-conta").addEventListener("click", () => $("#janela-conta").showModal());
  $("#conta-detalhe").addEventListener("click", (evento) => {
    const acao = evento.target.closest("[data-acao]")?.dataset.acao;
    if (acao === "nova-conta") $("#janela-conta").showModal();
    else if (acao) abrirOperacao(acao);
  });

  document.querySelectorAll('dialog button[value="cancelar"]').forEach((botao) =>
    botao.addEventListener("click", (evento) => {
      evento.preventDefault();
      botao.closest("dialog").close();
    }),
  );

  if (estado.token) abrirPainel().catch(() => sair());
  else mostrarTela("entrada");
}

iniciar();
