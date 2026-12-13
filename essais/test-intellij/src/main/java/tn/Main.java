package tn;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class Main {

    // Petit record Java 21 : préfigure les DTO du projet
    record Medicament(String nom, String dci, String dosage) { }

    public static void main(String[] args) {
        List<Medicament> medicaments = List.of(
                new Medicament("Doliprane", "Paracetamol", "1000 mg"),
                new Medicament("Augmentin", "Amoxicilline + acide clavulanique", "1 g")
        );

        String maintenant = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

        System.out.println("IntelliJ fonctionne - " + maintenant);
        medicaments.forEach(m ->
                System.out.println(" - " + m.nom() + " (" + m.dci() + ") " + m.dosage()));
    }
}