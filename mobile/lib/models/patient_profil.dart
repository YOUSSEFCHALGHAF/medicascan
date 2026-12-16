/// Réponse de GET /api/patients/me, simplifiée pour l'affichage.
class PatientProfil {
  final String nomComplet;
  final int? age;
  final String? groupeSanguin;
  final List<String> allergies; // "Pénicilline (SEVERE)"
  final List<String> traitements; // "Doliprane 1000 mg - 1 comprimé si douleur"

  const PatientProfil({
    required this.nomComplet,
    this.age,
    this.groupeSanguin,
    required this.allergies,
    required this.traitements,
  });

  factory PatientProfil.depuisJson(Map<String, dynamic> json) {
    final allergies = (json['allergies'] as List? ?? [])
        .map((a) => '${a['substance']} (${a['severite'] ?? '?'})')
        .toList();
    final traitements = (json['traitements'] as List? ?? [])
        .where((t) => t['actif'] == true)
        .map((t) => '${t['medicament']} ${t['dosage'] ?? ''}'
            '${t['posologie'] == null ? '' : ' - ${t['posologie']}'}')
        .toList();
    return PatientProfil(
      nomComplet: '${json['prenom']} ${json['nom']}',
      age: json['age'] as int?,
      groupeSanguin: json['groupeSanguin'],
      allergies: allergies,
      traitements: traitements,
    );
  }
}