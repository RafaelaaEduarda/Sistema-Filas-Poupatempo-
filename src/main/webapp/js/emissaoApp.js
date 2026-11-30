const { createApp } = Vue;

async function requisitarJson(url, opcoes) {
    const resposta = await fetch(url, opcoes);
    const dados = await resposta.json();
    if (!resposta.ok) {
        throw new Error(dados.erro || 'Não foi possível concluir a solicitação.');
    }
    return dados;
}

createApp({
    data() {
        return {
            tipos: [],
            tipoSelecionado: '',
            prioritaria: false,
            senhaGerada: null,
            erro: '',
            carregandoTipos: true,
            enviando: false,
            consultando: false,
            timerAcompanhamento: null
        };
    },
    async mounted() {
        try {
            this.tipos = await requisitarJson('api/tipos-atendimento');
        } catch (erro) {
            this.erro = erro.message;
        } finally {
            this.carregandoTipos = false;
        }
    },
    beforeUnmount() {
        this.pararAcompanhamento();
    },
    methods: {
        async emitirSenha() {
            this.erro = '';
            this.pararAcompanhamento();
            this.enviando = true;

            try {
                this.senhaGerada = await requisitarJson('api/senhas', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        tipoAtendimentoId: Number(this.tipoSelecionado),
                        prioritaria: this.prioritaria
                    })
                });
                this.iniciarAcompanhamento();
            } catch (erro) {
                this.erro = erro.message;
            } finally {
                this.enviando = false;
            }
        },
        iniciarAcompanhamento() {
            this.timerAcompanhamento = window.setInterval(() => {
                this.atualizarSenha();
            }, 3000);
        },
        pararAcompanhamento() {
            if (this.timerAcompanhamento !== null) {
                window.clearInterval(this.timerAcompanhamento);
                this.timerAcompanhamento = null;
            }
        },
        async atualizarSenha() {
            if (!this.senhaGerada || this.consultando) {
                return;
            }

            this.consultando = true;
            try {
                const codigo = encodeURIComponent(this.senhaGerada.codigo);
                this.senhaGerada = await requisitarJson(`api/senhas?codigo=${codigo}`);
                this.erro = '';
                if (this.senhaGerada.status !== 'AGUARDANDO') {
                    this.pararAcompanhamento();
                }
            } catch (erro) {
                this.erro = erro.message;
            } finally {
                this.consultando = false;
            }
        }
    }
}).mount('#app');