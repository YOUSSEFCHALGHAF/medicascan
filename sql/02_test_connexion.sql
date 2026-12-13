-- =====================================================
-- 02_test_connexion.sql
-- À exécuter connecté en tant que medicascan_user
-- =====================================================
USE medicascan;

CREATE TABLE test_env (
    id       INT AUTO_INCREMENT PRIMARY KEY,
    message  VARCHAR(100) NOT NULL,
    cree_le  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Test des accents
INSERT INTO test_env (message) VALUES ('Les accents fonctionnent : é è à ç ù');
SELECT * FROM test_env;

-- Test du type JSON (servira à stocker les réponses de l'IA)
SELECT JSON_UNQUOTE(
    JSON_EXTRACT('{"nomCommercial":"Doliprane","dosage":"1000 mg"}', '$.nomCommercial')
) AS test_json;

-- Nettoyage : les vraies tables seront créées par Spring Boot (JPA)
DROP TABLE test_env;