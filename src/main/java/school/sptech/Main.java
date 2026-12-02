package school.sptech;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import school.sptech.config.Config;
import school.sptech.config.Jira;
import school.sptech.config.S3Provider;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {

    private static final ObjectMapper mapper = new ObjectMapper();

    private static Banco banco;
    private static String projetoJira;
    private static String tipoChamado;
    private static int arquivosLidos = 0;
    private static int alertasCriados = 0;
    private static int reincidentesRegistrados = 0;
    private static int resolvidosSincronizados = 0;

    // fluxo -YasminEloitaNascimento
    // lê o .env
    // descobre as empresas no banco
    // para cada empresa, lista os arquivos do dia atual no S3
    // lê cada registro
    // compara com os limites que o usuário configurou
    // abre chamado no Jira e salva o alerta

    private static String bucket;
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    // sobe o servidor do relatório e lê a ETL a cada 1 minuto. -YasminEloitaNascimento
    // scheduleWithFixedDelay espera o ciclo terminar e só depois conta 1 minuto, então dois ciclos nunca rodam juntos.
    public static void main(String[] args) {
        bucket = Config.get("S3_BUCKET_NAME");
        projetoJira = Config.get("JIRA_PROJECT_KEY");
        tipoChamado = Config.get("JIRA_ISSUE_TYPE");

        if (bucket == null || projetoJira == null) {
            System.err.println("Faltou S3_BUCKET_NAME ou JIRA_PROJECT_KEY no .env");
            return;
        }

        try {
            RelatorioServer.iniciar();
        } catch (IOException e) {
            System.err.println("Não foi possível subir o servidor de relatórios: " + e.getMessage());
        }

        ScheduledExecutorService agendador = Executors.newSingleThreadScheduledExecutor();
        agendador.scheduleWithFixedDelay(Main::executarCiclo, 0, 1, TimeUnit.MINUTES);
        System.out.println("Robô de alertas ligado: lendo a ETL a cada 1 minuto.");
    }

    // Um ciclo = ler os arquivos de hoje no S3 e abrir chamados/alertas novos.
    private static void executarCiclo() {
        arquivosLidos = 0;
        alertasCriados = 0;
        reincidentesRegistrados = 0;
        resolvidosSincronizados = 0;

        // monta o caminho que representa o dia de atual -YasminELoitaNascimento
        String diaDeHoje = LocalDate.now(FUSO).format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        System.out.println("Buscando dados de todas as empresas para a data: " + diaDeHoje);

        try (S3Client s3 = S3Provider.criarClient(); Banco conexao = new Banco()) {
            banco = conexao;

            //  confere no Jira quais chamados já foram resolvidos
            // (antes da ETL, para a regra de reincidente já enxergar o que foi resolvido)
            sincronizarResolvidos();

            // lê a ETL

            for (Integer idEmpresa : banco.listarIdsEmpresas()) {
                String prefixo = idEmpresa + "/" + diaDeHoje + "/";



                ListObjectsV2Request pedido = ListObjectsV2Request.builder()
                        .bucket(bucket)
                        .prefix(prefixo)
                        .build();

                for (S3Object objeto : s3.listObjectsV2Paginator(pedido).contents()) {

                    if (objeto.key().endsWith(".json")) {
                        System.out.println("Lendo arquivo: " + objeto.key());
                        processarArquivo(s3, bucket, objeto.key(), idEmpresa);
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("Erro na execução: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("Fim do processamento. Arquivos lidos: " + arquivosLidos
                + " | Alertas criados: " + alertasCriados
                + " | Reincidentes registrados: " + reincidentesRegistrados
                + " | Resolvidos pelo Jira: " + resolvidosSincronizados);
    }


    // Consulta o Jira dos alertas ainda abertos
    // se o chamado foi resolvido lá marca como resolvido no banco

    private static void sincronizarResolvidos() {
        for (Integer idEmpresa : banco.listarIdsEmpresas()) {
            Jira jira = banco.buscarJira(idEmpresa);
            if (jira == null) {
                continue;
            }

            for (Banco.AlertaAberto aberto : banco.listarAbertosComChamado(idEmpresa)) {
                try {
                    Optional<LocalDateTime> resolvidoEm = jira.buscarResolucao(aberto.chaveJira());

                    if (resolvidoEm.isPresent()) {
                        banco.marcarResolvido(aberto.id(), resolvidoEm.get());
                        resolvidosSincronizados++;
                        System.out.println("Chamado " + aberto.chaveJira() + " resolvido no Jira -> alerta " + aberto.id() + " marcado como resolvido");
                    }
                } catch (Exception e) {
                    System.err.println("Não consegui consultar o chamado " + aberto.chaveJira() + ": " + e.getMessage());
                }
            }
        }
    }

    private static void processarArquivo(S3Client s3, String bucket, String chave, Integer idEmpresaDaPasta) {
        GetObjectRequest pedido = GetObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .build();

        try (InputStream entrada = s3.getObject(pedido)) {
            // Converte o JSON em um objetos Registro -YasminEloitaNascimento
            List<Registro> registros = mapper.readValue(entrada, new TypeReference<List<Registro>>() {});
            arquivosLidos++;

            for (Registro registro : registros) {
                if (registro == null) {
                    continue;
                }
                if (registro.getIdEmpresa() == null) {
                    registro.setIdEmpresa(idEmpresaDaPasta);
                }
                analisarRegistro(registro);
            }
        } catch (Exception e) {
            System.err.printf("Erro ao processar o arquivo %s: %s%n", chave, e.getMessage());
            e.printStackTrace();
        }
    }

    // ve oq o usuario escolheu monitorar nessa máquina -YasminEloitaNascimento
    private static void analisarRegistro(Registro registro) {

        //busca no banco a máquina e os componentes monitorados -YasminEloitaNascimento
        MaquinaMonitorada maquina = banco.buscarMaquina(registro.getUser());
        if (maquina == null) {
            System.out.println("Máquina não encontrada no banco para o MAC: " + registro.getUser());
            return;
        }

        System.out.println("Máquina encontrada: " + maquina.getModelo() + " | Componentes monitorados: " + maquina.getComponentes().size());

        for (ComponenteMonitorado componente : maquina.getComponentes()) {

            Double valor = componente.getMetrica().ler(registro);
            System.out.println("Componente: " + componente.getNome() + " | Valor lido: " + valor + " | Min: " + componente.getLimiteMin() + " | Max: " + componente.getLimiteMax());

            if (valor == null) {
                continue;
            }

            boolean abaixoDoMinimo = componente.getLimiteMin() != null && valor < componente.getLimiteMin();
            boolean acimaDoMaximo = componente.getLimiteMax() != null && valor > componente.getLimiteMax();

            System.out.println("-> Abaixo do min? " + abaixoDoMinimo + " | Acima do max? " + acimaDoMaximo);

            if (abaixoDoMinimo || acimaDoMaximo) {
                abrirChamado(registro, maquina, componente, valor, acimaDoMaximo);
            }
        }
    }

    // Abre o chamado no Jira e registra o alerta no banco -YasminEloitaNascimento
    private static void abrirChamado(Registro registro, MaquinaMonitorada maquina,
                                     ComponenteMonitorado componente, double valor, boolean acimaDoMaximo) {
        LocalDateTime timestamp = registro.getTimestampFormatado();
        boolean jaExiste = banco.alertaJaExiste(componente.getIdMc(), timestamp);
        System.out.println("Verificando se alerta já existe para ID_MC " + componente.getIdMc() + " no timestamp " + registro.getTimestamp() + " -> Resultado: " + jaExiste);

        if (jaExiste) {
            System.out.println("Alerta ignorado pois ja foi registrado");
            return;
        }

        Alerta alerta = new Alerta(registro, maquina, componente, valor, acimaDoMaximo);


        // Salva ligado ao principal e NÃO abre outro chamado no Jira. -YasminEloitaNascimento
        Integer idPrincipal = banco.buscarAlertaPrincipalAberto(componente.getIdMc(), timestamp);
        if (idPrincipal != null) {
            banco.salvarAlerta(componente.getIdMc(), alerta.getResumo(), alerta.getSeveridade(),
                    valor, timestamp, null, idPrincipal);
            reincidentesRegistrados++;
            System.out.println("Alerta reincidente ligado ao alerta principal " + idPrincipal + ": " + alerta.getResumo());
            return;
        }

        Jira jira = banco.buscarJira(registro.getIdEmpresa());
        if (jira == null) {
            System.out.println("Empresa sem configuração do Jira cadastrada.");
            banco.ignorarNestaExecucao(componente.getIdMc());
            return;
        }

        try {
            String chaveChamado = jira.createIssue(
                    projetoJira,
                    alerta.getSumario(),
                    ChamadoJira.montar(alerta),
                    tipoChamado);

            System.out.println("Chamado " + chaveChamado + " aberto: " + alerta.getResumo());

            banco.salvarAlerta(componente.getIdMc(), alerta.getResumo(), alerta.getSeveridade(),
                    valor, timestamp, chaveChamado, null);
            alertasCriados++;

        } catch (Exception e) {
            System.err.println("Erro ao abrir chamado no Jira: " + e.getMessage());
            banco.ignorarNestaExecucao(componente.getIdMc());
        }

    }
}

