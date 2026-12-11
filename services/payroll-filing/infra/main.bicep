targetScope = 'resourceGroup'

@description('Azure region for the payroll-filing stack.')
param location string = 'norwayeast'
param environment string = 'prod'

module vault 'keyvault.bicep' = {
  name: 'keyvault'
  params: {
    location: location
    environment: environment
  }
}

module gateway 'appgateway.bicep' = {
  name: 'appgateway'
  params: {
    location: location
    environment: environment
    certificateSecretId: vault.outputs.gatewayCertificateSecretId
  }
}

module storage 'storage.bicep' = {
  name: 'storage'
  params: {
    location: location
    environment: environment
  }
}
