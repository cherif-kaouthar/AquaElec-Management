package view;

import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.stage.Window;
import model.Facture;

/**
 * Service d'impression des factures via l'API JavaFX PrinterJob.
 * Met à l'échelle le document FactureDocument pour tenir sur une seule page A4 portrait.
 */
public final class ImpressionService {

    private ImpressionService() {
    }

    /**
     * Ouvre la boîte de dialogue d'impression système puis imprime la facture.
     *
     * @return true si le travail d'impression a été lancé, false en cas d'annulation
     */
    public static boolean imprimer(Facture facture, Window proprietaire) {
        if (facture == null) {
            DialoguesCommuns.erreur("Impression impossible", "Aucune facture sélectionnée.", proprietaire);
            return false;
        }
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            DialoguesCommuns.erreur("Impression indisponible",
                    "Aucune imprimante n'a pu être initialisée sur ce poste.\n"
                            + "Vous pouvez exporter la facture au format PDF.", proprietaire);
            return false;
        }

        boolean boiteOuverte = false;
        try {
            boiteOuverte = job.showPrintDialog(proprietaire);
            if (!boiteOuverte) {
                return false;
            }

            PageLayout layout = job.getPrinter().getDefaultPageLayout();
            FactureDocument doc = new FactureDocument(facture);
            double largeur = FactureDocument.LARGEUR_DOCUMENT;
            doc.applyCss();
            double hauteur = doc.prefHeight(largeur);
            doc.resize(largeur, hauteur);
            doc.layout();

            double imprimableL = layout.getPrintableWidth();
            double imprimableH = layout.getPrintableHeight();
            double echelle = Math.min(imprimableL / largeur, imprimableH / hauteur);

            Scale echelleTransfo = new Scale(echelle, echelle, 0, 0);
            Translate centrage = new Translate(
                    Math.max(0, (imprimableL - largeur * echelle) / 2.0),
                    Math.max(0, (imprimableH - hauteur * echelle) / 2.0));

            Group enveloppe = new Group(doc);
            enveloppe.getTransforms().addAll(echelleTransfo, centrage);

            boolean resultat = job.printPage(layout, enveloppe);
            job.endJob();
            if (resultat) {
                DialoguesCommuns.information("Impression", "La facture " + facture.getNumero()
                        + " a été envoyée à l'imprimante.", proprietaire);
            } else {
                DialoguesCommuns.avertissement("Impression non aboutie",
                        "L'impression n'a pas pu aboutir. Vérifiez l'imprimante ou utilisez l'export PDF.",
                        proprietaire);
            }
            return resultat;
        } catch (Exception e) {
            try {
                job.endJob();
            } catch (Exception ignore) {
                // Le travail n'était pas encore démarré ou déjà terminé
            }
            DialoguesCommuns.erreur("Erreur d'impression",
                    "Une erreur est survenue lors de l'impression : " + e.getMessage()
                            + "\nVous pouvez utiliser l'export PDF.", proprietaire);
            return false;
        }
    }

    /**
     * Imprime directement sans ouvrir la boîte de dialogue (utilisé uniquement par les tests automatisés).
     */
    public static boolean imprimerDirectement(Facture facture) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return false;
        }
        try {
            PageLayout layout = job.getPrinter().getDefaultPageLayout();
            FactureDocument doc = new FactureDocument(facture);
            double largeur = FactureDocument.LARGEUR_DOCUMENT;
            doc.applyCss();
            double hauteur = doc.prefHeight(largeur);
            doc.resize(largeur, hauteur);
            doc.layout();
            double echelle = Math.min(layout.getPrintableWidth() / largeur,
                    layout.getPrintableHeight() / hauteur);
            Node enveloppe = doc;
            enveloppe.getTransforms().add(new Scale(echelle, echelle, 0, 0));
            boolean ok = job.printPage(layout, enveloppe);
            job.endJob();
            return ok;
        } catch (Exception e) {
            try {
                job.endJob();
            } catch (Exception ignore) {
                // ignore
            }
            return false;
        }
    }
}
