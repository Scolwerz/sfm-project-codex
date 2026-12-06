USE autoszerviz_db;

-- 1. Felhasználók és szerelői profilok
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(191) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('CUSTOMER', 'MECHANIC', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mechanic_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    display_name VARCHAR(120) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    max_parallel_jobs INT NOT NULL DEFAULT 1,
    CONSTRAINT fk_mechanic_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

INSERT INTO users (id, full_name, email, password_hash, role, active)
VALUES 
(1, 'Teszt Ügyfél', 'ugyfel@auto.hu', 'ugyfel', 'CUSTOMER', TRUE),
(2, 'Autószerelő Admin', 'admin', 'admin', 'MECHANIC', TRUE),
(3, 'Autószerelő Admin 2', 'admin@admin.hu', 'admin', 'MECHANIC', TRUE)
ON DUPLICATE KEY UPDATE full_name = VALUES(full_name);

INSERT INTO mechanic_profiles (id, user_id, display_name, active, max_parallel_jobs)
VALUES
(1, 2, 'Autószerelő Admin', TRUE, 2),
(2, 3, 'Autószerelő Admin 2', TRUE, 2)
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name);

-- 2. Autómárkák, modellek és járművek
CREATE TABLE IF NOT EXISTS vehicle_brands (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    origin_region VARCHAR(100) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vehicle_models (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    brand_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    engine_type VARCHAR(80) NULL,
    fuel_type VARCHAR(50) NOT NULL DEFAULT 'PETROL',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_models_brand FOREIGN KEY (brand_id) 
        REFERENCES vehicle_brands(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vehicles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    brand_id BIGINT NOT NULL,
    model_id BIGINT NOT NULL,
    year SMALLINT NOT NULL,
    license_plate VARCHAR(20) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicles_owner FOREIGN KEY (owner_id) 
        REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_vehicles_brand FOREIGN KEY (brand_id) 
        REFERENCES vehicle_brands(id) ON DELETE RESTRICT,
    CONSTRAINT fk_vehicles_model FOREIGN KEY (model_id) 
        REFERENCES vehicle_models(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_vehicles_owner ON vehicles(owner_id);

-- Autómárkák feltöltése
INSERT INTO vehicle_brands (id, name, origin_region, active) VALUES
(1, 'Audi', 'Németország', TRUE),
(2, 'BMW', 'Németország', TRUE),
(3, 'Ford', 'Egyesült Királyság', TRUE),
(4, 'Honda', 'Japán', TRUE),
(5, 'Mercedes-Benz', 'Németország', TRUE),
(6, 'Opel', 'Németország', TRUE),
(7, 'Peugeot', 'Franciaország', TRUE),
(8, 'Renault', 'Franciaország', TRUE),
(9, 'Skoda', 'Csehország', TRUE),
(10, 'Suzuki', 'Japán', TRUE),
(11, 'Toyota', 'Japán', TRUE),
(12, 'Volkswagen', 'Németország', TRUE)
ON DUPLICATE KEY UPDATE name = VALUES(name), origin_region = VALUES(origin_region);

-- Modellek motorral és üzemanyaggal
-- Audi
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(1, 'A3', '1.6 TDI', 'DIESEL', TRUE),
(1, 'A4', '2.0 TDI', 'DIESEL', TRUE),
(1, 'A6', '3.0 TDI Quattro', 'DIESEL', TRUE);

-- BMW
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(2, '3 Series', '320d', 'DIESEL', TRUE),
(2, '3 Series', '330i', 'PETROL', TRUE),
(2, '5 Series', '530d', 'DIESEL', TRUE);

-- Ford
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(3, 'Focus', '1.0 EcoBoost', 'PETROL', TRUE),
(3, 'Focus', '1.5 TDCi', 'DIESEL', TRUE),
(3, 'Mondeo', '2.0 TDCi', 'DIESEL', TRUE);

-- Honda
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(4, 'Civic', '1.4 i-VTEC', 'PETROL', TRUE),
(4, 'Civic', '1.8 i-VTEC', 'PETROL', TRUE),
(4, 'Accord', '2.2 i-DTEC', 'DIESEL', TRUE);

-- Mercedes-Benz
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(5, 'C-Class', 'C 220 d', 'DIESEL', TRUE),
(5, 'E-Class', 'E 350 CDI', 'DIESEL', TRUE);

-- Opel
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(6, 'Astra', '1.4 Turbo', 'PETROL', TRUE),
(6, 'Astra', '1.7 CDTI', 'DIESEL', TRUE),
(6, 'Corsa', '1.2', 'PETROL', TRUE);

-- Peugeot
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(7, '308', '1.6 HDi', 'DIESEL', TRUE),
(7, '308', '1.2 PureTech', 'PETROL', TRUE),
(7, '508', '2.0 HDi', 'DIESEL', TRUE);

-- Renault
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(8, 'Clio', '0.9 TCe', 'PETROL', TRUE),
(8, 'Megane', '1.5 dCi', 'DIESEL', TRUE);

-- Skoda
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(9, 'Octavia', '1.6 CR TDI', 'DIESEL', TRUE),
(9, 'Octavia', '2.0 TDI RS', 'DIESEL', TRUE),
(9, 'Fabia', '1.2 TSI', 'PETROL', TRUE);

-- Suzuki
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(10, 'Swift', '1.2 Dualjet', 'PETROL', TRUE),
(10, 'Vitara', '1.4 Boosterjet', 'PETROL', TRUE);

-- Toyota
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(11, 'Corolla', '1.8 Hybrid', 'HYBRID', TRUE),
(11, 'Corolla', '1.6 VVT-i', 'PETROL', TRUE),
(11, 'Yaris', '1.5 Hybrid', 'HYBRID', TRUE);

-- Volkswagen
INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
(12, 'Golf', '1.4 TSI', 'PETROL', TRUE),
(12, 'Golf', '2.0 TDI', 'DIESEL', TRUE),
(12, 'Passat', '2.0 TDI', 'DIESEL', TRUE);

-- 3. Szolgáltatástípusok táblája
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

-- 4. Időpontfoglalások és munkalapok
CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    service_type_id BIGINT NOT NULL,
    start_at DATETIME NOT NULL,
    end_at DATETIME NOT NULL,
    status ENUM('PENDING', 'CONFIRMED', 'CANCELLED', 'FINISHED') NOT NULL DEFAULT 'PENDING',
    customer_description VARCHAR(500) NULL,
    cancelled_at DATETIME NULL,
    cancellation_reason VARCHAR(255) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bookings_customer FOREIGN KEY (customer_id) 
        REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_bookings_vehicle FOREIGN KEY (vehicle_id) 
        REFERENCES vehicles(id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_service FOREIGN KEY (service_type_id) 
        REFERENCES service_types(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL UNIQUE,
    assigned_mechanic_id BIGINT NULL,
    status ENUM('PENDING', 'ACCEPTED', 'IN_PROGRESS', 'FINISHED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    accepted_at DATETIME NULL,
    started_at DATETIME NULL,
    closed_at DATETIME NULL,
    work_summary TEXT NULL,
    mechanic_note VARCHAR(255) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tickets_booking FOREIGN KEY (booking_id) 
        REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT fk_tickets_mechanic FOREIGN KEY (assigned_mechanic_id) 
        REFERENCES mechanic_profiles(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ticket_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_id BIGINT NOT NULL,
    changed_by_user_id BIGINT NOT NULL,
    old_status VARCHAR(50) NULL,
    new_status VARCHAR(50) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tsh_ticket FOREIGN KEY (ticket_id) 
        REFERENCES tickets(id) ON DELETE CASCADE,
    CONSTRAINT fk_tsh_user FOREIGN KEY (changed_by_user_id) 
        REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE INDEX idx_bookings_customer ON bookings(customer_id);
CREATE INDEX idx_bookings_dates ON bookings(start_at, end_at);
CREATE INDEX idx_tickets_status ON tickets(status);
CREATE INDEX idx_tickets_mechanic ON tickets(assigned_mechanic_id);