class MedecinPublic {
  final int id;
  final String nom;
  final String prenom;
  final String? specialite;
  final String? etablissement;

  const MedecinPublic({required this.id, required this.nom, required this.prenom, this.specialite, this.etablissement});

  factory MedecinPublic.depuisJson(Map<String, dynamic> json) => MedecinPublic(
        id: json['id'] as int,
        nom: json['nom'] ?? '',
        prenom: json['prenom'] ?? '',
        specialite: json['specialite'],
        etablissement: json['etablissement'],
      );

  String get nomAffiche => 'Dr $prenom $nom';
}