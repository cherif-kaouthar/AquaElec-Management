package view;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import enums.StatutFacture;
import enums.TypeService;
import model.Abonne;
import model.AbonneEntreprise;
import model.AbonneParticulier;
import model.Facture;
import model.Paiement;
import service.Fournisseur;
import util.FormatUtil;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Exporte une facture au format PDF via la bibliothèque OpenPDF.
 * Génère un document vectoriel professionnel (texte sélectionnable, polices Helvetica WinAnsi
 * gérant tous les caractères français et l'unité m³, et logo vectoriel goutte d'eau + éclair).
 */
public final class PdfExportService {

    private PdfExportService() {
    }

    public static Color couleur(String hex) {
        int r = Integer.parseInt(hex.substring(1, 3), 16);
        int g = Integer.parseInt(hex.substring(3, 5), 16);
        int b = Integer.parseInt(hex.substring(5, 7), 16);
        return new Color(r, g, b);
    }

    /**
     * Génère le fichier PDF correspondant à la facture à l'emplacement choisi.
     */
    public static File exporterFacture(Facture facture, File fichier) throws IOException, DocumentException {
        if (facture == null) {
            throw new IllegalArgumentException("Aucune facture à exporter.");
        }
        if (fichier == null) {
            throw new IllegalArgumentException("Veuillez choisir un emplacement pour le fichier PDF.");
        }
        String chemin = fichier.getName().toLowerCase();
        if (!chemin.endsWith(".pdf")) {
            fichier = new File(fichier.getParentFile(), fichier.getName() + ".pdf");
        }
        File dossierParent = fichier.getAbsoluteFile().getParentFile();
        if (dossierParent != null && !dossierParent.exists() && !dossierParent.mkdirs()) {
            throw new IOException("Impossible de créer le dossier de destination : " + dossierParent);
        }

        BaseFont bfRegulier = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        BaseFont bfGras = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);

        Font fSociete = new Font(bfGras, 20, Font.NORMAL, couleur("#167A9B"));
        Font fSlogan = new Font(bfRegulier, 9.5f, Font.NORMAL, couleur("#81919B"));
        Font fPetit = new Font(bfRegulier, 9, Font.NORMAL, couleur("#243746"));
        Font fTitreFacture = new Font(bfGras, 28, Font.NORMAL, couleur("#20A4C7"));
        Font fNumero = new Font(bfGras, 12, Font.NORMAL, couleur("#243746"));
        Font fTitreSection = new Font(bfGras, 11, Font.NORMAL, couleur("#167A9B"));
        Font fLibelle = new Font(bfGras, 9.5f, Font.NORMAL, couleur("#5D6E78"));
        Font fValeur = new Font(bfRegulier, 9.5f, Font.NORMAL, couleur("#243746"));
        Font fEnteteTableau = new Font(bfGras, 9.5f, Font.NORMAL, Color.WHITE);
        Font fTotal = new Font(bfGras, 13, Font.NORMAL, couleur("#167A9B"));
        Font fPied = new Font(bfRegulier, 8.5f, Font.NORMAL, couleur("#81919B"));

