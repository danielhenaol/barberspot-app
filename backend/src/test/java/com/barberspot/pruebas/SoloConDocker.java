package com.barberspot.pruebas;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.DockerClientFactory;

/**
 * Las pruebas con base de datos real necesitan Docker.
 * <ul>
 *   <li>En tu PC, si Docker no esta encendido, esas pruebas se omiten (el resto corre normal).</li>
 *   <li>En GitHub Actions (variable CI) no se permite omitirlas: si no hay Docker, falla en rojo,
 *       para no dar un "verde" falso.</li>
 * </ul>
 */
public class SoloConDocker implements ExecutionCondition {

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext contexto) {
        boolean disponible;
        try {
            disponible = DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable error) {
            disponible = false;
        }
        if (disponible) {
            return ConditionEvaluationResult.enabled("Docker disponible");
        }
        if (System.getenv("CI") != null) {
            throw new IllegalStateException("En CI las pruebas de base de datos son obligatorias, pero Docker no esta disponible");
        }
        return ConditionEvaluationResult.disabled("Docker no esta disponible: se omiten las pruebas con base de datos real");
    }
}
