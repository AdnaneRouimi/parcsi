package com.BAM.parcflow.bonsortie;

import com.BAM.parcflow.commande.LigneCommande;
import com.BAM.parcflow.commande.LigneCommandeRepository;
import com.BAM.parcflow.materiel.Materiel;
import com.BAM.parcflow.materiel.MaterielRepository;
import com.BAM.parcflow.recuperation.LigneRecuperation;
import com.BAM.parcflow.recuperation.Recuperation;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class BonSortiePdfService {

    private static final DateTimeFormatter DATE_FMT  =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_ONLY =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // ── Palette ────────────────────────────────────────────────
    private static final Color C_NAVY       = new Color(15,  23,  42);
    private static final Color C_BLUE       = new Color(37,  99, 235);
    private static final Color C_BLUE_LIGHT = new Color(219,234, 254);
    private static final Color C_GRAY_50    = new Color(248,250, 252);
    private static final Color C_GRAY_200   = new Color(226,232, 240);
    private static final Color C_GRAY_500   = new Color(100,116, 139);
    private static final Color C_WHITE      = Color.WHITE;
    private static final Color C_GREEN      = new Color( 22,163,  74);
    private static final Color C_ORANGE     = new Color(234, 88,  12);

    private final LigneCommandeRepository ligneRepo;
    private final BonSortieRepository     bonSortieRepo;
    private final MaterielRepository      materielRepo;

    public BonSortiePdfService(LigneCommandeRepository ligneRepo,
                               BonSortieRepository bonSortieRepo,
                               MaterielRepository materielRepo) {
        this.ligneRepo     = ligneRepo;
        this.bonSortieRepo = bonSortieRepo;
        this.materielRepo  = materielRepo;
    }

    // ══════════════════════════════════════════════════════════════
    //  POINTS D'ENTRÉE PUBLICS
    // ══════════════════════════════════════════════════════════════

    public byte[] genererPdf(Integer bonId) {
        BonSortie bon = bonSortieRepo.findById(bonId)
                .orElseThrow(() -> new RuntimeException("Bon de sortie introuvable : " + bonId));
        return genererPdf(bon);
    }

    public byte[] genererPdf(BonSortie bon) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A4, 45, 45, 50, 50);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            writer.setPageEvent(new HeaderFooterEvent(bon));
            doc.open();
            buildContent(doc, bon);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur génération PDF bon de sortie", e);
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  ROUTAGE SELON LE TYPE DE BON
    // ══════════════════════════════════════════════════════════════

    private void buildContent(Document doc, BonSortie bon) throws Exception {
        if (bon.getType() == TypeBonSortie.RECUPERATION) {
            buildContentRecuperation(doc, bon);
        } else {
            buildContentCommande(doc, bon);
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  CONTENU — BON DE COMMANDE (type par défaut)
    // ══════════════════════════════════════════════════════════════

    private void buildContentCommande(Document doc, BonSortie bon) throws Exception {
        List<LigneCommande> lignes = ligneRepo.findByCommande(bon.getCommande());

        doc.add(buildTitleBlock(bon));
        doc.add(Chunk.NEWLINE);

        doc.add(buildSectionTitle("Informations générales"));
        doc.add(buildInfoTableCommande(bon));
        doc.add(Chunk.NEWLINE);

        doc.add(buildSectionTitle("Détail du matériel"));
        doc.add(buildLignesCommandeTable(lignes));
        doc.add(Chunk.NEWLINE);

        doc.add(buildSectionTitle("Validation"));
        doc.add(buildValidationTable(bon));
    }

    // ══════════════════════════════════════════════════════════════
    //  CONTENU — BON DE RÉCUPÉRATION
    // ══════════════════════════════════════════════════════════════

    private void buildContentRecuperation(Document doc, BonSortie bon) throws Exception {
        Recuperation r = bon.getRecuperation();
        List<LigneRecuperation> lignes = r.getLignes();

        doc.add(buildTitleBlock(bon));
        doc.add(Chunk.NEWLINE);

        doc.add(buildSectionTitle("Informations générales"));
        doc.add(buildInfoTableRecuperation(bon, r));
        doc.add(Chunk.NEWLINE);

        doc.add(buildSectionTitle("Matériels à récupérer"));
        doc.add(buildLignesRecuperationTable(lignes));
        doc.add(Chunk.NEWLINE);

        doc.add(buildSectionTitle("Validation"));
        doc.add(buildValidationTable(bon));
    }

    // ══════════════════════════════════════════════════════════════
    //  BLOC TITRE (commun)
    // ══════════════════════════════════════════════════════════════

    private Element buildTitleBlock(BonSortie bon) throws Exception {
        PdfPTable tbl = new PdfPTable(2);
        tbl.setWidthPercentage(100);
        tbl.setWidths(new float[]{3f, 1.4f});
        tbl.setSpacingAfter(4);

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, C_NAVY);
        Font subFont   = FontFactory.getFont(FontFactory.HELVETICA, 9, C_GRAY_500);

        Phrase titlePhrase = new Phrase();
        titlePhrase.add(new Chunk("BON DE SORTIE\n", titleFont));
        titlePhrase.add(new Chunk("Mouvement de matériel informatique", subFont));

        PdfPCell leftCell = new PdfPCell(titlePhrase);
        leftCell.setBorder(Rectangle.NO_BORDER);
        leftCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        leftCell.setPaddingBottom(8);
        tbl.addCell(leftCell);

        Font numFont   = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, C_WHITE);
        Font numSmFont = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, C_BLUE_LIGHT);

        Phrase numPhrase = new Phrase();
        numPhrase.add(new Chunk(bon.getNumeroBon() + "\n", numFont));
        numPhrase.add(new Chunk(bon.getDateGeneration() != null
                ? "Généré le " + bon.getDateGeneration().format(DATE_ONLY) : "", numSmFont));

        PdfPCell rightCell = new PdfPCell(numPhrase);
        rightCell.setBackgroundColor(C_BLUE);
        rightCell.setBorder(Rectangle.NO_BORDER);
        rightCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        rightCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        rightCell.setPadding(12);
        tbl.addCell(rightCell);

        // Bande bleue sous le titre
        PdfPTable divider = new PdfPTable(1);
        divider.setWidthPercentage(100);
        PdfPCell bar = new PdfPCell(new Phrase(" "));
        bar.setFixedHeight(3);
        bar.setBackgroundColor(C_BLUE);
        bar.setBorder(Rectangle.NO_BORDER);
        divider.addCell(bar);

        PdfPTable wrapper = new PdfPTable(1);
        wrapper.setWidthPercentage(100);
        PdfPCell wc = new PdfPCell();
        wc.setBorder(Rectangle.NO_BORDER);
        wc.setPadding(0);
        wc.addElement(tbl);
        wc.addElement(divider);
        wrapper.addCell(wc);

        return wrapper;
    }

    // ══════════════════════════════════════════════════════════════
    //  TITRE DE SECTION
    // ══════════════════════════════════════════════════════════════

    private Element buildSectionTitle(String text) {
        Font f = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, C_BLUE);
        Paragraph p = new Paragraph(text.toUpperCase(), f);
        p.setSpacingAfter(5);

        PdfPTable tbl = new PdfPTable(1);
        tbl.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(C_BLUE_LIGHT);
        cell.setBorderWidthBottom(1.5f);
        cell.setPaddingBottom(4);
        cell.addElement(p);
        cell.setBackgroundColor(C_GRAY_50);
        tbl.addCell(cell);
        tbl.setSpacingAfter(6);
        return tbl;
    }

    // ══════════════════════════════════════════════════════════════
    //  TABLEAU INFOS GÉNÉRALES — COMMANDE
    // ══════════════════════════════════════════════════════════════

    private Element buildInfoTableCommande(BonSortie bon) throws Exception {
        PdfPTable tbl = new PdfPTable(4);
        tbl.setWidthPercentage(100);
        tbl.setWidths(new float[]{1.1f, 1.8f, 1.1f, 1.8f});

        var cmd = bon.getCommande();

        // Ligne 1 : N° Commande / Date génération
        addInfoRow(tbl,
                "N° Commande",
                cmd != null ? nvl(cmd.getNumeroCommande()) : "—",
                "Date de génération",
                bon.getDateGeneration() != null
                        ? bon.getDateGeneration().format(DATE_FMT) : "—");

        // Ligne 2 : Ticket / Statut bon
        String ticketRef = "—";
        if (cmd != null) {
            if (cmd.getTicket() != null)
                ticketRef = String.valueOf(cmd.getTicket().getId());
            else if (cmd.getNumeroTicketExterne() != null)
                ticketRef = cmd.getNumeroTicketExterne();
        }
        addInfoRow(tbl,
                "Ticket",
                ticketRef,
                "Statut bon",
                statutLabel(bon.getStatut()));

        // Ligne 3 : Site destination / Gestionnaire
        addInfoRow(tbl,
                "Site destination",
                (cmd != null && cmd.getSiteDestination() != null)
                        ? cmd.getSiteDestination().getNom() : "—",
                "Gestionnaire",
                (cmd != null && cmd.getGestionnaire() != null)
                        ? cmd.getGestionnaire().getPrenom() + " " + cmd.getGestionnaire().getNom()
                        : "—");

        return tbl;
    }

    // ══════════════════════════════════════════════════════════════
    //  TABLEAU INFOS GÉNÉRALES — RÉCUPÉRATION
    // ══════════════════════════════════════════════════════════════

    private Element buildInfoTableRecuperation(BonSortie bon, Recuperation r) throws Exception {
        PdfPTable tbl = new PdfPTable(4);
        tbl.setWidthPercentage(100);
        tbl.setWidths(new float[]{1.1f, 1.8f, 1.1f, 1.8f});

        // Ligne 1 : N° Récupération / Date génération
        addInfoRow(tbl,
                "N° Récupération",
                nvl(r.getNumeroRecuperation()),
                "Date de génération",
                bon.getDateGeneration() != null
                        ? bon.getDateGeneration().format(DATE_FMT) : "—");

        // Ligne 2 : Ticket / Statut bon
        String ticketRef = "—";
        if (r.getTicket() != null)
            ticketRef = String.valueOf(r.getTicket().getId());
        addInfoRow(tbl,
                "Ticket",
                ticketRef,
                "Statut bon",
                statutLabel(bon.getStatut()));

        // Ligne 3 : Site destination / Gestionnaire
        addInfoRow(tbl,
                "Site destination",
                r.getSiteDestination() != null ? r.getSiteDestination().getNom() : "—",
                "Gestionnaire",
                r.getGestionnaire() != null
                        ? r.getGestionnaire().getPrenom() + " " + r.getGestionnaire().getNom()
                        : "—");

        // Ligne 4 : Type récupération (slot droit vide)
        addInfoRow(tbl,
                "Type",
                r.getTypeRecuperation() != null ? r.getTypeRecuperation().name() : "—",
                "",
                "");

        return tbl;
    }

    private void addInfoRow(PdfPTable tbl,
                            String l1, String v1, String l2, String v2) {
        tbl.addCell(labelCell(l1));
        tbl.addCell(valueCell(v1));
        tbl.addCell(labelCell(l2));
        tbl.addCell(valueCell(v2));
    }

    // ══════════════════════════════════════════════════════════════
    //  TABLEAU LIGNES — COMMANDE
    // ══════════════════════════════════════════════════════════════

    private Element buildLignesCommandeTable(List<LigneCommande> lignes) throws Exception {
        PdfPTable tbl = new PdfPTable(5);
        tbl.setWidthPercentage(100);
        tbl.setWidths(new float[]{2f, 1.4f, 1.6f, 1f, 1.8f});

        // En-têtes
        for (String h : new String[]{"Modèle / Type", "Source", "Fournisseur / Site", "Qté", "N° Série(s)"}) {
            PdfPCell hc = new PdfPCell(new Phrase(h,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, C_WHITE)));
            hc.setBackgroundColor(C_NAVY);
            hc.setPadding(6);
            hc.setBorder(Rectangle.NO_BORDER);
            tbl.addCell(hc);
        }

        boolean odd = false;
        for (LigneCommande ligne : lignes) {
            Color rowBg = odd ? C_WHITE : C_GRAY_50;
            odd = !odd;

            tbl.addCell(dataCell(
                    ligne.getModele() != null ? ligne.getModele().getNom() : "—", rowBg));
            tbl.addCell(dataCell(
                    ligne.getSourceType() != null ? ligne.getSourceType().name() : "—", rowBg));
            tbl.addCell(dataCell(sourceNomCommande(ligne), rowBg));
            tbl.addCell(dataCellCenter(String.valueOf(ligne.getQte()), rowBg));
            tbl.addCell(dataCell(serielsStringCommande(ligne), rowBg));
        }

        if (lignes.isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("Aucune ligne",
                    FontFactory.getFont(FontFactory.HELVETICA, 8, C_GRAY_500)));
            empty.setColspan(5);
            empty.setHorizontalAlignment(Element.ALIGN_CENTER);
            empty.setPadding(8);
            empty.setBorder(Rectangle.NO_BORDER);
            tbl.addCell(empty);
        }

        return tbl;
    }

    // ══════════════════════════════════════════════════════════════
    //  TABLEAU LIGNES — RÉCUPÉRATION
    // ══════════════════════════════════════════════════════════════

    private Element buildLignesRecuperationTable(List<LigneRecuperation> lignes) throws Exception {
        PdfPTable tbl = new PdfPTable(4);
        tbl.setWidthPercentage(100);
        tbl.setWidths(new float[]{2f, 1.6f, 1.6f, 1.8f});

        // En-têtes
        for (String h : new String[]{"Modèle / Type", "Site source", "Statut matériel", "N° Série"}) {
            PdfPCell hc = new PdfPCell(new Phrase(h,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, C_WHITE)));
            hc.setBackgroundColor(C_NAVY);
            hc.setPadding(6);
            hc.setBorder(Rectangle.NO_BORDER);
            tbl.addCell(hc);
        }

        boolean odd = false;
        for (LigneRecuperation ligne : lignes) {
            Color rowBg = odd ? C_WHITE : C_GRAY_50;
            odd = !odd;

            Materiel mat = ligne.getMateriel();

            // Modèle
            String modeleNom = (mat != null && mat.getModele() != null)
                    ? mat.getModele().getNom() : "—";
            tbl.addCell(dataCell(modeleNom, rowBg));

            // Site source (site actuel du matériel)
            String siteNom = (mat != null && mat.getSite() != null)
                    ? mat.getSite().getNom() : "—";
            tbl.addCell(dataCell(siteNom, rowBg));

            // Statut matériel
            String statut = (mat != null && mat.getStatut() != null)
                    ? mat.getStatut().name() : "—";
            tbl.addCell(dataCell(statut, rowBg));

            // N° de série
            String seriel = (mat != null && mat.getSerielId() != null)
                    ? mat.getSerielId() : "—";
            tbl.addCell(dataCell(seriel, rowBg));
        }

        if (lignes.isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("Aucun matériel",
                    FontFactory.getFont(FontFactory.HELVETICA, 8, C_GRAY_500)));
            empty.setColspan(4);
            empty.setHorizontalAlignment(Element.ALIGN_CENTER);
            empty.setPadding(8);
            empty.setBorder(Rectangle.NO_BORDER);
            tbl.addCell(empty);
        }

        return tbl;
    }

    // ══════════════════════════════════════════════════════════════
    //  TABLEAU VALIDATION (commun)
    // ══════════════════════════════════════════════════════════════

    private Element buildValidationTable(BonSortie bon) throws Exception {
        PdfPTable tbl = new PdfPTable(3);
        tbl.setWidthPercentage(100);
        tbl.setWidths(new float[]{1.2f, 2f, 1.5f});

        for (String h : new String[]{"Niveau", "Approbateurs", "Date"}) {
            PdfPCell hc = new PdfPCell(new Phrase(h,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, C_WHITE)));
            hc.setBackgroundColor(C_NAVY);
            hc.setPadding(6);
            hc.setBorder(Rectangle.NO_BORDER);
            tbl.addCell(hc);
        }

        boolean niv1Done  = bon.getDateValidationNiv1()  != null;
        boolean niv2Done  = bon.getDateValidationNiv2()  != null;
        boolean agentDone = bon.getDateValidationAgent() != null;

        addValidationRow(tbl, "Niveau 1 — Dép.", bon.getApprobateursNiv1(),
                niv1Done  ? bon.getDateValidationNiv1().format(DATE_FMT)  : "En attente",
                niv1Done, C_GRAY_50);

        addValidationRow(tbl, "Niveau 2 — Dir.", bon.getApprobateursNiv2(),
                niv2Done  ? bon.getDateValidationNiv2().format(DATE_FMT)  : "En attente",
                niv2Done, C_WHITE);

        addValidationRow(tbl, "Agent Sécurité", bon.getAgentsSecurite(),
                agentDone ? bon.getDateValidationAgent().format(DATE_FMT) : "En attente",
                agentDone, C_GRAY_50);

        return tbl;
    }

    private void addValidationRow(PdfPTable tbl, String niveau,
                                  List<?> approbateurs, String date,
                                  boolean done, Color rowBg) {
        Font nf = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f,
                done ? C_GREEN : C_ORANGE);
        PdfPCell nc = new PdfPCell(new Phrase((done ? "v  " : "o  ") + niveau, nf));
        nc.setBackgroundColor(rowBg);
        nc.setPadding(6);
        nc.setBorder(Rectangle.BOX);
        nc.setBorderColor(C_GRAY_200);
        tbl.addCell(nc);

        Font af = FontFactory.getFont(FontFactory.HELVETICA, 8, C_NAVY);
        String approStr = approbateurs.isEmpty() ? "—" :
                approbateurs.stream()
                        .map(u -> {
                            if (u instanceof com.BAM.parcflow.utilisateur.Utilisateur uu)
                                return uu.getPrenom() + " " + uu.getNom();
                            return u.toString();
                        })
                        .reduce((a, b) -> a + "\n" + b).orElse("—");
        PdfPCell ac = new PdfPCell(new Phrase(approStr, af));
        ac.setBackgroundColor(rowBg);
        ac.setPadding(6);
        ac.setBorder(Rectangle.BOX);
        ac.setBorderColor(C_GRAY_200);
        tbl.addCell(ac);

        Font df = FontFactory.getFont(FontFactory.HELVETICA, 8,
                done ? C_GREEN : C_GRAY_500);
        PdfPCell dc = new PdfPCell(new Phrase(date, df));
        dc.setBackgroundColor(rowBg);
        dc.setPadding(6);
        dc.setBorder(Rectangle.BOX);
        dc.setBorderColor(C_GRAY_200);
        tbl.addCell(dc);
    }

    // ══════════════════════════════════════════════════════════════
    //  CELLULES UTILITAIRES
    // ══════════════════════════════════════════════════════════════

    private PdfPCell labelCell(String text) {
        Font f = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, C_GRAY_500);
        PdfPCell c = new PdfPCell(new Phrase(text, f));
        c.setBackgroundColor(C_GRAY_50);
        c.setBorder(Rectangle.BOX);
        c.setBorderColor(C_GRAY_200);
        c.setPadding(5);
        return c;
    }

    private PdfPCell valueCell(String text) {
        Font f = FontFactory.getFont(FontFactory.HELVETICA, 8, C_NAVY);
        PdfPCell c = new PdfPCell(new Phrase(nvl(text), f));
        c.setBorder(Rectangle.BOX);
        c.setBorderColor(C_GRAY_200);
        c.setPadding(5);
        return c;
    }

    private PdfPCell dataCell(String text, Color bg) {
        Font f = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, C_NAVY);
        PdfPCell c = new PdfPCell(new Phrase(nvl(text), f));
        c.setBackgroundColor(bg);
        c.setBorder(Rectangle.BOX);
        c.setBorderColor(C_GRAY_200);
        c.setPadding(5);
        return c;
    }

    private PdfPCell dataCellCenter(String text, Color bg) {
        PdfPCell c = dataCell(text, bg);
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        return c;
    }

    // ══════════════════════════════════════════════════════════════
    //  HELPERS MÉTIER
    // ══════════════════════════════════════════════════════════════

    private String sourceNomCommande(LigneCommande ligne) {
        if (ligne.getSite() != null)        return ligne.getSite().getNom();
        if (ligne.getFournisseur() != null) return ligne.getFournisseur().getNom();
        return "—";
    }

    private String serielsStringCommande(LigneCommande ligne) {
        List<Materiel> materiels = materielRepo.findByLigneCommande(ligne);
        if (materiels.isEmpty()) return "À saisir";
        return materiels.stream()
                .map(m -> m.getSerielId() != null ? m.getSerielId() : "?")
                .reduce((a, b) -> a + "\n" + b)
                .orElse("—");
    }

    private String statutLabel(StatutBonSortie s) {
        if (s == null) return "—";
        return switch (s) {
            case En_attente   -> "En attente";
            case Valide_niv1  -> "Validé Niv.1";
            case Valide_niv2  -> "Validé Niv.2";
            case Valide_agent -> "Validé Agent";
            case Annule       -> "Annulé";
        };
    }

    private String nvl(String s) { return s != null ? s : "—"; }

    // ══════════════════════════════════════════════════════════════
    //  EN-TÊTE / PIED DE PAGE
    // ══════════════════════════════════════════════════════════════

    private static class HeaderFooterEvent extends PdfPageEventHelper {
        private final BonSortie bon;
        HeaderFooterEvent(BonSortie bon) { this.bon = bon; }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb  = writer.getDirectContent();
            float pageW        = document.getPageSize().getWidth();
            float bottom       = document.bottom() - 15;

            cb.setColorStroke(C_GRAY_200);
            cb.setLineWidth(0.5f);
            cb.moveTo(document.left(), bottom);
            cb.lineTo(document.right(), bottom);
            cb.stroke();

            Font f = FontFactory.getFont(FontFactory.HELVETICA, 6.5f, C_GRAY_500);
            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase("ParcFlow — Document confidentiel", f),
                    document.left(), bottom - 8, 0);
            ColumnText.showTextAligned(cb, Element.ALIGN_CENTER,
                    new Phrase(bon.getNumeroBon(), f),
                    pageW / 2, bottom - 8, 0);
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase("Page " + writer.getPageNumber(), f),
                    document.right(), bottom - 8, 0);
        }
    }
}