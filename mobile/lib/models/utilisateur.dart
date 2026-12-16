class Utilisateur {
  final int id;
  final String nom;
  final String prenom;
  final String email;
  final String role; // PATIENT, MEDECIN ou ADMIN

  const Utilisateur({
    required this.id,
    required this.nom,
    required this.prenom,
    required this.email,
    required this.role,
  });

  factory Utilisateur.depuisJson(Map<String, dynamic> json) => Utilisateur(
        id: json['id'] as int,
        nom: json['nom'] ?? '',
        prenom: json['prenom'] ?? '',
        email: json['email'] ?? '',
        role: json['role'] ?? '',
      );

  String get nomComplet => '$prenom $nom';
  bool get estPatient => role == 'PATIENT';
  bool get estMedecin => role == 'MEDECIN';
}