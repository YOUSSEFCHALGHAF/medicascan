import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../services/anamnese_service.dart';
import '../../widgets/commun.dart';
import 'anamnese_detail_screen.dart';

class AnamneseFormScreen extends StatefulWidget {
  const AnamneseFormScreen({super.key});

  @override
  State<AnamneseFormScreen> createState() => _AnamneseFormScreenState();
}

class _AnamneseFormScreenState extends State<AnamneseFormScreen> {
  final _formulaire = GlobalKey<FormState>();

  // Les clés sont exactement les noms des champs de AnamneseRequest (backend)
  final _champs = {
    'motifConsultation': TextEditingController(),
    'symptomes': TextEditingController(),
    'antecedentsPersonnels': TextEditingController(),
    'antecedentsFamiliaux': TextEditingController(),
    'modeDeVie': TextEditingController(),
    'texteLibre': TextEditingController(),
  };

  bool _envoi = false;
  String _etape = '';

  @override
  void dispose() {
    for (final c in _champs.values) {
      c.dispose();
    }
    super.dispose();
  }

  Future<void> _enregistrer({required bool soumettre}) async {
    if (!_formulaire.currentState!.validate()) return;

    // On récupère ce dont on a besoin AVANT les await
    final service = context.read<AnamneseService>();
    final navigateur = Navigator.of(context);
    final messager = ScaffoldMessenger.of(context);

    setState(() {
      _envoi = true;
      _etape = 'Enregistrement...';
    });

    try {
      final donnees = _champs.map(
          (cle, c) => MapEntry(cle, c.text.trim().isEmpty ? null : c.text.trim()));
      final anamnese = await service.creer(donnees);

      if (soumettre) {
        if (mounted) setState(() => _etape = "Analyse par l'IA locale... (une à deux minutes)");
        try {
          await service.soumettre(anamnese.id);
        } catch (e) {
          // L'anamnèse est enregistrée : l'analyse pourra être relancée depuis le détail
          messager.showSnackBar(SnackBar(content: Text("Anamnèse enregistrée, mais l'analyse a échoué : $e")));
        }
      }

      navigateur.pushReplacement(
          MaterialPageRoute(builder: (_) => AnamneseDetailScreen(anamneseId: anamnese.id)));
    } catch (e) {
      if (mounted) {
        afficherErreur(context, e);
        setState(() => _envoi = false);
      }
    }
  }

  Widget _champ(String cle, String libelle, {String? aide, int lignes = 3, bool obligatoire = false}) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 16),
      child: TextFormField(
        controller: _champs[cle],
        minLines: 1,
        maxLines: lignes,
        maxLength: obligatoire ? 255 : 4000,
        decoration: InputDecoration(
          labelText: obligatoire ? '$libelle *' : libelle,
          hintText: aide,
          border: const OutlineInputBorder(),
        ),
        validator: obligatoire
            ? (v) => (v == null || v.trim().isEmpty) ? 'Champ obligatoire' : null
            : null,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Nouvelle anamnèse')),
      body: Form(
        key: _formulaire,
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            const Card(
              child: ListTile(
                leading: Icon(Icons.privacy_tip_outlined),
                subtitle: Text(
                    'Vos allergies et traitements en cours sont joints automatiquement. '
                    "Votre nom n'est jamais transmis à l'IA. La synthèse sera relue par votre médecin."),
              ),
            ),
            const SizedBox(height: 16),
            _champ('motifConsultation', 'Motif de consultation',
                aide: 'ex. Toux et fièvre depuis 3 jours', lignes: 2, obligatoire: true),
            _champ('symptomes', 'Symptômes', aide: 'Lesquels ? Depuis quand ? Quelle intensité ?', lignes: 5),
            _champ('antecedentsPersonnels', 'Antécédents personnels',
                aide: 'Maladies, opérations, hospitalisations'),
            _champ('antecedentsFamiliaux', 'Antécédents familiaux'),
            _champ('modeDeVie', 'Mode de vie', aide: 'Tabac, alcool, activité physique, travail'),
            _champ('texteLibre', 'Autres remarques', lignes: 4),
            if (_envoi) ...[
              const LinearProgressIndicator(),
              const SizedBox(height: 8),
              Text(_etape, textAlign: TextAlign.center),
              const SizedBox(height: 16),
            ],
            FilledButton.icon(
              onPressed: _envoi ? null : () => _enregistrer(soumettre: true),
              icon: const Icon(Icons.send),
              label: const Text('Envoyer pour analyse'),
            ),
            const SizedBox(height: 8),
            OutlinedButton(
              onPressed: _envoi ? null : () => _enregistrer(soumettre: false),
              child: const Text('Enregistrer comme brouillon'),
            ),
          ],
        ),
      ),
    );
  }
}