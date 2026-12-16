import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../models/anamnese.dart';
import '../../services/anamnese_service.dart';
import '../../state/auth_provider.dart';
import '../../widgets/commun.dart';
import 'validation_screen.dart';

/// Accueil médecin : les anamnèses à valider, les plus urgentes en premier.
class MedecinHome extends StatefulWidget {
  const MedecinHome({super.key});

  @override
  State<MedecinHome> createState() => _MedecinHomeState();
}

class _MedecinHomeState extends State<MedecinHome> {
  late Future<List<AnamneseResume>> _chargement;

  @override
  void initState() {
    super.initState();
    _chargement = context.read<AnamneseService>().fileAttente();
  }

  Future<void> _rafraichir() async {
    final futur = context.read<AnamneseService>().fileAttente();
    setState(() {
      _chargement = futur;
    });
    await futur;
  }

  Future<void> _ouvrir(AnamneseResume a) async {
    final valide = await Navigator.push<bool>(
        context, MaterialPageRoute(builder: (_) => ValidationScreen(anamneseId: a.id)));
    if (valide == true && mounted) _rafraichir(); // elle sort de la file
  }

  @override
  Widget build(BuildContext context) {
    final medecin = context.watch<AuthProvider>().utilisateur;
    return Scaffold(
      appBar: AppBar(
        title: const Text("File d'attente"),
        actions: [
          IconButton(icon: const Icon(Icons.refresh), onPressed: _rafraichir),
          IconButton(
            icon: const Icon(Icons.logout),
            onPressed: () => context.read<AuthProvider>().deconnecter(),
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: _rafraichir,
        child: FutureBuilder<List<AnamneseResume>>(
          future: _chargement,
          builder: (context, snap) {
            if (snap.connectionState != ConnectionState.done) {
              return const Center(child: CircularProgressIndicator());
            }
            if (snap.hasError) {
              return ListView(children: [EtatVide(Icons.cloud_off, snap.error.toString())]);
            }
            final file = snap.data!;
            return ListView(
              padding: const EdgeInsets.all(16),
              children: [
                Text('Bonjour Dr ${medecin?.nomComplet ?? ''}',
                    style: Theme.of(context).textTheme.titleLarge),
                Text('${file.length} anamnèse(s) à valider'),
                const SizedBox(height: 16),
                if (file.isEmpty) const EtatVide(Icons.task_alt, 'Aucune anamnèse à valider.'),
                ...file.map((a) => Card(
                      child: InkWell(
                        onTap: () => _ouvrir(a),
                        child: Padding(
                          padding: const EdgeInsets.all(12),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Row(children: [
                                Expanded(
                                  child: Text(a.patient, style: Theme.of(context).textTheme.titleMedium),
                                ),
                                BadgeUrgence(a.niveauUrgence),
                              ]),
                              Text(a.motifConsultation),
                              const SizedBox(height: 4),
                              Text(formaterDate(a.dateCreation),
                                  style: Theme.of(context).textTheme.bodySmall),
                            ],
                          ),
                        ),
                      ),
                    )),
              ],
            );
          },
        ),
      ),
    );
  }
}