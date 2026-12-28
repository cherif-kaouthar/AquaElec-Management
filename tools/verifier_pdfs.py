#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Vérification automatique des factures PDF exemple d'AquaElec Management.

Contrôles réalisés (PyMuPDF / pymupdf + Pillow) :
  1. Structure PDF : en-tête %PDF-, 1 seule page au format A4 (~595 x 842 pt).
  2. Contenu français exact : numéro de facture, période, accents (Électricité, Période,
     Paiement...), unités (m³ / kWh), montants et informations de l'abonné.
  3. Géométrie typographique : aucune sortie de marge de sécurité (30 pt minimum sur
     les 4 bords de la page) pour le texte comme pour les tracés vectoriels (cadres, lignes).
  4. Absence de collision de texte : on compare des rectangles d'encre réalistes centrés sur
     la ligne de base (0,80 x corps au-dessus, 0,20 x corps en dessous) et non les boîtes
     ascendeur/descendeur de la police qui se recouvrent naturellement d'une ligne à l'autre.
  5. Rendu raster (150 DPI) : PNG sauvegardés dans docs/captures/, bordure extérieure
     intégralement blanche, densité d'encre non vide et équilibrée, présence d'encre dans
     l'en-tête, le tableau des consommations et le pied de page.

Exécution (depuis la racine du projet) :
    python tools/verifier_pdfs.py
Code retour : 0 si tous les contrôles réussissent, 1 sinon.
"""

from __future__ import annotations

import sys
from pathlib import Path

import pymupdf as fitz
from PIL import Image

RACINE = Path(__file__).resolve().parent.parent
DOSSIER_DOCS = RACINE / "docs"
DOSSIER_CAPTURES = DOSSIER_DOCS / "captures"

MARGE_SECURITE_PT = 30.0
DPI_RENDU = 150

CIBLES = [
    {
        "pdf": DOSSIER_DOCS / "exemple-facture.pdf",
        "png": DOSSIER_CAPTURES / "pdf-facture-eau.png",
        "numero": "FAC-2026-001",
        "unité": "m³",
        "libelles_requis": [
            "AquaElec Management",
            "Distribution d'Eau et d'Électricité",
            "FACTURE",
            "N° FAC-2026-001",
            "Date d'émission",
            "Période : Septembre 2026",
            "Informations de l'abonné",
            "Informations de l'abonnement",
            "Catégorie : Particulier",
            "Type de service : Eau",
            "Tarif appliqué : 50,00 DA / m³",
            "Unité de mesure : m³",
            "Désignation",
            "Quantité",
            "Consommation d'eau",
            "25",
            "m³",
            "50,00 DA",
            "1 250,00 DA",
            "Statut de paiement : Payée",
            "Espèces",
            "Merci de votre confiance. Le tarif appliqué est figé à l'émission de la facture.",
        ],
        "min_encre": 0.01,
        "max_encre": 0.30,
    },
    {
        "pdf": DOSSIER_DOCS / "exemple-facture-electricite.pdf",
        "png": DOSSIER_CAPTURES / "pdf-facture-electricite.png",
        "numero": "FAC-2026-004",
        "unité": "kWh",
        "libelles_requis": [
            "AquaElec Management",
            "Distribution d'Eau et d'Électricité",
            "FACTURE",
            "N° FAC-2026-004",
            "Date d'émission",
            "Période : Septembre 2026",
            "Informations de l'abonné",
            "Informations de l'abonnement",
            "Raison sociale : SARL Exemple",
            "Catégorie : Entreprise",
            "Type de service : Électricité",
            "Tarif appliqué : 15,00 DA / kWh",
            "Unité de mesure : kWh",
            "Désignation",
            "Quantité",
            "Consommation d'électricité",
            "500",
            "kWh",
            "15,00 DA",
            "7 500,00 DA",
            "Statut de paiement : Payée",
            "Carte bancaire",
            "Merci de votre confiance. Le tarif appliqué est figé à l'émission de la facture.",
        ],
        "min_encre": 0.01,
        "max_encre": 0.30,
    },
]


def boites_encre(page: fitz.Page) -> list[tuple[float, float, float, float, str]]:
    """Retourne une boîte d'encre approximative (x0, y0, x1, y1, texte) par span visible."""
    boites = []
    dictionnaire = page.get_text("dict")
    for bloc in dictionnaire.get("blocks", []):
        for ligne in bloc.get("lines", []):
            for span in ligne.get("spans", []):
                texte = span.get("text", "").strip()
                if not texte:
                    continue
                taille = float(span["size"])
                base_y = float(span["origin"][1])
                x0 = float(span["bbox"][0])
                x1 = float(span["bbox"][2])
                y0 = base_y - 0.80 * taille
                y1 = base_y + 0.20 * taille
                boites.append((x0, y0, x1, y1, texte))
    return boites


