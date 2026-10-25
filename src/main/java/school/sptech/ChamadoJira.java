package school.sptech;

public class ChamadoJira {

    public static String montar(Alerta alerta) {
        Registro registro = alerta.getRegistro();
        MaquinaMonitorada maquina = alerta.getMaquina();
        ComponenteMonitorado componente = alerta.getComponente();
        Metricas metrica = componente.getMetrica();

        String unidade = metrica.getUnidade();


        String valorTexto = alerta.getValor() + " " + unidade;
        String limiteTexto = alerta.getLimiteViolado() + " " + unidade;

        return """
                O componente %s da máquina %s registrou %s, ficando %s do limite configurado (%s).

                Resumo da Ocorrência
                - Componente: %s (%s)
                - Severidade: %s
                - Horário: %s

                Máquina Afetada
                - Empresa: %s
                - Farm: %s
                - Sessão: %s
                - Modelo: %s
                - Fabricante: %s
                - Tipo: %s

                Chamado gerado automaticamente pelo sistema CryptoSight.
                """.formatted(
                metrica.getNome(), registro.getUser(), valorTexto, alerta.getTextoDoLimite(), limiteTexto,
                componente.getNome(), metrica.getNome(), alerta.getSeveridade(), alerta.getRegistro().getTimestamp(),
                maquina.getEmpresa(), maquina.getFarm(), maquina.getSessao(), maquina.getModelo(), maquina.getFabricante(), maquina.getTipo()
        );
    }
}