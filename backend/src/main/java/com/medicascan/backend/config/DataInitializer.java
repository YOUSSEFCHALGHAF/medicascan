package com.medicascan.backend.config;


import com.medicascan.backend.entity.*;
import com.medicascan.backend.entity.enums.Role;
import com.medicascan.backend.entity.enums.Severite;
import com.medicascan.backend.repository.ConsultationRepository;
import com.medicascan.backend.repository.MedicamentRepository;
import com.medicascan.backend.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Profile("local")            // uniquement en développement
@RequiredArgsConstructor     // Lombok : constructeur avec les champs final (injection)
@Slf4j                       // Lombok : crée un logger nommé "log"
public class DataInitializer implements CommandLineRunner {

    private final MedicamentRepository medicamentRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ConsultationRepository consultationRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (medicamentRepository.count() > 0) {
            log.info("Données de test déjà présentes : rien à faire");
            return;
        }

        // 1. Médicaments de démonstration
        List<Medicament> medicaments = medicamentRepository.saveAll(List.of(
                new Medicament("Doliprane", "Paracétamol", "1000 mg", "Comprimé",
                        "Sanofi", "Antalgique, antipyrétique"),
                new Medicament("Dafalgan", "Paracétamol", "500 mg", "Gélule",
                        "UPSA", "Antalgique, antipyrétique"),
                new Medicament("Augmentin", "Amoxicilline + acide clavulanique", "1 g / 125 mg",
                        "Poudre pour suspension buvable en sachet", "GSK", "Antibiotique (pénicilline)"),
                new Medicament("Ventoline", "Salbutamol", "100 µg/dose", "Suspension pour inhalation",
                        "GSK", "Bronchodilatateur"),
                new Medicament("Glucophage", "Metformine", "850 mg", "Comprimé pelliculé",
                        "Merck", "Antidiabétique"),
                new Medicament("Spasfon", "Phloroglucinol", "80 mg", "Comprimé",
                        "Teva", "Antispasmodique")
        ));
        Medicament doliprane = medicaments.get(0);

        // 2. Administrateur
        Administrateur admin = new Administrateur();
        remplir(admin, "Admin", "MedicaScan", "admin@medicascan.tn", "Admin123!", Role.ADMIN);
        utilisateurRepository.save(admin);

        // 3. Médecin
        Medecin medecin = new Medecin();
        remplir(medecin, "Trabelsi", "Karim", "medecin@medicascan.tn", "Medecin123!", Role.MEDECIN);
        medecin.setSpecialite("Médecine générale");
        medecin.setNumeroOrdre("TN-12345");
        medecin.setEtablissement("Cabinet de démonstration, Tunis");
        utilisateurRepository.save(medecin);

        // 4. Patient avec une allergie et un traitement en cours
        Patient patient = new Patient();
        remplir(patient, "Ben Salah", "Amira", "patient@medicascan.tn", "Patient123!", Role.PATIENT);
        patient.setDateNaissance(LocalDate.of(1990, 5, 14));
        patient.setSexe("F");
        patient.setGroupeSanguin("A+");
        patient.setPoids(62.0);
        patient.setTaille(165.0);
        patient.ajouterAllergie(new Allergie("Pénicilline", Severite.SEVERE));

        TraitementEnCours traitement = new TraitementEnCours();
        traitement.setMedicament(doliprane);
        traitement.setPosologie("1 comprimé si douleur, 3 par jour maximum");
        traitement.setDateDebut(LocalDate.now().minusDays(3));
        patient.ajouterTraitement(traitement);

        utilisateurRepository.save(patient);   // la cascade enregistre aussi allergie et traitement

        // 5. Lien patient — médecin
        Consultation consultation = new Consultation();
        consultation.setPatient(patient);
        consultation.setMedecin(medecin);
        consultation.setDateConsultation(LocalDateTime.now());
        consultation.setNotesMedecin("Première consultation (données de test)");
        consultationRepository.save(consultation);

        log.info("Données de test créées : {} médicaments, 3 utilisateurs, 1 consultation",
                medicaments.size());
    }

    /** Remplit les champs communs à tous les utilisateurs. */
    private void remplir(Utilisateur u, String nom, String prenom, String email,
                         String motDePasse, Role role) {
        u.setNom(nom);
        u.setPrenom(prenom);
        u.setEmail(email);
        u.setMotDePasse(passwordEncoder.encode(motDePasse));   // hachage BCrypt
        u.setRole(role);
    }
}