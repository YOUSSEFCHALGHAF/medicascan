import 'package:material_ui/material_ui.dart';
import 'package:http/http.dart' as http;
import 'package:flutter/foundation.dart';

void main() => runApp(const TestEnvApp());
String get baseUrl {
  if (kIsWeb) return 'http://localhost:8081';            // Chrome
  if (defaultTargetPlatform == TargetPlatform.android) {
    return 'http://10.0.2.2:8081';                       // émulateur Android
  }
  return 'http://localhost:8081';
}
class TestEnvApp extends StatelessWidget {
  const TestEnvApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'MedicaScan - Test',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(colorSchemeSeed: Colors.teal, useMaterial3: true),
      home: const TestPage(),
    );
  }
}

class TestPage extends StatefulWidget {
  const TestPage({super.key});

  @override
  State<TestPage> createState() => _TestPageState();
}

class _TestPageState extends State<TestPage> {
  // 10.0.2.2 = l'adresse de votre PC vue depuis l'emulateur Android
  static const String ollamaUrl = 'http://10.0.2.2:11434';

  String _resultat = 'Appuyez sur le bouton pour tester';
  bool _chargement = false;

  Future<void> _testerConnexion() async {
    setState(() => _chargement = true);
    try {
      final reponse = await http
          .get(Uri.parse(ollamaUrl))
          .timeout(const Duration(seconds: 5));
      setState(() => _resultat = 'Code ${reponse.statusCode} : ${reponse.body}');
    } catch (e) {
      setState(() => _resultat = 'Erreur : $e');
    } finally {
      setState(() => _chargement = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('MedicaScan - test')),
      body: Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              const Icon(Icons.medication, size: 80),
              const SizedBox(height: 24),
              Text(_resultat, textAlign: TextAlign.center),
              const SizedBox(height: 24),
              FilledButton.icon(
                onPressed: _chargement ? null : _testerConnexion,
                icon: const Icon(Icons.wifi_tethering),
                label: Text(_chargement
                    ? 'Test en cours...'
                    : 'Tester la connexion au PC'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}