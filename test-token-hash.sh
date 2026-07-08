#!/bin/bash

# Token from email
TOKEN="nR-4jy5mL-1E-LIv8lfl1pG1oeLH_H5aCJ3ROa5jvVw"

# Calculate SHA-256 hash (same as Java's MessageDigest)
HASH=$(echo -n "$TOKEN" | sha256sum | awk '{print $1}')

echo "Token: $TOKEN"
echo "SHA-256 Hash: $HASH"
echo ""
echo "Now check in your database if this hash exists:"
echo "SELECT * FROM user_action_tokens WHERE token_hash = '$HASH' AND token_type = 'EMAIL_VERIFICATION';"
