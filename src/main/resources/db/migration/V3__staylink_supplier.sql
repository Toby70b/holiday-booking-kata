ALTER TABLE hotels ADD COLUMN supplier_code VARCHAR(20) NOT NULL DEFAULT 'ROOMVISTA';
ALTER TABLE hotels ADD COLUMN rate_plan VARCHAR(10) NOT NULL DEFAULT 'FLEX';

ALTER TABLE bookings ADD COLUMN supplier_code VARCHAR(20);
ALTER TABLE bookings ADD COLUMN supplier_request_id VARCHAR(64);
UPDATE bookings SET supplier_code = 'ROOMVISTA';

INSERT INTO hotels (name, city, country, supplier_hotel_code, nightly_rate, max_guests, active, supplier_code, rate_plan)
VALUES ('Hotel Miramar', 'Malaga', 'ES', 'SLK-AGP-0042', 110.00, 4, TRUE, 'STAYLINK', 'FLEX'),
       ('Casa Azul', 'Lisbon', 'PT', 'SLK-LIS-0107', 80.00, 3, TRUE, 'STAYLINK', 'NRF');
