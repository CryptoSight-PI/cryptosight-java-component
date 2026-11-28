package school.sptech;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Monta o PDF do relatório de alertas -YasminEloitaNascimento
public class RelatorioPdf {

    // paleta do dashboard
    private static final Color VERDE_ESCURO = new Color(0x09, 0x48, 0x3F);
    private static final Color VERDE = new Color(0x20, 0x7F, 0x70);
    private static final Color VERDE_CLARO = new Color(0xE6, 0xF4, 0xF1);
    private static final Color VERMELHO = new Color(0xD6, 0x1F, 0x3A);
    private static final Color AMARELO = new Color(0xB9, 0x7A, 0x00);
    private static final Color CINZA = new Color(0x6B, 0x7A, 0x75);
    private static final Color CINZA_CLARO = new Color(0xF3, 0xF5, 0xF4);
    private static final Color BRANCO = Color.WHITE;

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private static Font fonte(float tamanho, boolean negrito, Color cor) {
        return FontFactory.getFont(negrito ? FontFactory.HELVETICA_BOLD : FontFactory.HELVETICA,
                tamanho, Font.NORMAL, cor);
    }

    public static byte[] gerar(String empresa, LocalDate inicio, LocalDate fim,
                               boolean incluirReincidentes, String filtros, List<AlertaRelatorio> alertas)
            throws DocumentException {

        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 32, 32, 32, 48);
        PdfWriter writer = PdfWriter.getInstance(doc, saida);
        writer.setPageEvent(new Rodape());
        doc.open();

        doc.add(montarCabecalho(empresa, inicio, fim, incluirReincidentes, filtros));
        doc.add(montarResumo(alertas, incluirReincidentes));
        doc.add(montarTabela(alertas, incluirReincidentes));

