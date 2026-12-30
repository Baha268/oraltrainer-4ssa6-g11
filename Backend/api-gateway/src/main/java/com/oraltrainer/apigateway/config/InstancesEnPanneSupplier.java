package com.oraltrainer.apigateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.CompletionContext;
import org.springframework.cloud.client.loadbalancer.LoadBalancerLifecycle;
import org.springframework.cloud.client.loadbalancer.Request;
import org.springframework.cloud.client.loadbalancer.Response;
import org.springframework.cloud.loadbalancer.core.DelegatingServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import reactor.core.publisher.Flux;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Met de côté pendant quelques secondes une instance injoignable. Une instance arrêtée reste un moment dans la
 * liste d'Eureka : sans cela, le filtre Retry peut la retirer au hasard plusieurs fois de suite et finir en 503.
 */
public class InstancesEnPanneSupplier extends DelegatingServiceInstanceListSupplier
        implements LoadBalancerLifecycle<Object, Object, ServiceInstance> {

    private static final Logger log = LoggerFactory.getLogger(InstancesEnPanneSupplier.class);
    private static final Duration MISE_A_L_ECART = Duration.ofSeconds(10);

    /** Adresse de l'instance -> fin de sa mise à l'écart. */
    private final Map<String, Instant> enPanne = new ConcurrentHashMap<>();

    public InstancesEnPanneSupplier(ServiceInstanceListSupplier delegate) {
        super(delegate);
    }

    @Override
    public Flux<List<ServiceInstance>> get() {
        return delegate.get().map(this::joignables);
    }

    private List<ServiceInstance> joignables(List<ServiceInstance> instances) {
        Instant maintenant = Instant.now();
        enPanne.values().removeIf(fin -> fin.isBefore(maintenant));
        List<ServiceInstance> joignables = instances.stream()
                .filter(instance -> !enPanne.containsKey(adresse(instance)))
                .toList();
        // Toutes en panne : on les garde, l'une d'elles est peut-être revenue
        return joignables.isEmpty() ? instances : joignables;
    }

    /** Appelée par la Gateway à la fin de chaque appel, réussi ou non. */
    @Override
    public void onComplete(CompletionContext<Object, ServiceInstance, Object> appel) {
        Response<ServiceInstance> choix = appel.getLoadBalancerResponse();
        if (choix != null && choix.hasServer() && connexionImpossible(appel.getThrowable())) {
            enPanne.put(adresse(choix.getServer()), Instant.now().plus(MISE_A_L_ECART));
            log.warn("Instance {} injoignable, mise à l'écart {} s", adresse(choix.getServer()), MISE_A_L_ECART.toSeconds());
        }
    }

    @Override
    public void onStart(Request<Object> request) {
        // Rien à faire avant l'appel
    }

    @Override
    public void onStartRequest(Request<Object> request, Response<ServiceInstance> lbResponse) {
        // Rien à faire avant l'appel
    }

    /** Une erreur métier ou une réponse lente n'est pas une panne : seule la connexion compte. */
    private static boolean connexionImpossible(Throwable erreur) {
        return erreur instanceof ConnectException || erreur instanceof NoRouteToHostException;
    }

    private static String adresse(ServiceInstance instance) {
        return instance.getHost() + ":" + instance.getPort();
    }
}
