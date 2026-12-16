import 'package:dio/dio.dart';

import '../core/api_client.dart';
import '../models/scan.dart';

class ScanService {
  final ApiClient api;
  ScanService(this.api);

  /// Envoie la photo en multipart/form-data (champ "image"), comme dans Postman.
  Future<ScanResultat> scanner(String cheminImage) async {
    final estPng = cheminImage.toLowerCase().endsWith('.png');
    final formulaire = FormData.fromMap({
      'image': await MultipartFile.fromFile(
        cheminImage,
        filename: estPng ? 'scan.png' : 'scan.jpg',
        // Le backend n'accepte que image/jpeg et image/png : on précise le type
        contentType: DioMediaType('image', estPng ? 'png' : 'jpeg'),
      ),
    });
    final data = await api.post('/api/scans', donnees: formulaire);
    return ScanResultat.depuisJson(data);
  }

  Future<List<ScanResume>> historique() async {
    final data = await api.get('/api/scans') as List;
    return data.map((e) => ScanResume.depuisJson(e)).toList();
  }

  Future<void> confirmer(int scanId, String? posologie) async {
    await api.put('/api/scans/$scanId/confirmation', donnees: {'posologie': posologie});
  }
}