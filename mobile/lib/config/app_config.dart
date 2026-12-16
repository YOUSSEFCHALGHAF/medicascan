/// Paramètres globaux de l'application.
class AppConfig {
  /// Adresse du backend Spring Boot.
  /// - Émulateur Android : `http://10.0.2.2:8081` désigne le PC hôte.
  /// - Vrai téléphone : `--dart-define=API_URL=http://IP_DU_PC:8081`
  ///   (sinon, l'adresse Wi-Fi du PC ci-dessous est utilisée).
  static const String apiUrl = String.fromEnvironment(
    'API_URL',
    defaultValue: 'http://192.168.3.109:8081',
  );

  /// Un scan ou une synthèse par l'IA locale peut prendre plus d'une minute.
  static const Duration delaiReponseIa = Duration(minutes: 3);
}