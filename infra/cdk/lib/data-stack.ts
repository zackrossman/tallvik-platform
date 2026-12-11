import * as cdk from 'aws-cdk-lib';
import * as ec2 from 'aws-cdk-lib/aws-ec2';
import * as kms from 'aws-cdk-lib/aws-kms';
import * as s3 from 'aws-cdk-lib/aws-s3';
import { Construct } from 'constructs';

export class DataStack extends cdk.Stack {
  readonly vpc: ec2.Vpc;
  readonly artifactBucket: s3.Bucket;

  constructor(scope: Construct, id: string, props: cdk.StackProps) {
    super(scope, id, props);

    this.vpc = new ec2.Vpc(this, 'Vpc', { maxAzs: 3, natGateways: 2 });

    const ledgerDataKey = new kms.Key(this, 'LedgerDataKey', {
      alias: 'alias/ledger-data',
      enableKeyRotation: true,
    });

    new s3.Bucket(this, 'YearEndArchives', {
      bucketName: 'tallvik-year-end-archives',
      encryption: s3.BucketEncryption.KMS,
      encryptionKey: ledgerDataKey,
      blockPublicAccess: s3.BlockPublicAccess.BLOCK_ALL,
      enforceSSL: true,
      versioned: true,
      lifecycleRules: [{ expiration: cdk.Duration.days(365 * 10 + 90) }],
    });

    new s3.Bucket(this, 'InvoiceAttachments', {
      bucketName: 'tallvik-invoice-attachments',
      encryption: s3.BucketEncryption.S3_MANAGED,
      blockPublicAccess: s3.BlockPublicAccess.BLOCK_ALL,
      enforceSSL: true,
    });

    this.artifactBucket = new s3.Bucket(this, 'Artifacts', {
      bucketName: 'tallvik-build-artifacts',
      encryption: s3.BucketEncryption.S3_MANAGED,
      blockPublicAccess: s3.BlockPublicAccess.BLOCK_ALL,
      enforceSSL: true,
    });
  }
}
