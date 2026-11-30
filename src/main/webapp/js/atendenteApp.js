const { createApp } = Vue;

createApp({
    data() {
        return {
            logado: false,
            login: { nomeAtendente: '', numeroGuiche: 1, tipoAtendimentoId: 1 },
            estado: null,          // resposta de GET api/atendente
            guiches: [],           // tabela de referência do login (GET api/guiches)
            mensagem: '',
            houveErro: false,
            processando: false,    // evita cliques repetidos enquanto espera o servidor
            timer: null
        };
    },

    computed: {
        senha() {
            return this.estado ? this.estado.senhaAtual : null;
        },
        // Habilitação dos botões conforme o estado da senha (o servidor valida de novo)
        podeChamar() {
            return !this.senha;
        },
        podeIniciar() {
            return this.senha && this.senha.status === 'CHAMADA';
        },
        podeFinalizar() {
            return this.senha && this.senha.status === 'EM ATENDIMENTO';
        },
        podeAusente() {
            return this.senha && this.senha.status === 'CHAMADA';
        }
    },

    methods: {
        mostrar(texto, erro = false) {
            this.mensagem = texto;
            this.houveErro = erro;
        },

        // ---------------- Tabela de guichês (login) ----------------
        async carregarGuiches() {
            try {
                const resposta = await fetch('api/guiches');
                const dados = await resposta.json();
                if (!resposta.ok) throw new Error(dados.erro || 'Erro ao carregar os guichês.');
                this.guiches = dados;
            } catch (erro) {
                this.mostrar(erro.message, true);
            }
        },

        // Clique numa linha da tabela: preenche o guichê E o serviço dele
        selecionarGuiche(g) {
            this.login.numeroGuiche = g.numero;
            this.login.tipoAtendimentoId = g.tipoAtendimentoId;
        },

        // ---------------- Login / saída ----------------
        async entrar() {
            this.processando = true;
            try {
                const resposta = await fetch('api/atendente', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(this.login)
                });
                const dados = await resposta.json();
                if (!resposta.ok) throw new Error(dados.erro || 'Erro ao entrar no guichê.');

                this.mostrar(dados.mensagem);
                // O servidor já devolve o estado do guichê junto com o login
                if (dados.estado) {
                    this.estado = dados.estado;
                    this.logado = true;
                } else {
                    await this.carregarEstado();
                }
                this.iniciarAtualizacao();
            } catch (erro) {
                this.mostrar(erro.message, true);
            } finally {
                this.processando = false;
            }
        },

        async sair() {
            this.processando = true;
            try {
                const resposta = await fetch('api/atendente', { method: 'DELETE' });
                const dados = await resposta.json();
                if (!resposta.ok) throw new Error(dados.erro || 'Erro ao sair.');

                this.pararAtualizacao();
                this.logado = false;
                this.estado = null;
                this.mostrar(dados.mensagem);
                await this.carregarGuiches();
            } catch (erro) {
                this.mostrar(erro.message, true);
            } finally {
                this.processando = false;
            }
        },

        // ---------------- Consulta (AJAX periódico - RNF02) ----------------
        async carregarEstado() {
            try {
                const resposta = await fetch('api/atendente');
                const dados = await resposta.json();

                if (resposta.status === 401) {   // sessão expirou ou não há login
                    this.logado = false;
                    this.estado = null;
                    this.pararAtualizacao();
                    if (this.guiches.length === 0) await this.carregarGuiches();
                    return;
                }
                if (!resposta.ok) throw new Error(dados.erro || 'Erro ao consultar a fila.');

                this.estado = dados;
                this.logado = true;
            } catch (erro) {
                this.mostrar(erro.message, true);
            }
        },

        iniciarAtualizacao() {
            this.pararAtualizacao();
            this.timer = setInterval(this.carregarEstado, 3000);
        },

        pararAtualizacao() {
            if (this.timer) {
                clearInterval(this.timer);
                this.timer = null;
            }
        },

        // ---------------- Botões de ação ----------------
        // acao: 'chamar' | 'iniciar' | 'finalizar' | 'ausente'
        // A requisição NÃO envia dados: o servidor sabe o guichê pela sessão
        // e decide sozinho qual senha chamar (RNF06).
        // A resposta já traz o estado atualizado ("estado"), então a tela se
        // atualiza sem uma segunda requisição.
        async executar(acao) {
            this.processando = true;
            let precisaRecarregar = true;
            try {
                const resposta = await fetch('api/atendente/' + acao, { method: 'POST' });
                const dados = await resposta.json();
                if (!resposta.ok) throw new Error(dados.erro || 'Erro ao executar a ação.');

                this.mostrar(dados.mensagem);
                if (dados.estado) {
                    this.estado = dados.estado;
                    precisaRecarregar = false;
                }
            } catch (erro) {
                this.mostrar(erro.message, true);
            } finally {
                // Só consulta de novo se a resposta não trouxe o estado (ex.: erro)
                if (precisaRecarregar) await this.carregarEstado();
                this.processando = false;
            }
        }
    },

    async mounted() {
        // Se já existe uma sessão de guichê (ex.: após F5), reabre direto
        await this.carregarEstado();
        // (se não houver sessão, carregarEstado já carrega a tabela de guichês)
        if (this.logado) this.iniciarAtualizacao();
    },

    beforeUnmount() {
        this.pararAtualizacao();
    }
}).mount('#app');
