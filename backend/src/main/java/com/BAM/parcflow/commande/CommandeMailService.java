package com.BAM.parcflow.commande;

import com.BAM.parcflow.materiel.Materiel;
import com.BAM.parcflow.materiel.MaterielRepository;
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
public class CommandeMailService {

    private final JavaMailSender         mailSender;
    private final UtilisateurRepository  utilisateurRepo;
    private final MaterielRepository     materielRepo;

    public CommandeMailService(JavaMailSender mailSender,
                               UtilisateurRepository utilisateurRepo,
                               MaterielRepository materielRepo) {
        this.mailSender     = mailSender;
        this.utilisateurRepo = utilisateurRepo;
        this.materielRepo   = materielRepo;
    }

    // ══════════════════════════════════════════════════════════════
    //  NOTIFICATION CRÉATION
    //  Envoyée à chaque correspondant/prestataire concerné par la
    //  commande, avec les lignes qui les concernent et les serielIds
    //  des instances déjà réservées (si précisées par le gestionnaire).
    // ══════════════════════════════════════════════════════════════

    
    public void envoyerNotificationsCreation(Commande commande) {
        
        // ── 1. Grouper les lignes par SITE ────────────────────────
        Map<Integer, List<LigneCommande>> lignesParSite = commande.getLignes().stream()
                .filter(l -> l.getSite() != null)
                .collect(Collectors.groupingBy(l -> l.getSite().getId()));

        // ── 2. Grouper les lignes par FOURNISSEUR ─────────────────
        Map<Integer, List<LigneCommande>> lignesParFournisseur = commande.getLignes().stream()
                .filter(l -> l.getFournisseur() != null)
                .collect(Collectors.groupingBy(l -> l.getFournisseur().getId()));

        // ── 3. Envoyer à chaque correspondant de site concerné ────
        for (Map.Entry<Integer, List<LigneCommande>> entry : lignesParSite.entrySet()) {
            Integer siteId = entry.getKey();
            List<LigneCommande> lignes = entry.getValue();

            List<Utilisateur> correspondants = utilisateurRepo.findCorrespondantsBySiteId(siteId);
            for (Utilisateur correspondant : correspondants) {
                if (correspondant.getEmail() != null) {
                    envoyerEmailCreation(
                            correspondant.getEmail(),
                            correspondant.getPrenom() + " " + correspondant.getNom(),
                            commande,
                            lignes,
                            "site"
                    );
                }
            }
        }

        // ── 4. Envoyer à chaque correspondant fournisseur concerné ─
        for (Map.Entry<Integer, List<LigneCommande>> entry : lignesParFournisseur.entrySet()) {
            Integer fournisseurId = entry.getKey();
            List<LigneCommande> lignes = entry.getValue();

            List<Utilisateur> correspondants = utilisateurRepo.findPrestatairesByFournisseurId(fournisseurId);
            for (Utilisateur correspondant : correspondants) {
                if (correspondant.getEmail() != null) {
                    envoyerEmailCreation(
                            correspondant.getEmail(),
                            correspondant.getPrenom() + " " + correspondant.getNom(),
                            commande,
                            lignes,
                            "fournisseur"
                    );
                }
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  NOTIFICATION ANNULATION
    //  Envoyée à tous les correspondants/prestataires concernés par
    //  la commande annulée pour qu'ils n'expédient rien.
    // ══════════════════════════════════════════════════════════════

    @Async
    public void envoyerNotificationsAnnulation(Commande commande, String motif,
                                               Map<Integer, List<String>> serielIdsParLigne) {

        Map<Integer, List<LigneCommande>> lignesParSite = commande.getLignes().stream()
                .filter(l -> l.getSite() != null)
                .collect(Collectors.groupingBy(l -> l.getSite().getId()));

        Map<Integer, List<LigneCommande>> lignesParFournisseur = commande.getLignes().stream()
                .filter(l -> l.getFournisseur() != null)
                .collect(Collectors.groupingBy(l -> l.getFournisseur().getId()));

        for (Map.Entry<Integer, List<LigneCommande>> entry : lignesParSite.entrySet()) {
            List<Utilisateur> correspondants =
                    utilisateurRepo.findCorrespondantsBySiteId(entry.getKey());
            for (Utilisateur c : correspondants) {
                if (c.getEmail() != null)
                    envoyerEmailAnnulation(c.getEmail(),
                            c.getPrenom() + " " + c.getNom(),
                            commande, entry.getValue(), motif, serielIdsParLigne);
            }
        }

        for (Map.Entry<Integer, List<LigneCommande>> entry : lignesParFournisseur.entrySet()) {
            List<Utilisateur> prestataires =
                    utilisateurRepo.findPrestatairesByFournisseurId(entry.getKey());
            for (Utilisateur p : prestataires) {
                if (p.getEmail() != null)
                    envoyerEmailAnnulation(p.getEmail(),
                            p.getPrenom() + " " + p.getNom(),
                            commande, entry.getValue(), motif, serielIdsParLigne);
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  ENVOI EMAIL CRÉATION
    // ══════════════════════════════════════════════════════════════

    private void envoyerEmailCreation(String destinataire, String nomDestinataire,
                                      Commande commande, List<LigneCommande> lignes,
                                      String type) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("whitemarwantabrnoust@gmail.com", "ParcFlow - Gestion des commandes");
            helper.setTo(destinataire);
            helper.setSubject("Nouvelle commande : " + commande.getNumeroCommande());
            helper.setText(construireCorpsCreation(nomDestinataire, commande, lignes, type), true);

            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec envoi création à " + destinataire + " : " + e.getMessage());
        }
    }

    // ══════════════════════════════════════════════════════════════
//  NOTIFICATION RELANCE (commande non livrée après 2 jours)
//  Même structure que la création, sujet et header différents.
// ══════════════════════════════════════════════════════════════

    @Async
    public void envoyerNotificationsRelance(Commande commande) {

        Map<Integer, List<LigneCommande>> lignesParSite = commande.getLignes().stream()
                .filter(l -> l.getSite() != null)
                .collect(Collectors.groupingBy(l -> l.getSite().getId()));

        Map<Integer, List<LigneCommande>> lignesParFournisseur = commande.getLignes().stream()
                .filter(l -> l.getFournisseur() != null)
                .collect(Collectors.groupingBy(l -> l.getFournisseur().getId()));

        for (Map.Entry<Integer, List<LigneCommande>> entry : lignesParSite.entrySet()) {
            List<Utilisateur> correspondants =
                    utilisateurRepo.findCorrespondantsBySiteId(entry.getKey());
            for (Utilisateur correspondant : correspondants) {
                if (correspondant.getEmail() != null) {
                    envoyerEmailRelance(
                            correspondant.getEmail(),
                            correspondant.getPrenom() + " " + correspondant.getNom(),
                            commande,
                            entry.getValue(),
                            "site"
                    );
                }
            }
        }

        for (Map.Entry<Integer, List<LigneCommande>> entry : lignesParFournisseur.entrySet()) {
            List<Utilisateur> prestataires =
                    utilisateurRepo.findPrestatairesByFournisseurId(entry.getKey());
            for (Utilisateur correspondant : prestataires) {
                if (correspondant.getEmail() != null) {
                    envoyerEmailRelance(
                            correspondant.getEmail(),
                            correspondant.getPrenom() + " " + correspondant.getNom(),
                            commande,
                            entry.getValue(),
                            "fournisseur"
                    );
                }
            }
        }
    }

    private void envoyerEmailRelance(String destinataire, String nomDestinataire,
                                     Commande commande, List<LigneCommande> lignes,
                                     String type) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("whitemarwantabrnoust@gmail.com", "ParcFlow - Gestion des commandes");
            helper.setTo(destinataire);
            helper.setSubject("⏰ Relance commande : " + commande.getNumeroCommande());
            helper.setText(construireCorpsRelance(nomDestinataire, commande, lignes, type), true);

            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec envoi relance à " + destinataire + " : " + e.getMessage());
        }
    }

    private String construireCorpsRelance(String nomDestinataire, Commande commande,
                                          List<LigneCommande> lignes, String type) {
        // Réutilise construireCorpsCreation mais remplace le header
        String corpsCreation = construireCorpsCreation(nomDestinataire, commande, lignes, type);

        // Remplace uniquement le titre et le sous-titre du header
        return corpsCreation
                .replace(
                        "<h2 style='color: #2dd4bf; margin: 0;'>Nouvelle commande reçue</h2>",
                        "<h2 style='color: #f59e0b; margin: 0;'>⏰ Relance — commande non livrée</h2>"
                )
                .replace(
                        "<p style='color: #9ea5c0;'>" +
                                "Une nouvelle commande vous a été adressée. " +
                                "Voici les lignes qui vous concernent :</p>",
                        "<p style='color: #9ea5c0;'>Cette commande <strong style='color:#f59e0b;'>" +
                                "n'a pas encore été livrée</strong> depuis plus de 2 jours. " +
                                "Merci de traiter les lignes ci-dessous en priorité :</p>"
                );
    }

    // ══════════════════════════════════════════════════════════════
    //  ENVOI EMAIL ANNULATION
    // ══════════════════════════════════════════════════════════════

    private void envoyerEmailAnnulation(String destinataire, String nomDestinataire,
                                        Commande commande, List<LigneCommande> lignes,
                                        String motif,
                                        Map<Integer, List<String>> serielIdsParLigne) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom("whitemarwantabrnoust@gmail.com", "ParcFlow - Gestion des commandes");
            helper.setTo(destinataire);
            helper.setSubject("⚠ Commande annulée : " + commande.getNumeroCommande());
            helper.setText(construireCorpsAnnulation(
                    nomDestinataire, commande, lignes, motif, serielIdsParLigne), true);
            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec annulation à " + destinataire + " : " + e.getMessage());
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  CORPS EMAIL CRÉATION
    //  Inclut les serielIds des instances réservées pour chaque ligne
    //  si le gestionnaire les a précisées.
    // ══════════════════════════════════════════════════════════════

    private String construireCorpsCreation(String nomDestinataire, Commande commande,
                                           List<LigneCommande> lignes, String type) {
        StringBuilder sb = new StringBuilder();

        sb.append("<div style='font-family: Arial, sans-serif; max-width: 620px; margin: auto;'>");

        // Header
        sb.append("<div style='background: #1a1d2e; padding: 24px; border-radius: 8px 8px 0 0;'>");
        sb.append("<h2 style='color: #2dd4bf; margin: 0;'>Nouvelle commande reçue</h2>");
        sb.append("<p style='color: #9ea5c0; margin: 4px 0 0;'>")
                .append(commande.getNumeroCommande()).append("</p>");
        sb.append("</div>");

        // Corps
        sb.append("<div style='background: #13151f; padding: 24px; border-radius: 0 0 8px 8px;'>");

        sb.append("<p style='color: #f0f1f8;'>Bonjour <strong>").append(nomDestinataire)
                .append("</strong>,</p>");
        sb.append("<p style='color: #9ea5c0;'>")
                .append("Une nouvelle commande vous a été adressée. ")
                .append("Voici les lignes qui vous concernent :</p>");

        // Infos commande
        sb.append("<table style='width:100%; border-collapse:collapse; margin: 16px 0;'>");
        sb.append("<tr><td style='color:#9ea5c0; padding:6px 0;'>Date de commande</td>")
                .append("<td style='color:#f0f1f8; font-weight:600;'>")
                .append(commande.getDateCommande()).append("</td></tr>");
        sb.append("<tr><td style='color:#9ea5c0; padding:6px 0;'>Gestionnaire</td>")
                .append("<td style='color:#f0f1f8; font-weight:600;'>")
                .append(commande.getGestionnaire().getPrenom()).append(" ")
                .append(commande.getGestionnaire().getNom()).append("</td></tr>");
        if (commande.getSiteDestination() != null) {
            sb.append("<tr><td style='color:#9ea5c0; padding:6px 0;'>Site destination</td>")
                    .append("<td style='color:#f0f1f8; font-weight:600;'>")
                    .append(commande.getSiteDestination().getNom()).append("</td></tr>");
        }
        sb.append("</table>");

        // Lignes concernées
        sb.append("<h3 style='color:#2dd4bf; margin: 20px 0 10px;'>")
                .append("Vos lignes à préparer (").append(lignes.size()).append(")</h3>");

        sb.append("<table style='width:100%; border-collapse:collapse;'>");
        sb.append("<thead><tr style='background:#1a1d2e;'>")
                .append("<th style='color:#9ea5c0; padding:10px; text-align:left;'>Modèle</th>")
                .append("<th style='color:#9ea5c0; padding:10px; text-align:left;'>Type</th>")
                .append("<th style='color:#9ea5c0; padding:10px; text-align:center;'>Quantité</th>")
                .append("<th style='color:#9ea5c0; padding:10px; text-align:left;'>N° de série réservés</th>")
                .append("</tr></thead><tbody>");

        for (LigneCommande ligne : lignes) {
            // Récupérer les instances EN_RESERVE liées à cette ligne
            List<String> serielIds = materielRepo.findByLigneCommande(ligne)
                    .stream()
                    .map(Materiel::getSerielId)
                    .filter(s -> s != null && !s.isBlank())
                    .collect(Collectors.toList());

            sb.append("<tr style='border-bottom: 1px solid #1a1d2e;'>")
                    .append("<td style='color:#f0f1f8; padding:10px;'>")
                    .append(ligne.getModele() != null ? ligne.getModele().getNom() : "-")
                    .append("</td>")
                    .append("<td style='color:#9ea5c0; padding:10px;'>")
                    .append(ligne.getModele() != null && ligne.getModele().getType() != null
                            ? ligne.getModele().getType().getNom() : "-")
                    .append("</td>")
                    .append("<td style='color:#2dd4bf; font-weight:700; padding:10px; text-align:center;'>")
                    .append(ligne.getQte())
                    .append("</td>")
                    .append("<td style='padding:10px;'>");

            // Affichage des serielIds s'il y en a
            if (!serielIds.isEmpty()) {
                sb.append("<div style='display:flex; flex-wrap:wrap; gap:6px;'>");
                for (String sid : serielIds) {
                    sb.append("<span style='background:#1e3a5f; color:#60c8ff; ")
                            .append("font-family:monospace; font-size:12px; ")
                            .append("padding:2px 8px; border-radius:4px; border:1px solid #2d5a8e;'>")
                            .append(sid)
                            .append("</span>");
                }
                sb.append("</div>");
            } else {
                // Pas d'instances précisées → le correspondant prépare librement
                sb.append("<span style='color:#6b7280; font-style:italic; font-size:13px;'>")
                        .append("Non précisés — à votre choix")
                        .append("</span>");
            }

            sb.append("</td></tr>");
        }

        sb.append("</tbody></table>");

        // Note de bas de page selon le cas
        boolean toutesPrecisees = lignes.stream().allMatch(l ->
                !materielRepo.findByLigneCommande(l).isEmpty());

        if (toutesPrecisees) {
            sb.append("<div style='background:#1e3a5f; border-left:4px solid #2dd4bf; ")
                    .append("padding:12px 16px; margin-top:20px; border-radius:0 6px 6px 0;'>")
                    .append("<p style='color:#f0f1f8; margin:0; font-size:13px;'>")
                    .append("⚡ Les numéros de série ci-dessus ont été spécifiquement choisis ")
                    .append("par le gestionnaire. Veuillez expédier <strong>exactement</strong> ")
                    .append("ces unités.")
                    .append("</p></div>");
        } else {
            sb.append("<p style='color:#9ea5c0; margin-top:20px; font-size:13px;'>")
                    .append("Merci de préparer et expédier les matériels dès que possible.")
                    .append("</p>");
        }

        sb.append("</div></div>");
        return sb.toString();
    }

    // ══════════════════════════════════════════════════════════════
    //  CORPS EMAIL ANNULATION
    // ══════════════════════════════════════════════════════════════

    private String construireCorpsAnnulation(String nomDestinataire, Commande commande,
                                             List<LigneCommande> lignes, String motif,
                                             Map<Integer, List<String>> serielIdsParLigne) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='font-family:Arial,sans-serif;max-width:620px;margin:auto;'>");

        // Header
        sb.append("<div style='background:#2d1a1a;padding:24px;border-radius:8px 8px 0 0;")
                .append("border-top:3px solid #ef4444;'>")
                .append("<h2 style='color:#ef4444;margin:0;'>⚠ Commande annulée</h2>")
                .append("<p style='color:#9ea5c0;margin:4px 0 0;'>")
                .append(commande.getNumeroCommande()).append("</p>")
                .append("</div>");

        // Corps
        sb.append("<div style='background:#13151f;padding:24px;border-radius:0 0 8px 8px;'>");

        sb.append("<p style='color:#f0f1f8;'>Bonjour <strong>").append(nomDestinataire)
                .append("</strong>,</p>")
                .append("<p style='color:#9ea5c0;'>La commande ci-dessous a été ")
                .append("<strong style='color:#ef4444;'>annulée</strong>. ")
                .append("Veuillez <strong>ne pas expédier</strong> les matériels ")
                .append("et annuler toute préparation en cours.</p>");

        // Motif
        if (motif != null && !motif.isBlank()) {
            sb.append("<div style='background:#2d1a1a;border-left:4px solid #ef4444;")
                    .append("padding:12px 16px;margin:16px 0;border-radius:0 6px 6px 0;'>")
                    .append("<p style='color:#9ea5c0;margin:0 0 4px;font-size:12px;")
                    .append("text-transform:uppercase;'>Motif d'annulation</p>")
                    .append("<p style='color:#f87171;margin:0;font-weight:600;'>")
                    .append(motif).append("</p></div>");
        }

        // Infos commande
        sb.append("<table style='width:100%;border-collapse:collapse;margin:16px 0;'>")
                .append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Date de commande</td>")
                .append("<td style='color:#f0f1f8;font-weight:600;'>")
                .append(commande.getDateCommande()).append("</td></tr>")
                .append("<tr><td style='color:#9ea5c0;padding:6px 0;'>Gestionnaire</td>")
                .append("<td style='color:#f0f1f8;font-weight:600;'>")
                .append(commande.getGestionnaire().getPrenom()).append(" ")
                .append(commande.getGestionnaire().getNom()).append("</td></tr>")
                .append("</table>");

        // Lignes annulées
        sb.append("<h3 style='color:#ef4444;margin:20px 0 10px;'>")
                .append("Lignes annulées (").append(lignes.size()).append(")</h3>")
                .append("<table style='width:100%;border-collapse:collapse;'>")
                .append("<thead><tr style='background:#2d1a1a;'>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>Modèle</th>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>Type</th>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:center;'>Qté</th>")
                .append("<th style='color:#9ea5c0;padding:10px;text-align:left;'>N° série réservés</th>")
                .append("</tr></thead><tbody>");

        for (LigneCommande ligne : lignes) {
            List<String> serielIds = serielIdsParLigne.getOrDefault(ligne.getId(), List.of());

            sb.append("<tr style='border-bottom:1px solid #2d1a1a;'>")
                    .append("<td style='color:#9ca3af;padding:10px;text-decoration:line-through;'>")
                    .append(ligne.getModele() != null ? ligne.getModele().getNom() : "-")
                    .append("</td>")
                    .append("<td style='color:#6b7280;padding:10px;'>")
                    .append(ligne.getModele() != null && ligne.getModele().getType() != null
                            ? ligne.getModele().getType().getNom() : "-")
                    .append("</td>")
                    .append("<td style='color:#9ca3af;padding:10px;text-align:center;'>")
                    .append(ligne.getQte()).append("</td>")
                    .append("<td style='padding:10px;'>");

            if (!serielIds.isEmpty()) {
                // Afficher les serielIds qui étaient réservés — le correspondant
                // sait exactement quelles unités NE PAS expédier
                sb.append("<div style='display:flex;flex-wrap:wrap;gap:6px;'>");
                for (String sid : serielIds) {
                    sb.append("<span style='background:#2d1a1a;color:#f87171;")
                            .append("font-family:monospace;font-size:12px;")
                            .append("padding:2px 8px;border-radius:4px;")
                            .append("border:1px solid #7f1d1d;text-decoration:line-through;'>")
                            .append(sid).append("</span>");
                }
                sb.append("</div>");
            } else {
                sb.append("<span style='color:#6b7280;font-style:italic;font-size:13px;'>")
                        .append("Aucune instance précisée")
                        .append("</span>");
            }

            sb.append("</td></tr>");
        }

        sb.append("</tbody></table>")
                .append("<p style='color:#6b7280;margin-top:24px;font-size:12px;")
                .append("border-top:1px solid #1a1d2e;padding-top:16px;'>")
                .append("Si vous avez déjà commencé la préparation, remettez les matériels ")
                .append("en stock et contactez le gestionnaire pour toute question.")
                .append("</p>")
                .append("</div></div>");

        return sb.toString();
    }
}