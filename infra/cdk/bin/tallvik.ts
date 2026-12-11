#!/usr/bin/env node
import * as cdk from 'aws-cdk-lib';
import { CiStack } from '../lib/ci-stack';
import { DataStack } from '../lib/data-stack';
import { EdgeStack } from '../lib/edge-stack';

const app = new cdk.App();
const env = { account: process.env.CDK_DEFAULT_ACCOUNT, region: 'eu-north-1' };

const data = new DataStack(app, 'TallvikData', { env });
new EdgeStack(app, 'TallvikEdge', { env, vpc: data.vpc });
new CiStack(app, 'TallvikCi', { env, artifactBucket: data.artifactBucket });
