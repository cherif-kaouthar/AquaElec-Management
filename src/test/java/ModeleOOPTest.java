import enums.CategorieAbonne;
import enums.ModePaiement;
import enums.StatutFacture;
import enums.TypeService;
import exceptions.ConsommationInvalideException;
import interfaces.Facturable;
import model.Abonne;
import model.AbonneEntreprise;
import model.AbonneParticulier;
import model.Abonnement;
import model.Consommation;
import model.Facture;
import model.Paiement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import service.Fournisseur;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vérifie par tests (et réflexion) les concepts POO exigés par la spécification.
 */
class ModeleOOPTest {

    @Test
    @DisplayName("Héritage, classe abstraite et méthodes abstraites")
    void testHeritageEtAbstraction() {
        assertTrue(Modifier.isAbstract(Abonne.class.getModifiers()), "Abonne doit être abstraite");
        assertTrue(Modifier.isAbstract(Abonne.class.getDeclaredMethods()[0].getModifiers())
                        || estMethodeAbstraitePresente(),
                "Abonne doit déclarer au moins une méthode abstraite");
        assertTrue(Abonne.class.isAssignableFrom(AbonneParticulier.class));
        assertTrue(Abonne.class.isAssignableFrom(AbonneEntreprise.class));
    }

    private boolean estMethodeAbstraitePresente() {
        for (var m : Abonne.class.getDeclaredMethods()) {
            if (Modifier.isAbstract(m.getModifiers())) {
                return true;
            }
        }
        return false;
    }

    @Test
    @DisplayName("Interface Facturable implémentée par Facture")
    void testInterfaceFacturable() {
        assertTrue(Facturable.class.isInterface());
        assertTrue(Facturable.class.isAssignableFrom(Facture.class));
    }

    @Test
    @DisplayName("ConsommationInvalideException hérite de Exception")
    void testExceptionPersonnalisee() {
        assertTrue(Exception.class.isAssignableFrom(ConsommationInvalideException.class));
        assertFalse(RuntimeException.class.isAssignableFrom(ConsommationInvalideException.class),
                "Exception vérifiée (checked) attendue");
    }

    @Test
    @DisplayName("Encapsulation : attributs importants privés")
    void testEncapsulationAttributsPrives() {
        Class<?>[] classes = {Abonne.class, AbonneParticulier.class, AbonneEntreprise.class,
                Abonnement.class, Consommation.class, Facture.class, Paiement.class};
        for (Class<?> c : classes) {
            for (Field champ : c.getDeclaredFields()) {
                if (!Modifier.isStatic(champ.getModifiers())) {
                    assertTrue(Modifier.isPrivate(champ.getModifiers()),
                            "Attribut non privé : " + c.getSimpleName() + "." + champ.getName());
                }
            }
        }
    }

    @Test
    @DisplayName("Constructeurs par défaut, paramétrés et surchargés présents")
    void testConstructeurs() throws Exception {
        assertNotNull(AbonneParticulier.class.getConstructor());
        assertNotNull(AbonneParticulier.class.getConstructor(String.class, String.class, String.class, String.class, String.class));
        assertNotNull(AbonneParticulier.class.getConstructor(String.class, String.class, String.class, String.class, String.class, boolean.class));

        assertNotNull(AbonneEntreprise.class.getConstructor());
        assertNotNull(AbonneEntreprise.class.getConstructor(String.class, String.class, String.class, String.class, String.class));

        assertNotNull(Abonnement.class.getConstructor());
        assertNotNull(Abonnement.class.getConstructor(TypeService.class, Abonne.class));

        assertNotNull(Facture.class.getConstructor());
        assertNotNull(Consommation.class.getConstructor());
        assertNotNull(Paiement.class.getConstructor());

        Abonnement defaut = new Abonnement();
        assertNotNull(defaut.getNumero());
        assertTrue(defaut.isActif());
    }

