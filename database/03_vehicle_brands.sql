USE autoszerviz_db;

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

INSERT INTO vehicle_models (brand_id, name, engine_type, fuel_type, active) VALUES
-- Audi
(1, 'A3', '1.6 TDI', 'DIESEL', TRUE),
(1, 'A4', '2.0 TDI', 'DIESEL', TRUE),
(1, 'A6', '3.0 TDI Quattro', 'DIESEL', TRUE),
-- BMW
(2, '3 Series', '320d', 'DIESEL', TRUE),
(2, '3 Series', '330i', 'PETROL', TRUE),
(2, '5 Series', '530d', 'DIESEL', TRUE),
-- Ford
(3, 'Focus', '1.0 EcoBoost', 'PETROL', TRUE),
(3, 'Focus', '1.5 TDCi', 'DIESEL', TRUE),
(3, 'Mondeo', '2.0 TDCi', 'DIESEL', TRUE),
-- Honda
(4, 'Civic', '1.4 i-VTEC', 'PETROL', TRUE),
(4, 'Civic', '1.8 i-VTEC', 'PETROL', TRUE),
(4, 'Accord', '2.2 i-DTEC', 'DIESEL', TRUE),
-- Mercedes-Benz
(5, 'C-Class', 'C 220 d', 'DIESEL', TRUE),
(5, 'E-Class', 'E 350 CDI', 'DIESEL', TRUE),
-- Opel
(6, 'Astra', '1.4 Turbo', 'PETROL', TRUE),
(6, 'Astra', '1.7 CDTI', 'DIESEL', TRUE),
(6, 'Corsa', '1.2', 'PETROL', TRUE),
-- Peugeot
(7, '308', '1.6 HDi', 'DIESEL', TRUE),
(7, '308', '1.2 PureTech', 'PETROL', TRUE),
(7, '508', '2.0 HDi', 'DIESEL', TRUE),
-- Renault
(8, 'Clio', '0.9 TCe', 'PETROL', TRUE),
(8, 'Megane', '1.5 dCi', 'DIESEL', TRUE),
-- Skoda
(9, 'Octavia', '1.6 CR TDI', 'DIESEL', TRUE),
(9, 'Octavia', '2.0 TDI RS', 'DIESEL', TRUE),
(9, 'Fabia', '1.2 TSI', 'PETROL', TRUE),
-- Suzuki
(10, 'Swift', '1.2 Dualjet', 'PETROL', TRUE),
(10, 'Vitara', '1.4 Boosterjet', 'PETROL', TRUE),
-- Toyota
(11, 'Corolla', '1.8 Hybrid', 'HYBRID', TRUE),
(11, 'Corolla', '1.6 VVT-i', 'PETROL', TRUE),
(11, 'Yaris', '1.5 Hybrid', 'HYBRID', TRUE),
-- Volkswagen
(12, 'Golf', '1.4 TSI', 'PETROL', TRUE),
(12, 'Golf', '2.0 TDI', 'DIESEL', TRUE),
(12, 'Passat', '2.0 TDI', 'DIESEL', TRUE);