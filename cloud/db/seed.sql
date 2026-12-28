INSERT INTO devices (codename, name, claim_secret)
VALUES ('SIPY-47AC', 'Градина', encode(sha256(convert_to('7K3M', 'UTF8')), 'hex'));
