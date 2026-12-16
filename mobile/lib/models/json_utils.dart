/// Petits outils de lecture JSON tolérants (null, entiers ou décimaux...).
List<String> listeDeTextes(dynamic valeur) =>
    (valeur as List? ?? []).map((e) => e.toString()).toList();

double? enDouble(dynamic valeur) => (valeur as num?)?.toDouble();

DateTime? enDate(dynamic valeur) =>
    valeur == null ? null : DateTime.parse(valeur as String);