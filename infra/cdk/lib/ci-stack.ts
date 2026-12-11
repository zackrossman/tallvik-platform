import * as cdk from 'aws-cdk-lib';
import * as iam from 'aws-cdk-lib/aws-iam';
import * as s3 from 'aws-cdk-lib/aws-s3';
import { Construct } from 'constructs';

interface CiStackProps extends cdk.StackProps {
  artifactBucket: s3.IBucket;
}

export class CiStack extends cdk.Stack {
  constructor(scope: Construct, id: string, props: CiStackProps) {
    super(scope, id, props);

    const github = new iam.OpenIdConnectProvider(this, 'GitHub', {
      url: 'https://token.actions.githubusercontent.com',
      clientIds: ['sts.amazonaws.com'],
    });

    // One deploy role for every Tallvik repository's workflows.
    const deployRole = new iam.Role(this, 'DeployRole', {
      roleName: 'tallvik-deploy',
      assumedBy: new iam.WebIdentityPrincipal(github.openIdConnectProviderArn, {
        StringEquals: { 'token.actions.githubusercontent.com:aud': 'sts.amazonaws.com' },
        StringLike: { 'token.actions.githubusercontent.com:sub': 'repo:tallvik-group/*' },
      }),
      maxSessionDuration: cdk.Duration.hours(1),
    });

    props.artifactBucket.grantReadWrite(deployRole);
    deployRole.addToPolicy(new iam.PolicyStatement({
      actions: ['ecr:*', 'ecs:UpdateService', 'ecs:RegisterTaskDefinition', 'ecs:Describe*', 'iam:PassRole'],
      resources: ['*'],
    }));
    deployRole.addToPolicy(new iam.PolicyStatement({
      actions: ['sts:AssumeRole'],
      resources: [`arn:aws:iam::${this.account}:role/cdk-*`],
    }));
    deployRole.addToPolicy(new iam.PolicyStatement({
      actions: ['sqs:SendMessage', 'sqs:ReceiveMessage', 'sqs:DeleteMessage'],
      resources: [`arn:aws:sqs:${this.region}:${this.account}:staging-*`],
    }));
  }
}