        doc.close();
        return saida.toByteArray();
    }

    // faixa verde no topo
    private static PdfPTable montarCabecalho(String empresa, LocalDate inicio, LocalDate fim, boolean incluirReincidentes, String filtros)
            throws DocumentException {
        PdfPTable tabela = new PdfPTable(2);
        tabela.setWidthPercentage(100);
        tabela.setWidths(new float[]{3f, 2f});

        Paragraph esquerda = new Paragraph();
        esquerda.add(new Phrase("CryptoSight\n", fonte(11, true, new Color(0x00, 0xE6, 0xA6))));
        esquerda.add(new Phrase("Relatório de Alertas\n", fonte(20, true, BRANCO)));
        esquerda.add(new Phrase(empresa, fonte(11, false, BRANCO)));

        Paragraph direita = new Paragraph();
        direita.setAlignment(Element.ALIGN_RIGHT);
        direita.add(new Phrase("Período\n", fonte(9, false, new Color(0xB8, 0xD8, 0xD1))));
        direita.add(new Phrase(inicio.format(DATA) + " a " + fim.format(DATA) + "\n", fonte(12, true, BRANCO)));
        direita.add(new Phrase(incluirReincidentes ? "Incidentes e reincidentes\n" : "Somente incidentes\n",
                fonte(9, false, new Color(0xB8, 0xD8, 0xD1))));
        direita.add(new Phrase(filtros, fonte(9, false, new Color(0xB8, 0xD8, 0xD1))));

        tabela.addCell(celula(esquerda, VERDE_ESCURO, 16, Element.ALIGN_LEFT));
        tabela.addCell(celula(direita, VERDE_ESCURO, 16, Element.ALIGN_RIGHT));
        tabela.setSpacingAfter(14);
        return tabela;
    }

    // quadradinhos com os totais
    private static PdfPTable montarResumo(List<AlertaRelatorio> alertas, boolean incluirReincidentes)
            throws DocumentException {
        int incidentes = 0, criticos = 0, avisos = 0, resolvidos = 0, reincidentes = 0;

        for (AlertaRelatorio a : alertas) {
            if (a.reincidente()) {
                reincidentes++;
                continue;
            }
            incidentes++;
            if (a.isCritico()) criticos++; else avisos++;
            if (a.isResolvido()) resolvidos++;
            if (!incluirReincidentes) reincidentes += a.qtdReincidentes();
        }

        PdfPTable tabela = new PdfPTable(5);
        tabela.setWidthPercentage(100);
        tabela.setSpacingAfter(16);

        tabela.addCell(caixaResumo("Incidentes", String.valueOf(incidentes), VERDE_ESCURO));
        tabela.addCell(caixaResumo("Críticos", String.valueOf(criticos), VERMELHO));
        tabela.addCell(caixaResumo("Avisos", String.valueOf(avisos), AMARELO));
        tabela.addCell(caixaResumo("Resolvidos", String.valueOf(resolvidos), VERDE));
        tabela.addCell(caixaResumo("Reincidentes", String.valueOf(reincidentes), CINZA));
        return tabela;
    }

    private static PdfPCell caixaResumo(String titulo, String valor, Color cor) {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.add(new Phrase(valor + "\n", fonte(22, true, cor)));
        p.add(new Phrase(titulo, fonte(9, false, CINZA)));

        PdfPCell c = new PdfPCell(p);
        c.setBackgroundColor(VERDE_CLARO);
        c.setBorderColor(BRANCO);
        c.setBorderWidth(3);
        c.setPadding(8);
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        return c;
    }

    // tabela de alertas; reincidentes entram logo abaixo do principal, em cinza
    private static PdfPTable montarTabela(List<AlertaRelatorio> alertas, boolean incluirReincidentes)
            throws DocumentException {
        PdfPTable tabela = new PdfPTable(7);
        tabela.setWidthPercentage(100);
        tabela.setWidths(new float[]{1.5f, 2.6f, 0.9f, 1.6f, 1.3f, 1.2f, 1.6f});
        tabela.setHeaderRows(1);

        String[] titulos = {"Data/hora", "Farm / Sessão", "Rig", "Componente", "Severidade", "Status", "Chamado"};
        for (String t : titulos) {
            tabela.addCell(celulaTexto(t, fonte(8.5f, true, BRANCO), VERDE, Element.ALIGN_LEFT));
        }

        if (alertas.isEmpty()) {
            PdfPCell vazio = celulaTexto("Nenhum alerta no período selecionado.", fonte(10, false, CINZA),
                    CINZA_CLARO, Element.ALIGN_CENTER);
            vazio.setColspan(7);
            vazio.setPadding(18);
            tabela.addCell(vazio);
            return tabela;
        }

        // agrupa: principal -> seus reincidentes (mantém a ordem de chegada)
        Map<Integer, List<AlertaRelatorio>> reincidentesPorPrincipal = new LinkedHashMap<>();
        List<AlertaRelatorio> principais = new ArrayList<>();
        for (AlertaRelatorio a : alertas) {
            if (a.reincidente() && a.idAlertaPrincipal() != null) {
                reincidentesPorPrincipal.computeIfAbsent(a.idAlertaPrincipal(), k -> new ArrayList<>()).add(a);
            } else {
                principais.add(a);
            }
        }

        boolean zebra = false;
        for (AlertaRelatorio principal : principais) {
            Color fundo = zebra ? CINZA_CLARO : BRANCO;
            zebra = !zebra;
            adicionarLinha(tabela, principal, fundo, false);

            if (incluirReincidentes) {
                for (AlertaRelatorio r : reincidentesPorPrincipal.getOrDefault(principal.id(), List.of())) {
                    adicionarLinha(tabela, r, fundo, true);
                }
            } else if (principal.qtdReincidentes() > 0) {
                PdfPCell nota = celulaTexto("+ " + principal.qtdReincidentes()
                                + (principal.qtdReincidentes() == 1 ? " reincidente" : " reincidentes"),
                        fonte(7.5f, false, CINZA), fundo, Element.ALIGN_LEFT);
                nota.setColspan(7);
                nota.setPaddingLeft(24);
                nota.setPaddingTop(0);
                tabela.addCell(nota);
            }
        }
        return tabela;
    }

    private static void adicionarLinha(PdfPTable tabela, AlertaRelatorio a, Color fundo, boolean reincidente) {
        Color corTexto = reincidente ? CINZA : Color.BLACK;
        float tamanho = reincidente ? 8f : 8.5f;

        LocalDateTime quando = a.detectadoEm();
        String dataHora = (reincidente ? "   " : "") + quando.format(DATA_HORA);

        tabela.addCell(celulaTexto(dataHora, fonte(tamanho, false, corTexto), fundo, Element.ALIGN_LEFT));
        tabela.addCell(celulaTexto(a.farm() + " / " + a.sessao(), fonte(tamanho, false, corTexto), fundo, Element.ALIGN_LEFT));
        tabela.addCell(celulaTexto(String.format("%02d", a.maquina()), fonte(tamanho, true, corTexto), fundo, Element.ALIGN_LEFT));
        tabela.addCell(celulaTexto(a.componente(), fonte(tamanho, false, corTexto), fundo, Element.ALIGN_LEFT));

        Color corSev = a.isCritico() ? VERMELHO : AMARELO;
        tabela.addCell(celulaTexto(a.isCritico() ? "Crítico" : "Atenção", fonte(tamanho, true, corSev), fundo, Element.ALIGN_LEFT));

        Color corStatus = a.isResolvido() ? VERDE : corTexto;
        tabela.addCell(celulaTexto(a.isResolvido() ? "Resolvido" : "Aberto", fonte(tamanho, false, corStatus), fundo, Element.ALIGN_LEFT));

        String chamado = reincidente ? "Reincidência" : (a.chaveJira() != null ? a.chaveJira() : "Sem chamado");
        tabela.addCell(celulaTexto(chamado, fonte(tamanho, !reincidente, corTexto), fundo, Element.ALIGN_LEFT));
    }

    private static PdfPCell celulaTexto(String texto, Font fonte, Color fundo, int alinhamento) {
        PdfPCell c = new PdfPCell(new Phrase(texto == null ? "" : texto, fonte));
        c.setBackgroundColor(fundo);
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(5);
        c.setHorizontalAlignment(alinhamento);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return c;
    }

    private static PdfPCell celula(Paragraph conteudo, Color fundo, float padding, int alinhamento) {
        PdfPCell c = new PdfPCell(conteudo);
        c.setBackgroundColor(fundo);
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(padding);
        c.setHorizontalAlignment(alinhamento);
        return c;
    }


    private static class Rodape extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Font f = fonte(8, false, CINZA);
            float y = document.bottom() - 18;

            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT,
                    new Phrase("CryptoSight · gerado em "
                            + LocalDateTime.now(ZoneId.of("America/Sao_Paulo")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), f),
                    document.left(), y, 0);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), f),
                    document.right(), y, 0);
        }
    }
}
