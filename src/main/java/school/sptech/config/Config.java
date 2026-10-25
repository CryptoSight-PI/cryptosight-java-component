package school.sptech.config;

import io.github.cdimascio.dotenv.Dotenv;

public class Config {

    // carrega o .env uma vez só -YasminEloitaNascimento
    private static final Dotenv DOTENV = Dotenv.configure().ignoreIfMissing().load();

    // Devolve o valor de uma chave do .env -YasminEloitaNascimento
    public static String get(String chave) {
        return DOTENV.get(chave);
    }

}