def verifier_rendu_pixels(chemin_png: Path, journal: list[str]) -> tuple[int, int, float]:
    """Vérifie le rendu PNG : bordures blanches et densité d'encre globale et par bandes."""
    with Image.open(chemin_png) as image:
        image = image.convert("RGB")
        largeur, hauteur = image.size
        pixels = image.load()

        # 1) Bande extérieure de 20 px : doit être 100 % blanche (rien coupé au bord du papier)
        bord = 20
        non_blanc_bord = 0
        for y in range(hauteur):
            for x in range(largeur):
                if x < bord or x >= largeur - bord or y < bord or y >= hauteur - bord:
                    r, g, b = pixels[x, y]
                    if min(r, g, b) < 245:
                        non_blanc_bord += 1
        verifier(non_blanc_bord == 0, journal,
                 f"Bordure extérieure de 20 px entièrement blanche ({non_blanc_bord} pixel(s) non blanc).",
                 f"Bordure extérieure non vierge : {non_blanc_bord} pixel(s) non blanc(s) "
                 f"(un élément touche le bord de la feuille).")

        # 2) Ratio global de pixels non blancs (échantillonnage 1 pixel sur 2 pour la rapidité)
        total_echantillon = 0
        non_blanc_total = 0
        for y in range(0, hauteur, 2):
            for x in range(0, largeur, 2):
                total_echantillon += 1
                r, g, b = pixels[x, y]
                if min(r, g, b) < 235:
                    non_blanc_total += 1
        ratio_encre = non_blanc_total / max(1, total_echantillon)

        # 3) Présence d'encre dans 3 zones clés (en points PDF convertis en pixels 150 DPI)
        facteur = DPI_RENDU / 72.0
        zones = {
            "en-tête (bandeau AquaElec / FACTURE)": (40, 40, 555, 130),
            "tableau des consommations": (40, 305, 555, 370),
            "pied de page": (80, 530, 515, 570),
        }
        for nom_zone, (zx0, zy0, zx1, zy1) in zones.items():
            px0, py0 = int(zx0 * facteur), int(zy0 * facteur)
            px1, py1 = int(zx1 * facteur), int(zy1 * facteur)
            nb = 0
            tot = 0
            for y in range(py0, min(py1, hauteur), 2):
                for x in range(px0, min(px1, largeur), 2):
                    tot += 1
                    r, g, b = pixels[x, y]
                    if min(r, g, b) < 235:
                        nb += 1
            verifier(tot > 0 and nb > 20, journal,
                     f"Zone « {nom_zone} » correctement imprimée ({nb} pixels d'encre échantillonnés).",
                     f"Zone « {nom_zone} » semble vide ({nb} pixels d'encre détectés).")

        return largeur, hauteur, ratio_encre


def verifier(condition: bool, journal: list[str], message_ok: str, message_ko: str) -> None:
    if condition:
        journal.append(f"[OK] {message_ok}")
    else:
        journal.append(f"[ÉCHEC] {message_ko}")
        ERREURS.append(message_ko)


ERREURS: list[str] = []


