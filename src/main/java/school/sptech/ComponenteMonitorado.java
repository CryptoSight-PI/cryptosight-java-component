package school.sptech;

import java.util.Objects;

public class ComponenteMonitorado {

    private int idMc;
    private String nome;
    private Metricas metrica;
    private Double limiteMin;
    private Double limiteMax;

    public ComponenteMonitorado(int idMc, String nome, Metricas metrica, Double limiteMin, Double limiteMax) {
        this.idMc = idMc;
        this.nome = nome;
        this.metrica = metrica;
        this.limiteMin = limiteMin;
        this.limiteMax = limiteMax;
    }


    public ComponenteMonitorado() {
    }


    public int getIdMc() {
        return idMc;
    }

    public void setIdMc(int idMc) {
        this.idMc = idMc;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public Metricas getMetrica() {
        return metrica;
    }

    public void setMetrica(Metricas metrica) {
        this.metrica = metrica;
    }

    public Double getLimiteMin() {
        return limiteMin;
    }

    public void setLimiteMin(Double limiteMin) {
        this.limiteMin = limiteMin;
    }

    public Double getLimiteMax() {
        return limiteMax;
    }

    public void setLimiteMax(Double limiteMax) {
        this.limiteMax = limiteMax;
    }


}