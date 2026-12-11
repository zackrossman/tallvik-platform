param location string
param environment string

resource vault 'Microsoft.KeyVault/vaults@2023-07-01' = {
  name: 'kv-lonnsverk-${environment}'
  location: location
  properties: {
    tenantId: subscription().tenantId
    sku: {
      family: 'A'
      name: 'premium'
    }
    enableRbacAuthorization: true
    enablePurgeProtection: true
    softDeleteRetentionInDays: 90
    networkAcls: {
      defaultAction: 'Deny'
      bypass: 'AzureServices'
    }
  }
}

resource payslipWrap 'Microsoft.KeyVault/vaults/keys@2023-07-01' = {
  parent: vault
  name: 'payslip-wrap'
  properties: {
    kty: 'RSA-HSM'
    keySize: 2048
    keyOps: [
      'wrapKey'
      'unwrapKey'
    ]
    rotationPolicy: {
      lifetimeActions: [
        {
          trigger: {
            timeAfterCreate: 'P1Y'
          }
          action: {
            type: 'rotate'
          }
        }
      ]
    }
  }
}

resource serviceTokenSigning 'Microsoft.KeyVault/vaults/keys@2023-07-01' = {
  parent: vault
  name: 'service-token-signing'
  properties: {
    kty: 'RSA'
    keySize: 2048
    keyOps: [
      'sign'
      'verify'
    ]
  }
}

output vaultUri string = vault.properties.vaultUri
output gatewayCertificateSecretId string = '${vault.properties.vaultUri}secrets/payroll-tallvik-example'