def verifier_fichier(cible: dict) -> list[str]:
    journal: list[str] = []
    chemin_pdf: Path = cible["pdf"]
    chemin_png: Path = cible["png"]
    journal.append("=" * 78)
    journal.append(f"FACTURE PDF : {chemin_pdf.relative_to(RACINE)} (unité attendue : {cible['unité']})")
    journal.append("=" * 78)

    if not verifier_existe(chemin_pdf, journal):
        return journal

    # En-tête binaire
    with open(chemin_pdf, "rb") as f:
        entete = f.read(5)
    verifier(entete == b"%PDF-", journal,
             "Signature binaire %PDF- valide.",
             f"Signature binaire invalide : {entete!r}.")

    doc = fitz.open(chemin_pdf)
    try:
        verifier(len(doc) == 1, journal,
                 "La facture tient sur exactement 1 page.",
                 f"Nombre de pages inattendu : {len(doc)} au lieu de 1.")

        page = doc[0]
        largeur_pt, hauteur_pt = page.rect.width, page.rect.height
        verifier(abs(largeur_pt - 595.0) <= 1.5 and abs(hauteur_pt - 842.0) <= 1.5, journal,
                 f"Format de page A4 conforme ({largeur_pt:.1f} x {hauteur_pt:.1f} pt).",
                 f"Format de page non A4 : {largeur_pt:.1f} x {hauteur_pt:.1f} pt.")

        # Texte et accents
        texte = page.get_text("text")
        manquants = [lib for lib in cible["libelles_requis"] if lib not in texte]
        verifier(not manquants, journal,
                 f"Tous les {len(cible['libelles_requis'])} libellés français requis sont présents "
                 f"avec leurs accents (numéro, période, unité {cible['unité']}, montants, statut).",
                 "Libellés absents du texte extrait : " + repr(manquants))

        verifier("\ufffd" not in texte and "\x00" not in texte, journal,
                 "Aucun caractère de remplacement corrompu (U+FFFD) dans le texte extrait.",
                 "Caractère corrompu (U+FFFD ou NUL) détecté dans le texte PDF.")

        # Géométrie du texte : marges de sécurité
        boites = boites_encre(page)
        verifier(len(boites) > 20, journal,
                 f"{len(boites)} segments de texte visibles détectés sur la page.",
                 f"Trop peu de segments de texte détectés ({len(boites)}).")

        hors_marges = []
        for (x0, y0, x1, y1, txt) in boites:
            if (x0 < MARGE_SECURITE_PT or y0 < MARGE_SECURITE_PT
                    or x1 > largeur_pt - MARGE_SECURITE_PT
                    or y1 > hauteur_pt - MARGE_SECURITE_PT):
                hors_marges.append((txt, round(x0, 1), round(y0, 1), round(x1, 1), round(y1, 1)))
        min_x0 = min(b[0] for b in boites)
        min_y0 = min(b[1] for b in boites)
        max_x1 = max(b[2] for b in boites)
        max_y1 = max(b[3] for b in boites)
        verifier(not hors_marges, journal,
                 f"Tous les textes respectent une marge de sécurité de {MARGE_SECURITE_PT:.0f} pt "
                 f"(emprise : x=[{min_x0:.1f} ; {max_x1:.1f}], y=[{min_y0:.1f} ; {max_y1:.1f}] sur "
                 f"{largeur_pt:.0f}x{hauteur_pt:.0f} pt).",
                 f"Textes hors marge de sécurité : {hors_marges[:5]}")

        # Collisions entre segments de texte (boîtes d'encre, seuil > 1,5 pt en X et > 1,5 pt en Y)
        collisions = []
        for i in range(len(boites)):
            for j in range(i + 1, len(boites)):
                a, b = boites[i], boites[j]
                ix = min(a[2], b[2]) - max(a[0], b[0])
                iy = min(a[3], b[3]) - max(a[1], b[1])
                if ix > 1.5 and iy > 1.5:
                    collisions.append((a[4], b[4], round(ix, 1), round(iy, 1)))
        verifier(not collisions, journal,
                 f"Aucune collision typographique entre les {len(boites)} segments de texte.",
                 f"Chevauchements de texte détectés ({len(collisions)}) : {collisions[:8]}")

        # Tracés vectoriels (cadres, lignes de tableau, filets) dans la page avec marges
        dessins = page.get_drawings()
        verifier(len(dessins) > 10, journal,
                 f"{len(dessins)} tracés vectoriels (cadres / lignes) présents.",
                 f"Trop peu de tracés vectoriels ({len(dessins)}).")
        dessins_hors = []
        for d in dessins:
            r = d["rect"]
            if (r.x0 < 20 or r.y0 < 20 or r.x1 > largeur_pt - 20 or r.y1 > hauteur_pt - 20):
                dessins_hors.append(tuple(round(v, 1) for v in (r.x0, r.y0, r.x1, r.y1)))
        verifier(not dessins_hors, journal,
                 "Tous les cadres et filets vectoriels sont contenus dans la feuille (marge ≥ 20 pt).",
                 f"Tracés vectoriels trop proches du bord de page : {dessins_hors[:5]}")

        # Rendu PNG et analyse de pixels
        chemin_png.parent.mkdir(parents=True, exist_ok=True)
        pixmap = page.get_pixmap(dpi=DPI_RENDU, alpha=False)
        pixmap.save(str(chemin_png))
        verifier(chemin_png.exists() and chemin_png.stat().st_size > 20_000, journal,
                 f"Prévisualisation PNG 150 DPI enregistrée ({chemin_png.stat().st_size} octets).",
                 "Échec de la sauvegarde du PNG de prévisualisation.")

        larg_px, haut_px, ratio_encre = verifier_rendu_pixels(chemin_png, journal)
        verifier(abs(larg_px - 1240) <= 2 and abs(haut_px - 1754) <= 2, journal,
                 f"Dimensions du rendu A4 à 150 DPI conformes ({larg_px} x {haut_px} px).",
                 f"Dimensions raster inattendues : {larg_px} x {haut_px} px.")

        verifier(cible["min_encre"] <= ratio_encre <= cible["max_encre"], journal,
                 f"Densité d'encre équilibrée : {ratio_encre * 100:.2f} % (attendu entre "
                 f"{cible['min_encre'] * 100:.0f} % et {cible['max_encre'] * 100:.0f} %).",
                 f"Densité d'encre anormale : {ratio_encre * 100:.2f} % (page vide ou saturée ?).")

        # Aperçu lisible des montants dans la console/log
        journal.append("--- Extrait textuel intégral (contrôle visuel des accents) ---")
        for ligne in texte.splitlines():
            if ligne.strip():
                journal.append("   " + ligne.rstrip())
    finally:
        doc.close()
    return journal


