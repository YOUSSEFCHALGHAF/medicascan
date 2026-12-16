import '../core/api_client.dart';
import '../models/patient_profil.dart';

class PatientService {
  final ApiClient api;
  PatientService(this.api);

  Future<PatientProfil> profil() async =>
      PatientProfil.depuisJson(await api.get('/api/patients/me'));
}