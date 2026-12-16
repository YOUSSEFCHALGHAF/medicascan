import 'package:dio/dio.dart';

import '../config/app_config.dart';
import 'api_exception.dart';
import 'token_storage.dart';

/// Client HTTP unique : ajoute le jeton à chaque requête et traduit les erreurs.
class ApiClient {
  final TokenStorage tokenStorage;
  late final Dio dio;

  /// Appelé quand le serveur répond 401 sur une route protégée (jeton expiré).
  void Function()? onSessionExpiree;

  ApiClient(this.tokenStorage) {
    dio = Dio(BaseOptions(
      baseUrl: AppConfig.apiUrl,
      connectTimeout: const Duration(seconds: 10),
      sendTimeout: const Duration(seconds: 60),
      receiveTimeout: AppConfig.delaiReponseIa,
    ));

    dio.interceptors.add(InterceptorsWrapper(
      // Avant chaque requête : ajouter "Authorization: Bearer <jeton>"
      onRequest: (options, handler) async {
        final token = await tokenStorage.lire();
        if (token != null) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        handler.next(options);
      },
      // En cas d'erreur : 401 hors connexion = session expirée
      onError: (erreur, handler) async {
        final routeAuth = erreur.requestOptions.path.startsWith('/api/auth/');
        if (erreur.response?.statusCode == 401 && !routeAuth) {
          await tokenStorage.supprimer();
          onSessionExpiree?.call();
        }
        handler.next(erreur);
      },
    ));
  }

  Future<dynamic> get(String chemin) => _executer(() => dio.get(chemin));

  Future<dynamic> post(String chemin, {Object? donnees}) =>
      _executer(() => dio.post(chemin, data: donnees));

  Future<dynamic> put(String chemin, {Object? donnees}) =>
      _executer(() => dio.put(chemin, data: donnees));

  /// Exécute l'appel et transforme toute DioException en ApiException.
  Future<dynamic> _executer(Future<Response<dynamic>> Function() appel) async {
    try {
      final reponse = await appel();
      return reponse.data;
    } on DioException catch (e) {
      throw ApiException.depuisDio(e);
    }
  }
}