def verifier_existe(chemin: Path, journal: list[str]) -> bool:
    ok = chemin.exists() and chemin.is_file() and chemin.stat().st_size > 1000
    if ok:
        journal.append(f"[OK] Fichier présent et non vide ({chemin.stat().st_size} octets).")
    else:
        msg = f"Fichier PDF absent ou trop petit : {chemin}"
        journal.append(f"[ÉCHEC] {msg}")
        ERREURS.append(msg)
    return ok


def main() -> int:
    global ERREURS
    ERREURS = []
    rapport: list[str] = [
        "VÉRIFICATION GÉOMÉTRIQUE ET TEXTUELLE DES FACTURES PDF — AQUAELEC MANAGEMENT",
        f"Moteur PDF : PyMuPDF {getattr(fitz, '__version__', 'inconnu')} / Rendu 150 DPI + analyse de pixels Pillow",
        "",
    ]
    for cible in CIBLES:
        rapport.extend(verifier_fichier(cible))
        rapport.append("")

    rapport.append("=" * 78)
    rapport.append(f"Contrôles en échec : {len(ERREURS)}")
    if ERREURS:
        rapport.append("RESULTAT VERIFICATION PDF : ÉCHEC")
        for e in ERREURS:
            rapport.append("  - " + e)
    else:
        rapport.append("RESULTAT VERIFICATION PDF : SUCCÈS COMPLET (2 factures, 0 anomalie)")
    rapport.append("=" * 78)

    sortie = DOSSIER_DOCS / "verification-pdf.txt"
    sortie.parent.mkdir(parents=True, exist_ok=True)
    sortie.write_text("\n".join(rapport) + "\n", encoding="utf-8")

    # Affichage console UTF-8 (sûr sous Windows PowerShell)
    if sys.stdout.encoding and sys.stdout.encoding.lower() != "utf-8":
        try:
            sys.stdout.reconfigure(encoding="utf-8")
        except Exception:
            pass
    print("\n".join(rapport[-8:]))
    print(f"Rapport détaillé : {sortie.relative_to(RACINE)}")
    return 1 if ERREURS else 0


if __name__ == "__main__":
    raise SystemExit(main())
