import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../models/patient_profil.dart';
import '../../services/patient_service.dart';
import '../../state/auth_provider.dart';
import '../../widgets/commun.dart';

class ProfilScreen extends StatefulWidget {
  const ProfilScreen({super.key});

  @override
  State<ProfilScreen> createState() => _ProfilScreenState();
}

class _ProfilScreenState extends State<ProfilScreen> {
  late Future<PatientProfil> _chargement;

  @override
  void initState() {
    super.initState();
    _chargement = context.read<PatientService>().profil();
  }

  Future<void> _rafraichir() async {
    final futur = context.read<PatientService>().profil();
    setState(() {
      _chargement = futur;
    });
    await futur;
  }

  @override
  Widget build(BuildContext context) {
    return RefreshIndicator(
      onRefresh: _rafraichir,
      child: FutureBuilder<PatientProfil>(
        future: _chargement,
        builder: (context, snap) {
          if (snap.connectionState != ConnectionState.done) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snap.hasError) {
            return ListView(children: [EtatVide(Icons.cloud_off, snap.error.toString())]);
          }
          final p = snap.data!;
          final infos = [
            if (p.age != null) '${p.age} ans',
            if (p.groupeSanguin != null) 'Groupe ${p.groupeSanguin}',
          ].join(' · ');

          return ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Card(
                child: ListTile(
                  leading: const CircleAvatar(child: Icon(Icons.person)),
                  title: Text(p.nomComplet),
                  subtitle: infos.isEmpty ? null : Text(infos),
                ),
              ),
              SectionListe('Allergies déclarées', p.allergies, icone: Icons.warning_amber),
              SectionListe('Traitements en cours', p.traitements, icone: Icons.medication),
              if (p.traitements.isEmpty)
                const Card(
                  child: ListTile(
                    leading: Icon(Icons.medication_outlined),
                    title: Text('Aucun traitement en cours'),
                    subtitle: Text("Scannez une boîte puis touchez « Ajouter à mes traitements »."),
                  ),
                ),
              const SizedBox(height: 24),
              OutlinedButton.icon(
                onPressed: () => context.read<AuthProvider>().deconnecter(),
                icon: const Icon(Icons.logout),
                label: const Text('Se déconnecter'),
              ),
            ],
          );
        },
      ),
    );
  }
}