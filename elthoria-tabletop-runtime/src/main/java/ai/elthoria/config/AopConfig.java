package ai.elthoria.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * Configuration to enable AspectJ auto-proxying for WAL aspect.
 *
 * This enables the WALAspect to intercept repository save() and delete() calls
 * and log them to the Write-Ahead Log for recovery and undo functionality.
 */
@Configuration
@EnableAspectJAutoProxy
public class AopConfig {
}
