package school.sptech;

import java.io.IOException;
import school.sptech.config.Jira;
import io.github.cdimascio.dotenv.Dotenv;

public class ExemploCreateIssue {

    public static void main(String[] args) {
        // Dados de acesso ao Jira Cloud
        // ATENÇÃO: USE VARIÁVEIS DE AMBIENTE!

        Dotenv dotenv = Dotenv.load();

        String baseUrl = dotenv.get("URL_PROJETO");// ex: https://seu-dominio.atlassian.net
        String email = dotenv.get("MEU_EMAIL");
        String apiToken = dotenv.get("TOKEN_PROPRIO");

        Jira jira = new Jira(baseUrl, email, apiToken);

        try {
            // Cria uma issue no backlog do projeto informado
            String response = jira.createIssue(
                  "SCRUM", // Key do projeto, presente na URL do seu site
                  "LOG criada via Java", // Nome da issue
                  "Incident" // Tipo da issue: "Task", "Bug", "Story", etc.
            );

            // Exibe o JSON de resposta com os dados da issue criada
            System.out.println(response);

        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }
}
