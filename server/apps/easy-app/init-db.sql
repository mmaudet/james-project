-- Initialize additional databases for James Easy Deploy with Keycloak
-- This file is used by docker-compose.keycloak.yml

-- Create keycloak database if it doesn't exist
SELECT 'CREATE DATABASE keycloak'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'keycloak')\gexec

-- Grant permissions
GRANT ALL PRIVILEGES ON DATABASE keycloak TO james;
