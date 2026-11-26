const { createApp } = Vue;

createApp({
    data() {
        return {
            senhaChamada: null,
            historico: [],
            erroConexao: false,
            timer: null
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
        }
    },
    mounted() {
        // Carrega imediatamente ao abrir a aba
        this.atualizarPainel();
        // Atualiza automaticamente a cada 3 segundos via AJAX (RNF02)
        this.timer = setInterval(this.atualizarPainel, 3000);
    },
    beforeUnmount() {
        clearInterval(this.timer);
    }
}).mount('#app');