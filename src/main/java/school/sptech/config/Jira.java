package school.sptech.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.Optional;

public class Jira {

    private final String baseUrl;
    private final String authHeader;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public Jira(String baseUrl, String email, String apiToken) {

        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;


        String credenciais = email + ":" + apiToken;
        this.authHeader = "Basic " + Base64.getEncoder().encodeToString(credenciais.getBytes(StandardCharsets.UTF_8));

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();

        this.objectMapper = new ObjectMapper();
    }

    // Cria o chamado no Jira -YasminEloitaNascimento
    public String createIssue(String projectKey, String summary, String descricao, String issueType)
            throws IOException, InterruptedException {

        ObjectNode raiz = objectMapper.createObjectNode();
        ObjectNode fields = raiz.putObject("fields");

        fields.putObject("project").put("key", projectKey);
        fields.put("summary", summary);
        fields.put("description", descricao);
        fields.putObject("issuetype").put("name", issueType);

        String jsonBody = objectMapper.writeValueAsString(raiz);

        // Envia a requisição
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/rest/api/2/issue"))
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", authHeader)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resposta = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        int status = resposta.statusCode();
        if (status < 200 || status >= 300) {
            throw new RuntimeException("Erro ao criar chamado no Jira (" + status + "): " + resposta.body());
        }


        return objectMapper.readTree(resposta.body()).get("key").asText();
    }

    // pergunta ao Jira se o chamado já foi resolvido (
    // Vazio = ainda não resolvido
    // com valor = quando foi resolvido. -YasminEloitaNascimento
    public Optional<LocalDateTime> buscarResolucao(String chave) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/rest/api/2/issue/" + chave + "?fields=status,resolutiondate"))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", authHeader)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> resposta = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
            throw new RuntimeException("Erro ao consultar chamado " + chave + " (" + resposta.statusCode() + ")");
        }

        JsonNode fields = objectMapper.readTree(resposta.body()).path("fields");
        String categoria = fields.path("status").path("statusCategory").path("key").asText("");


        if (!categoria.equals("done") && !fields.hasNonNull("resolutiondate")) {
            return Optional.empty();
        }

        // resolutiondate vem assim: 2026-11-27T17:20:35.123-0300
        String data = fields.path("resolutiondate").asText("");
        try {
            OffsetDateTime quando = OffsetDateTime.parse(data, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxx"));
            return Optional.of(quando.atZoneSameInstant(ZoneId.of("America/Sao_Paulo")).toLocalDateTime());
        } catch (DateTimeParseException e) {
            return Optional.of(LocalDateTime.now(ZoneId.of("America/Sao_Paulo")));
        }
    }
}
