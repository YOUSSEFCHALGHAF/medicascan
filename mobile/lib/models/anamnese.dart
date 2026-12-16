import 'json_utils.dart';

class Synthese {
  final int id;
  final String resume;
  final List<String> symptomes;
  final List<String> antecedents;
  final List<String> facteursDeRisque;
  final List<String> pointsDeVigilance;
  final List<String> questionsASuggerer;
  final List<String> alertes;
  final String? niveauUrgence;
  final double? scoreConfiance;
  final String? modeleIa;
  final bool validee;
  final String? correctionMedecin;
  final String? medecinValidateur;

  const Synthese({
    required this.id,
    required this.resume,
    required this.symptomes,
    required this.antecedents,
    required this.facteursDeRisque,
    required this.pointsDeVigilance,
    required this.questionsASuggerer,
    required this.alertes,
    this.niveauUrgence,
    this.scoreConfiance,
    this.modeleIa,
    required this.validee,
    this.correctionMedecin,
    this.medecinValidateur,
  });

  factory Synthese.depuisJson(Map<String, dynamic> json) => Synthese(
        id: json['id'] as int,
        resume: json['resume'] ?? '',
        symptomes: listeDeTextes(json['symptomes']),
        antecedents: listeDeTextes(json['antecedents']),
        facteursDeRisque: listeDeTextes(json['facteursDeRisque']),
        pointsDeVigilance: listeDeTextes(json['pointsDeVigilance']),
        questionsASuggerer: listeDeTextes(json['questionsASuggerer']),
        alertes: listeDeTextes(json['alertes']),
        niveauUrgence: json['niveauUrgence'],
        scoreConfiance: enDouble(json['scoreConfiance']),
        modeleIa: json['modeleIa'],
        validee: json['validee'] == true,
        correctionMedecin: json['correctionMedecin'],
        medecinValidateur: json['medecinValidateur'],
      );
}

class Anamnese {
  final int id;
  final DateTime? dateCreation;
  final String statut; // BROUILLON, SOUMISE, ANALYSEE, VALIDEE
  final String patient;
  final int? agePatient;
  final String motifConsultation;
  final String? symptomes;
  final String? antecedentsPersonnels;
  final String? antecedentsFamiliaux;
  final String? modeDeVie;
  final String? texteLibre;
  final Synthese? synthese;
  final String? messageUrgence;

  const Anamnese({
    required this.id,
    this.dateCreation,
    required this.statut,
    required this.patient,
    this.agePatient,
    required this.motifConsultation,
    this.symptomes,
    this.antecedentsPersonnels,
    this.antecedentsFamiliaux,
    this.modeDeVie,
    this.texteLibre,
    this.synthese,
    this.messageUrgence,
  });

  bool get estBrouillon => statut == 'BROUILLON';

  factory Anamnese.depuisJson(Map<String, dynamic> json) => Anamnese(
        id: json['id'] as int,
        dateCreation: enDate(json['dateCreation']),
        statut: json['statut'] ?? '',
        patient: json['patient'] ?? '',
        agePatient: json['agePatient'] as int?,
        motifConsultation: json['motifConsultation'] ?? '',
        symptomes: json['symptomes'],
        antecedentsPersonnels: json['antecedentsPersonnels'],
        antecedentsFamiliaux: json['antecedentsFamiliaux'],
        modeDeVie: json['modeDeVie'],
        texteLibre: json['texteLibre'],
        synthese: json['synthese'] == null ? null : Synthese.depuisJson(json['synthese']),
        messageUrgence: json['messageUrgence'],
      );
}

class AnamneseResume {
  final int id;
  final DateTime? dateCreation;
  final String statut;
  final String motifConsultation;
  final String patient;
  final String? niveauUrgence;

  const AnamneseResume({
    required this.id,
    this.dateCreation,
    required this.statut,
    required this.motifConsultation,
    required this.patient,
    this.niveauUrgence,
  });

  factory AnamneseResume.depuisJson(Map<String, dynamic> json) => AnamneseResume(
        id: json['id'] as int,
        dateCreation: enDate(json['dateCreation']),
        statut: json['statut'] ?? '',
        motifConsultation: json['motifConsultation'] ?? '',
        patient: json['patient'] ?? '',
        niveauUrgence: json['niveauUrgence'],
      );
}