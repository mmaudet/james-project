#!/bin/sh
# Docker entrypoint script for James Easy App
# Starts as root, fixes permissions, then drops to user 1000 for security

set -e

# Create directories if they don't exist
mkdir -p /var/james /logs

# Fix permissions for volumes (required because Docker creates them as root)
chown -R 1000:1000 /var/james /logs /opt/james

# Drop privileges and start James as non-root user
exec su-exec 1000:1000 java \
    -Dlogback.configurationFile=/opt/james/conf/logback.xml \
    -Dworking.directory=/opt/james/ \
    -Djdk.tls.ephemeralDHKeySize=2048 \
    -Dextra.props=/opt/james/conf/jvm.properties \
    -cp "/opt/james/resources:/opt/james/classes:/opt/james/libs/*:/opt/james/libs/james-jdbc-driver.jar" \
    org.apache.james.EasyJamesServerMain "$@"
