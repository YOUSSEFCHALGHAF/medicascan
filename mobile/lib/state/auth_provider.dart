import 'package:flutter/foundation.dart';

import '../core/api_client.dart';
import '../core/navigation.dart';
import '../models/utilisateur.dart';
import '../services/auth_service.dart';

enum EtatSession { chargement, deconnecte, connecte }

/// État de la session, partagé par toute l'application.
/// notifyListeners() redessine automatiquement les écrans qui l'écoutent.
class AuthProvider extends ChangeNotifier {
  final AuthService _authService;

  EtatSession etat = EtatSession.chargement;
  Utilisateur? utilisateur;

  AuthProvider(this._authService, ApiClient api) {
    // Jeton expiré détecté par le client API : retour à la connexion
    api.onSessionExpiree = () => _changer(null);
  }

  /// Au lancement : reprendre la session si un jeton valide est enregistré.
  Future<void> initialiser() async {
    try {
      _changer(await _authService.utilisateurCourant());
    } catch (_) {
      await _authService.deconnecter();
      _changer(null);
    }
  }

  Future<void> connecter(String email, String motDePasse) async {
    _changer(await _authService.connecter(email, motDePasse));
  }

  Future<void> inscrire({
    required String nom,
    required String prenom,
    required String email,
    required String motDePasse,
  }) async {
    _changer(await _authService.inscrire(
        nom: nom, prenom: prenom, email: email, motDePasse: motDePasse));
  }

  Future<void> deconnecter() async {
    await _authService.deconnecter();
    _changer(null);
  }

  void _changer(Utilisateur? nouvelUtilisateur) {
    utilisateur = nouvelUtilisateur;
    etat = nouvelUtilisateur == null ? EtatSession.deconnecte : EtatSession.connecte;
    revenirALaRacine(); // ferme les écrans ouverts par-dessus
    notifyListeners();
  }
}