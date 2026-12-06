USE autoszerviz_db;

CREATE TABLE IF NOT EXISTS service_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(255) NULL,
    duration_minutes INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

INSERT INTO service_types (id, name, description, duration_minutes, active) VALUES
(1, 'Olajcsere', 'Motorolaj és olajszűrő cseréje, folyadékszintek ellenőrzése', 45, TRUE),
(2, 'Rutinvizsgálat', 'Általános műszaki állapotfelmérés, fékpad, futómű ellenőrzés', 60, TRUE),
(3, 'Fékrendszer szerviz', 'Fékbetétek és féktárcsák kopásának ellenőrzése és cseréje', 90, TRUE),
(4, 'Műszaki vizsga felkészítés', 'Teljes körű átvizsgálás és felkészítés hatósági műszaki vizsgára', 120, TRUE),
(5, 'Klímaszerviz', 'Ózonos utastér-fertőtlenítés, hűtőközeg ellenőrzése és rátöltés', 60, TRUE),
(6, 'Futómű beállítás', '3D lézeres futómű geometria ellenőrzés és finomhangolás', 60, TRUE),
(7, 'Vezérléscsere', 'Vezérműszíj / vezérműlánc készlet és vízpumpa cseréje', 180, TRUE),
(8, 'Hibakód olvasás és diagnosztika', 'Teljes fedélzeti számítógépes diagnosztika és hibafeltárás', 30, TRUE)
ON DUPLICATE KEY UPDATE 
    description = VALUES(description),
    duration_minutes = VALUES(duration_minutes),
    active = VALUES(active);