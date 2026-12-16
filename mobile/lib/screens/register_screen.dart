import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../state/auth_provider.dart';
import '../widgets/commun.dart';

class RegisterScreen extends StatefulWidget {
  const RegisterScreen({super.key});

  @override
  State<RegisterScreen> createState() => _RegisterScreenState();
}

class _RegisterScreenState extends State<RegisterScreen> {
  final _formulaire = GlobalKey<FormState>();
  final _nom = TextEditingController();
  final _prenom = TextEditingController();
  final _email = TextEditingController();
  final _motDePasse = TextEditingController();
  bool _chargement = false;

  // Même règle que le backend : 8 caractères, au moins une lettre et un chiffre
  static final _regleMotDePasse = RegExp(r'^(?=.*[A-Za-z])(?=.*\d).{8,}$');

  @override
  void dispose() {
    for (final c in [_nom, _prenom, _email, _motDePasse]) {
      c.dispose();
    }
    super.dispose();
  }

  Future<void> _inscrire() async {
    if (!_formulaire.currentState!.validate()) return;
    setState(() => _chargement = true);
    try {
      await context.read<AuthProvider>().inscrire(
            nom: _nom.text.trim(),
            prenom: _prenom.text.trim(),
            email: _email.text.trim(),
            motDePasse: _motDePasse.text,
          );
    } catch (e) {
      if (mounted) afficherErreur(context, e);
    } finally {
      if (mounted) setState(() => _chargement = false);
    }
  }

  InputDecoration _deco(String libelle) =>
      InputDecoration(labelText: libelle, border: const OutlineInputBorder());

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Créer un compte patient')),
      body: Form(
        key: _formulaire,
        child: ListView(
          padding: const EdgeInsets.all(24),
          children: [
            TextFormField(
              controller: _prenom,
              decoration: _deco('Prénom'),
              validator: (v) => (v == null || v.trim().isEmpty) ? 'Obligatoire' : null,
            ),
            const SizedBox(height: 16),
            TextFormField(
              controller: _nom,
              decoration: _deco('Nom'),
              validator: (v) => (v == null || v.trim().isEmpty) ? 'Obligatoire' : null,
            ),
            const SizedBox(height: 16),
            TextFormField(
              controller: _email,
              keyboardType: TextInputType.emailAddress,
              decoration: _deco('E-mail'),
              validator: (v) => (v == null || !v.contains('@')) ? 'E-mail invalide' : null,
            ),
            const SizedBox(height: 16),
            TextFormField(
              controller: _motDePasse,
              obscureText: true,
              decoration: _deco('Mot de passe'),
              validator: (v) => (v == null || !_regleMotDePasse.hasMatch(v))
                  ? '8 caractères minimum, avec au moins une lettre et un chiffre'
                  : null,
            ),
            const SizedBox(height: 24),
            FilledButton(
              onPressed: _chargement ? null : _inscrire,
              child: _chargement
                  ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2))
                  : const Text('Créer mon compte'),
            ),
          ],
        ),
      ),
    );
  }
}