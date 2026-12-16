import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../models/anamnese.dart';
import '../../models/medecin.dart';
import '../../services/anamnese_service.dart';
import '../../widgets/commun.dart';

class AnamneseDetailScreen extends StatefulWidget {
  final int anamneseId;
  const AnamneseDetailScreen({required this.anamneseId, super.key});

  @override
  State<AnamneseDetailScreen> createState() => _AnamneseDetailScreenState();
}

class _AnamneseDetailScreenState extends State<AnamneseDetailScreen> {
  late Future<Anamnese> _chargement;
  bool _action = false;

  @override
  void initState() {
    super.initState();
    _chargement = context.read<AnamneseService>().detail(widget.anamneseId);
  }

  void _recharger() {
    setState(() {
      _chargement = context.read<AnamneseService>().detail(widget.anamneseId);
    });
  }

  /// Envoi (brouillon) ou relance de l'analyse (statut SOUMISE après un échec).
  Future<void> _soumettre() async {
    final service = context.read<AnamneseService>();
    setState(() => _action = true);
    try {
      await service.soumettre(widget.anamneseId);
      if (mounted) _recharger();
    } catch (e) {
      if (mounted) afficherErreur(context, e);
    } finally {
      if (mounted) setState(() => _action = false);
    }
  }

  Future<void> _partager() async {
    final service = context.read<AnamneseService>();
    final List<MedecinPublic> medecins;
    try {
      medecins = await service.annuaire();
    } catch (e) {
      if (mounted) afficherErreur(context, e);
      return;
    }
    if (!mounted) return;

    final choisi = await showModalBottomSheet<MedecinPublic>(
      context: context,
      builder: (ctx) => SafeArea(
        child: ListView(
          shrinkWrap: true,
          children: [
            const ListTile(
              title: Text('Partager avec un médecin'),
              subtitle: Text('Il pourra consulter votre dossier et cette anamnèse.'),
            ),
            ...medecins.map((m) => ListTile(
                  leading: const Icon(Icons.medical_services_outlined),
                  title: Text(m.nomAffiche),
                  subtitle: Text([m.specialite, m.etablissement].whereType<String>().join(' · ')),
                  onTap: () => Navigator.pop(ctx, m),
                )),
          ],
        ),
      ),
    );
    if (choisi == null) return;

    try {
      await service.partager(medecinId: choisi.id, anamneseId: widget.anamneseId);
      if (mounted) afficherSucces(context, 'Dossier partagé avec ${choisi.nomAffiche}');
    } catch (e) {
      if (mounted) afficherErreur(context, e); // ex. 409 "déjà partagée"
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Anamnèse')),
      body: FutureBuilder<Anamnese>(
        future: _chargement,
        builder: (context, snap) {
          if (snap.connectionState != ConnectionState.done) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snap.hasError) return EtatVide(Icons.cloud_off, snap.error.toString());

          final a = snap.data!;
          final s = a.synthese; // non null seulement après validation par le médecin
          final saisie = <String>[
            if (a.symptomes != null) 'Symptômes : ${a.symptomes}',
            if (a.antecedentsPersonnels != null) 'Antécédents personnels : ${a.antecedentsPersonnels}',
            if (a.antecedentsFamiliaux != null) 'Antécédents familiaux : ${a.antecedentsFamiliaux}',
            if (a.modeDeVie != null) 'Mode de vie : ${a.modeDeVie}',
            if (a.texteLibre != null) 'Remarques : ${a.texteLibre}',
          ];

          return ListView(
            padding: const EdgeInsets.all(16),
            children: [
              // Message d'urgence (SAMU 190) : toujours en premier
              if (a.messageUrgence != null) CarteAlerte(a.messageUrgence!, icone: Icons.local_hospital),
              Card(
                child: ListTile(
                  title: Text(a.motifConsultation),
                  subtitle: Text('${formaterDate(a.dateCreation)}\n${libelleStatut(a.statut)}'),
                  isThreeLine: true,
                ),
              ),
              if (s != null) ...[
                Card(
                  color: Colors.green.shade50,
                  child: ListTile(
                    leading: Icon(Icons.verified, color: Colors.green.shade700),
                    title: Text('Validée par ${s.medecinValidateur ?? 'votre médecin'}'),
                    subtitle: s.correctionMedecin == null ? null : Text(s.correctionMedecin!),
                  ),
                ),
                Align(alignment: Alignment.centerLeft, child: BadgeUrgence(s.niveauUrgence)),
                SectionListe('Résumé', [s.resume], icone: Icons.summarize),
                SectionListe('Symptômes', s.symptomes, icone: Icons.sick_outlined),
                SectionListe('Questions que votre médecin pourra vous poser', s.questionsASuggerer,
                    icone: Icons.help_outline),
              ] else if (a.statut == 'ANALYSEE')
                const Card(
                  child: ListTile(
                    leading: Icon(Icons.hourglass_top),
                    title: Text('Analyse terminée'),
                    subtitle: Text('Votre médecin va relire et valider la synthèse.'),
                  ),
                )
              else if (a.statut == 'SOUMISE')
                const Card(
                  child: ListTile(
                    leading: Icon(Icons.error_outline),
                    title: Text("L'analyse n'a pas abouti"),
                    subtitle: Text('Relancez-la quand le serveur est disponible.'),
                  ),
                ),
              SectionListe('Ce que vous avez écrit', saisie, icone: Icons.edit_note),
              const SizedBox(height: 16),
              if (_action) ...[
                const LinearProgressIndicator(),
                const SizedBox(height: 8),
                const Text("Analyse par l'IA locale en cours...", textAlign: TextAlign.center),
                const SizedBox(height: 8),
              ],
              if (a.estBrouillon || a.statut == 'SOUMISE')
                FilledButton.icon(
                  onPressed: _action ? null : _soumettre,
                  icon: const Icon(Icons.send),
                  label: Text(a.estBrouillon ? 'Envoyer pour analyse' : "Relancer l'analyse"),
                ),
              if (!a.estBrouillon) ...[
                const SizedBox(height: 8),
                OutlinedButton.icon(
                  onPressed: _action ? null : _partager,
                  icon: const Icon(Icons.share),
                  label: const Text('Partager avec un médecin'),
                ),
              ],
            ],
          );
        },
      ),
    );
  }
}