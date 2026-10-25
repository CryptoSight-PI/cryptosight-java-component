package school.sptech;

import java.text.Normalizer;
import java.util.List;
import java.util.function.Function;

// Representa UMA métrica do JSON -YasminEloitaNascimento
// nome da metrica, unidade e qual é o valor dentro do Registro -YasminEloitaNascimento

public class Metricas
{

    public static final Metricas
            CPU_USO = new Metricas
            ("Uso de CPU", "%", Registro::getCpuPercent);
    public static final Metricas
            CPU_FREQUENCIA = new Metricas
            ("Frequência da CPU", "GHz", Registro::getCpuFrequency);
    public static final Metricas
            RAM = new Metricas
            ("Uso de RAM", "%", Registro::getRamPercent);
    public static final Metricas
            SWAP_TOTAL = new Metricas
            ("Swap total", "GB", Registro::getSwapMemoryTotal);
    public static final Metricas
            SWAP_USADO = new Metricas
            ("Swap usado", "GB", Registro::getSwapMemoryUsed);
    public static final Metricas
            SWAP_PERCENTUAL = new Metricas
            ("Uso de Swap", "%", Registro::getSwapMemoryPercent);
    public static final Metricas
            UPLOAD = new Metricas
            ("Upload de rede", "", Registro::getUploadSpeed);
    public static final Metricas
            DOWNLOAD = new Metricas
            ("Download de rede", "", Registro::getDownloadSpeed);
    public static final Metricas
            TEMPERATURA = new Metricas
            ("Temperatura", "°C", Registro::getTemperature);
    public static final Metricas
            VENTOINHAS = new Metricas
            ("Velocidade das ventoinhas", "", Registro::getFansSpeed);
    public static final Metricas
            DISCO = new Metricas
            ("Disco", "", Registro::getDisk);
    public static final Metricas
            GPU_USO = new Metricas
            ("Uso de GPU", "%", Registro::getGpuUsage);
    public static final Metricas
            GPU_ENERGIA = new Metricas
            ("Energia da GPU", "W", Registro::getGpuEnergy);
    public static final Metricas
            GPU_TEMPERATURA = new Metricas
            ("Temperatura da GPU", "°C", Registro::getGpuTemp);
    public static final Metricas
            GPU_VENTOINHA = new Metricas
            ("Ventoinha da GPU", "%", Registro::getGpuFanSpeed);


    public static final List<Metricas
            > TODAS = List.of(
            CPU_USO, CPU_FREQUENCIA, RAM, SWAP_TOTAL, SWAP_USADO, SWAP_PERCENTUAL,
            UPLOAD, DOWNLOAD, TEMPERATURA, VENTOINHAS, DISCO,
            GPU_USO, GPU_ENERGIA, GPU_TEMPERATURA, GPU_VENTOINHA);

    private final String nome;
    private final String unidade;
    private final Function<Registro, String> leitor;


    private Metricas
    (String nome, String unidade, Function<Registro, String> leitor) {
        this.nome = nome;
        this.unidade = unidade;
        this.leitor = leitor;
    }

    public String getNome() {
        return nome;
    }

    public String getUnidade() {
        return unidade;
    }


    public Double ler(Registro registro) {
        return Registro.paraNumero(leitor.apply(registro));
    }

    // Descobre qual métrica o usuário quer -YasminEloitaNascimento
    public static Metricas identificar(String nomeComponente) {
        if (nomeComponente == null) {
            return null;
        }

        String nome = nomeComponente.toLowerCase().trim();

        if (nome.equals("cpu") || nome.contains("processador")) return CPU_USO;
        if (nome.equals("ram") || nome.contains("memoria")) return RAM;
        if (nome.equals("swap")) return SWAP_PERCENTUAL;
        if (nome.equals("disco") || nome.contains("disk")) return DISCO;
        if (nome.equals("gpu")) return GPU_USO;
        if (nome.equals("temperatura") || nome.contains("temp")) return TEMPERATURA;


        if (nome.equals("ventoinha") || nome.equals("ventoinhas") || nome.contains("fan") || nome.contains("vent") || nome.contains("cooler")) return VENTOINHAS;


        if (nome.equals("rede") || nome.contains("upload")) return UPLOAD;

        if (nome.contains("freq")) return CPU_FREQUENCIA;
        if (nome.contains("gpu temp")) return GPU_TEMPERATURA;
        if (nome.contains("gpu fan")) return GPU_VENTOINHA;

        return null;
    }
}
