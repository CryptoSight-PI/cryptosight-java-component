package school.sptech;

import java.time.LocalDateTime;

// Uma linha do relatório (só carrega os dados que vêm do banco)
public record AlertaRelatorio(
        int id,
        Integer idAlertaPrincipal,
        boolean reincidente,
        LocalDateTime detectadoEm,
        String farm,
        String sessao,
        int maquina,
        String componente,
        String descricao,
        String severidade,
        String status,
        String chaveJira,
        int qtdReincidentes
) {
    public boolean isCritico() {
        return severidade != null && severidade.toLowerCase().startsWith("cr");
    }

    public boolean isResolvido() {
        return "resolvido".equalsIgnoreCase(status);
    }
}
