package school.sptech.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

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
}