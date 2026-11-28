#!/usr/bin/env bash
set -euo pipefail

# Ensure mysql CLI tools are available
if ! command -v mysql >/dev/null 2>&1 || ! command -v mysqladmin >/dev/null 2>&1; then
  DEBIAN_FRONTEND=noninteractive sudo apt-get update -qq
  DEBIAN_FRONTEND=noninteractive sudo apt-get install -y -qq mysql-client
fi

# Configure Maven Central GCS mirror if no user settings.xml exists
mkdir -p "$HOME/.m2"
if [ ! -f "$HOME/.m2/settings.xml" ]; then
  cat <<'EOF' > "$HOME/.m2/settings.xml"
<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0 https://maven.apache.org/xsd/settings-1.0.0.xsd">
  <mirrors>
    <mirror>
      <id>google-maven-central</id>
      <name>GCS Maven Central mirror</name>
      <url>https://maven-central.storage-download.googleapis.com/maven2</url>
      <mirrorOf>central</mirrorOf>
    </mirror>
  </mirrors>
</settings>
EOF
fi

# Read local database credentials from db.properties
DB_USER=$(grep -E '^db\.user=' src/main/resources/db.properties | head -n1 | cut -d= -f2- | tr -d '\r')
DB_PASS=$(grep -E '^db\.password=' src/main/resources/db.properties | head -n1 | cut -d= -f2- | tr -d '\r')
DB_USER="${DB_USER:-root}"

# Start a local MySQL 8 container if MySQL is not already reachable on 127.0.0.1:3306
if ! MYSQL_PWD="$DB_PASS" mysqladmin ping -h 127.0.0.1 -P 3306 -u "$DB_USER" --silent >/dev/null 2>&1; then
  if ! docker ps -a --format '{{.Names}}' | grep -qx 'island-manager-mysql'; then
    docker run -d --name island-manager-mysql --restart unless-stopped \
      -e "MYSQL_ROOT_PASSWORD=$DB_PASS" \
      -p 127.0.0.1:3306:3306 \
      mirror.gcr.io/library/mysql:8 >/dev/null
  elif ! docker ps --format '{{.Names}}' | grep -qx 'island-manager-mysql'; then
    docker start island-manager-mysql >/dev/null
  fi

  for _ in $(seq 1 60); do
    if MYSQL_PWD="$DB_PASS" mysqladmin ping -h 127.0.0.1 -P 3306 -u "$DB_USER" --silent >/dev/null 2>&1; then
      break
    fi
    sleep 1
  done
  MYSQL_PWD="$DB_PASS" mysqladmin ping -h 127.0.0.1 -P 3306 -u "$DB_USER" --silent
fi

# Initialize the island_manager schema if it does not exist yet
if ! MYSQL_PWD="$DB_PASS" mysql -h 127.0.0.1 -P 3306 -u "$DB_USER" -e "SELECT 1 FROM island_manager.ubicacion LIMIT 1;" >/dev/null 2>&1; then
  MYSQL_PWD="$DB_PASS" mysql -h 127.0.0.1 -P 3306 -u "$DB_USER" < sql/island_manager.sql
fi

# Pre-fetch Maven dependencies and compile the project
mvn -B -q compile dependency:go-offline
