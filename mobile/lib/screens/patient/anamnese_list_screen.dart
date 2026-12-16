import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../models/anamnese.dart';
import '../../services/anamnese_service.dart';
import '../../widgets/commun.dart';
import 'anamnese_detail_screen.dart';
import 'anamnese_form_screen.dart';

class AnamneseListScreen extends StatefulWidget {
  const AnamneseListScreen({super.key});

  @override
  State<AnamneseListScreen> createState() => _AnamneseListScreenState();
}

class _AnamneseListScreenState extends State<AnamneseListScreen> {
  late Future<List<AnamneseResume>> _chargement;

  @override
  void initState() {
    super.initState();
    _chargement = context.read<AnamneseService>().mesAnamneses();
  }

  Future<void> _rafraichir() async {
    final futur = context.read<AnamneseService>().mesAnamneses();
    setState(() {
      _chargement = futur;
    });
    await futur;
  }

  Future<void> _ouvrir(Widget ecran) async {
    await Navigator.push(context, MaterialPageRoute(builder: (_) => ecran));
    if (mounted) _rafraichir(); // la liste peut avoir changé
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _ouvrir(const AnamneseFormScreen()),
        icon: const Icon(Icons.add),
        label: const Text('Nouvelle anamnèse'),
      ),
      body: RefreshIndicator(
        onRefresh: _rafraichir,
        child: FutureBuilder<List<AnamneseResume>>(
          future: _chargement,
          builder: (context, snap) {
            if (snap.connectionState != ConnectionState.done) {
              return const Center(child: CircularProgressIndicator());
            }
            // ListView même en cas d'erreur : permet le "tirer pour rafraîchir"
            if (snap.hasError) {
              return ListView(children: [EtatVide(Icons.cloud_off, snap.error.toString())]);
            }
            final anamneses = snap.data!;
            if (anamneses.isEmpty) {
              return ListView(children: const [
                EtatVide(Icons.assignment_outlined,
                    "Aucune anamnèse.\nDécrivez vos symptômes avant votre consultation."),
              ]);
            }
            return ListView.separated(
              padding: const EdgeInsets.only(bottom: 88), // place pour le bouton flottant
              itemCount: anamneses.length,
              separatorBuilder: (_, _) => const Divider(height: 1),
              itemBuilder: (_, i) {
                final a = anamneses[i];
                return ListTile(
                  leading: const Icon(Icons.assignment),
                  title: Text(a.motifConsultation),
                  subtitle: Text('${formaterDate(a.dateCreation)} · ${libelleStatut(a.statut)}'),
                  trailing: a.niveauUrgence == null ? null : BadgeUrgence(a.niveauUrgence),
                  onTap: () => _ouvrir(AnamneseDetailScreen(anamneseId: a.id)),
                );
              },
            );
          },
        ),
      ),
    );
  }
}