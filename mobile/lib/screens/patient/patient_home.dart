import 'package:flutter/material.dart';

import 'anamnese_list_screen.dart';
import 'historique_screen.dart';
import 'profil_screen.dart';
import 'scan_screen.dart';

/// Accueil patient : 4 onglets en bas de l'écran.
class PatientHome extends StatefulWidget {
  const PatientHome({super.key});

  @override
  State<PatientHome> createState() => _PatientHomeState();
}

class _PatientHomeState extends State<PatientHome> {
  int _onglet = 0;
  static const _titres = ['Scanner un médicament', 'Mes anamnèses', 'Historique des scans', 'Mon profil'];

  @override
  Widget build(BuildContext context) {
    const ecrans = [ScanScreen(), AnamneseListScreen(), HistoriqueScreen(), ProfilScreen()];
    return Scaffold(
      appBar: AppBar(title: Text(_titres[_onglet])),
      body: ecrans[_onglet],
      bottomNavigationBar: NavigationBar(
        selectedIndex: _onglet,
        onDestinationSelected: (i) => setState(() => _onglet = i),
        destinations: const [
          NavigationDestination(
              icon: Icon(Icons.document_scanner_outlined),
              selectedIcon: Icon(Icons.document_scanner),
              label: 'Scanner'),
          NavigationDestination(
              icon: Icon(Icons.assignment_outlined),
              selectedIcon: Icon(Icons.assignment),
              label: 'Anamnèses'),
          NavigationDestination(icon: Icon(Icons.history), label: 'Historique'),
          NavigationDestination(
              icon: Icon(Icons.person_outline), selectedIcon: Icon(Icons.person), label: 'Profil'),
        ],
      ),
    );
  }
}