        Document document = new Document(PageSize.A4, 40, 40, 38, 38);
        PdfWriter writer = null;
        File fichierFinal = fichier;
        try {
            writer = PdfWriter.getInstance(document, new FileOutputStream(fichierFinal));
            document.addTitle("Facture " + facture.getNumero() + " - AquaElec Management");
            document.addAuthor(Fournisseur.NOM_ENTREPRISE);
            document.addSubject("Facture de " + (facture.getTypeService() == TypeService.EAU ? "eau" : "électricité")
                    + " - " + FormatUtil.formaterPeriode(facture.getPeriode()));
            document.open();

            Abonne abonne = facture.getAbonnement().getAbonne();

            // 1. Logo vectoriel en haut à gauche (coordonnées PDF absolues)
            float origineX = document.left() + 1;
            float origineY = document.top() - 2;
            dessinerLogoPdf(writer.getDirectContent(), origineX, origineY, 54);

            // 2. En-tête texte société + bloc FACTURE
            PdfPTable entete = new PdfPTable(new float[]{63, 37});
            entete.setWidthPercentage(100);
            entete.setSpacingAfter(10);

            PdfPCell cellGauche = new PdfPCell();
            cellGauche.setBorder(Rectangle.NO_BORDER);
            cellGauche.setPaddingLeft(66);
            cellGauche.setVerticalAlignment(Element.ALIGN_TOP);
            cellGauche.addElement(nouveauParagraphe(Fournisseur.NOM_ENTREPRISE, fSociete, 0, 2));
            cellGauche.addElement(nouveauParagraphe(Fournisseur.SLOGAN_ENTREPRISE, fSlogan, 0, 6));
            cellGauche.addElement(nouveauParagraphe(Fournisseur.ADRESSE_ENTREPRISE, fPetit, 0, 2));
            cellGauche.addElement(nouveauParagraphe("Tél : " + Fournisseur.TELEPHONE_ENTREPRISE
                    + "  -  " + Fournisseur.EMAIL_ENTREPRISE, fPetit, 0, 0));
            entete.addCell(cellGauche);

            PdfPCell cellDroite = new PdfPCell();
            cellDroite.setBorder(Rectangle.NO_BORDER);
            cellDroite.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cellDroite.setVerticalAlignment(Element.ALIGN_TOP);
            cellDroite.addElement(nouveauParagraphe("FACTURE", fTitreFacture, 0, 3, Element.ALIGN_RIGHT));
            cellDroite.addElement(nouveauParagraphe("N° " + facture.getNumero(), fNumero, 0, 5, Element.ALIGN_RIGHT));
            cellDroite.addElement(nouveauParagraphe("Date d'émission : "
                    + FormatUtil.formaterDate(facture.getDateEmission()), fPetit, 0, 3, Element.ALIGN_RIGHT));
            cellDroite.addElement(nouveauParagraphe("Période : "
                    + FormatUtil.formaterPeriode(facture.getPeriode()), fPetit, 0, 0, Element.ALIGN_RIGHT));
            entete.addCell(cellDroite);
            document.add(entete);

            // Bandeau aqua
            document.add(bandeau(4f, "#20A4C7", 4, 14));

            // 3. Informations abonné et abonnement
            PdfPTable infos = new PdfPTable(new float[]{50, 50});
            infos.setWidthPercentage(100);
            infos.setSpacingAfter(14);

            PdfPCell boxAbonne = nouvelleBoiteInfo();
            boxAbonne.addElement(nouveauParagraphe("Informations de l'abonné", fTitreSection, 0, 6));
            ajouterLigne(boxAbonne, abonne instanceof AbonneEntreprise ? "Raison sociale" : "Nom",
                    abonne instanceof AbonneEntreprise e ? e.getRaisonSociale() : abonne.getNom(), fLibelle, fValeur);
            if (abonne instanceof AbonneEntreprise e) {
                ajouterLigne(boxAbonne, "Registre de commerce", e.getRegistreCommerce(), fLibelle, fValeur);
            } else if (abonne instanceof AbonneParticulier p) {
                ajouterLigne(boxAbonne, "Prénom", p.getPrenom(), fLibelle, fValeur);
            }
            ajouterLigne(boxAbonne, "Catégorie", abonne.getCategorieAbonne().getLibelle(), fLibelle, fValeur);
            ajouterLigne(boxAbonne, "Adresse", abonne.getAdresse(), fLibelle, fValeur);
            ajouterLigne(boxAbonne, "Téléphone", abonne.getTelephone(), fLibelle, fValeur);
            ajouterLigne(boxAbonne, "Email", abonne.getEmail(), fLibelle, fValeur);
            infos.addCell(boxAbonne);

            PdfPCell boxAbonnement = nouvelleBoiteInfo();
            boxAbonnement.addElement(nouveauParagraphe("Informations de l'abonnement", fTitreSection, 0, 6));
            ajouterLigne(boxAbonnement, "N° d'abonnement", facture.getAbonnement().getNumero(), fLibelle, fValeur);
            ajouterLigne(boxAbonnement, "Type de service", facture.getTypeService().getLibelle(), fLibelle, fValeur);
            ajouterLigne(boxAbonnement, "Tarif appliqué",
                    FormatUtil.formaterTarifAvecUnite(facture.getTarifApplique(), facture.getTypeService()),
                    fLibelle, fValeur);
            ajouterLigne(boxAbonnement, "Période facturée", FormatUtil.formaterPeriode(facture.getPeriode()),
                    fLibelle, fValeur);
            ajouterLigne(boxAbonnement, "Unité de mesure", facture.getUnite(), fLibelle, fValeur);
            ajouterLigne(boxAbonnement, "Statut de l'abonné", abonne.getStatutTexte(), fLibelle, fValeur);
            infos.addCell(boxAbonnement);
            document.add(infos);

            // 4. Tableau de consommation et montant
            PdfPTable lignes = new PdfPTable(new float[]{27, 20, 13, 9, 16, 15});
            lignes.setWidthPercentage(100);
            lignes.setSpacingAfter(12);

            String[] entetes = {"Désignation", "Période", "Quantité", "Unité", "Tarif appliqué", "Montant"};
            int[] alignements = {Element.ALIGN_LEFT, Element.ALIGN_LEFT, Element.ALIGN_RIGHT,
                    Element.ALIGN_CENTER, Element.ALIGN_RIGHT, Element.ALIGN_RIGHT};
            for (int i = 0; i < entetes.length; i++) {
                PdfPCell c = new PdfPCell(new Phrase(entetes[i], fEnteteTableau));
                c.setBackgroundColor(couleur("#167A9B"));
                c.setBorder(Rectangle.NO_BORDER);
                c.setPadding(8);
                c.setHorizontalAlignment(alignements[i]);
                lignes.addCell(c);
            }

            String designation = facture.getTypeService() == TypeService.EAU
                    ? "Consommation d'eau" : "Consommation d'électricité";
            String[] valeurs = {
                    designation,
                    FormatUtil.formaterPeriode(facture.getPeriode()),
                    FormatUtil.formaterQuantite(facture.getConsommation().getQuantite()),
                    facture.getUnite(),
                    FormatUtil.formaterMontant(facture.getTarifApplique()),
                    FormatUtil.formaterMontant(facture.getMontantTotal())
            };
            Font fLigneVal = new Font(bfRegulier, 9.5f, Font.NORMAL, couleur("#243746"));
            Font fLigneMontant = new Font(bfGras, 10, Font.NORMAL, couleur("#167A9B"));
            for (int i = 0; i < valeurs.length; i++) {
                PdfPCell c = new PdfPCell(new Phrase(valeurs[i], i == 5 ? fLigneMontant : fLigneVal));
                c.setBackgroundColor(couleur("#F7FBFD"));
                c.setBorderColor(couleur("#DCE8EF"));
                c.setBorderWidthTop(0.8f);
                c.setBorderWidthBottom(0.8f);
                c.setBorderWidthLeft(0);
                c.setBorderWidthRight(0);
                c.setPadding(10);
                c.setHorizontalAlignment(alignements[i]);
                lignes.addCell(c);
            }
            document.add(lignes);

            // 5. Montant total
            PdfPTable totalTable = new PdfPTable(new float[]{56, 44});
            totalTable.setWidthPercentage(100);
            totalTable.setSpacingAfter(16);
            PdfPCell vide = new PdfPCell();
            vide.setBorder(Rectangle.NO_BORDER);
            totalTable.addCell(vide);

            PdfPTable contenuTotal = new PdfPTable(new float[]{52, 48});
            contenuTotal.setWidthPercentage(100);
            PdfPCell tLib = new PdfPCell(new Phrase("Montant total à payer", fNumero));
            tLib.setBorder(Rectangle.NO_BORDER);
            tLib.setBackgroundColor(couleur("#E6F5FA"));
            tLib.setVerticalAlignment(Element.ALIGN_MIDDLE);
            PdfPCell tVal = new PdfPCell(new Phrase(FormatUtil.formaterMontant(facture.getMontantTotal()), fTotal));
            tVal.setBorder(Rectangle.NO_BORDER);
            tVal.setBackgroundColor(couleur("#E6F5FA"));
            tVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            contenuTotal.addCell(tLib);
            contenuTotal.addCell(tVal);

            PdfPCell enveloppeTotal = new PdfPCell(contenuTotal);
            enveloppeTotal.setBackgroundColor(couleur("#E6F5FA"));
            enveloppeTotal.setBorderColor(couleur("#20A4C7"));
            enveloppeTotal.setBorderWidthLeft(4);
            enveloppeTotal.setBorderWidthTop(0);
            enveloppeTotal.setBorderWidthRight(0);
            enveloppeTotal.setBorderWidthBottom(0);
            enveloppeTotal.setPadding(10);
            totalTable.addCell(enveloppeTotal);
            document.add(totalTable);

            // 6. Statut de paiement
            boolean payee = facture.getStatut() == StatutFacture.PAYEE;
            PdfPTable statutTable = new PdfPTable(1);
            statutTable.setWidthPercentage(100);
            PdfPCell cellStatut = new PdfPCell();
            cellStatut.setBackgroundColor(couleur(payee ? "#E9F8F1" : "#FDF4E3"));
            cellStatut.setBorderColor(couleur(payee ? "#2EAD78" : "#E8A23A"));
            cellStatut.setBorderWidthLeft(4);
            cellStatut.setBorderWidthTop(0);
            cellStatut.setBorderWidthRight(0);
            cellStatut.setBorderWidthBottom(0);
            cellStatut.setPadding(10);
            Font fStatutTitre = new Font(bfGras, 11, Font.NORMAL,
                    couleur(payee ? "#2EAD78" : "#E8A23A"));
            cellStatut.addElement(nouveauParagraphe("Statut de paiement : " + facture.getStatutTexte(),
                    fStatutTitre, 0, 4));
            if (payee) {
                Paiement p = facture.getPaiement();
                String detail = p != null
                        ? "Réglée le " + FormatUtil.formaterDate(p.getDatePaiement())
                        + "  |  Mode : " + p.getLibelleMode()
                        + "  |  Montant payé : " + FormatUtil.formaterMontant(p.getMontant())
                        + "  |  Paiement n° " + p.getId()
                        : "Facture réglée intégralement.";
                cellStatut.addElement(nouveauParagraphe(detail, fPetit, 0, 0));
            } else {
                cellStatut.addElement(nouveauParagraphe(
                        "Paiement intégral uniquement : espèces, carte bancaire ou virement bancaire.",
                        fPetit, 0, 0));
            }
            statutTable.addCell(cellStatut);
            document.add(statutTable);

            // 7. Pied de page
            Paragraph lignePied = new Paragraph(" ", fPetit);
            lignePied.setSpacingBefore(26);
            lignePied.add(new Chunk(new com.lowagie.text.pdf.draw.LineSeparator(
                    0.7f, 100, couleur("#DCE8EF"), Element.ALIGN_CENTER, -2)));
            document.add(lignePied);
            document.add(nouveauParagraphe(Fournisseur.NOM_ENTREPRISE + " - "
                    + Fournisseur.ADRESSE_ENTREPRISE + " - Tél : " + Fournisseur.TELEPHONE_ENTREPRISE
                    + " - " + Fournisseur.EMAIL_ENTREPRISE, fPied, 6, 3, Element.ALIGN_CENTER));
            document.add(nouveauParagraphe(
                    "Merci de votre confiance. Le tarif appliqué est figé à l'émission de la facture.",
                    fPied, 0, 0, Element.ALIGN_CENTER));
        } finally {
            if (document.isOpen()) {
                document.close();
            } else if (writer != null) {
                writer.close();
            }
        }
        return fichierFinal.getAbsoluteFile();
    }

    private static Paragraph nouveauParagraphe(String texte, Font police, float avant, float apres) {
        return nouveauParagraphe(texte, police, avant, apres, Element.ALIGN_LEFT);
    }

    private static Paragraph nouveauParagraphe(String texte, Font police, float avant, float apres, int alignement) {
        Paragraph p = new Paragraph(texte, police);
        p.setSpacingBefore(avant);
        p.setSpacingAfter(apres);
        p.setAlignment(alignement);
        p.setLeading(police.getSize() * 1.25f);
        return p;
    }

    private static void ajouterLigne(PdfPCell boite, String libelle, String valeur,
                                     Font fLibelle, Font fValeur) {
        Phrase phrase = new Phrase();
        phrase.add(new Chunk(libelle + " : ", fLibelle));
        phrase.add(new Chunk(valeur != null ? valeur : "", fValeur));
        Paragraph p = new Paragraph(phrase);
        p.setSpacingAfter(3.5f);
        p.setLeading(12.5f);
        boite.addElement(p);
    }

    private static PdfPCell nouvelleBoiteInfo() {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(couleur("#F4F8FA"));
        cell.setBorderColor(couleur("#E1EDF3"));
        cell.setBorderWidth(0.8f);
        cell.setPadding(11);
        return cell;
    }

    private static PdfPTable bandeau(float hauteur, String couleurHex, float avant, float apres) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingBefore(avant);
        table.setSpacingAfter(apres);
        PdfPCell c = new PdfPCell(new Phrase(" ", new Font(Font.HELVETICA, 1)));
        c.setBackgroundColor(couleur(couleurHex));
        c.setBorder(Rectangle.NO_BORDER);
        c.setFixedHeight(hauteur);
        c.setPadding(0);
        table.addCell(c);
        return table;
    }

    /**
     * Dessine le logo vectoriel (goutte bleu aqua + éclair blanc) directement dans le flux PDF.
     */
    private static void dessinerLogoPdf(PdfContentByte cb, float ox, float oyHaut, float taille) {
        float k = taille / 24f;

        // Goutte d'eau
        cb.setColorFill(couleur("#20A4C7"));
        cb.moveTo(x(ox, k, 12), y(oyHaut, k, 2));
        cb.curveTo(x(ox, k, 12), y(oyHaut, k, 2),
                x(ox, k, 5), y(oyHaut, k, 10),
                x(ox, k, 5), y(oyHaut, k, 14.5));
        cb.curveTo(x(ox, k, 5), y(oyHaut, k, 18.09),
                x(ox, k, 7.91), y(oyHaut, k, 21),
                x(ox, k, 12), y(oyHaut, k, 21));
        cb.curveTo(x(ox, k, 16.09), y(oyHaut, k, 21),
                x(ox, k, 19), y(oyHaut, k, 18.09),
                x(ox, k, 19), y(oyHaut, k, 14.5));
        cb.curveTo(x(ox, k, 19), y(oyHaut, k, 10),
                x(ox, k, 12), y(oyHaut, k, 2),
                x(ox, k, 12), y(oyHaut, k, 2));
        cb.closePath();
        cb.fill();

        // Éclair au centre de la goutte
        cb.setColorFill(Color.WHITE);
        cb.moveTo(x(ox, k, 13.4), y(oyHaut, k, 7.4));
        cb.lineTo(x(ox, k, 8.7), y(oyHaut, k, 14.4));
        cb.lineTo(x(ox, k, 11.6), y(oyHaut, k, 14.4));
        cb.lineTo(x(ox, k, 10.6), y(oyHaut, k, 18.6));
        cb.lineTo(x(ox, k, 15.4), y(oyHaut, k, 11.6));
        cb.lineTo(x(ox, k, 12.5), y(oyHaut, k, 11.6));
        cb.closePath();
        cb.fill();
    }

    private static float x(float origine, float echelle, double coordSvg) {
        return origine + (float) coordSvg * echelle;
    }

    private static float y(float origineYHaut, float echelle, double coordSvg) {
        return origineYHaut - (float) coordSvg * echelle;
    }
}
