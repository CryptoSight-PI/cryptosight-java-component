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

import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class Main {

    private static final ObjectMapper mapper = new ObjectMapper();

    private static Banco banco;
    private static String projetoJira;
    private static String tipoChamado;
    private static int arquivosLidos = 0;
    private static int alertasCriados = 0;

    // fluxo -YasminEloitaNascimento
    // lê o .env
    // descobre as empresas no banco
    // para cada empresa, lista os arquivos do dia atual no S3
    // lê cada registro
    // compara com os limites que o usuário configurou
    // abre chamado no Jira e salva o alerta

    public static void main(String[] args) {


        String bucket = Config.get("S3_BUCKET_NAME");
        projetoJira = Config.get("JIRA_PROJECT_KEY");
        tipoChamado = Config.get("JIRA_ISSUE_TYPE");
        ZoneId fuso = ZoneId.of("America/Sao_Paulo");

        if (bucket == null || projetoJira == null) {
            System.err.println("Faltou S3_BUCKET_NAME ou JIRA_PROJECT_KEY no .env");
            return;
        }

        // monta o caminho que representa o dia de atual -YasminELoitaNascimento
        String diaDeHoje = LocalDate.now(fuso).format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        System.out.println("Buscando dados de todas as empresas para a data: " + diaDeHoje);


        try (S3Client s3 = S3Provider.criarClient(); Banco conexao = new Banco()) {
            banco = conexao;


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
                + " | Alertas criados: " + alertasCriados);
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

        boolean jaExiste = banco.alertaJaExiste(componente.getIdMc(), registro.getTimestamp());
        System.out.println("Verificando se alerta já existe para ID_MC " + componente.getIdMc() + " no timestamp " + registro.getTimestamp() + " -> Resultado: " + jaExiste);

        if (jaExiste) {
            System.out.println("Alerta ignorado pois ja foi registrado");
            return;
        }

        Jira jira = banco.buscarJira(registro.getIdEmpresa());
        if (jira == null) {
            System.out.println("Empresa sem configuração do Jira cadastrada.");
            banco.ignorarNestaExecucao(componente.getIdMc());
            return;
        }

        Alerta alerta = new Alerta(registro, maquina, componente, valor, acimaDoMaximo);

        try {
            String chaveChamado = jira.createIssue(
                    projetoJira,
                    alerta.getSumario(),
                    ChamadoJira.montar(alerta),
                    tipoChamado);

            System.out.println("Chamado " + chaveChamado + " aberto: " + alerta.getResumo());

            banco.salvarAlerta(componente.getIdMc(), alerta.getResumo(), alerta.getSeveridade(),
                    valor, registro.getTimestamp(), chaveChamado);
            alertasCriados++;

        } catch (Exception e) {
            System.err.println("Erro ao abrir chamado no Jira: " + e.getMessage());
            banco.ignorarNestaExecucao(componente.getIdMc());
        }

    }
}

