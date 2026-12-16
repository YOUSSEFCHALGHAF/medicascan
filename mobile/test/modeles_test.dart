import 'package:flutter_test/flutter_test.dart';
import 'package:medicascan/core/api_exception.dart';
import 'package:medicascan/models/scan.dart';

void main() {
  test("Lecture d'une réponse de scan vérifié dans la base", () {
    final r = ScanResultat.depuisJson({
      'id': 1,
      'statut': 'RECONNU',
      'message': 'OK',
      'scoreConfiance': 0.9,
      'verifieEnBase': true,
      'medicament': {'nomCommercial': 'Doliprane', 'dosage': '1000 mg'},
      'lectureIa': {'nomCommercial': 'D0liprane'},
      'alertes': [],
      'dureeTotaleMs': 4200,
    });
    expect(r.estReconnu, isTrue);
    // La fiche de la base est prioritaire sur la lecture de l'IA
    expect(r.ficheAffichee?.nomCommercial, 'Doliprane');
  });

  test('Message complet avec les erreurs de validation', () {
    final e = ApiException('Certaines données sont invalides',
        statut: 400, details: {'email': "Format d'e-mail invalide"});
    expect(e.messageComplet, contains("Format d'e-mail invalide"));
  });
}