package school.sptech;

import school.sptech.config.Jira;
import school.sptech.config.Mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class Banco implements AutoCloseable {

    private Connection conn;

    public Banco() {
        try {
            this.conn = Mysql.getConnection();
        } catch (SQLException e) {
            System.err.println("Erro ao conectar no banco: " + e.getMessage());
        }
    }

    public List<Integer> listarIdsEmpresas() {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT id FROM empresa ORDER BY id";

        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getInt("id"));
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar empresas: " + e.getMessage());
        }
        return ids;
    }

    public MaquinaMonitorada buscarMaquina(String macAddress) {
        if (macAddress == null) {
            System.out.println("MAC address recebido é nulo!");
            return null;
        }


        String sql = "SELECT mc.id AS id, c.nome AS componente, mc.limite_min, mc.limite_max, "
                + "m.modelo, m.fabricante, m.tipo, s.nome AS sessao, f.nome AS farm, e.nome_fantasia AS empresa "
                + "FROM maquina m "
                + "LEFT JOIN sessao s ON m.id_sessao = s.id "
                + "LEFT JOIN farm f ON s.id_farm = f.id "
                + "LEFT JOIN empresa e ON f.id_empresa = e.id "
                + "JOIN maquina_componente mc ON mc.id_maquina = m.id "
                + "JOIN componente c ON mc.id_componente = c.id "
                + "WHERE m.mac_address = ? AND mc.monitorado = 1";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, macAddress);

            try (ResultSet rs = stmt.executeQuery()) {
                List<ComponenteMonitorado> componentes = new ArrayList<>();
                String modelo = null, fabricante = null, tipo = null, sessao = null, farm = null, empresa = null;

                while (rs.next()) {
                    modelo = rs.getString("modelo");
                    fabricante = rs.getString("fabricante");
                    tipo = rs.getString("tipo");
                    sessao = rs.getString("sessao");
                    farm = rs.getString("farm");
                    empresa = rs.getString("empresa");

                    String nomeComponente = rs.getString("componente");
                    Metricas metrica = Metricas.identificar(nomeComponente);

                    if (metrica != null) {
                        componentes.add(new ComponenteMonitorado(
                                rs.getInt("id"),
                                nomeComponente,
                                metrica,
                                rs.getDouble("limite_min"),
                                rs.getDouble("limite_max")
                        ));
                    }
                }

                if (componentes.isEmpty()) {
                    System.out.println("A query executou, mas a lista de componentes voltou VAZIA para o MAC: [" + macAddress + "]");
                    return null;
                }

                System.out.println("Máquina encontrada com " + componentes.size() + " componentes.");
                return new MaquinaMonitorada(macAddress, modelo, fabricante, tipo, sessao, farm, empresa, componentes);
            }

        } catch (SQLException e) {
            System.err.println("erro no sql");
            e.printStackTrace();
            return null;
        }
    }

    public boolean alertaJaExiste(int idMc, String timestamp) {

        String sql = "SELECT 1 FROM alerta WHERE id_mc = ? AND data_hora_detectado = ? LIMIT 1";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idMc);
            stmt.setString(2, timestamp);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Erro ao verificar alerta: " + e.getMessage());
            return true;
        }
    }

    public void ignorarNestaExecucao(int idMc) {
    }

    public Jira buscarJira(Integer idEmpresa) {
        if (idEmpresa == null) {
            return null;
        }

        String sql = "SELECT url_jira, email, token_jira FROM empresa WHERE id = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idEmpresa);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String url = rs.getString("url_jira");
                    String email = rs.getString("email");
                    String token = rs.getString("token_jira");

                    if (url != null && email != null && token != null) {
                        return new Jira(url, email, token);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar Jira: " + e.getMessage());
        }
        return null;
    }

    public void salvarAlerta(int idMc, String descricao, String severidade, double valor, String timestamp, String chaveJira) {
        String sql = "INSERT INTO alerta (id_mc, descricao, severidade, valor_detectado, data_hora_detectado, status, chave_jira) "
                + "VALUES (?, ?, ?, ?, ?, 'a resolver', ?)";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idMc);
            stmt.setString(2, descricao);
            stmt.setString(3, severidade);
            stmt.setDouble(4, valor);
            stmt.setString(5, timestamp);
            stmt.setString(6, chaveJira);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erro ao salvar alerta: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
            }
        } catch (SQLException e) {
            System.err.println("Erro ao fechar conexão: " + e.getMessage());
        }
    }
}