import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'core/api_client.dart';
import 'core/navigation.dart';
import 'core/token_storage.dart';
import 'screens/admin_info_screen.dart';
import 'screens/login_screen.dart';
import 'screens/medecin/medecin_home.dart';
import 'screens/patient/patient_home.dart';
import 'services/anamnese_service.dart';
import 'services/auth_service.dart';
import 'services/patient_service.dart';
import 'services/scan_service.dart';
import 'state/auth_provider.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();

  // Les objets partagés sont créés une seule fois ici (injection de dépendances)
  final api = ApiClient(TokenStorage());
  final authService = AuthService(api);

  runApp(
    MultiProvider(
      providers: [
        Provider.value(value: ScanService(api)),
        Provider.value(value: AnamneseService(api)),
        Provider.value(value: PatientService(api)),
        ChangeNotifierProvider(create: (_) => AuthProvider(authService, api)..initialiser()),
      ],
      child: const MedicaScanApp(),
    ),
  );
}

class MedicaScanApp extends StatelessWidget {
  const MedicaScanApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'MedicaScan',
      debugShowCheckedModeBanner: false,
      navigatorKey: navigatorKey,
      theme: ThemeData(colorSchemeSeed: Colors.teal, useMaterial3: true),
      home: const AiguillageSession(),
    );
  }
}

/// Affiche le bon écran selon l'état de la session et le rôle.
class AiguillageSession extends StatelessWidget {
  const AiguillageSession({super.key});

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    switch (auth.etat) {
      case EtatSession.chargement:
        return const Scaffold(body: Center(child: CircularProgressIndicator()));
      case EtatSession.deconnecte:
        return const LoginScreen();
      case EtatSession.connecte:
        final utilisateur = auth.utilisateur!;
        if (utilisateur.estPatient) return const PatientHome();
        if (utilisateur.estMedecin) return const MedecinHome();
        return const AdminInfoScreen();
    }
  }
}