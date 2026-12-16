import 'package:flutter/material.dart';

import '../core/api_exception.dart';

/// "16/12/2026 11:17"
String formaterDate(DateTime? date) {
  if (date == null) return '';
  String deux(int n) => n.toString().padLeft(2, '0');
  return '${deux(date.day)}/${deux(date.month)}/${date.year} '
      '${deux(date.hour)}:${deux(date.minute)}';
}

/// Traduit les statuts de l'API en français lisible.
String libelleStatut(String statut) => switch (statut) {
      'BROUILLON' => 'Brouillon',
      'SOUMISE' => 'Envoyée, analyse en attente',
      'ANALYSEE' => 'En attente du médecin',
      'VALIDEE' => 'Validée par le médecin',
      'RECONNU' => 'Reconnu',
      'NON_RECONNU' => 'Non reconnu',
      'CONFIRME' => 'Ajouté aux traitements',
      _ => statut,
    };

void afficherErreur(BuildContext context, Object erreur) {
  final message = erreur is ApiException ? erreur.messageComplet : 'Erreur inattendue : $erreur';
  ScaffoldMessenger.of(context).showSnackBar(SnackBar(
    content: Text(message),
    backgroundColor: Colors.red.shade700,
    duration: const Duration(seconds: 5),
  ));
}

void afficherSucces(BuildContext context, String message) {
  ScaffoldMessenger.of(context).showSnackBar(SnackBar(
    content: Text(message),
    backgroundColor: Colors.green.shade700,
  ));
}

/// Pastille colorée selon le niveau d'urgence (FAIBLE, MOYEN, ELEVE).
class BadgeUrgence extends StatelessWidget {
  final String? niveau;
  const BadgeUrgence(this.niveau, {super.key});

  @override
  Widget build(BuildContext context) {
    if (niveau == null) return const SizedBox.shrink();
    final (libelle, couleur, icone) = switch (niveau) {
      'ELEVE' => ('Urgence élevée', Colors.red, Icons.warning_amber),
      'MOYEN' => ('Urgence moyenne', Colors.orange, Icons.error_outline),
      _ => ('Urgence faible', Colors.green, Icons.check_circle_outline),
    };
    return Chip(
      avatar: Icon(icone, color: couleur, size: 18),
      label: Text(libelle),
      side: BorderSide(color: couleur),
    );
  }
}

/// Carte rouge pour une alerte importante.
class CarteAlerte extends StatelessWidget {
  final String texte;
  final IconData icone;
  const CarteAlerte(this.texte, {this.icone = Icons.warning_amber, super.key});

  @override
  Widget build(BuildContext context) {
    return Card(
      color: Colors.red.shade50,
      child: ListTile(
        leading: Icon(icone, color: Colors.red.shade700),
        title: Text(texte, style: TextStyle(color: Colors.red.shade900)),
      ),
    );
  }
}

/// Carte avec un titre et une liste à puces (masquée si la liste est vide).
class SectionListe extends StatelessWidget {
  final String titre;
  final List<String> elements;
  final IconData icone;
  const SectionListe(this.titre, this.elements, {this.icone = Icons.list_alt, super.key});

  @override
  Widget build(BuildContext context) {
    if (elements.isEmpty) return const SizedBox.shrink();
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(children: [
              Icon(icone, size: 20),
              const SizedBox(width: 8),
              Text(titre, style: Theme.of(context).textTheme.titleMedium),
            ]),
            const SizedBox(height: 8),
            ...elements.map((e) => Padding(
                  padding: const EdgeInsets.only(bottom: 4),
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [const Text('•  '), Expanded(child: Text(e))],
                  ),
                )),
          ],
        ),
      ),
    );
  }
}

/// Message centré quand une liste est vide.
class EtatVide extends StatelessWidget {
  final IconData icone;
  final String message;
  const EtatVide(this.icone, this.message, {super.key});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(32),
        child: Column(mainAxisSize: MainAxisSize.min, children: [
          Icon(icone, size: 64, color: Colors.grey),
          const SizedBox(height: 16),
          Text(message, textAlign: TextAlign.center),
        ]),
      ),
    );
  }
}