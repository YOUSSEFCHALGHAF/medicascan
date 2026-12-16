import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../state/auth_provider.dart';

/// L'administration se fait par l'API (Postman) dans cette V1.
class AdminInfoScreen extends StatelessWidget {
  const AdminInfoScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Administrateur'), actions: [
        IconButton(
          icon: const Icon(Icons.logout),
          onPressed: () => context.read<AuthProvider>().deconnecter(),
        ),
      ]),
      body: const Center(
        child: Padding(
          padding: EdgeInsets.all(32),
          child: Text(
            "L'espace administrateur n'est pas inclus dans l'application mobile V1.\n"
            "Utilisez les endpoints /api/admin/** (collection Postman).",
            textAlign: TextAlign.center,
          ),
        ),
      ),
    );
  }
}