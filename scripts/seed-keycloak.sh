#!/usr/bin/env bash
set -e

KC_URL="http://localhost:8080"
ADMIN_USER="admin"
ADMIN_PASS=${KC_ADMIN_PASSWORD:-"admin"}
REALM="debt-collector"

echo "Requesting Keycloak admin access token..."
TOKEN_RESPONSE=$(curl -s -d "client_id=admin-cli" \
  -d "username=${ADMIN_USER}" \
  -d "password=${ADMIN_PASS}" \
  -d "grant_type=password" \
  "${KC_URL}/realms/master/protocol/openid-connect/token")

TOKEN=$(echo "${TOKEN_RESPONSE}" | grep -oP '"access_token":"\K[^"]+')

if [ -z "${TOKEN}" ]; then
  echo "Error: Failed to obtain Keycloak admin token."
  exit 1
fi

echo "Admin Token obtained."

# 1. Create Realm
echo "Creating realm '${REALM}'..."
curl -s -X POST \
  -H "Authorization: Bearer ${TOKEN}" \
  -H "Content-Type: application/json" \
  -d "{\"realm\": \"${REALM}\", \"enabled\": true}" \
  "${KC_URL}/admin/realms" || echo "Realm already exists."

# 2. Create Roles
echo "Creating client and realm roles..."
for ROLE in "ROLE_AGENT" "ROLE_SUPERVISEUR" "ROLE_ADMIN"; do
  curl -s -X POST \
    -H "Authorization: Bearer ${TOKEN}" \
    -H "Content-Type: application/json" \
    -d "{\"name\": \"${ROLE}\"}" \
    "${KC_URL}/admin/realms/${REALM}/roles" || echo "Role ${ROLE} already exists."
done

# 3. Create Frontend Client
echo "Creating client 'dc-frontend'..."
curl -s -X POST \
  -H "Authorization: Bearer ${TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{
    "clientId": "dc-frontend",
    "enabled": true,
    "publicClient": true,
    "redirectUris": ["http://localhost/*", "http://localhost:4200/*"],
    "webOrigins": ["*"],
    "standardFlowEnabled": true,
    "implicitFlowEnabled": false,
    "directAccessGrantsEnabled": true
  }' \
  "${KC_URL}/admin/realms/${REALM}/clients" || echo "Client dc-frontend already exists."

# 4. Create User Helper
create_user() {
  local USERNAME=$1
  local PASSWORD=$2
  local ROLE=$3
  local NOM=$4
  local PRENOM=$5

  echo "Creating user ${USERNAME}..."
  USER_ID_RESP=$(curl -s -X POST -H "Authorization: Bearer ${TOKEN}" -H "Content-Type: application/json" -d "{
    \"username\": \"${USERNAME}\",
    \"enabled\": true,
    \"email\": \"${USERNAME}@debtcollector.com\",
    \"firstName\": \"${PRENOM}\",
    \"lastName\": \"${NOM}\",
    \"credentials\": [{\"type\": \"password\", \"value\": \"${PASSWORD}\", \"temporary\": false}]
  }" "${KC_URL}/admin/realms/${REALM}/users")

  # Get the user ID
  USER_ID=$(curl -s -H "Authorization: Bearer ${TOKEN}" "${KC_URL}/admin/realms/${REALM}/users?username=${USERNAME}" | grep -oP '"id":"\K[^"]+')

  if [ ! -z "${USER_ID}" ]; then
    echo "Assigning role ${ROLE} to user ${USERNAME}..."
    # Fetch role representation
    ROLE_REPR=$(curl -s -H "Authorization: Bearer ${TOKEN}" "${KC_URL}/admin/realms/${REALM}/roles/${ROLE}")
    # Map role to user
    curl -s -X POST -H "Authorization: Bearer ${TOKEN}" -H "Content-Type: application/json" -d "[${ROLE_REPR}]" "${KC_URL}/admin/realms/${REALM}/users/${USER_ID}/role-mappings/realm"
  fi
}

create_user "agent1" "password" "ROLE_AGENT" "Martin" "Jean"
create_user "super1" "password" "ROLE_SUPERVISEUR" "Dupont" "Alice"
create_user "admin1" "password" "ROLE_ADMIN" "System" "Admin"

echo "Keycloak seeding completed."
