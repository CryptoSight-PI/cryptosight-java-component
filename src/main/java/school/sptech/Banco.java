package school.sptech;

import school.sptech.config.Jira;
import school.sptech.config.Mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

    public boolean alertaJaExiste(int idMc, LocalDateTime timestamp) {

        String sql = "SELECT 1 FROM alerta WHERE id_mc = ? AND data_hora_detectado = ? LIMIT 1";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idMc);
            stmt.setTimestamp(2, Timestamp.valueOf(timestamp));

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

    // Procura o alerta PRINCIPAL ainda ABERTO desse componente
    // Se existir, o alerta novo é reincidente dele (o problema continua)
    // Se não existir (nunca teve ou já foi resolvido), devolve null e o alerta novo é um principal
    // -YasminEloitaNascimento
    public Integer buscarAlertaPrincipalAberto(int idMc, LocalDateTime timestamp) {

        String sql = "SELECT id FROM alerta "
                + "WHERE id_mc = ? AND e_reincidente = 0 AND status = 'a resolver' AND data_hora_detectado <= ? "
                + "ORDER BY data_hora_detectado DESC, id DESC LIMIT 1";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idMc);
            stmt.setTimestamp(2, Timestamp.valueOf(timestamp));

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt("id") : null;
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar alerta principal: " + e.getMessage());
            return null;
        }
    }

    //sincronização com o Jira

    public record AlertaAberto(int id, String chaveJira) {}

    // Alertas principais da empresa que têm chamado e ainda estão abertos no nosso banco

    public List<AlertaAberto> listarAbertosComChamado(int idEmpresa) {
        String sql = "SELECT a.id, a.chave_jira FROM alerta a "
                + "JOIN maquina_componente mc ON mc.id = a.id_mc "
                + "JOIN maquina m ON m.id = mc.id_maquina "
                + "JOIN sessao s ON s.id = m.id_sessao "
                + "JOIN farm f ON f.id = s.id_farm "
                + "WHERE f.id_empresa = ? AND a.status = 'a resolver' AND a.e_reincidente = 0 "
                + "AND a.chave_jira IS NOT NULL";

        List<AlertaAberto> lista = new ArrayList<>();

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idEmpresa);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(new AlertaAberto(rs.getInt("id"), rs.getString("chave_jira")));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar alertas abertos: " + e.getMessage());
        }
        return lista;
    }

    // Marca o alerta principal E os reincidentes dele como resolvidos
    public void marcarResolvido(int idAlerta, LocalDateTime resolvidoEm) {
        String sql = "UPDATE alerta SET status = 'resolvido', data_hora_resolvido = ? "
                + "WHERE status = 'a resolver' AND (id = ? OR id_alerta_principal = ?)";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(resolvidoEm));
            stmt.setInt(2, idAlerta);
            stmt.setInt(3, idAlerta);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Erro ao marcar alerta como resolvido: " + e.getMessage());
        }
    }

    // idAlertaPrincipal == null -> alerta principal |
    // diferente de null -> reincidente
    public void salvarAlerta(int idMc, String descricao, String severidade, double valor,
                             LocalDateTime timestamp, String chaveJira, Integer idAlertaPrincipal) {

        String sql = "INSERT INTO alerta (id_mc, descricao, severidade, valor_detectado, data_hora_detectado, status, "
                + "chave_jira, e_reincidente, id_alerta_principal) "
                + "VALUES (?, ?, ?, ?, ?, 'a resolver', ?, ?, ?)";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idMc);
            stmt.setString(2, descricao);
            stmt.setString(3, severidade);
            stmt.setDouble(4, valor);
            stmt.setTimestamp(5, Timestamp.valueOf(timestamp));
            stmt.setString(6, chaveJira);
            stmt.setBoolean(7, idAlertaPrincipal != null);

            if (idAlertaPrincipal != null) {
                stmt.setInt(8, idAlertaPrincipal);
            } else {
                stmt.setNull(8, java.sql.Types.INTEGER);
            }

            stmt.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erro ao salvar alerta: " + e.getMessage());
        }
    }

    //  relatório

    public String buscarNomeEmpresa(int idEmpresa) {
        String sql = "SELECT nome_fantasia FROM empresa WHERE id = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idEmpresa);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getString("nome_fantasia") != null) {
                    return rs.getString("nome_fantasia");
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar empresa: " + e.getMessage());
        }
        return "Empresa " + idEmpresa;
    }

    // nomes usados no cabeçalho do PDF ("Farm: X")
    public String buscarNomeFarm(int idFarm) {
        return buscarNome("SELECT nome FROM farm WHERE id = ?", idFarm);
    }

    public String buscarNomeComponente(int idComponente) {
        return buscarNome("SELECT nome FROM componente WHERE id = ?", idComponente);
    }

    private String buscarNome(String sql, int id) {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("nome");
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar nome: " + e.getMessage());
        }
        return String.valueOf(id);
    }

    // Alertas do período
    // Com incluirReincidentes = false só vêm os principais,
    // mas cada um já traz a quantidade de reincidentes dele. -YasminEloitaNascimento
    // idFarm / idComponente = null significa "todos". -YasminEloitaNascimento
    public List<AlertaRelatorio> listarAlertasParaRelatorio(int idEmpresa, LocalDate inicio, LocalDate fim,
                                                            boolean incluirReincidentes,
                                                            Integer idFarm, Integer idComponente) {
        String sql = "SELECT a.id, a.id_alerta_principal, a.e_reincidente, a.descricao, a.severidade, a.status, "
                + "a.data_hora_detectado, a.chave_jira, m.id AS maquina, c.nome AS componente, "
                + "s.nome AS sessao, f.nome AS farm, "
                + "(SELECT COUNT(*) FROM alerta r WHERE r.id_alerta_principal = a.id) AS qtd_reincidentes "
                + "FROM alerta a "
                + "JOIN maquina_componente mc ON mc.id = a.id_mc "
                + "JOIN maquina m ON m.id = mc.id_maquina "
                + "JOIN componente c ON c.id = mc.id_componente "
                + "JOIN sessao s ON s.id = m.id_sessao "
                + "JOIN farm f ON f.id = s.id_farm "
                + "WHERE f.id_empresa = ? AND a.data_hora_detectado >= ? AND a.data_hora_detectado < ? "
                + (incluirReincidentes ? "" : "AND a.e_reincidente = 0 ")
                + (idFarm != null ? "AND f.id = ? " : "")
                + (idComponente != null ? "AND c.id = ? " : "")
                + "ORDER BY a.data_hora_detectado, a.id";

        List<AlertaRelatorio> lista = new ArrayList<>();

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idEmpresa);
            stmt.setTimestamp(2, Timestamp.valueOf(inicio.atStartOfDay()));
            stmt.setTimestamp(3, Timestamp.valueOf(fim.plusDays(1).atStartOfDay()));
            int posicao = 4;
            if (idFarm != null) stmt.setInt(posicao++, idFarm);
            if (idComponente != null) stmt.setInt(posicao++, idComponente);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int principal = rs.getInt("id_alerta_principal");
                    lista.add(new AlertaRelatorio(
                            rs.getInt("id"),
                            rs.wasNull() ? null : principal,
                            rs.getBoolean("e_reincidente"),
                            rs.getTimestamp("data_hora_detectado").toLocalDateTime(),
                            rs.getString("farm"),
                            rs.getString("sessao"),
                            rs.getInt("maquina"),
                            rs.getString("componente"),
                            rs.getString("descricao"),
                            rs.getString("severidade"),
                            rs.getString("status"),
                            rs.getString("chave_jira"),
                            rs.getInt("qtd_reincidentes")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erro ao listar alertas do relatório: " + e.getMessage());
        }
        return lista;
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