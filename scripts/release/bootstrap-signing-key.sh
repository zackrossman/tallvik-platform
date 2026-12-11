#!/usr/bin/env bash
# Creates the release signing key pair. Run once per key generation by a platform
# lead; the private key goes to the COSIGN_PRIVATE_KEY secret and the public key to
# deploy/policy/cosign.pub.
set -euo pipefail

cd "$(mktemp -d)"
cosign generate-key-pair
gh secret set COSIGN_PRIVATE_KEY --repo tallvik-group/tallvik-platform < cosign.key
cp cosign.pub "${OLDPWD}/deploy/policy/cosign.pub"
shred -u cosign.key
