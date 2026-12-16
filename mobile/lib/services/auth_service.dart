import '../core/api_client.dart';
import '../models/utilisateur.dart';

class AuthService {
  final ApiClient api;
  AuthService(this.api);

  Future<Utilisateur> connecter(String email, String motDePasse) async {
    final data = await api.post('/api/auth/login',
        donnees: {'email': email, 'motDePasse': motDePasse});
    await api.tokenStorage.enregistrer(data['token'] as String);
    return Utilisateur.depuisJson(data['utilisateur']);
  }

  Future<Utilisateur> inscrire({
    required String nom,
    required String prenom,
    required String email,
    required String motDePasse,
  }) async {
    final data = await api.post('/api/auth/register', donnees: {
      'nom': nom,
      'prenom': prenom,
      'email': email,
      'motDePasse': motDePasse,
    });
    await api.tokenStorage.enregistrer(data['token'] as String);
    return Utilisateur.depuisJson(data['utilisateur']);
  }

  /// Au démarrage : si un jeton est enregistré, demande au serveur à qui il appartient.
  Future<Utilisateur?> utilisateurCourant() async {
    if (await api.tokenStorage.lire() == null) return null;
    final data = await api.get('/api/auth/me');
    return Utilisateur.depuisJson(data);
  }

  Future<void> deconnecter() => api.tokenStorage.supprimer();
}