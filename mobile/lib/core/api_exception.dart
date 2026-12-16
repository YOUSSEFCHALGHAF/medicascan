import 'package:dio/dio.dart';

import '../config/app_config.dart';

/// Erreur d'API lisible par l'utilisateur.
/// Lit le format ErreurResponse du backend : { statut, message, details, ... }
class ApiException implements Exception {
  final int? statut;
  final String message;
  final Map<String, String> details;

  ApiException(this.message, {this.statut, this.details = const {}});

  factory ApiException.depuisDio(DioException e) {
    // 1. Le serveur n'a pas pu être joint
    switch (e.type) {
      case DioExceptionType.connectionTimeout:
      case DioExceptionType.connectionError:
        return ApiException(
          'Impossible de joindre le serveur ${AppConfig.apiUrl}. '
          'Vérifiez que le backend est lancé et que l\'adresse est correcte.',
        );
      case DioExceptionType.sendTimeout:
      case DioExceptionType.receiveTimeout:
        return ApiException('Le serveur met trop de temps à répondre. Réessayez.');
      default:
        break;
    }

    // 2. Le serveur a répondu avec une erreur au format ErreurResponse
    final reponse = e.response;
    final corps = reponse?.data;
    if (corps is Map<String, dynamic>) {
      final details = <String, String>{};
      final brut = corps['details'];
      if (brut is Map) {
        brut.forEach((cle, valeur) => details['$cle'] = '$valeur');
      }
      return ApiException(
        corps['message']?.toString() ?? 'Erreur inconnue',
        statut: reponse?.statusCode,
        details: details,
      );
    }

    // 3. Autre cas
    return ApiException(
      'Erreur réseau (${reponse?.statusCode ?? 'sans code'})',
      statut: reponse?.statusCode,
    );
  }

  /// Message + détail champ par champ (erreurs de validation 400).
  String get messageComplet => details.isEmpty
      ? message
      : '$message\n${details.values.map((d) => '• $d').join('\n')}';

  @override
  String toString() => message;
}