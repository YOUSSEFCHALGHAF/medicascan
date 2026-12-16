import 'dart:io';

import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:provider/provider.dart';

import '../../models/scan.dart';
import '../../services/scan_service.dart';
import '../../widgets/commun.dart';

class ScanScreen extends StatefulWidget {
  const ScanScreen({super.key});

  @override
  State<ScanScreen> createState() => _ScanScreenState();
}

class _ScanScreenState extends State<ScanScreen> {
  final _picker = ImagePicker();
  File? _image;
  ScanResultat? _resultat;
  bool _analyseEnCours = false;
  bool _confirme = false;

  Future<void> _choisirImage(ImageSource source) async {
    // maxWidth + imageQuality : photo réduite et compressée en JPEG (bien sous 10 Mo)
    final photo = await _picker.pickImage(source: source, maxWidth: 2000, imageQuality: 85);
    if (photo == null) return; // l'utilisateur a annulé
    setState(() {
      _image = File(photo.path);
      _resultat = null;
      _confirme = false;
    });
    await _analyser();
  }

  Future<void> _analyser() async {
    final scanService = context.read<ScanService>();
    setState(() => _analyseEnCours = true);
    try {
      final resultat = await scanService.scanner(_image!.path);
      if (mounted) setState(() => _resultat = resultat);
    } catch (e) {
      if (mounted) afficherErreur(context, e);
    } finally {
      if (mounted) setState(() => _analyseEnCours = false);
    }
  }

  Future<void> _ajouterAuxTraitements() async {
    final scanService = context.read<ScanService>();
    final controleur = TextEditingController();
    final posologie = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Ajouter à mes traitements'),
        content: TextField(
          controller: controleur,
          decoration: const InputDecoration(
              labelText: 'Posologie (facultatif)', hintText: 'ex. 1 comprimé matin et soir'),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Annuler')),
          FilledButton(onPressed: () => Navigator.pop(ctx, controleur.text), child: const Text('Confirmer')),
        ],
      ),
    );
    if (posologie == null) return; // annulé

    try {
      await scanService.confirmer(_resultat!.id, posologie.trim().isEmpty ? null : posologie.trim());
      if (!mounted) return;
      setState(() => _confirme = true);
      afficherSucces(context, 'Médicament ajouté à vos traitements en cours');
    } catch (e) {
      if (mounted) afficherErreur(context, e);
    }
  }

  void _recommencer() => setState(() {
        _image = null;
        _resultat = null;
        _confirme = false;
      });

  @override
  Widget build(BuildContext context) {
    if (_image == null) return _accueil(context);

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        ClipRRect(
          borderRadius: BorderRadius.circular(12),
          child: Image.file(_image!, height: 220, fit: BoxFit.cover),
        ),
        const SizedBox(height: 16),
        if (_analyseEnCours) ...[
          const LinearProgressIndicator(),
          const SizedBox(height: 12),
          const Text(
            "Lecture du texte (OCR) puis analyse par l'IA locale...\nCela peut prendre jusqu'à une minute.",
            textAlign: TextAlign.center,
          ),
        ],
        if (_resultat != null)
          _CarteResultat(resultat: _resultat!, confirme: _confirme, onAjouter: _ajouterAuxTraitements),
        const SizedBox(height: 16),
        if (!_analyseEnCours)
          OutlinedButton.icon(
            onPressed: _recommencer,
            icon: const Icon(Icons.refresh),
            label: const Text('Nouveau scan'),
          ),
      ],
    );
  }

  Widget _accueil(BuildContext context) {
    return Center(
      child: SingleChildScrollView(
        padding: const EdgeInsets.all(24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Icon(Icons.document_scanner, size: 96, color: Theme.of(context).colorScheme.primary),
            const SizedBox(height: 16),
            Text('Photographiez la face avant de la boîte',
                textAlign: TextAlign.center, style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: 8),
            const Text(
              'Bonne lumière, boîte bien de face, texte net et lisible.',
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 32),
            FilledButton.icon(
              onPressed: () => _choisirImage(ImageSource.camera),
              icon: const Icon(Icons.photo_camera),
              label: const Text('Prendre une photo'),
            ),
            const SizedBox(height: 12),
            OutlinedButton.icon(
              onPressed: () => _choisirImage(ImageSource.gallery),
              icon: const Icon(Icons.photo_library),
              label: const Text('Choisir dans la galerie'),
            ),
          ],
        ),
      ),
    );
  }
}

/// Affichage du résultat d'un scan : alertes d'abord, puis la fiche.
class _CarteResultat extends StatelessWidget {
  final ScanResultat resultat;
  final bool confirme;
  final VoidCallback onAjouter;

  const _CarteResultat({required this.resultat, required this.confirme, required this.onAjouter});

  @override
  Widget build(BuildContext context) {
    final fiche = resultat.ficheAffichee;
    final couleur = !resultat.estReconnu
        ? Colors.red
        : (resultat.verifieEnBase ? Colors.green : Colors.orange);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        // 1. Les alertes en premier : la sécurité du patient avant tout
        ...resultat.alertes.map((a) => CarteAlerte(a)),

        // 2. La fiche
        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(children: [
                  Icon(resultat.estReconnu ? Icons.check_circle : Icons.help_outline, color: couleur),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(libelleStatut(resultat.statut),
                        style: Theme.of(context).textTheme.titleMedium),
                  ),
                ]),
                const SizedBox(height: 8),
                Text(resultat.message),
                if (fiche != null && resultat.estReconnu) ...[
                  const Divider(height: 24),
                  Text(fiche.nomCommercial ?? '?', style: Theme.of(context).textTheme.headlineSmall),
                  if (!resultat.verifieEnBase) const Chip(label: Text('Non vérifié dans la base')),
                  _ligne('DCI', fiche.dci),
                  _ligne('Dosage', fiche.dosage),
                  _ligne('Forme', fiche.forme),
                  _ligne('Laboratoire', fiche.laboratoire),
                  const SizedBox(height: 12),
                  Text('Confiance : ${(resultat.scoreConfiance * 100).round()} %'),
                  const SizedBox(height: 4),
                  LinearProgressIndicator(value: resultat.scoreConfiance, color: couleur),
                  const SizedBox(height: 4),
                  Text('Analysé en ${(resultat.dureeTotaleMs / 1000).toStringAsFixed(1)} s',
                      style: Theme.of(context).textTheme.bodySmall),
                ],
              ],
            ),
          ),
        ),

        // 3. Action : seulement pour un médicament vérifié dans la base
        if (resultat.estReconnu && resultat.verifieEnBase)
          FilledButton.icon(
            onPressed: confirme ? null : onAjouter,
            icon: Icon(confirme ? Icons.check : Icons.add),
            label: Text(confirme ? 'Ajouté à mes traitements' : 'Ajouter à mes traitements'),
          ),
      ],
    );
  }

  Widget _ligne(String libelle, String? valeur) => valeur == null
      ? const SizedBox.shrink()
      : Padding(padding: const EdgeInsets.only(top: 4), child: Text('$libelle : $valeur'));
}