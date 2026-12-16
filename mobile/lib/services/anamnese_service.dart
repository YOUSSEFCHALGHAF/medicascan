import '../core/api_client.dart';
import '../models/anamnese.dart';
import '../models/medecin.dart';

class AnamneseService {
  final ApiClient api;
  AnamneseService(this.api);

  // ---------- Patient ----------

  Future<List<AnamneseResume>> mesAnamneses() async {
    final data = await api.get('/api/anamneses') as List;
    return data.map((e) => AnamneseResume.depuisJson(e)).toList();
  }

  Future<Anamnese> detail(int id) async =>
      Anamnese.depuisJson(await api.get('/api/anamneses/$id'));

  Future<Anamnese> creer(Map<String, String?> champs) async =>
      Anamnese.depuisJson(await api.post('/api/anamneses', donnees: champs));

  /// Peut prendre plus d'une minute : le backend appelle le LLM local.
  Future<Anamnese> soumettre(int id) async =>
      Anamnese.depuisJson(await api.post('/api/anamneses/$id/soumission'));

  Future<List<MedecinPublic>> annuaire() async {
    final data = await api.get('/api/annuaire/medecins') as List;
    return data.map((e) => MedecinPublic.depuisJson(e)).toList();
  }

  Future<void> partager({required int medecinId, required int anamneseId}) async {
    await api.post('/api/patients/me/partages',
        donnees: {'medecinId': medecinId, 'anamneseId': anamneseId});
  }

  // ---------- Médecin ----------

  Future<List<AnamneseResume>> fileAttente() async {
    final data = await api.get('/api/medecin/anamneses/a-valider') as List;
    return data.map((e) => AnamneseResume.depuisJson(e)).toList();
  }

  Future<Anamnese> detailMedecin(int id) async =>
      Anamnese.depuisJson(await api.get('/api/medecin/anamneses/$id'));

  Future<Anamnese> valider(int syntheseId, {String? correction, String? niveauUrgence}) async {
    final data = await api.put('/api/syntheses/$syntheseId/validation', donnees: {
      'correction': correction,
      'niveauUrgence': niveauUrgence,
    });
    return Anamnese.depuisJson(data);
  }
}