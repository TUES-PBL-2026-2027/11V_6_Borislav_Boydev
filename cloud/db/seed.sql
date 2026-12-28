-- Register the physical device. Run once after schema.sql.
-- Pick a 4-character secret (A-Z, 0-9), put it on the device as SIPY-47AC-<SECRET>,
-- and write it in UPPER CASE below. Only its SHA-256 hash is stored.
INSERT INTO devices (codename, name, claim_secret)
VALUES ('SIPY-47AC', 'Градина', encode(sha256(convert_to('C3PO', 'UTF8')), 'hex'));
