import * as cdk from 'aws-cdk-lib';
import * as acm from 'aws-cdk-lib/aws-certificatemanager';
import * as apigateway from 'aws-cdk-lib/aws-apigateway';
import * as ec2 from 'aws-cdk-lib/aws-ec2';
import * as elbv2 from 'aws-cdk-lib/aws-elasticloadbalancingv2';
import { Construct } from 'constructs';

interface EdgeStackProps extends cdk.StackProps {
  vpc: ec2.IVpc;
}

export class EdgeStack extends cdk.Stack {
  constructor(scope: Construct, id: string, props: EdgeStackProps) {
    super(scope, id, props);

    const certificate = new acm.Certificate(this, 'WildcardCertificate', {
      domainName: '*.tallvik.example',
      validation: acm.CertificateValidation.fromDns(),
    });

    // Customers, accountants and other Peppol access points connect here directly.
    const publicAlb = new elbv2.ApplicationLoadBalancer(this, 'PublicAlb', {
      vpc: props.vpc,
      internetFacing: true,
    });

    const publicListener = publicAlb.addListener('Https', {
      port: 443,
      certificates: [certificate],
      sslPolicy: elbv2.SslPolicy.TLS13_RES,
      defaultAction: elbv2.ListenerAction.fixedResponse(404),
    });

    publicListener.addAction('Bff', {
      priority: 10,
      conditions: [elbv2.ListenerCondition.hostHeaders(['app.tallvik.example'])],
      action: elbv2.ListenerAction.forward([this.targetGroup('Bff', props.vpc, 3000)]),
    });
    publicListener.addAction('Peppol', {
      priority: 20,
      conditions: [elbv2.ListenerCondition.hostHeaders(['peppol.tallvik.example'])],
      action: elbv2.ListenerAction.forward([this.targetGroup('EinvoiceGateway', props.vpc, 8443)]),
    });

    // Service-to-service traffic inside the VPC.
    const internalAlb = new elbv2.ApplicationLoadBalancer(this, 'InternalAlb', {
      vpc: props.vpc,
      internetFacing: false,
    });
    internalAlb.addListener('Https', {
      port: 443,
      certificates: [certificate],
      sslPolicy: elbv2.SslPolicy.TLS13_12_RES_PQ,
      defaultAction: elbv2.ListenerAction.forward([this.targetGroup('LedgerApi', props.vpc, 8080)]),
    });

    // REST API for integrators (ERP add-ons, webshops).
    const partnerApi = new apigateway.RestApi(this, 'PartnerApi', {
      restApiName: 'tallvik-partner-api',
      endpointTypes: [apigateway.EndpointType.REGIONAL],
    });
    partnerApi.root.addResource('v1').addProxy({
      defaultIntegration: new apigateway.HttpIntegration('https://ledger.internal.tallvik.example/{proxy}'),
      anyMethod: true,
    });
    new apigateway.DomainName(this, 'PartnerDomain', {
      domainName: 'partners.tallvik.example',
      certificate,
      endpointType: apigateway.EndpointType.REGIONAL,
      securityPolicy: apigateway.SecurityPolicy.TLS_1_2,
      mapping: partnerApi,
    });
  }

  private targetGroup(name: string, vpc: ec2.IVpc, port: number): elbv2.ApplicationTargetGroup {
    return new elbv2.ApplicationTargetGroup(this, `${name}Targets`, {
      vpc,
      port,
      protocol: elbv2.ApplicationProtocol.HTTPS,
      targetType: elbv2.TargetType.IP,
      healthCheck: { path: '/healthz' },
    });
  }
}
