package school.sptech;

public class Alerta {

    private final Registro registro;
    private final MaquinaMonitorada maquina;
    private final ComponenteMonitorado componente;
    private final double valor;
    private final boolean acimaDoMaximo;
    private final double limiteViolado;
    private final String severidade;

    public Alerta(Registro registro, MaquinaMonitorada maquina, ComponenteMonitorado componente,
                  double valor, boolean acimaDoMaximo) {
        this.registro = registro;
        this.maquina = maquina;
        this.componente = componente;
        this.valor = valor;
        this.acimaDoMaximo = acimaDoMaximo;
        this.limiteViolado = acimaDoMaximo ? componente.getLimiteMax() : componente.getLimiteMin();
        this.severidade = calcularSeveridade();
    }

    // Passou até 10% do limite é apenas um aviso
    // passou de 10% já é Crítica -YasminEloitaNascimento
    private String calcularSeveridade() {
        double excesso = Math.abs(valor - limiteViolado);
        double percentual = limiteViolado == 0 ? 100 : (excesso / Math.abs(limiteViolado)) * 100;
        return percentual > 10 ? "Crítica" : "Aviso";
    }

    public boolean isCritica() {
        return severidade.equals("Crítica");
    }

    public String getPrioridade() {
        return isCritica() ? "Highest" : "Medium";
    }

    public String getTextoDoLimite() {
        return acimaDoMaximo ? "acima do limite máximo" : "abaixo do limite mínimo";
    }

    public String getResumo() {
        String unidade = componente.getMetrica().getUnidade();
        return componente.getMetrica().getNome() + " " + getTextoDoLimite()
                + " (" + limiteViolado + " " + unidade + "): detectado "
                + valor + " " + unidade;
    }

    // titulo do chamado no Jira -YasminEloitaNascimento
    public String getSumario() {
        String unidade = componente.getMetrica().getUnidade();
        return " [" + severidade + "] " + componente.getMetrica().getNome() + " " + getTextoDoLimite()
                + " | Máquina " + registro.getUser()
                + " | " + valor + " " + unidade;
    }

    public Registro getRegistro() {
        return registro;
    }

    public MaquinaMonitorada getMaquina() {
        return maquina;
    }

    public ComponenteMonitorado getComponente() {
        return componente;
    }

    public double getValor() {
        return valor;
    }

    public boolean isAcimaDoMaximo() {
        return acimaDoMaximo;
    }

    public double getLimiteViolado() {
        return limiteViolado;
    }

    public String getSeveridade() {
        return severidade;
    }
}