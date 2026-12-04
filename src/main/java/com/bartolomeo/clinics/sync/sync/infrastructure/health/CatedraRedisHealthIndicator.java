package com.bartolomeo.clinics.sync.sync.infrastructure.health;

import com.bartolomeo.clinics.sync.shared.infrastructure.catedra.CatedraRedisSettings;
import com.bartolomeo.clinics.sync.shared.infrastructure.catedra.CatedraRedisSettingsSource;
import com.bartolomeo.clinics.sync.sync.infrastructure.redis.RedisSyncDiagnosticsAdapter;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * El estado del Redis de la cátedra.
 *
 * <p>El indicador que trae Spring ({@code spring.data.redis.*}) mira un Redis
 * local, que es el que usa la autoconfiguracion de Spring Data: este servicio no
 * lo usa para nada. El Redis del que dependen de verdad es el de la cátedra, con
 * el usuario de la integracion, y ese es el que se mira aca.
 */
@Component("catedraRedis")
@ConditionalOnProperty(
        prefix = "management.health",
        name = "catedraRedis.enabled",
        matchIfMissing = true)
public class CatedraRedisHealthIndicator implements HealthIndicator {

    private final CatedraRedisSettingsSource settingsSource;

    public CatedraRedisHealthIndicator(CatedraRedisSettingsSource settingsSource) {
        this.settingsSource = settingsSource;
    }

    @Override
    public Health health() {
        CatedraRedisSettings settings = settingsSource.currentRedisSettings();
        String clave = RedisSyncDiagnosticsAdapter.claveDe(
                settings.writeNamespace(), ":diagnostics:last-sync");
        try (StatefulRedisConnection<String, String> conexion = clienteDe(settings).connect()) {
            // No se usa PING: el ACL de la catedra no lo permite. Lo que importa es
            // que un comando llegue y vuelva, asi que se lee una clave propia.
            String valor = conexion.sync().get(clave);
            return Health.up()
                    .withDetail("redis", settings.host() + ":" + settings.port())
                    .withDetail("lectura", valor == null ? "sin diagnostico todavia" : "ok")
                    .build();
        } catch (RuntimeException ex) {
            // Un Redis inalcanzable no es motivo para que el servicio caiga: la
            // sincronizacion lo va a avisar cuando intente tomar el lock.
            return Health.down()
                    .withDetail("redis", settings.host() + ":" + settings.port())
                    .withDetail("error", ex.getMessage())
                    .build();
        }
    }

    private RedisClient clienteDe(CatedraRedisSettings settings) {
        RedisURI.Builder builder = RedisURI.builder()
                .withHost(settings.host())
                .withPort(settings.port())
                .withDatabase(0);
        if (settings.username() != null && !settings.username().isBlank()) {
            builder.withAuthentication(settings.username(),
                    settings.password() == null ? "" : settings.password());
        }
        return RedisClient.create(builder.build());
    }
}
