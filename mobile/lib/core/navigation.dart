import 'package:flutter/material.dart';

/// Clé globale du navigateur : permet de revenir à l'écran racine
/// depuis du code qui n'a pas de BuildContext (ex. jeton expiré).
final GlobalKey<NavigatorState> navigatorKey = GlobalKey<NavigatorState>();

/// Ferme tous les écrans ouverts par-dessus l'écran racine.
void revenirALaRacine() {
  navigatorKey.currentState?.popUntil((route) => route.isFirst);
}