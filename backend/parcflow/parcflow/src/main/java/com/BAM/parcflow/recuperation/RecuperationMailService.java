package com.BAM.parcflow.recuperation;

import com.BAM.parcflow.materiel.Materiel;
import com.BAM.parcflow.utilisateur.Utilisateur;
import com.BAM.parcflow.utilisateur.UtilisateurRepository;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RecuperationMailService {

    private final JavaMailSender        mailSender;
    private final UtilisateurRepository utilisateurRepo;

    public RecuperationMailService(JavaMailSender mailSender,
                                   UtilisateurRepository utilisateurRepo) {
        this.mailSender      = mailSender;
        this.utilisateurRepo = utilisateurRepo;
    }

    // ══════════════════════════════════════════════════════════════
    //  CRÉATION → correspondants sites sources uniquement
    // ══════════════════════════════════════════════════════════════

    @Async
    public void envoyerNotificationsCreation(Recuperation r) {
        Map<Integer, List<LigneRecuperation>> lignesParSite = grouperParSiteSource(r);

        for (Map.Entry<Integer, List<LigneRecuperation>> entry : lignesParSite.entrySet()) {
            List<Utilisateur> correspondants =
                    utilisateurRepo.findCorrespondantsBySiteId(entry.getKey());
            for (Utilisateur c : correspondants) {
                if (c.getEmail() != null)
                    envoyerEmailCreation(
                            c.getEmail(),
                            c.getPrenom() + " " + c.getNom(),
                            r, entry.getValue());
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  RELANCE → correspondants sites sources uniquement
    // ══════════════════════════════════════════════════════════════

    @Async
    public void envoyerNotificationsRelance(Recuperation r) {
        Map<Integer, List<LigneRecuperation>> lignesParSite = grouperParSiteSource(r);

        for (Map.Entry<Integer, List<LigneRecuperation>> entry : lignesParSite.entrySet()) {
            List<Utilisateur> correspondants =
                    utilisateurRepo.findCorrespondantsBySiteId(entry.getKey());
            for (Utilisateur c : correspondants) {
                if (c.getEmail() != null)
                    envoyerEmailRelance(
                            c.getEmail(),
                            c.getPrenom() + " " + c.getNom(),
                            r, entry.getValue());
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  EN COURS — pas de mail (aligné sur CommandeMailService)
    // ══════════════════════════════════════════════════════════════

    public void envoyerNotificationEnCours(Recuperation r) {
        // Aucune notification mail pour cette transition
    }

    // ══════════════════════════════════════════════════════════════
    //  À EXPÉDIER — pas de mail
    // ══════════════════════════════════════════════════════════════

    public void envoyerNotificationAExpedier(Recuperation r) {
        // Aucune notification mail pour cette transition
    }

    // ══════════════════════════════════════════════════════════════
    //  RÉCEPTION — pas de mail
    // ══════════════════════════════════════════════════════════════

    public void envoyerNotificationsReception(Recuperation r,
                                              Map<Integer, List<String>> serielIdsParLigne) {
        // Aucune notification mail pour cette transition
    }

    // ══════════════════════════════════════════════════════════════
    //  ANNULATION → correspondants sites sources uniquement
    // ══════════════════════════════════════════════════════════════

    @Async
    public void envoyerNotificationsAnnulation(Recuperation r, String motif,
                                               Map<Integer, List<String>> serielIdsParLigne) {
        Map<Integer, List<LigneRecuperation>> lignesParSite = grouperParSiteSource(r);

        for (Map.Entry<Integer, List<LigneRecuperation>> entry : lignesParSite.entrySet()) {
            List<Utilisateur> correspondants =
                    utilisateurRepo.findCorrespondantsBySiteId(entry.getKey());
            for (Utilisateur c : correspondants) {
                if (c.getEmail() != null)
                    envoyerEmailAnnulation(
                            c.getEmail(),
                            c.getPrenom() + " " + c.getNom(),
                            r, entry.getValue(), motif, serielIdsParLigne);
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  ENVOIS INDIVIDUELS
    // ══════════════════════════════════════════════════════════════

    private void envoyerEmailCreation(String destinataire, String nomDestinataire,
                                      Recuperation r, List<LigneRecuperation> lignes) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom("whitemarwantabrnoust@gmail.com", "ParcFlow - Récupérations");
            helper.setTo(destinataire);
            helper.setSubject("Nouvelle récupération : " + r.getNumeroRecuperation());
            helper.setText(construireCorpsCreation(nomDestinataire, r, lignes), true);
            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec envoi création récup à " + destinataire + " : " + e.getMessage());
        }
    }

    private void envoyerEmailRelance(String destinataire, String nomDestinataire,
                                     Recuperation r, List<LigneRecuperation> lignes) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom("whitemarwantabrnoust@gmail.com", "ParcFlow - Récupérations");
            helper.setTo(destinataire);
            helper.setSubject("⏰ Relance récupération : " + r.getNumeroRecuperation());
            String corps = construireCorpsCreation(nomDestinataire, r, lignes)
                    .replace(
                            "<h2 style='color:#6366f1;margin:0;'>Nouvelle récupération reçue</h2>",
                            "<h2 style='color:#f59e0b;margin:0;'>⏰ Relance — récupération en attente</h2>"
                    )
                    .replace(
                            "Une récupération vous a été adressée. Voici les matériels à préparer :",
                            "Cette récupération <strong style='color:#f59e0b;'>n'a pas encore été traitée</strong>"
                                    + " depuis plus de 48 h. Merci de traiter les lignes ci-dessous en priorité :"
                    );
            helper.setText(corps, true);
            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec envoi relance récup à " + destinataire + " : " + e.getMessage());
        }
    }

    private void envoyerEmailAnnulation(String destinataire, String nomDestinataire,
                                        Recuperation r, List<LigneRecuperation> lignes,
                                        String motif,
                                        Map<Integer, List<String>> serielIdsParLigne) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom("whitemarwantabrnoust@gmail.com", "ParcFlow - Récupérations");
            helper.setTo(destinataire);
            helper.setSubject("⚠ Récupération annulée : " + r.getNumeroRecuperation());
            helper.setText(construireCorpsAnnulation(
                    nomDestinataire, r, lignes, motif, serielIdsParLigne), true);
            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec envoi annulation récup à " + destinataire + " : " + e.getMessage());
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  CORPS HTML — CRÉATION
    // ══════════════════════════════════════════════════════════════

    private String construireCorpsCreation(String nomDestinataire, Recuperation r,
                                           List<LigneRecuperation> lignes) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='font-family:Arial,sans-serif;max-width:620px;margin:auto;'>");

        // Header
        sb.append("<div style='background:#1a1d2e;padding:24px;border-radius:8px 8px 0 0;")
                .append("border-top:3px solid #6366f1;'>")
                .append("<h2 style='color:#6366f1;margin:0;'>Nouvelle récupération reçue</h2>")
                .append("<p style='color:#9ea5c0;margin:4px 0 0;'>")
                .append(r.getNumeroRecuperation()).append("</p>")
                .append("</div>");

        // Corps
        sb.append("<div style='background:#13151f;padding:24px;border-radius:0 0 8px 8px;'>");
        sb.append("<p style='color:#f0f1f8;'>Bonjour <strong>").append(nomDestinataire)
                .append("</strong>,</p>");
        sb.append("<p style='color:#9ea5c0;'>")
                .append("Une récupération vous a été adressée. Voici les matériels à préparer :")
                .append("</p>");

        // Infos récupération
        sb.append("<table style='width:100%;border-collapse:collapse;margin:16px 0;'>");
        sb.append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Date</td>")
                .append("<td style='color:#f0f1f8;font-weight:600;'>")
                .append(r.getDateRecuperation()).append("</td></tr>");
        sb.append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Type</td>")
                .append("<td style='color:#f0f1f8;font-weight:600;'>")
                .append(r.getTypeRecuperation() == TypeRecuperation.DEPLACEMENT
                        ? "Déplacement" : "Retour stock")
                .append("</td></tr>");
        sb.append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Gestionnaire</td>")
                .append("<td style='color:#f0f1f8;font-weight:600;'>")
                .append(r.getGestionnaire().getPrenom()).append(" ")
                .append(r.getGestionnaire().getNom()).append("</td></tr>");
        if (r.getTicket() != null) {
            sb.append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Ticket interne</td>")
                    .append("<td style='color:#f0f1f8;font-weight:600;'>")
                    .append(r.getTicket().getNumeroTicket()).append("</td></tr>");
        } else if (r.getNumeroTicketExterne() != null) {
            sb.append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Ticket SMAX</td>")
                    .append("<td style='color:#f0f1f8;font-weight:600;'>")
                    .append(r.getNumeroTicketExterne()).append("</td></tr>");
        }
        if (r.getSiteDestination() != null) {
            sb.append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Site destination</td>")
                    .append("<td style='color:#f0f1f8;font-weight:600;'>")
                    .append(r.getSiteDestination().getNom()).append("</td></tr>");
        }
        sb.append("</table>");

        // Tableau des lignes
        sb.append("<h3 style='color:#6366f1;margin:20px 0 10px;'>")
                .append("Matériels à préparer (").append(lignes.size()).append(")</h3>")
                .append("<table style='width:100%;border-collapse:collapse;'>")
                .append("<thead><tr style='background:#1a1d2e;'>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>Modèle</th>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>Type</th>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>N° de série</th>")
                .append("</tr></thead><tbody>");

        for (LigneRecuperation ligne : lignes) {
            Materiel mat = ligne.getMateriel();
            sb.append("<tr style='border-bottom:1px solid #1a1d2e;'>")
                    .append("<td style='color:#f0f1f8;padding:10px;'>")
                    .append(mat != null && mat.getModele() != null ? mat.getModele().getNom() : "-")
                    .append("</td>")
                    .append("<td style='color:#9ea5c0;padding:10px;'>")
                    .append(mat != null && mat.getModele() != null && mat.getModele().getType() != null
                            ? mat.getModele().getType().getNom() : "-")
                    .append("</td>")
                    .append("<td style='padding:10px;'>")
                    .append("<span style='background:#1e1b4b;color:#818cf8;font-family:monospace;")
                    .append("font-size:12px;padding:2px 8px;border-radius:4px;border:1px solid #3730a3;'>")
                    .append(mat != null && mat.getSerielId() != null ? mat.getSerielId() : "-")
                    .append("</span></td></tr>");
        }

        sb.append("</tbody></table>");
        sb.append("<p style='color:#9ea5c0;margin-top:20px;font-size:13px;'>")
                .append("Merci de préparer ces matériels dès que possible.</p>");
        sb.append("</div></div>");
        return sb.toString();
    }

    // ══════════════════════════════════════════════════════════════
    //  CORPS HTML — ANNULATION
    // ══════════════════════════════════════════════════════════════

    private String construireCorpsAnnulation(String nomDestinataire, Recuperation r,
                                             List<LigneRecuperation> lignes, String motif,
                                             Map<Integer, List<String>> serielIdsParLigne) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='font-family:Arial,sans-serif;max-width:620px;margin:auto;'>");

        // Header
        sb.append("<div style='background:#2d1a1a;padding:24px;border-radius:8px 8px 0 0;")
                .append("border-top:3px solid #ef4444;'>")
                .append("<h2 style='color:#ef4444;margin:0;'>⚠ Récupération annulée</h2>")
                .append("<p style='color:#9ea5c0;margin:4px 0 0;'>")
                .append(r.getNumeroRecuperation()).append("</p>")
                .append("</div>");

        // Corps
        sb.append("<div style='background:#13151f;padding:24px;border-radius:0 0 8px 8px;'>");
        sb.append("<p style='color:#f0f1f8;'>Bonjour <strong>").append(nomDestinataire)
                .append("</strong>,</p>")
                .append("<p style='color:#9ea5c0;'>La récupération ci-dessous a été ")
                .append("<strong style='color:#ef4444;'>annulée</strong>. ")
                .append("Les matériels restent sur leur site actuel.</p>");

        // Motif
        if (motif != null && !motif.isBlank())
            sb.append("<div style='background:#2d1a1a;border-left:4px solid #ef4444;")
                    .append("padding:12px 16px;margin:16px 0;border-radius:0 6px 6px 0;'>")
                    .append("<p style='color:#9ea5c0;margin:0 0 4px;font-size:12px;")
                    .append("text-transform:uppercase;'>Motif d'annulation</p>")
                    .append("<p style='color:#f87171;margin:0;font-weight:600;'>")
                    .append(motif).append("</p></div>");

        // Infos
        sb.append("<table style='width:100%;border-collapse:collapse;margin:16px 0;'>")
                .append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Date</td>")
                .append("<td style='color:#f0f1f8;font-weight:600;'>")
                .append(r.getDateRecuperation()).append("</td></tr>")
                .append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Gestionnaire</td>")
                .append("<td style='color:#f0f1f8;font-weight:600;'>")
                .append(r.getGestionnaire().getPrenom()).append(" ")
                .append(r.getGestionnaire().getNom()).append("</td></tr>")
                .append("</table>");

        // Tableau lignes annulées
        sb.append("<h3 style='color:#ef4444;margin:20px 0 10px;'>")
                .append("Lignes annulées (").append(lignes.size()).append(")</h3>")
                .append("<table style='width:100%;border-collapse:collapse;'>")
                .append("<thead><tr style='background:#2d1a1a;'>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>Modèle</th>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>Type</th>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>Site source</th>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>N° de série</th>")
                .append("</tr></thead><tbody>");

        for (LigneRecuperation ligne : lignes) {
            Materiel mat = ligne.getMateriel();
            List<String> sids = serielIdsParLigne != null
                    ? serielIdsParLigne.getOrDefault(ligne.getId(), List.of()) : List.of();
            String seriel = !sids.isEmpty() ? sids.get(0)
                    : (mat != null && mat.getSerielId() != null ? mat.getSerielId() : "-");

            sb.append("<tr style='border-bottom:1px solid #2d1a1a;'>")
                    .append("<td style='color:#9ca3af;padding:10px;text-decoration:line-through;'>")
                    .append(mat != null && mat.getModele() != null ? mat.getModele().getNom() : "-")
                    .append("</td>")
                    .append("<td style='color:#6b7280;padding:10px;'>")
                    .append(mat != null && mat.getModele() != null && mat.getModele().getType() != null
                            ? mat.getModele().getType().getNom() : "-")
                    .append("</td>")
                    .append("<td style='color:#6b7280;padding:10px;'>")
                    .append(mat != null && mat.getSite() != null ? mat.getSite().getNom() : "-")
                    .append("</td>")
                    .append("<td style='padding:10px;'>")
                    .append("<span style='background:#2d1a1a;color:#f87171;font-family:monospace;")
                    .append("font-size:12px;padding:2px 8px;border-radius:4px;")
                    .append("border:1px solid #7f1d1d;text-decoration:line-through;'>")
                    .append(seriel).append("</span></td></tr>");
        }

        sb.append("</tbody></table>")
                .append("<p style='color:#6b7280;margin-top:24px;font-size:12px;")
                .append("border-top:1px solid #1a1d2e;padding-top:16px;'>")
                .append("Si vous avez déjà commencé la préparation, remettez les matériels ")
                .append("en stock et contactez le gestionnaire pour toute question.")
                .append("</p></div></div>");
        return sb.toString();
    }

    // ══════════════════════════════════════════════════════════════
    //  HELPER — grouper les lignes par site source
    // ══════════════════════════════════════════════════════════════

    private Map<Integer, List<LigneRecuperation>> grouperParSiteSource(Recuperation r) {
        if (r.getLignes() == null) return Map.of();
        return r.getLignes().stream()
                .filter(l -> l.getMateriel() != null && l.getMateriel().getSite() != null)
                .collect(Collectors.groupingBy(l -> l.getMateriel().getSite().getId()));
    }
}