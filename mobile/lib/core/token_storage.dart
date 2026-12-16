import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Garde le jeton JWT dans le stockage chiffré du téléphone.
class TokenStorage {
  static const _cle = 'jwt';
  final FlutterSecureStorage _stockage = FlutterSecureStorage();

  Future<String?> lire() => _stockage.read(key: _cle);

  Future<void> enregistrer(String token) => _stockage.write(key: _cle, value: token);

  Future<void> supprimer() => _stockage.delete(key: _cle);
}