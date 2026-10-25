package school.sptech;

import java.util.List;
import java.util.Objects;

// maquina e lista de componentes que o usuario quer monitorar -YasminEloitaNascimento
public class MaquinaMonitorada {

    private String macAddress;
    private String modelo;
    private String fabricante;
    private String tipo;
    private String sessao;
    private String farm;
    private String empresa;
    private List<ComponenteMonitorado> componentes;


    public MaquinaMonitorada(String macAddress, String modelo, String fabricante, String tipo, String sessao, String farm, String empresa, List<ComponenteMonitorado> componentes) {
        this.macAddress = macAddress;
        this.modelo = modelo;
        this.fabricante = fabricante;
        this.tipo = tipo;
        this.sessao = sessao;
        this.farm = farm;
        this.empresa = empresa;
        this.componentes = componentes;
    }


    public MaquinaMonitorada() {
    }


    public String getMacAddress() {
        return macAddress;
    }

    public void setMacAddress(String macAddress) {
        this.macAddress = macAddress;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public String getFabricante() {
        return fabricante;
    }

    public void setFabricante(String fabricante) {
        this.fabricante = fabricante;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getSessao() {
        return sessao;
    }

    public void setSessao(String sessao) {
        this.sessao = sessao;
    }

    public String getFarm() {
        return farm;
    }

    public void setFarm(String farm) {
        this.farm = farm;
    }

    public String getEmpresa() {
        return empresa;
    }

    public void setEmpresa(String empresa) {
        this.empresa = empresa;
    }

    public List<ComponenteMonitorado> getComponentes() {
        return componentes;
    }

    public void setComponentes(List<ComponenteMonitorado> componentes) {
        this.componentes = componentes;
    }


}