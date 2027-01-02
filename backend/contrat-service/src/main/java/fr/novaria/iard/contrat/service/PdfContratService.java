package fr.novaria.iard.contrat.service;

import fr.novaria.iard.contrat.entity.Contrat;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;
import org.apache.pdfbox.pdmodel.font.encoding.GlyphList;
import org.apache.pdfbox.pdmodel.font.encoding.WinAnsiEncoding;
import org.springframework.stereotype.Service;

/** Conditions particulières du contrat, au format PDF : le document que l'assuré signe. */
@Service
public class PdfContratService {

    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final float MARGE = 60;
    private static final float INTERLIGNE = 20;
    private static final float DECALAGE_ASSUREUR = 270;

    /** Signature préparée à l'avance : un simple texte, seul l'assuré signe avec Yousign. Le nom est fictif. */
    private static final List<String> BLOC_ASSUREUR = List.of(
            "Pour l'assureur :", "Hélène Marchand, directrice générale", "Signé électroniquement");

    public byte[] generer(Contrat c) {
        List<String> lignes = new ArrayList<>(List.of(
                "Contrat : " + c.getNumero(),
                "Assuré : " + c.getNomAssure(),
                "Objet assuré : " + c.getObjetAssure(),
                "Formule : " + c.getLibelleFormule(),
                "Date d'effet : " + c.getDateEffet().format(JOUR),
                "Prime annuelle TTC : " + c.getPrimeTtc() + " €",
                "Échéance : " + c.getMontantEcheance() + " € (" + c.getFractionnement().name().toLowerCase() + ")",
                "Franchise : " + c.getFranchise() + " €",
                "Prélèvement : IBAN terminant par " + c.getIbanFin(),
                "",
                "Garanties incluses :"));
        for (String garantie : c.getGaranties().split(",")) {
            lignes.add("  - " + garantie.replace('_', ' ').toLowerCase());
        }
        lignes.addAll(List.of("", "L'assuré dispose de 14 jours après la signature pour renoncer au contrat.",
                "", "Signature de l'assuré :"));
        try (var document = new PDDocument(); var sortie = new ByteArrayOutputStream()) {
            var page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (var contenu = new PDPageContentStream(document, page)) {
                contenu.beginText();
                contenu.setLeading(INTERLIGNE);
                contenu.newLineAtOffset(MARGE, PDRectangle.A4.getHeight() - MARGE - 20);
                ecrire(contenu, new PDType1Font(FontName.HELVETICA_BOLD), 18, "Assurance IARD : conditions particulières");
                contenu.newLine();
                for (String ligne : lignes) {
                    ecrire(contenu, new PDType1Font(FontName.HELVETICA), 11, ligne);
                }
                // On remonte d'une ligne : l'assureur est à droite, à la hauteur de « Signature de l'assuré »
                contenu.newLineAtOffset(DECALAGE_ASSUREUR, INTERLIGNE);
                for (String ligne : BLOC_ASSUREUR) {
                    ecrire(contenu, new PDType1Font(FontName.HELVETICA), 11, ligne);
                }
                contenu.endText();
            }
            document.save(sortie);
            return sortie.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void ecrire(PDPageContentStream contenu, PDFont police, int taille, String texte) throws IOException {
        contenu.setFont(police, taille);
        contenu.showText(affichable(texte));
        contenu.newLine();
    }

    /** Les polices standard d'un PDF ne connaissent que l'alphabet latin : le reste devient « ? ». */
    private static String affichable(String texte) {
        StringBuilder resultat = new StringBuilder();
        texte.codePoints().forEach(c -> resultat.append(
                WinAnsiEncoding.INSTANCE.contains(GlyphList.getAdobeGlyphList()
                        .codePointToName(c)) ? Character.toString(c) : "?"));
        return resultat.toString();
    }
}
