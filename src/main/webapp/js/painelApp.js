const { createApp } = Vue;

createApp({
    data() {
        return {
            senhaChamada: null,
            historico: [],
            erroConexao: false,
            timer: null,
            relogioTimer: null,
            dataAtual: ''
        };
    },
    methods: {
        async atualizarPainel() {
            try {
                const response = await fetch('api/painel');
                if (!response.ok) throw new Error('Falha na resposta do servidor');

                const dados = await response.json();
                this.senhaChamada = dados.senhaAtual;
                this.historico = dados.historico || [];
                this.erroConexao = false;
            } catch (error) {
                console.error('Erro ao buscar dados do painel:', error);
                this.erroConexao = true;
            }
        },
        atualizarRelogio() {
            const agora = new Date();
            this.dataAtual = agora.toLocaleDateString('pt-BR', {
                day: '2-digit',
                month: '2-digit',
                year: 'numeric'
            }) + ' - ' + agora.toLocaleTimeString('pt-BR');
        }
    },
    mounted() {
        // Carrega imediatamente ao abrir a aba
        this.atualizarPainel();
        this.atualizarRelogio();
        // Atualiza automaticamente a cada 3 segundos via AJAX (RNF02)
        this.timer = setInterval(this.atualizarPainel, 3000);
        this.relogioTimer = setInterval(this.atualizarRelogio, 1000);
    },
    beforeUnmount() {
        clearInterval(this.timer);
        clearInterval(this.relogioTimer);
    }
}).mount('#app');