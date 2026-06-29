package com.BAM.parcflow.bonsortie;

import com.BAM.parcflow.utilisateur.Utilisateur;
import jakarta.mail.util.ByteArrayDataSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class BonSortieMailService {

    private final JavaMailSender      mailSender;
    private final BonSortiePdfService pdfService;

    // ── Adresse expéditeur ────────────────────────────────────────
    private static final String FROM_ADDRESS = "whitemarwantabrnoust@gmail.com";
    private static final String FROM_NAME    = "ParcFlow - Bons de sortie";

    public BonSortieMailService(JavaMailSender mailSender,
                                BonSortiePdfService pdfService) {
        this.mailSender = mailSender;
        this.pdfService  = pdfService;
    }

    // ─────────────────────────────────────────────────────────────
    //  Mail à l'agent sécurité du site SOURCE
    //  Contient le PDF du bon de sortie en pièce jointe
    // ─────────────────────────────────────────────────────────────
    public void envoyerBonSortieAgentSource(Utilisateur agent,
                                            BonSortie bon) {
        try {
            byte[] pdfBytes = pdfService.genererPdf(bon);

            var message = mailSender.createMimeMessage();
            var helper  = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(FROM_ADDRESS, FROM_NAME);
            helper.setTo(agent.getEmail());
            helper.setSubject("Bon de sortie " + bon.getNumeroBon()
                    + " — validation requise (site source)");

            helper.setText("""
                <html><body style='font-family:sans-serif;color:#333'>
                  <h2 style='color:#1a56db'>Bon de sortie à valider</h2>
                  <p>Bonjour <strong>%s %s</strong>,</p>
                  <p>Le bon de sortie <strong>%s</strong> a été approuvé et nécessite votre validation
                  en tant qu'agent sécurité du site source.</p>
                  <p>Veuillez trouver ci-joint le bon de sortie en format PDF.</p>
                  <p>Connectez-vous à l'application pour valider ce bon de sortie.</p>
                </body></html>
                """.formatted(
                    agent.getPrenom(), agent.getNom(),
                    bon.getNumeroBon()
            ), true);

            helper.addAttachment(
                    bon.getNumeroBon() + ".pdf",
                    new ByteArrayDataSource(pdfBytes, "application/pdf")
            );

            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec envoi agent source "
                    + agent.getEmail() + " : " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────
    //  Mail à l'agent sécurité du site DESTINATION
    //  Contient le PDF du bon de sortie en pièce jointe
    // ─────────────────────────────────────────────────────────────
    public void envoyerBonSortieAgentDestination(Utilisateur agent, BonSortie bon) {
        try {
            byte[] pdfBytes = pdfService.genererPdf(bon);

            var message = mailSender.createMimeMessage();
            var helper  = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(FROM_ADDRESS, FROM_NAME);
            helper.setTo(agent.getEmail());
            helper.setSubject("Bon de sortie " + bon.getNumeroBon()
                    + " — matériel à recevoir");

            //  Résoudre site destination et référence selon le type
            String siteDestNom;
            String reference;
            if (bon.getCommande() != null) {
                siteDestNom = bon.getCommande().getSiteDestination() != null
                        ? bon.getCommande().getSiteDestination().getNom() : "—";
                reference = "commande " + bon.getCommande().getNumeroCommande();
            } else if (bon.getRecuperation() != null) {
                siteDestNom = bon.getRecuperation().getSiteDestination() != null
                        ? bon.getRecuperation().getSiteDestination().getNom() : "—";
                reference = "récupération " + bon.getRecuperation().getNumeroRecuperation();
            } else {
                siteDestNom = "—";
                reference   = "—";
            }

            helper.setText("""
            <html><body style='font-family:sans-serif;color:#333'>
              <h2 style='color:#0e9f6e'>Bon de sortie du matériel à recevoir</h2>
              <p>Bonjour <strong>%s %s</strong>,</p>
              <p>Le bon de sortie <strong>%s</strong> a été validé.
              Du matériel est en route vers le site <strong>%s</strong>.</p>
              <p>Veuillez trouver ci-joint le bon de sortie en format PDF.</p>
              <p>Vous pouvez suivre l'état de la %s dans l'application.</p>
            </body></html>
            """.formatted(
                    agent.getPrenom(), agent.getNom(),
                    bon.getNumeroBon(),
                    siteDestNom,
                    reference
            ), true);

            helper.addAttachment(
                    bon.getNumeroBon() + ".pdf",
                    new ByteArrayDataSource(pdfBytes, "application/pdf")
            );

            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec envoi agent destination "
                    + agent.getEmail() + " : " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────
    //  Mail d'annulation à un agent sécurité (source ou destination)
    //  Envoyé quand la commande est annulée après validation niv2
    // ─────────────────────────────────────────────────────────────
    public void envoyerAnnulationAgents(Utilisateur agent, BonSortie bon) {
        try {
            var message = mailSender.createMimeMessage();
            var helper  = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(FROM_ADDRESS, FROM_NAME);
            helper.setTo(agent.getEmail());
            helper.setSubject("⚠ Bon de sortie annulé : " + bon.getNumeroBon());

            String numeroCommande = bon.getCommande() != null
                    ? bon.getCommande().getNumeroCommande() : "—";
            String siteDestNom = bon.getCommande() != null
                    && bon.getCommande().getSiteDestination() != null
                    ? bon.getCommande().getSiteDestination().getNom() : "—";

            helper.setText("""
                <html><body style='font-family:sans-serif;color:#333;max-width:620px;margin:auto;'>
                  <div style='background:#2d1a1a;padding:24px;border-radius:8px 8px 0 0;border-top:3px solid #ef4444;'>
                    <h2 style='color:#ef4444;margin:0;'>⚠ Bon de sortie annulé</h2>
                    <p style='color:#9ea5c0;margin:4px 0 0;'>%s</p>
                  </div>
                  <div style='background:#13151f;padding:24px;border-radius:0 0 8px 8px;'>
                    <p style='color:#f0f1f8;'>Bonjour <strong>%s %s</strong>,</p>
                    <p style='color:#9ea5c0;'>
                      Le bon de sortie <strong style='color:#ef4444;'>%s</strong>
                      associé à la commande <strong>%s</strong> a été
                      <strong style='color:#ef4444;'>annulé</strong>.
                    </p>
                    <div style='background:#2d1a1a;border-left:4px solid #ef4444;
                                padding:12px 16px;margin:16px 0;border-radius:0 6px 6px 0;'>
                      <p style='color:#f87171;margin:0;font-weight:600;'>
                        Ne pas autoriser la sortie du matériel prévu pour le site %s.
                      </p>
                    </div>
                    <p style='color:#9ea5c0;'>
                      Si le matériel est déjà en cours de préparation,
                      veuillez le remettre en stock et contacter le gestionnaire
                      responsable de la commande pour toute question.
                    </p>
                    <p style='color:#6b7280;margin-top:24px;font-size:12px;
                              border-top:1px solid #1a1d2e;padding-top:16px;'>
                      Ce message est généré automatiquement par ParcFlow.
                    </p>
                  </div>
                </body></html>
                """.formatted(
                    bon.getNumeroBon(),
                    agent.getPrenom(), agent.getNom(),
                    bon.getNumeroBon(),
                    numeroCommande,
                    siteDestNom
            ), true);

            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("[MAIL] Échec envoi annulation agent "
                    + agent.getEmail() + " : " + e.getMessage());
        }
    }


}