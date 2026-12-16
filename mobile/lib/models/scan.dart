import 'json_utils.dart';

/// Fiche médicament : sert pour la base de référence ET pour la lecture de l'IA
/// (les deux ont les mêmes noms de champs dans le JSON).
class MedicamentInfo {
  final String? nomCommercial;
  final String? dci;
  final String? dosage;
  final String? forme;
  final String? laboratoire;

  const MedicamentInfo({this.nomCommercial, this.dci, this.dosage, this.forme, this.laboratoire});

  factory MedicamentInfo.depuisJson(Map<String, dynamic> json) => MedicamentInfo(
        nomCommercial: json['nomCommercial'],
        dci: json['dci'],
        dosage: json['dosage'],
        forme: json['forme'],
        laboratoire: json['laboratoire'],
      );
}

/// Réponse de POST /api/scans.
class ScanResultat {
  final int id;
  final String statut; // RECONNU ou NON_RECONNU
  final String message;
  final double scoreConfiance;
  final bool verifieEnBase;
  final MedicamentInfo? medicament; // fiche de la base (si vérifié)
  final MedicamentInfo? lectureIa; // ce que l'IA a compris
  final List<String> alertes;
  final int dureeTotaleMs;

  const ScanResultat({
    required this.id,
    required this.statut,
    required this.message,
    required this.scoreConfiance,
    required this.verifieEnBase,
    this.medicament,
    this.lectureIa,
    required this.alertes,
    required this.dureeTotaleMs,
  });

  bool get estReconnu => statut == 'RECONNU';

  /// La fiche à afficher : celle de la base si elle existe, sinon la lecture de l'IA.
  MedicamentInfo? get ficheAffichee => medicament ?? lectureIa;

  factory ScanResultat.depuisJson(Map<String, dynamic> json) => ScanResultat(
        id: json['id'] as int,
        statut: json['statut'] ?? '',
        message: json['message'] ?? '',
        scoreConfiance: enDouble(json['scoreConfiance']) ?? 0,
        verifieEnBase: json['verifieEnBase'] == true,
        medicament: json['medicament'] == null ? null : MedicamentInfo.depuisJson(json['medicament']),
        lectureIa: json['lectureIa'] == null ? null : MedicamentInfo.depuisJson(json['lectureIa']),
        alertes: listeDeTextes(json['alertes']),
        dureeTotaleMs: (json['dureeTotaleMs'] as num?)?.toInt() ?? 0,
      );
}

/// Une ligne de GET /api/scans.
class ScanResume {
  final int id;
  final DateTime? dateScan;
  final String statut;
  final String? medicament;
  final double? scoreConfiance;

  const ScanResume({required this.id, this.dateScan, required this.statut, this.medicament, this.scoreConfiance});

  factory ScanResume.depuisJson(Map<String, dynamic> json) => ScanResume(
        id: json['id'] as int,
        dateScan: enDate(json['dateScan']),
        statut: json['statut'] ?? '',
        medicament: json['medicament'],
        scoreConfiance: enDouble(json['scoreConfiance']),
      );
}