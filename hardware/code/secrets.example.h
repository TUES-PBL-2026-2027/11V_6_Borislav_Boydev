#pragma once

#define SECRET_SETUP_AP_PASSWORD "change-me-123"

#define SECRET_AWS_IOT_ENDPOINT "a1hnmxaax490yu-ats.iot.us-east-1.amazonaws.com"

static const char SECRET_AWS_ROOT_CA[] = R"EOF(
-----BEGIN CERTIFICATE-----
Amazon Root CA 1
-----END CERTIFICATE-----
)EOF";

static const char SECRET_DEVICE_CERT[] = R"EOF(
-----BEGIN CERTIFICATE-----
Device certificate
-----END CERTIFICATE-----
)EOF";

static const char SECRET_DEVICE_PRIVATE_KEY[] = R"EOF(
-----BEGIN RSA PRIVATE KEY-----
Device private key
-----END RSA PRIVATE KEY-----
)EOF";
