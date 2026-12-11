package br.edu.pucminas.moedaestudantil.model.configuracao;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.Map;
import java.util.NoSuchElementException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.pucminas.moedaestudantil.dto.request.ConfiguracaoRequest;
import br.edu.pucminas.moedaestudantil.dto.response.ConfiguracaoResponse;
import br.edu.pucminas.moedaestudantil.model.entity.Administrador;
import br.edu.pucminas.moedaestudantil.model.entity.ParametroConfiguracao;
import br.edu.pucminas.moedaestudantil.model.entity.Usuario;
import br.edu.pucminas.moedaestudantil.model.repository.ParametroConfiguracaoRepository;
import br.edu.pucminas.moedaestudantil.model.repository.UsuarioRepository;

/**
 * Controlador de caso de uso (GRASP Controller) das configuracoes: aplica as
 * permissoes, valida, persiste e publica os novos valores no Singleton
 * {@link ConfiguracaoSistema}.
 */
@Service
public class ConfiguracaoService {

    private static final Logger log =
        LoggerFactory.getLogger(ConfiguracaoService.class);

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");

    private final ParametroConfiguracaoRepository parametros;
    private final UsuarioRepository usuarios;

    public ConfiguracaoService(
            ParametroConfiguracaoRepository parametros,
            UsuarioRepository usuarios) {

        this.parametros = parametros;
        this.usuarios = usuarios;
    }

    /** Carrega os valores persistidos no Singleton (inicializacao). */
    @Transactional(readOnly = true)
    public void carregar() {

        ConfiguracaoSistema configuracao = ConfiguracaoSistema.getInstancia();
        configuracao.restaurarPadroes();

        Map<ChaveConfiguracao, Integer> valores =
            new EnumMap<>(ChaveConfiguracao.class);

        String atualizadoPor = null;
        LocalDateTime atualizadoEm = null;

        for (ParametroConfiguracao parametro : parametros.findAll()) {
            try {
                valores.put(
                    ChaveConfiguracao.valueOf(parametro.getChave()),
                    parametro.getValor()
                );
            } catch (IllegalArgumentException e) {
                log.warn("Parametro desconhecido ignorado: {}", parametro.getChave());
                continue;
            }

            if (parametro.getAtualizadoEm() != null &&
                    (atualizadoEm == null ||
                     parametro.getAtualizadoEm().isAfter(atualizadoEm))) {
                atualizadoEm = parametro.getAtualizadoEm();
                atualizadoPor = parametro.getAtualizadoPor();
            }
        }

        try {
            configuracao.definir(
                ParametrosSistema.de(valores), atualizadoPor, atualizadoEm
            );
        } catch (IllegalArgumentException e) {
            log.warn("Configuracoes persistidas invalidas ({}). Usando valores padrao.",
                e.getMessage());
            configuracao.restaurarPadroes();
        }
    }

    public ConfiguracaoResponse consultar() {
        return converter(ConfiguracaoSistema.getInstancia().getSnapshot());
    }

    @Transactional
    public ConfiguracaoResponse atualizar(String login, ConfiguracaoRequest dados) {

        Usuario usuario = usuarios.findByLoginIgnoreCase(login)
            .orElseThrow(() ->
                new NoSuchElementException("Usuario nao encontrado.")
            );

        if (!(usuario instanceof Administrador)) {
            throw new AccessDeniedException(
                "Somente administradores podem alterar as configuracoes."
            );
        }

        // O construtor do record valida todas as regras antes de qualquer gravacao.
        ParametrosSistema novos = new ParametrosSistema(
            dados.moedasPorSemestre(),
            dados.validadeCupomDias(),
            dados.custoMaximoVantagem(),
            dados.limiteEnvioPorTransacao(),
            dados.percentualEstornoCancelamento()
        );

        LocalDateTime agora = LocalDateTime.now(ZONA);

        novos.comoMapa().forEach((chave, valor) ->
            parametros.save(new ParametroConfiguracao(
                chave.name(), valor, usuario.getLogin(), agora
            ))
        );
        parametros.flush();

        // Publica no Singleton somente depois de gravar com sucesso.
        ConfiguracaoSistema.getInstancia().definir(novos, usuario.getLogin(), agora);

        log.info("Configuracoes atualizadas por {}: {}", usuario.getLogin(), novos);

        return consultar();
    }

    private ConfiguracaoResponse converter(ConfiguracaoSistema.Snapshot snapshot) {
        ParametrosSistema p = snapshot.parametros();

        return new ConfiguracaoResponse(
            p.moedasPorSemestre(),
            p.validadeCupomDias(),
            p.custoMaximoVantagem(),
            p.limiteEnvioPorTransacao(),
            p.percentualEstornoCancelamento(),
            snapshot.atualizadoPor(),
            snapshot.atualizadoEm()
        );
    }
}
