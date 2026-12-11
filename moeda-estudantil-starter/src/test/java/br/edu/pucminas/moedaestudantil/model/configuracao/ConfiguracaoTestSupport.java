package br.edu.pucminas.moedaestudantil.model.configuracao;

/** Permite que testes de outros pacotes ajustem o Singleton de configuracoes. */
public final class ConfiguracaoTestSupport {

    private ConfiguracaoTestSupport() {}

    public static void definir(ParametrosSistema parametros) {
        ConfiguracaoSistema.getInstancia().definir(parametros, "teste", null);
    }

    public static void restaurar() {
        ConfiguracaoSistema.getInstancia().restaurarPadroes();
    }
}
