import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../models/scan.dart';
import '../../services/scan_service.dart';
import '../../widgets/commun.dart';

class HistoriqueScreen extends StatefulWidget {
  const HistoriqueScreen({super.key});

  @override
  State<HistoriqueScreen> createState() => _HistoriqueScreenState();
}

class _HistoriqueScreenState extends State<HistoriqueScreen> {
  late Future<List<ScanResume>> _chargement;

  @override
  void initState() {
    super.initState();
    _chargement = context.read<ScanService>().historique();
  }

  Future<void> _rafraichir() async {
    final futur = context.read<ScanService>().historique();
    setState(() {
      _chargement = futur;
    });
    await futur;
  }

  @override
  Widget build(BuildContext context) {
    return RefreshIndicator(
      onRefresh: _rafraichir,
      child: FutureBuilder<List<ScanResume>>(
        future: _chargement,
        builder: (context, snap) {
          if (snap.connectionState != ConnectionState.done) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snap.hasError) {
            return ListView(children: [EtatVide(Icons.cloud_off, snap.error.toString())]);
          }
          final scans = snap.data!;
          if (scans.isEmpty) {
            return ListView(children: const [EtatVide(Icons.history, 'Aucun scan pour le moment.')]);
          }
          return ListView.separated(
            itemCount: scans.length,
            separatorBuilder: (_, _) => const Divider(height: 1),
            itemBuilder: (_, i) {
              final s = scans[i];
              return ListTile(
                leading: Icon(switch (s.statut) {
                  'CONFIRME' => Icons.medication,
                  'RECONNU' => Icons.check_circle_outline,
                  _ => Icons.help_outline,
                }),
                title: Text(s.medicament ??
                    (s.statut == 'NON_RECONNU' ? 'Non reconnu' : 'Non vérifié dans la base')),
                subtitle: Text('${formaterDate(s.dateScan)} · ${libelleStatut(s.statut)}'),
                trailing: s.scoreConfiance == null
                    ? null
                    : Text('${(s.scoreConfiance! * 100).round()} %'),
              );
            },
          );
        },
      ),
    );
  }
}