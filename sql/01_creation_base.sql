-- =====================================================
-- 01_creation_base.sql
-- Crée la base MedicaScan et un utilisateur dédié.
-- L'application n'utilisera JAMAIS le compte root.
-- =====================================================

-- utf8mb4 : gère tous les accents, l'arabe et les emojis
CREATE DATABASE IF NOT EXISTS medicascan
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Utilisateur réservé à l'application Spring Boot
CREATE USER IF NOT EXISTS 'medicascan_user'@'localhost'
    IDENTIFIED BY 'Medica2026!';

-- Droits limités à la base medicascan
GRANT ALL PRIVILEGES ON medicascan.* TO 'medicascan_user'@'localhost';
FLUSH PRIVILEGES;

-- Vérifications
SHOW DATABASES LIKE 'medicascan';
SELECT user, host FROM mysql.user WHERE user = 'medicascan_user';