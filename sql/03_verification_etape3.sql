-- =====================================================
-- 03_verification_etape3.sql
-- Vérifie les tables créées par Hibernate et les données de test
-- =====================================================
USE medicascan;

-- 1. Les 11 tables
SHOW TABLES;

-- 2. Structure d'une table (types TEXT et JSON)
DESCRIBE scan_medicament;

-- 3. Les clés étrangères générées
SELECT table_name, column_name, referenced_table_name
FROM information_schema.key_column_usage
WHERE table_schema = 'medicascan'
  AND referenced_table_name IS NOT NULL
ORDER BY table_name;

-- 4. L'héritage JOINED : une ligne par utilisateur, complétée par sa sous-table
SELECT u.id, u.prenom, u.nom, u.role, p.groupe_sanguin, m.specialite
FROM utilisateur u
LEFT JOIN patient p ON p.id = u.id
LEFT JOIN medecin m ON m.id = u.id;

-- 5. Les mots de passe sont bien hachés (commencent par $2a$)
SELECT email, LEFT(mot_de_passe, 20) AS debut_du_hash FROM utilisateur;

-- 6. Allergie et traitement de la patiente
SELECT u.prenom, a.substance, a.severite
FROM allergie a JOIN utilisateur u ON u.id = a.patient_id;

SELECT u.prenom, med.nom_commercial, med.dosage, t.posologie
FROM traitement_en_cours t
JOIN utilisateur u   ON u.id   = t.patient_id
JOIN medicament  med ON med.id = t.medicament_id;