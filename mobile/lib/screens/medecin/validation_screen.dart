import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../models/anamnese.dart';
import '../../services/anamnese_service.dart';
import '../../widgets/commun.dart';

class ValidationScreen extends StatefulWidget {
  final int anamneseId;
  const ValidationScreen({required this.anamneseId, super.key});

  @override
  State<ValidationScreen> createState() => _ValidationScreenState();
}

class _ValidationScreenState extends State<ValidationScreen> {
  late Future<Anamnese> _chargement;
  final _correction = TextEditingController();
  String? _urgence; // niveau choisi par le médecin (prérempli avec celui de l'IA)
  bool _envoi = false;

  @override
  void initState() {
    super.initState();
    _chargement = context.read<AnamneseService>().detailMedecin(widget.anamneseId).then((a) {
      _urgence = a.synthese?.niveauUrgence;
      return a;
    });
  }

  @override
  void dispose() {
    _correction.dispose();
    super.dispose();
  }

  Future<void> _valider(Synthese synthese) async {
    final service = context.read<AnamneseService>();
    final navigateur = Navigator.of(context);

    final confirme = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Valider la synthèse ?'),
        content: const Text(
            'Le patient pourra lire la synthèse et votre correction. Cette action est définitive.'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Annuler')),
          FilledButton(onPressed: () => Navigator.pop(ctx, true), child: const Text('Valider')),
        ],
      ),
    );
    if (confirme != true) return;

    setState(() => _envoi = true);
    try {
      final texte = _correction.text.trim();
      await service.valider(synthese.id,
          correction: texte.isEmpty ? null : texte, niveauUrgence: _urgence);
      if (!mounted) return;
      afficherSucces(context, 'Synthèse validée');
      navigateur.pop(true); // true : la file d'attente doit se rafraîchir
    } catch (e) {
      if (mounted) {
        afficherErreur(context, e);
        setState(() => _envoi = false);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Synthèse à valider')),
      body: FutureBuilder<Anamnese>(
        future: _chargement,
        builder: (context, snap) {
          if (snap.connectionState != ConnectionState.done) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snap.hasError) return EtatVide(Icons.cloud_off, snap.error.toString());

          final a = snap.data!;
          final s = a.synthese;
          final saisie = <String, String?>{
            'Motif': a.motifConsultation,
            'Symptômes': a.symptomes,
            'Antécédents personnels': a.antecedentsPersonnels,
            'Antécédents familiaux': a.antecedentsFamiliaux,
            'Mode de vie': a.modeDeVie,
            'Remarques': a.texteLibre,
          }..removeWhere((_, valeur) => valeur == null || valeur.isEmpty);

          return ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Card(
                child: ListTile(
                  leading: const CircleAvatar(child: Icon(Icons.person)),
                  title: Text(a.patient),
                  subtitle: Text(
                      '${a.agePatient != null ? '${a.agePatient} ans · ' : ''}${formaterDate(a.dateCreation)}'),
                ),
              ),
              if (s == null)
                const EtatVide(Icons.hourglass_empty, 'Pas encore de synthèse pour cette anamnèse.')
              else ...[
                // 1. Alertes des règles déterministes
                ...s.alertes.map((t) => CarteAlerte(t)),
                // 2. Urgence et confiance de l'IA
                Row(children: [
                  BadgeUrgence(s.niveauUrgence),
                  const Spacer(),
                  if (s.scoreConfiance != null)
                    Text('Confiance IA : ${(s.scoreConfiance! * 100).round()} %',
                        style: Theme.of(context).textTheme.bodySmall),
                ]),
                // 3. Synthèse structurée
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(children: [
                          const Icon(Icons.smart_toy_outlined, size: 20),
                          const SizedBox(width: 8),
                          Expanded(
                            child: Text("Résumé généré par l'IA (${s.modeleIa ?? 'modèle local'})",
                                style: Theme.of(context).textTheme.titleMedium),
                          ),
                        ]),
                        const SizedBox(height: 8),
                        Text(s.resume),
                      ],
                    ),
                  ),
                ),
                SectionListe('Symptômes', s.symptomes, icone: Icons.sick_outlined),
                SectionListe('Antécédents', s.antecedents, icone: Icons.history_edu),
                SectionListe('Facteurs de risque', s.facteursDeRisque, icone: Icons.trending_up),
                SectionListe('Points de vigilance', s.pointsDeVigilance, icone: Icons.visibility),
                SectionListe('Questions à poser', s.questionsASuggerer, icone: Icons.help_outline),
                // 4. Texte original, pour comparer avec la synthèse
                Card(
                  child: ExpansionTile(
                    leading: const Icon(Icons.edit_note),
                    title: const Text('Saisie originale du patient'),
                    children: saisie.entries
                        .map((e) => ListTile(dense: true, title: Text(e.key), subtitle: Text(e.value!)))
                        .toList(),
                  ),
                ),
                const Divider(height: 32),
                // 5. Validation
                if (s.validee)
                  Card(
                    color: Colors.green.shade50,
                    child: ListTile(
                      leading: Icon(Icons.verified, color: Colors.green.shade700),
                      title: Text('Validée par ${s.medecinValidateur ?? 'un médecin'}'),
                      subtitle: s.correctionMedecin == null ? null : Text(s.correctionMedecin!),
                    ),
                  )
                else ...[
                  Text('Votre validation', style: Theme.of(context).textTheme.titleMedium),
                  const SizedBox(height: 8),
                  const Text("Niveau d'urgence retenu"),
                  const SizedBox(height: 8),
                  SegmentedButton<String>(
                    segments: const [
                      ButtonSegment(value: 'FAIBLE', label: Text('Faible')),
                      ButtonSegment(value: 'MOYEN', label: Text('Moyen')),
                      ButtonSegment(value: 'ELEVE', label: Text('Élevé')),
                    ],
                    selected: {_urgence ?? 'MOYEN'},
                    onSelectionChanged: (choix) => setState(() => _urgence = choix.first),
                  ),
                  const SizedBox(height: 16),
                  TextField(
                    controller: _correction,
                    minLines: 3,
                    maxLines: 8,
                    maxLength: 4000,
                    decoration: const InputDecoration(
                      labelText: 'Correction ou commentaire (facultatif)',
                      hintText: 'Visible par le patient après validation',
                      border: OutlineInputBorder(),
                    ),
                  ),
                  if (_envoi) const LinearProgressIndicator(),
                  const SizedBox(height: 8),
                  FilledButton.icon(
                    onPressed: _envoi ? null : () => _valider(s),
                    icon: const Icon(Icons.verified),
                    label: const Text('Valider la synthèse'),
                  ),
                ],
              ],
            ],
          );
        },
      ),
    );
  }
}