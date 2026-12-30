import {
  BeforeApplicationShutdown,
  Injectable,
  Logger,
  ServiceUnavailableException,
} from '@nestjs/common';
import { Eureka } from 'eureka-js-client';
import { hostname, networkInterfaces } from 'node:os';

/**
 * Adresse annoncée à Eureka. Dans Docker (EUREKA_PREFER_IP=true), c'est l'IP du conteneur, comme
 * prefer-ip-address côté Spring : la Gateway garderait un nom Docker en cache jusqu'à 10 minutes,
 * et appellerait l'ancienne adresse après un redémarrage.
 */
export function instanceAddress(
  preferIp = process.env.EUREKA_PREFER_IP === 'true',
  interfaces = networkInterfaces(),
): string {
  const external = Object.values(interfaces)
    .flatMap((addresses) => addresses ?? [])
    .find((address) => address.family === 'IPv4' && !address.internal);
  return (preferIp && external?.address) || '127.0.0.1';
}

/** Inscription dans Eureka et résolution des autres services par leur nom. */
@Injectable()
export class EurekaService implements BeforeApplicationShutdown {
  private readonly logger = new Logger(EurekaService.name);
  private client: Eureka | null = null;
  private next = 0;

  register(port: number): void {
    if (process.env.EUREKA_ENABLED === 'false') {
      return;
    }
    const address = instanceAddress();
    const baseUrl = `http://${address}:${port}`;
    this.client = new Eureka({
      instance: {
        app: 'NOTIFICATION-SERVICE',
        instanceId: `${hostname()}:notification-service:${port}`,
        hostName: address,
        ipAddr: address,
        statusPageUrl: `${baseUrl}/info`,
        healthCheckUrl: `${baseUrl}/health`,
        homePageUrl: `${baseUrl}/swagger-ui`,
        port: { $: port, '@enabled': true },
        vipAddress: 'notification-service',
        dataCenterInfo: {
          '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
          name: 'MyOwn',
        },
      },
      eureka: {
        host: process.env.EUREKA_HOST ?? '127.0.0.1',
        port: Number(process.env.EUREKA_PORT ?? 8761),
        servicePath: '/eureka/apps/',
        maxRetries: 30,
        requestRetryDelay: 2000,
        registryFetchInterval: 10000,
      },
    });
    this.client.start((err) => {
      if (err) {
        this.logger.warn(`Inscription Eureka : ${err.message ?? err}`);
      }
    });
  }

  /** Adresse d'une instance UP, choisie à tour de rôle (round robin). Jamais d'URL codée en dur. */
  resolve(serviceName: string): string {
    const instances = (this.client?.getInstancesByAppId(serviceName.toUpperCase()) ?? []).filter(
      (instance) => instance.status === 'UP',
    );
    if (instances.length === 0) {
      throw new ServiceUnavailableException(`${serviceName} : aucune instance disponible dans Eureka`);
    }
    const instance = instances[this.next++ % instances.length];
    const port = (instance.port as { $: number }).$;
    return `http://${instance.ipAddr}:${port}`;
  }

  beforeApplicationShutdown(): Promise<void> {
    return new Promise((done) => (this.client ? this.client.stop(() => done()) : done()));
  }
}