    @Test
    @DisplayName("Polymorphisme et dispatch dynamique sur ArrayList<Abonne>")
    void testPolymorphismeDispatchDynamique() {
        ArrayList<Abonne> liste = new ArrayList<>();
        liste.add(new AbonneParticulier("Ahmed", "Ali", "Rue 1", "0550000001", "a@a.dz"));
        liste.add(new AbonneEntreprise("SARL X", "RC-X", "Rue 2", "0550000002", "x@x.dz"));

        assertEquals("Particulier", liste.get(0).getTypeAbonne());
        assertEquals("Entreprise", liste.get(1).getTypeAbonne());
        assertEquals(CategorieAbonne.PARTICULIER, liste.get(0).getCategorieAbonne());
        assertEquals(CategorieAbonne.ENTREPRISE, liste.get(1).getCategorieAbonne());
        assertEquals("Ali", liste.get(0).getInformationSpecifique());
        assertEquals("SARL X", liste.get(1).getInformationSpecifique());
    }

    @Test
    @DisplayName("Composition (Abonnement possède ses Consommations), associations et Facturable")
    void testCompositionEtAssociations() throws Exception {
        Fournisseur f = new Fournisseur();
        AbonneParticulier p = f.ajouterAbonne("Ahmed", "Ali", "Rue 1", "0550000001", "a@a.dz");
        Abonnement ab = f.creerAbonnement(p, TypeService.EAU);

        Facture fac = f.enregistrerConsommation(ab, YearMonth.of(2027, 3), 25);
        assertEquals(1, ab.getConsommations().size());
        assertSame(ab, fac.getAbonnement());
        assertSame(ab, fac.getConsommation().getAbonnement());
        assertSame(fac.getConsommation(), ab.getConsommations().get(0));

        Facturable facturable = fac;
        assertEquals(1250.0, facturable.calculerMontant(), 0.0001);

        // Unmodifiable view : la composition protège sa liste interne
        assertThrows(UnsupportedOperationException.class, () -> ab.getConsommations().add(fac.getConsommation()));

        Paiement pay = f.enregistrerPaiement(fac, ModePaiement.VIREMENT_BANCAIRE);
        assertSame(fac, pay.getFacture());
        assertSame(pay, fac.getPaiement());
        assertEquals(StatutFacture.PAYEE, fac.getStatut());
    }

    @Test
    @DisplayName("equals, hashCode et toString basés sur les identifiants uniques")
    void testEqualsHashCodeToString() {
        Abonne a1 = new AbonneParticulier("Dupont", "Jean", "Rue A", "0550000001", "j@d.dz");
        Abonne a2 = new AbonneParticulier("Dupont", "Jean", "Rue A", "0550000001", "j@d.dz");

        assertNotEquals(a1.getId(), a2.getId(), "Compteur statique génère des IDs différents");
        assertNotEquals(a1, a2, "Deux instances avec IDs différents ne sont pas égales");
        assertEquals(a1, a1);
        assertEquals(a1.hashCode(), a1.hashCode());
        assertTrue(a1.toString().contains("AbonneParticulier"));
        assertTrue(a1.toString().contains("Dupont"));
    }

    @Test
    @DisplayName("Constantes final et méthodes statiques utilitaires")
    void testStaticEtFinal() throws Exception {
        var champ = GestionTarifsChamp();
        assertTrue(Modifier.isStatic(champ.getModifiers()));
        assertTrue(Modifier.isFinal(champ.getModifiers()));
        assertEquals(50.0, service.GestionTarifs.TARIF_DEFAUT_EAU_PARTICULIER, 0.0);
        assertEquals("DA", util.FormatUtil.DEVISE);
        assertEquals(1250.0, util.FormatUtil.calculerMontant(25, 50), 0.0001);
        assertEquals("1 250,00 DA", util.FormatUtil.formaterMontant(1250));
    }

    private java.lang.reflect.Field GestionTarifsChamp() throws Exception {
        return service.GestionTarifs.class.getDeclaredField("TARIF_DEFAUT_EAU_PARTICULIER");
    }
}
