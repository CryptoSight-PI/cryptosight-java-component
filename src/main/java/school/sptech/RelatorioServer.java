package school.sptech;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import school.sptech.config.Config;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;



// farm e componente são opcionais, sem eles o relatório traz todos
// -YasminEloitaNascimento
public class RelatorioServer {

    private static final int MAXIMO_DIAS = 366;

    // chamado pelo Main
    public static void iniciar() throws IOException {
        String portaEnv = Config.get("RELATORIO_PORT");
        int porta = portaEnv != null ? Integer.parseInt(portaEnv) : 8081;

        HttpServer servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        servidor.createContext("/relatorio", RelatorioServer::tratar);
        servidor.start();
        System.out.println("Servidor de relatórios no ar: http://localhost:" + porta + "/relatorio");
    }

    private static void tratar(HttpExchange troca) throws IOException {
        troca.getResponseHeaders().add("Access-Control-Allow-Origin", "*");

        if (troca.getRequestMethod().equals("OPTIONS")) {
            troca.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, OPTIONS");
            troca.sendResponseHeaders(204, -1);
            return;
        }

        try {
            Map<String, String> params = lerParametros(troca.getRequestURI().getRawQuery());

            int idEmpresa = Integer.parseInt(params.getOrDefault("empresa", ""));
            LocalDate inicio = LocalDate.parse(params.getOrDefault("inicio", ""));
            LocalDate fim = LocalDate.parse(params.getOrDefault("fim", ""));
            boolean incluirReincidentes = Boolean.parseBoolean(params.getOrDefault("reincidentes", "false"));
            // vazio = todas as farms / todos os componentes
            Integer idFarm = lerIdOpcional(params.get("farm"));
            Integer idComponente = lerIdOpcional(params.get("componente"));

            if (fim.isBefore(inicio)) {
                responder(troca, 400, "text/plain", "A data final não pode ser antes da inicial.");
                return;
            }
            if (ChronoUnit.DAYS.between(inicio, fim) > MAXIMO_DIAS) {
                responder(troca, 400, "text/plain", "O período máximo é de " + MAXIMO_DIAS + " dias.");
                return;
            }

            byte[] pdf;
            try (Banco banco = new Banco()) {
                String empresa = banco.buscarNomeEmpresa(idEmpresa);
                List<AlertaRelatorio> alertas = banco.listarAlertasParaRelatorio(idEmpresa, inicio, fim,
                        incluirReincidentes, idFarm, idComponente);

                String filtros = "Farm: " + (idFarm == null ? "todas" : banco.buscarNomeFarm(idFarm))
                        + "  |  Componente: " + (idComponente == null ? "todos" : banco.buscarNomeComponente(idComponente));

                pdf = RelatorioPdf.gerar(empresa, inicio, fim, incluirReincidentes, filtros, alertas);
            }

            responder(troca, 200, "application/pdf", pdf);

        } catch (NumberFormatException | DateTimeParseException e) {
            responder(troca, 400, "text/plain", "Parâmetros inválidos. Use empresa, inicio e fim (AAAA-MM-DD).");
        } catch (Exception e) {
            e.printStackTrace();
            responder(troca, 500, "text/plain", "Erro ao gerar o relatório.");
        }
    }

    private static Integer lerIdOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : Integer.valueOf(valor);
    }

    private static Map<String, String> lerParametros(String query) {
        Map<String, String> mapa = new HashMap<>();
        if (query == null) {
            return mapa;
        }
        for (String par : query.split("&")) {
            String[] partes = par.split("=", 2);
            if (partes.length == 2) {
                mapa.put(URLDecoder.decode(partes[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(partes[1], StandardCharsets.UTF_8));
            }
        }
        return mapa;
    }

    private static void responder(HttpExchange troca, int status, String tipo, String texto) throws IOException {
        responder(troca, status, tipo + "; charset=utf-8", texto.getBytes(StandardCharsets.UTF_8));
    }

    private static void responder(HttpExchange troca, int status, String tipo, byte[] corpo) throws IOException {
        troca.getResponseHeaders().add("Content-Type", tipo);
        troca.sendResponseHeaders(status, corpo.length);
        try (OutputStream saida = troca.getResponseBody()) {
            saida.write(corpo);
        }
    }
}
