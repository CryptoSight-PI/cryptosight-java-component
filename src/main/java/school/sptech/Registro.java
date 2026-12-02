package school.sptech;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

// snakeCase ele pega o "cpuPercent" lê a chave "cpu_percent" do JSON
// o jackson preenche os campos privados direto, por isso não coloquei de setters
// ignoreUnknown: se aparecer uma chave nova no JSON, ela é ignorada em vez de dar erro -YasminEloitaNascimento

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@JsonIgnoreProperties(ignoreUnknown = true)

public class Registro {

    private Integer idEmpresa;
    private String user;
    private String cpuPercent;
    private String cpuFrequency;
    private String ramPercent;
    private String swapMemoryTotal;
    private String swapMemoryUsed;
    private String swapMemoryPercent;
    private String uploadSpeed;
    private String downloadSpeed;
    private String temperature;
    private String fansSpeed;
    private String disk;
    private String gpuUsage;
    private String gpuEnergy;
    private String gpuTemp;
    private String gpuFanSpeed;
    private String timestamp;

    public Registro() {
    }

    // Converte texto em número
    // pois o json estava retornando assim [45.2] -YasminEloitaNascimento
    public static Double paraNumero(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpo = valor.replace("[", "").replace("]", "").split(",")[0].trim();
        try {
            return Double.parseDouble(limpo);
        } catch (NumberFormatException e) {
            return null;
        }
    }


    public String getTimestamp() {

        return timestamp;
    }

    public LocalDateTime getTimestampFormatado() {
        if (timestamp == null || timestamp.isBlank()) {
            return null;
        }

        try {
            long timestampMillis = Long.parseLong(timestamp);

            return Instant.ofEpochMilli(timestampMillis)
                    .atZone(ZoneId.of("America/Sao_Paulo"))
                    .toLocalDateTime();

        } catch (NumberFormatException e) {
            return null;
        }
    }


    public void setIdEmpresa(Integer idEmpresa) {
        this.idEmpresa = idEmpresa;
    }

    public Integer getIdEmpresa() {
        return idEmpresa;
    }

    public String getUser() {
        return user;
    }

    public String getCpuPercent() {
        return cpuPercent;
    }

    public String getCpuFrequency() {
        return cpuFrequency;
    }

    public String getRamPercent() {
        return ramPercent;
    }

    public String getSwapMemoryTotal() {
        return swapMemoryTotal;
    }

    public String getSwapMemoryUsed() {
        return swapMemoryUsed;
    }

    public String getSwapMemoryPercent() {
        return swapMemoryPercent;
    }

    public String getUploadSpeed() {
        return uploadSpeed;
    }

    public String getDownloadSpeed() {
        return downloadSpeed;
    }

    public String getTemperature() {
        return temperature;
    }

    public String getFansSpeed() {
        return fansSpeed;
    }

    public String getDisk() {
        return disk;
    }

    public String getGpuUsage() {
        return gpuUsage;
    }

    public String getGpuEnergy() {
        return gpuEnergy;
    }

    public String getGpuTemp() {
        return gpuTemp;
    }

    public String getGpuFanSpeed() {
        return gpuFanSpeed;
    }
}
